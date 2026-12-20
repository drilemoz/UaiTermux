#!/usr/bin/env python3
"""Integrate a bundled TermuxManager into a pinned checkout of termux-app.

The output is an Android source tree, not a replacement bootstrap. It preserves
package id com.termux, which also preserves Termux's hardcoded filesystem paths.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import re
import shutil
import sys
import tempfile
import zipfile
from pathlib import Path
from manager_overlays import apply_manager_overlays

ROOT = Path(__file__).resolve().parent.parent
OLD_REPO = "adriedsonlemoz/TermuxManager"
NEW_REPO = "drilemoz/UaiTermux"
APP_JAVA = Path("app/src/main/java/com/termux/app")
INSTALLER = APP_JAVA / "TermuxInstaller.java"
EXTRA_KEYS = APP_JAVA / "terminal/io/TermuxTerminalExtraKeys.java"
ASSET = Path("app/src/main/assets/termux-manager.bundle.zip")
INDEX_ASSET = Path("app/src/main/assets/termux-manager.bundle-index.tsv")
LEGACY_INDEX_ASSET = Path("app/src/main/assets/termux-manager.legacy-index-1.0.126.tsv")


def sha256(p: Path) -> str:
    return hashlib.sha256(p.read_bytes()).hexdigest()


def validate_manager(manager: Path) -> dict:
    manifest_path = manager / "MANIFEST.json"
    m = json.loads(manifest_path.read_text(encoding="utf-8"))
    version = re.search(r'^MANAGER_VERSION="([^"]+)"',
        (manager / "manager.sh").read_text(encoding="utf-8"), re.M)
    if not version or m.get("version") != version.group(1):
        raise RuntimeError("Manager version does not match MANIFEST.json")
    entries = m.get("files")
    if not isinstance(entries, dict) or not entries:
        raise RuntimeError("Manager manifest has no file hashes")
    for relative, digest in entries.items():
        p = manager / relative
        if Path(relative).is_absolute() or ".." in Path(relative).parts or not p.is_file():
            raise RuntimeError("Manager manifest has invalid or missing file: " + relative)
        if p.is_symlink() or not re.fullmatch(r"[0-9a-fA-F]{64}", digest):
            raise RuntimeError("Invalid file type or digest: " + relative)
        if sha256(p) != digest.lower():
            raise RuntimeError("Manager manifest SHA-256 mismatch: " + relative)
    for required in ("manager.sh", "modules/core.sh", "install.sh"):
        if required not in entries:
            raise RuntimeError("Required Manager file missing from manifest: " + required)
    for p in (manager / "modules").rglob("*.sh"):
        if p.relative_to(manager).as_posix() not in entries:
            raise RuntimeError("Unlisted Manager module: " + str(p))
    return m


def prepare_manager(manager: Path, work: Path) -> tuple[Path, str]:
    # Do not copy .git data or host-specific cache files into the APK.
    staged = work / "manager"
    shutil.copytree(manager, staged, ignore=shutil.ignore_patterns(
        ".git", "__pycache__", "*.pyc", ".DS_Store"))
    manifest = validate_manager(staged)
    replaced = []
    for p in staged.rglob("*"):
        if not p.is_file() or p.name == "MANIFEST.json":
            continue
        if p.suffix not in (".sh", ".md", ".json", ".txt", ".yml", ".yaml"):
            continue
        s = p.read_text(encoding="utf-8")
        if OLD_REPO in s:
            p.write_text(s.replace(OLD_REPO, NEW_REPO), encoding="utf-8")
            replaced.append(p.relative_to(staged).as_posix())
    # Recalculate official-format hash list after fixing obsolete repository URLs.
    for rel in manifest["files"]:
        manifest["files"][rel] = sha256(staged / rel)
    (staged / "MANIFEST.json").write_text(
        json.dumps(manifest, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    if OLD_REPO in (staged / "manager.sh").read_text(encoding="utf-8"):
        raise RuntimeError("Manager origin update failed")
    print(f"Manager {manifest['version']}: {len(manifest['files'])} verified manifest entries; "
          f"updated origin in {len(replaced)} files")
    if tuple(map(int, manifest["version"].split("."))) >= (1, 0, 143):
        # Canonical source already contains the reviewed overlays.
        if "Ativar Fish automaticamente nas novas sessões?" not in (staged/"modules/termux_setup.sh").read_text():
            raise RuntimeError("Missing Fish overlay in unified source")
        if 'tela_operacao_termux "$titulo" -1' not in (staged/"modules/termux_packages_monitor.sh").read_text():
            raise RuntimeError("Missing real package progress overlay")
    elif (staged/'modules/termux_setup.sh').is_file():
        apply_manager_overlays(staged)
    elif manifest['version'] != '1.0.106':
        raise RuntimeError('Required Manager overlays cannot be applied to this snapshot')
    # Stage only signed-manifest files and MANIFEST.json; all other material is excluded.
    packaged = work / "packaged"
    for rel in [*manifest["files"], "MANIFEST.json"]:
        destination = packaged / rel
        destination.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(staged / rel, destination)
    return packaged, manifest["version"]


def make_zip(src: Path, target: Path) -> None:
    target.parent.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(target, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        for p in sorted(src.rglob("*")):
            if p.is_file():
                z.write(p, p.relative_to(src).as_posix())
    with zipfile.ZipFile(target) as z:
        for name in z.namelist():
            if name.startswith("/") or ".." in Path(name).parts or "\\" in name:
                raise RuntimeError("Unsafe zip entry: " + name)
        assert "manager.sh" in z.namelist()
        assert "MANIFEST.json" in z.namelist()


def create_index(packaged: Path) -> str:
    files = sorted(p for p in packaged.rglob("*") if p.is_file())
    return "".join(f"{p.relative_to(packaged).as_posix()}\t{sha256(p)}\n" for p in files)


def signing_gradle() -> str:
    return """
// Uai Termux: do not distribute an APK signed by the upstream public test key.
if (System.getenv('TM_KEYSTORE_FILE')) {
    android.signingConfigs {
        termuxManagerPrivate {
            storeFile file(System.getenv('TM_KEYSTORE_FILE'))
            storePassword System.getenv('KEYSTORE_PASSWORD')
            keyAlias System.getenv('KEY_ALIAS')
            keyPassword System.getenv('KEY_PASSWORD')
        }
    }
    android.buildTypes.debug.signingConfig = android.signingConfigs.termuxManagerPrivate
} else {
    throw new GradleException('Private signing not configured: TM_KEYSTORE_FILE missing')
}
"""


def replace_exact(contents: str, old: str, new: str, label: str) -> str:
    count = contents.count(old)
    if count != 1:
        raise RuntimeError(f"Expected exactly one {label} anchor, found {count}")
    return contents.replace(old, new)


def add_sessions_button_to_extra_keys_java(source: str) -> str:
    """Use stock DRAWER action, adding a persistent SESS key without touching user config."""
    if "private static String withSessionsButton" in source or "extrakeys = withSessionsButton(extrakeys);" in source:
        raise RuntimeError("Sessions shortcut already patched: refusing duplicate")
    source = replace_exact(source, "import org.json.JSONException;",
                           "import org.json.JSONArray;\nimport org.json.JSONException;\nimport org.json.JSONObject;",
                           "Termux extra-keys JSON imports")
    anchor = "            String extraKeysStyle = (String) mActivity.getProperties().getInternalPropertyValue(TermuxPropertyConstants.KEY_EXTRA_KEYS_STYLE, true);"
    source = replace_exact(source, anchor,
                           "            extrakeys = withSessionsButton(extrakeys);\n" + anchor,
                           "extra-keys property insertion")
    fallback_anchor = 'mExtraKeysInfo = new ExtraKeysInfo(TermuxPropertyConstants.DEFAULT_IVALUE_EXTRA_KEYS, TermuxPropertyConstants.DEFAULT_IVALUE_EXTRA_KEYS_STYLE, ExtraKeysConstants.CONTROL_CHARS_ALIASES);'
    source = replace_exact(source, fallback_anchor,
                           'mExtraKeysInfo = new ExtraKeysInfo(withSessionsButton(TermuxPropertyConstants.DEFAULT_IVALUE_EXTRA_KEYS), TermuxPropertyConstants.DEFAULT_IVALUE_EXTRA_KEYS_STYLE, ExtraKeysConstants.CONTROL_CHARS_ALIASES);',
                           "extra-keys fallback sessions button")
    method_anchor = "    public ExtraKeysInfo getExtraKeysInfo() {"
    helper = """    /**
     * Add an always-available sessions shortcut to the visible extra-keys toolbar.
     * The built-in DRAWER action already opens/closes Termux's actual sessions list.
     * Keep the user's original keys and layout; never persist an override to disk.
     */
    private static String withSessionsButton(String configuredKeys) throws JSONException {
        JSONArray rows = new JSONArray(configuredKeys);
        for (int rowIndex = 0; rowIndex < rows.length(); rowIndex++) {
            JSONArray row = rows.getJSONArray(rowIndex);
            for (int colIndex = 0; colIndex < row.length(); colIndex++) {
                Object button = row.get(colIndex);
                if ("DRAWER".equals(button) ||
                    (button instanceof JSONObject && "DRAWER".equals(((JSONObject) button).optString("key")))) {
                    return configuredKeys; // User already configured a drawer shortcut.
                }
            }
        }
        JSONObject sessionsButton = new JSONObject();
        sessionsButton.put("key", "DRAWER");
        sessionsButton.put("display", "SESS");
        if (rows.length() == 0) {
            rows.put(new JSONArray().put(sessionsButton));
        } else {
            rows.getJSONArray(0).put(sessionsButton);
        }
        return rows.toString();
    }

"""
    return replace_exact(source, method_anchor, helper + method_anchor,
                         "Termux sessions button helper")


def add_manager_panel_to_extra_keys_java(source: str) -> str:
    """Append a native UAI shortcut without modifying persisted user keys."""
    anchor = '    private static String withSessionsButton(String configuredKeys) throws JSONException {'
    source = replace_exact(source, anchor, """    private static String withSessionsButton(String configuredKeys) throws JSONException {
        return withManagerButton(withSessionsButtonOnly(configuredKeys));
    }

    private static String withManagerButton(String configuredKeys) throws JSONException {
        JSONArray rows = new JSONArray(configuredKeys);
        for (int i = 0; i < rows.length(); i++) {
            JSONArray row = rows.getJSONArray(i);
            for (int j = 0; j < row.length(); j++) {
                Object item = row.get(j);
                if ("UAI_MANAGER".equals(item) || (item instanceof JSONObject &&
                        "UAI_MANAGER".equals(((JSONObject) item).optString("key")))) return configuredKeys;
            }
        }
        JSONObject button = new JSONObject();
        button.put("key", "UAI_MANAGER");
        button.put("display", "UAI");
        if (rows.length() == 0) rows.put(new JSONArray().put(button));
        else rows.getJSONArray(rows.length() - 1).put(button);
        return rows.toString();
    }

    private static String withSessionsButtonOnly(String configuredKeys) throws JSONException {""", 'native panel JSON anchor')
    return replace_exact(source, '        if ("KEYBOARD".equals(key)) {',
        '        if ("UAI_MANAGER".equals(key)) {\n'
        '            com.termux.app.UaiManagerPanel.show(mActivity, mTermuxTerminalSessionActivityClient);\n'
        '        } else if ("KEYBOARD".equals(key)) {', 'native panel click anchor')


def add_native_home_startup(source: str) -> str:
    """Only normal launcher creation of the first session; never interrupt an existing session."""
    if "UaiManagerPanel.startHome(" in source:
        raise RuntimeError("Native home already integrated")
    anchor = 'mTermuxTerminalSessionActivityClient.addNewSession(launchFailsafe, null);'
    source = replace_exact(source, anchor, """if (launchFailsafe || mIsActivityRecreated || !mIsVisible ||
                                intent == null || !Intent.ACTION_MAIN.equals(intent.getAction()) ||
                                !intent.hasCategory(Intent.CATEGORY_LAUNCHER) ||
                                !UaiManagerPanel.startHome(TermuxActivity.this, mTermuxTerminalSessionActivityClient)) {
                            mTermuxTerminalSessionActivityClient.addNewSession(launchFailsafe, null);
                        }""", 'native home startup')
    menu_anchor = 'menu.add(Menu.NONE, CONTEXT_MENU_SETTINGS_ID, Menu.NONE, R.string.action_open_settings);'
    return replace_exact(source, menu_anchor, menu_anchor + """
        menu.add("Início UAI").setOnMenuItemClickListener(item -> {
            UaiManagerPanel.show(this, mTermuxTerminalSessionActivityClient);
            return true;
        });""", 'native home context menu')


def add_native_home_return(source: str) -> str:
    if "UaiManagerPanel.onRouteFinished(" in source:
        raise RuntimeError("Native return already integrated")
    anchor = "int index = service.getIndexOfSession(finishedSession);"
    return replace_exact(source, anchor,
        "com.termux.app.UaiManagerPanel.onRouteFinished(mActivity, this, finishedSession);\n        " + anchor,
        "native return on session completion")


def add_native_home_existing_sessions(source: str) -> str:
    if "UaiManagerPanel.showOnLauncher(" in source:
        raise RuntimeError("Native launcher already integrated")
    anchor = "mTermuxTerminalSessionActivityClient.setCurrentSession(mTermuxTerminalSessionActivityClient.getCurrentStoredSessionOrLast());"
    return replace_exact(source, anchor, anchor + """
                if (!mIsActivityRecreated && mIsVisible && intent != null &&
                    Intent.ACTION_MAIN.equals(intent.getAction()) && intent.hasCategory(Intent.CATEGORY_LAUNCHER)) {
                    UaiManagerPanel.showOnLauncher(this, mTermuxTerminalSessionActivityClient);
                }""", "native home with existing sessions")


def integrate(upstream: Path, manager: Path, build_number: int) -> None:
    if build_number < 1 or build_number > 999:
        raise RuntimeError("build_number must be in the range 1..999")
    installer_path = upstream / INSTALLER
    gradle_path = upstream / "app/build.gradle"
    strings_path = upstream / "app/src/main/res/values/strings.xml"
    layout_path = upstream / "app/src/main/res/layout/activity_termux.xml"
    extra_keys_path = upstream / EXTRA_KEYS
    for file in [installer_path, gradle_path, strings_path, layout_path, extra_keys_path]:
        if not file.is_file():
            raise RuntimeError("Not a compatible termux-app checkout: " + str(file))
    destination = upstream / APP_JAVA / "TermuxManagerBundle.java"
    if destination.exists() or (upstream / ASSET).exists():
        raise RuntimeError("TermuxManager already integrated: refusing duplicate patch")

    activity_path = upstream / APP_JAVA / "TermuxActivity.java"
    home_activity = None
    if build_number >= 22:
        home_activity = add_native_home_startup(activity_path.read_text(encoding="utf-8"))

    session_client_path = upstream / APP_JAVA / "terminal/TermuxTerminalSessionActivityClient.java"
    home_return = None
    if build_number >= 30:
        home_activity = add_native_home_existing_sessions(home_activity)
        home_return = add_native_home_return(session_client_path.read_text(encoding="utf-8"))

    # Calculate all patches and validate source anchors before touching upstream.
    extra_keys = add_sessions_button_to_extra_keys_java(extra_keys_path.read_text(encoding="utf-8"))
    if build_number >= 15:
        extra_keys = add_manager_panel_to_extra_keys_java(extra_keys)
    content = installer_path.read_text(encoding="utf-8")
    callback = 'activity.runOnUiThread(whenDone);'
    content = replace_exact(content, callback, 'TermuxManagerBundle.install(activity);\n                ' + callback, "fresh bootstrap callback")
    current_branch = re.compile(r'(?m)^([ \t]*)whenDone\.run\(\);[ \t]*\n[ \t]*return;')
    # This block must be inside the existing nonempty $PREFIX branch.
    branch_anchor = 'if (FileUtils.directoryFileExists(TERMUX_PREFIX_DIR_PATH, true))'
    if content.count(branch_anchor) != 1:
        raise RuntimeError("Could not locate existing-prefix branch")
    head, tail = content.split(branch_anchor, 1)
    found = current_branch.search(tail)
    if not found or found.start() > 1000:
        raise RuntimeError("Existing-prefix completion callback not found")
    old = found.group(0)
    new = (found.group(1) + 'new Thread(() -> {\n'
        + found.group(1) + '    TermuxManagerBundle.install(activity);\n'
        + found.group(1) + '    activity.runOnUiThread(whenDone);\n'
        + found.group(1) + '}, "tm-manager-existing-prefix").start();\n'
        + found.group(1) + 'return;')
    tail = tail[:found.start()] + new + tail[found.end():]
    content = head + branch_anchor + tail
    gradle = gradle_path.read_text(encoding="utf-8")
    m = re.search(r'(?m)^(\s*)versionCode\s+(\d+)\s*$', gradle)
    if not m or len(re.findall(r'(?m)^\s*versionCode\s+\d+\s*$', gradle)) != 1:
        raise RuntimeError("Could not locate stock Termux versionCode")
    base_code = int(m.group(2))
    version_code = base_code * 1000 + build_number
    gradle = gradle[:m.start()] + m.group(1) + f"versionCode {version_code}" + gradle[m.end():]
    m = re.search(r'(?m)^(\s*)versionName\s+"([0-9]+\.[0-9]+\.[0-9]+)"\s*$', gradle)
    if not m or len(re.findall(r'(?m)^\s*versionName\s+"', gradle)) != 1:
        raise RuntimeError("Could not locate stock Termux versionName")
    version_name = f"{m.group(2)}+uai.{build_number}"
    gradle = gradle[:m.start()] + m.group(1) + f'versionName "{version_name}"' + gradle[m.end():]
    gradle += signing_gradle()

    strings = strings_path.read_text(encoding="utf-8")
    new_strings, count = re.subn(
        r'(<string\s+name="application_name">).*?(</string>)',
        r'\g<1>Uai Termux\2', strings, count=1)
    if count != 1:
        raise RuntimeError("Could not find application_name string")
    localized_strings = {}
    for local in (upstream / "app/src/main/res").glob("values-*/strings.xml"):
        original_local = local.read_text(encoding="utf-8")
        translated, replacements = re.subn(
            r'(<string\s+name="application_name"[^>]*>).*?(</string>)',
            r'\g<1>Uai Termux\2', original_local, count=1)
        if replacements == 1:
            localized_strings[local] = translated
    if not (ROOT / "integration/TermuxManagerBundle.java").is_file():
        raise RuntimeError("Missing Java bundle source")
    brand = ROOT / "integration/branding"
    images = list(brand.glob('mipmap-*/*.png'))
    if len(images) < 10:
        raise RuntimeError("Missing launcher icon assets")

    # Android native extra-keys background: stock termux layout explicitly uses
    # @color/black. Match our terminal palette without changing Gboard/SwiftKey.
    layout = layout_path.read_text(encoding="utf-8")
    layout = replace_exact(layout, 'android:background="@color/black"',
                           'android:background="@color/termux_manager_toolbar_background"',
                           'Termux extra keys background')
    legacy_index = ROOT / "integration/legacy-index-1.0.126.tsv"
    if not legacy_index.is_file() or 'manager.sh\t' not in legacy_index.read_text():
        raise RuntimeError("Missing verified baseline index for Manager 1.0.126 migration")
    # Bundle generated into temp; do not patch upstream until validation completes.
    with tempfile.TemporaryDirectory(prefix="tm-integration-") as td:
        tmp = Path(td)
        prepared, version = prepare_manager(manager, tmp)
        bundle = tmp / 'manager.zip'
        make_zip(prepared, bundle)
        index = create_index(prepared)
        if not index or "manager.sh\t" not in index:
            raise RuntimeError("Invalid bundle index")
        edits = {
            installer_path: content,
            gradle_path: gradle,
            strings_path: new_strings,
            layout_path: layout,
            extra_keys_path: extra_keys,
            upstream / INDEX_ASSET: index,
            **localized_strings,
        }
        if home_activity is not None:
            edits[activity_path] = home_activity
        if home_return is not None:
            edits[session_client_path] = home_return
        copies = {destination: ROOT / 'integration/TermuxManagerBundle.java',
                  upstream / ASSET: bundle,
                  upstream / LEGACY_INDEX_ASSET: legacy_index}
        if build_number >= 15:
            panel = ROOT / "integration/UaiManagerPanel.java"
            if not panel.is_file():
                raise RuntimeError("Missing native Manager panel")
            copies[upstream / APP_JAVA / panel.name] = panel
            metadata = ROOT / "integration/UaiUpdateMetadata.java"
            if not metadata.is_file():
                raise RuntimeError("Missing native update metadata")
            copies[upstream / APP_JAVA / metadata.name] = metadata
            browser = ROOT / "integration/UaiFileBrowser.java"
            if not browser.is_file():
                raise RuntimeError("Missing native file browser")
            copies[upstream / APP_JAVA / browser.name] = browser
            for name in ("UaiSshNative.java", "UaiSshCode.java"):
                copies[upstream / APP_JAVA / name] = ROOT / "integration" / name
        if build_number >= 26:
            copies[upstream / APP_JAVA / "UaiSettingsNative.java"] = ROOT / "integration/UaiSettingsNative.java"
        if build_number >= 25:
            copies[upstream / APP_JAVA / "UaiFileOperations.java"] = ROOT / "integration/UaiFileOperations.java"
        if build_number >= 23:
            for name in ("UaiReleaseDownload.java", "UaiApkProvider.java"):
                copies[upstream / APP_JAVA / name] = ROOT / "integration" / name
            manifest_path = upstream / "app/src/main/AndroidManifest.xml"
            manifest = manifest_path.read_text(encoding="utf-8")
            if "com.termux.app.UaiApkProvider" in manifest or manifest.count("</application>") != 1:
                raise RuntimeError("Unrecognized or already patched application manifest")
            provider = """<provider android:name="com.termux.app.UaiApkProvider"
                android:authorities="${applicationId}.uai.apk" android:exported="false"
                android:grantUriPermissions="true">
                <meta-data android:name="android.support.FILE_PROVIDER_PATHS"
                    android:resource="@xml/uai_apk_paths" />
            </provider>
            """
            manifest = manifest.replace("</application>", provider + "</application>")
            if 'android.permission.REQUEST_INSTALL_PACKAGES' not in manifest:
                if manifest.count("</manifest>") != 1:
                    raise RuntimeError("Unrecognized manifest")
                manifest = manifest.replace("</manifest>", '<uses-permission android:name="android.permission.REQUEST_INSTALL_PACKAGES" />\n</manifest>')
            edits[manifest_path] = manifest
        for icon_file in images:
            copies[upstream / 'app/src/main/res' / icon_file.relative_to(brand)] = icon_file
        for xml_file in brand.rglob('*.xml'):
            copies[upstream / 'app/src/main/res' / xml_file.relative_to(brand)] = xml_file
        # Keep pristine originals for rollback on filesystem errors.
        targets = [*edits, *copies]
        original = {p: p.read_bytes() if p.is_file() else None for p in targets}
        try:
            for p, text in edits.items():
                p.parent.mkdir(parents=True, exist_ok=True)
                p.write_text(text, encoding='utf-8')
            for p, source in copies.items():
                p.parent.mkdir(parents=True, exist_ok=True)
                shutil.copyfile(source, p)
        except Exception:
            for p, before in original.items():
                if before is None:
                    p.unlink(missing_ok=True)
                else:
                    p.write_bytes(before)
            raise
    print(f"Integrated TermuxManager {version} into Termux app: "
          f"versionName={version_name}, versionCode={version_code}")
    print("Custom apk package id is com.termux; stock/debug signatures are not interchangeable")


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--termux", type=Path, required=True, help="termux/termux-app checkout")
    parser.add_argument("--manager", type=Path, required=True, help="drilemoz/TermuxManager checkout")
    parser.add_argument("--build-number", type=int, default=1)
    args = parser.parse_args()
    try:
        integrate(args.termux.resolve(), args.manager.resolve(), args.build_number)
    except Exception as e:
        print("INTEGRATION ERROR:", str(e), file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
