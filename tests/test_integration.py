#!/usr/bin/env python3
"""Offline smoke tests for source patching and bundle safety."""
import hashlib
import json
import subprocess
import sys
import tempfile
import unittest
import zipfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent.parent / "tools"))
import integrate

ROOT = Path(__file__).resolve().parent.parent


class IntegrationTests(unittest.TestCase):
    def make_fixture(self, directory: Path):
        app = directory / "upstream"
        java = app / integrate.INSTALLER
        java.parent.mkdir(parents=True, exist_ok=True)
        java.write_text('''package com.termux.app;
class TermuxInstaller {
  void extracted() {
    if (FileUtils.directoryFileExists(TERMUX_PREFIX_DIR_PATH, true)) {
      if (TermuxFileUtils.isTermuxPrefixDirectoryEmpty()) {} else {
        whenDone.run();
        return;
      }
    }
    TermuxShellEnvironment.writeEnvironmentToFile(activity);
    activity.runOnUiThread(whenDone);
  }
}
''')
        (app / integrate.APP_JAVA / 'TermuxActivity.java').write_text('''class TermuxActivity {
  void startup() { mTermuxTerminalSessionActivityClient.addNewSession(launchFailsafe, null); }
  void existing() { mTermuxTerminalSessionActivityClient.setCurrentSession(mTermuxTerminalSessionActivityClient.getCurrentStoredSessionOrLast()); }
  void contextMenu() { menu.add(Menu.NONE, CONTEXT_MENU_SETTINGS_ID, Menu.NONE, R.string.action_open_settings); }
}''')
        client = app / integrate.APP_JAVA / "terminal/TermuxTerminalSessionActivityClient.java"
        client.parent.mkdir(parents=True,exist_ok=True)
        client.write_text("class Client { void finished() { int index = service.getIndexOfSession(finishedSession); } }")
        (app / "app/src/main/AndroidManifest.xml").write_text('<manifest xmlns:android="http://schemas.android.com/apk/res/android"><application></application></manifest>')
        gradle = app / "app/build.gradle"
        gradle.write_text('''android {
    defaultConfig {
        versionCode 118
        versionName "0.118.0"
    }
}
''')
        string_file = app / "app/src/main/res/values/strings.xml"
        string_file.parent.mkdir(parents=True, exist_ok=True)
        string_file.write_text('<resources><string name="application_name">Termux</string></resources>')
        layout = app / "app/src/main/res/layout/activity_termux.xml"
        layout.parent.mkdir(parents=True, exist_ok=True)
        layout.write_text('<LinearLayout android:background="@color/black"/>')
        extra = app / integrate.EXTRA_KEYS
        extra.parent.mkdir(parents=True, exist_ok=True)
        extra.write_text('''package com.termux.app.terminal.io;
import org.json.JSONException;
class TermuxTerminalExtraKeys {
    void setExtraKeys() {
        String extrakeys = "default";
            String extraKeysStyle = (String) mActivity.getProperties().getInternalPropertyValue(TermuxPropertyConstants.KEY_EXTRA_KEYS_STYLE, true);
    }
    mExtraKeysInfo = new ExtraKeysInfo(TermuxPropertyConstants.DEFAULT_IVALUE_EXTRA_KEYS, TermuxPropertyConstants.DEFAULT_IVALUE_EXTRA_KEYS_STYLE, ExtraKeysConstants.CONTROL_CHARS_ALIASES);
    public void onTerminalExtraKeyButtonClick(String key) {
        if ("KEYBOARD".equals(key)) {}
    }
    public ExtraKeysInfo getExtraKeysInfo() { return null; }
}
''')
        m = directory / "manager"
        (m / "modules").mkdir(parents=True)
        (m / "manager.sh").write_text('MANAGER_VERSION="1.0.106"\nMANAGER_REPOSITORY="https://github.com/adriedsonlemoz/TermuxManager"\n')
        (m / "modules/core.sh").write_text('MANAGER_GITHUB_RAW_BASE="https://raw.githubusercontent.com/adriedsonlemoz/TermuxManager/main"\n')
        (m / "README.md").write_text('Use adriedsonlemoz/TermuxManager')
        (m / "install.sh").write_text('#!/bin/bash\n')
        files = {p.relative_to(m).as_posix(): hashlib.sha256(p.read_bytes()).hexdigest()
                 for p in m.rglob('*') if p.is_file()}
        (m / "MANIFEST.json").write_text(json.dumps({'version':'1.0.106','files':files}))
        return app, m

    def test_integration_and_origin_patch(self):
        with tempfile.TemporaryDirectory() as temp:
            app, manager = self.make_fixture(Path(temp))
            integrate.integrate(app, manager, 7)
            keys = (app / integrate.EXTRA_KEYS).read_text()
            self.assertIn('extrakeys = withSessionsButton(extrakeys);', keys)
            self.assertIn('sessionsButton.put("key", "DRAWER")', keys)
            self.assertIn('sessionsButton.put("display", "SESS")', keys)
            self.assertIn('return configuredKeys; // User already configured', keys)
            self.assertIn('new ExtraKeysInfo(withSessionsButton(TermuxPropertyConstants.DEFAULT_IVALUE_EXTRA_KEYS)', keys)
            installer = (app / integrate.INSTALLER).read_text()
            self.assertIn('TermuxManagerBundle.install(activity);', installer)
            self.assertEqual(installer.count('TermuxManagerBundle.install(activity);'), 2)
            self.assertIn('tm-manager-existing-prefix', installer)
            gradle = (app / 'app/build.gradle').read_text()
            self.assertIn('versionCode 118007', gradle)
            self.assertIn('versionName "0.118.0+uai.7"', gradle)
            self.assertIn('Uai Termux', (app/'app/src/main/res/values/strings.xml').read_text())
            self.assertIn('TM_KEYSTORE_FILE', gradle)
            self.assertIn('termux_manager_toolbar_background', (app/'app/src/main/res/layout/activity_termux.xml').read_text())
            self.assertTrue((app / integrate.LEGACY_INDEX_ASSET).is_file())
            index = (app / integrate.INDEX_ASSET).read_text().splitlines()
            expected = dict(line.split('\t') for line in index)
            with zipfile.ZipFile(app / integrate.ASSET) as z:
                self.assertEqual(set(z.namelist()), set(expected))
                for name, digest in expected.items():
                    self.assertEqual(hashlib.sha256(z.read(name)).hexdigest(), digest)
                self.assertIn('manager.sh', z.namelist())
                self.assertIn('modules/core.sh', z.namelist())
                self.assertNotIn(b'adriedsonlemoz/TermuxManager',z.read('manager.sh'))
                m=json.loads(z.read('MANIFEST.json'))
                for n, digest in m['files'].items():
                    self.assertEqual(hashlib.sha256(z.read(n)).hexdigest(),digest)
            with self.assertRaises(RuntimeError):
                integrate.integrate(app, manager, 7)  # refuse double patch

    def test_real_143_bundle_integration_preserves_visual_and_features(self):
        # Exercises the actual verified release, not only the synthetic 1.0.106 fixture.
        with tempfile.TemporaryDirectory() as temp:
            work = Path(temp)
            app, _ = self.make_fixture(work)
            manager = work / "real_manager"
            import shutil
            shutil.copytree(ROOT / "manager", manager)
            integrate.integrate(app, manager, int((ROOT / "BUILD_NUMBER").read_text()))
            self.assertTrue((app / integrate.APP_JAVA / 'UaiManagerPanel.java').is_file())
            self.assertTrue((app / integrate.APP_JAVA / 'UaiUpdateMetadata.java').is_file())
            self.assertTrue((app / integrate.APP_JAVA / 'UaiFileBrowser.java').is_file())
            self.assertTrue((app / integrate.APP_JAVA / 'UaiFileOperations.java').is_file())
            self.assertTrue((app / integrate.APP_JAVA / 'UaiSettingsNative.java').is_file())
            self.assertTrue((app / integrate.APP_JAVA / 'UaiReleaseDownload.java').is_file())
            self.assertTrue((app / integrate.APP_JAVA / 'UaiApkProvider.java').is_file())
            self.assertTrue((app / integrate.APP_JAVA / 'UaiSshNative.java').is_file())
            self.assertTrue((app / integrate.APP_JAVA / 'UaiSshCode.java').is_file())
            self.assertTrue((app / 'app/src/main/res/xml/uai_apk_paths.xml').is_file())
            manifest = (app / 'app/src/main/AndroidManifest.xml').read_text()
            import xml.etree.ElementTree as ET
            parsed = ET.fromstring(manifest)
            ns = '{http://schemas.android.com/apk/res/android}'
            provider = parsed.find('application/provider')
            self.assertEqual(provider.attrib[ns+'authorities'], '${applicationId}.uai.apk')
            self.assertEqual(provider.attrib[ns+'exported'], 'false')
            self.assertEqual(provider.attrib[ns+'grantUriPermissions'], 'true')
            self.assertEqual(parsed.find('uses-permission').attrib[ns+'name'], 'android.permission.REQUEST_INSTALL_PACKAGES')
            self.assertIn('UaiManagerPanel.show(mActivity, mTermuxTerminalSessionActivityClient)', (app / integrate.EXTRA_KEYS).read_text())
            self.assertIn('versionCode 118030', (app / "app/build.gradle").read_text())
            activity = (app / integrate.APP_JAVA / 'TermuxActivity.java').read_text()
            self.assertIn('UaiManagerPanel.startHome(', activity)
            self.assertIn('menu.add("Início UAI")', activity)
            self.assertIn('UaiManagerPanel.showOnLauncher(',activity)
            self.assertIn('UaiManagerPanel.onRouteFinished(', (app / integrate.APP_JAVA / 'terminal/TermuxTerminalSessionActivityClient.java').read_text())
            self.assertIn('withSessionsButton(extrakeys)',
                          (app / integrate.EXTRA_KEYS).read_text())
            self.assertIn('termux_manager_toolbar_background',
                          (app / 'app/src/main/res/layout/activity_termux.xml').read_text())
            index = dict(line.split('\t') for line in (app / integrate.INDEX_ASSET).read_text().splitlines())
            with zipfile.ZipFile(app / integrate.ASSET) as bundled:
                self.assertEqual(set(index), set(bundled.namelist()))
                release = json.loads(bundled.read('MANIFEST.json'))
                self.assertEqual(release['version'], '1.0.165')
                self.assertEqual(len(release['files']), 162)
                self.assertIn('modules/runtime_processes.sh', bundled.namelist())
                self.assertIn('modules/import_wizard.sh', bundled.namelist())
                self.assertIn('tools/test-iniciar-tudo-133.sh', bundled.namelist())
                self.assertIn(b'Ativar Fish automaticamente nas novas sess',
                              bundled.read('modules/termux_setup.sh'))
                for name, digest in index.items():
                    self.assertEqual(hashlib.sha256(bundled.read(name)).hexdigest(), digest)

    def test_shortcut_patch_aborts_on_unrecognized_upstream(self):
        with tempfile.TemporaryDirectory() as temp:
            app, manager = self.make_fixture(Path(temp))
            source = app / integrate.EXTRA_KEYS
            source.write_text(source.read_text().replace('import org.json.JSONException;', '// changed upstream'))
            original = (app / integrate.INSTALLER).read_bytes()
            with self.assertRaisesRegex(RuntimeError, 'extra-keys JSON imports'):
                integrate.integrate(app, manager, 7)
            self.assertEqual((app / integrate.INSTALLER).read_bytes(), original)
            self.assertNotIn('withSessionsButton', source.read_text())
            self.assertFalse((app / integrate.ASSET).exists())

    def test_shortcut_patch_applies_exactly_once(self):
        baseline = """import org.json.JSONException;
            String extraKeysStyle = (String) mActivity.getProperties().getInternalPropertyValue(TermuxPropertyConstants.KEY_EXTRA_KEYS_STYLE, true);
    mExtraKeysInfo = new ExtraKeysInfo(TermuxPropertyConstants.DEFAULT_IVALUE_EXTRA_KEYS, TermuxPropertyConstants.DEFAULT_IVALUE_EXTRA_KEYS_STYLE, ExtraKeysConstants.CONTROL_CHARS_ALIASES);
    public ExtraKeysInfo getExtraKeysInfo() {"""
        modified = integrate.add_sessions_button_to_extra_keys_java(baseline)
        self.assertEqual(modified.count('extrakeys = withSessionsButton(extrakeys);'), 1)
        self.assertEqual(modified.count('private static String withSessionsButton'), 1)
        self.assertIn('rows.getJSONArray(0).put(sessionsButton)', modified)
        with self.assertRaises(RuntimeError):
            integrate.add_sessions_button_to_extra_keys_java(modified)

    def test_mismatch_aborts_and_preserves_upstream(self):
        with tempfile.TemporaryDirectory() as temp:
            app, manager = self.make_fixture(Path(temp))
            (manager/'modules/core.sh').write_text('tampered\n')
            before=(app/integrate.INSTALLER).read_bytes()
            with self.assertRaisesRegex(RuntimeError,'SHA-256 mismatch'):
                integrate.integrate(app, manager, 1)
            self.assertEqual((app/integrate.INSTALLER).read_bytes(),before)
            self.assertFalse((app/integrate.ASSET).exists())

    def test_unlisted_file_is_not_packed(self):
        with tempfile.TemporaryDirectory() as temp:
            app, manager = self.make_fixture(Path(temp))
            (manager / 'nao_listado.sh').write_text('echo warning')
            integrate.integrate(app, manager, 7)
            with zipfile.ZipFile(app / integrate.ASSET) as z:
                self.assertNotIn('nao_listado.sh', z.namelist())

    def test_incompatible_version_leaves_upstream_intact(self):
        with tempfile.TemporaryDirectory() as temp:
            app, manager = self.make_fixture(Path(temp))
            gradle = app / 'app/build.gradle'
            gradle.write_text(gradle.read_text().replace('"0.118.0"', '"bad-version"'))
            original = (app / integrate.INSTALLER).read_bytes()
            with self.assertRaisesRegex(RuntimeError, 'versionName'):
                integrate.integrate(app, manager, 7)
            self.assertEqual((app / integrate.INSTALLER).read_bytes(), original)
            self.assertFalse((app / integrate.ASSET).exists())
            self.assertFalse((app / integrate.INDEX_ASSET).exists())
            self.assertFalse((app / integrate.APP_JAVA / 'TermuxManagerBundle.java').exists())

    def test_syntax_check(self):
        subprocess.run(['python3','-m','py_compile',str(ROOT/'tools/integrate.py'),str(ROOT/'tools/validate_sources.py')],check=True)


if __name__ == '__main__':
    unittest.main(verbosity=2)
