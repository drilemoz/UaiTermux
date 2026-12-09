#!/usr/bin/env python3
"""Build release assets from the verified Manager and the single compiled APK."""
import argparse
import shutil
import tempfile
from pathlib import Path
from integrate import prepare_manager, make_zip, sha256


def package(manager, apk, build, out):
    if not 1 <= build <= 999 or not apk.is_file() or not apk.stat().st_size:
        raise ValueError('Build or APK invalid')
    out.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory() as tmp:
        staged, version = prepare_manager(manager, Path(tmp))
        manager_zip = out / f'TermuxManager-v{version}.zip'
        make_zip(staged, manager_zip)
    apk_out = out / f'Uai-Termux-alpha.{build}.apk'
    shutil.copyfile(apk, apk_out)
    (out / 'uai-update.tsv').write_text(
        f'1\tv0.1.0-alpha.{build}\t{build}\t{version}\t{sha256(manager_zip)}\t{sha256(apk_out)}\n', encoding='ascii')
    return manager_zip, apk_out

if __name__ == '__main__':
    p = argparse.ArgumentParser()
    p.add_argument('--manager', type=Path, required=True)
    p.add_argument('--apk', type=Path, required=True)
    p.add_argument('--build', type=int, required=True)
    p.add_argument('--out', type=Path, required=True)
    a = p.parse_args()
    package(a.manager, a.apk, a.build, a.out)
