import os
import subprocess
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent


class GradleRetryTests(unittest.TestCase):
    def run_case(self, mode):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            fake = root / 'fake-gradle'
            fake.write_text('''#!/usr/bin/env bash
n=$(cat "$COUNT" 2>/dev/null || echo 0)
n=$((n+1)); echo "$n" > "$COUNT"
case "$MODE" in
  success) exit 0;;
  recovery) if (( n == 2 )); then exit 0; fi;;
  compile) echo 'error: cannot find symbol'; exit 7;;
esac
echo 'Received status code 429 from server: Too Many Requests'; exit 9
''')
            fake.chmod(0o755)
            sleep = root / 'sleep'
            sleep.write_text('#!/bin/sh\necho "$1" >> "$DELAYS"\n')
            sleep.chmod(0o755)
            env = dict(os.environ, PATH=str(root)+':'+os.environ['PATH'], MODE=mode,
                       COUNT=str(root/'count'), DELAYS=str(root/'delays'), RUNNER_TEMP=temp)
            result = subprocess.run(['bash', str(ROOT/'tools/gradle_retry.sh'), str(fake)],
                                    env=env, capture_output=True, text=True)
            self.assertEqual(list(root.glob('uai-gradle.*')), [])
            return result.returncode, int((root/'count').read_text()), ((root/'delays').read_text().splitlines() if (root/'delays').exists() else [])

    def test_success(self):
        self.assertEqual(self.run_case('success'), (0, 1, []))

    def test_recovers_429(self):
        self.assertEqual(self.run_case('recovery'), (0, 2, ['60']))

    def test_persistent_429_fails(self):
        self.assertEqual(self.run_case('persistent'), (9, 3, ['60', '120']))

    def test_compile_error_not_retried(self):
        self.assertEqual(self.run_case('compile'), (7, 1, []))

    def test_workflow_uses_cache_and_retry(self):
        text = (ROOT/'.github/workflows/build-personal-apk.yml').read_text()
        self.assertIn('cache: gradle', text)
        self.assertIn('upstream/**/gradle-wrapper.properties', text)
        self.assertIn('gradle_retry.sh ./gradlew :app:assembleDebug', text)
        self.assertIn('--max-workers=2', text)
        self.assertNotIn('--refresh-dependencies', text)
