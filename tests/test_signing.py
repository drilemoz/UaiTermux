import os
import subprocess
import tempfile
import unittest
import base64
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent

class SigningTests(unittest.TestCase):
    def run_signing(self, temp, values, assertions):
        env = {k:v for k,v in os.environ.items() if k not in ('KEYSTORE_BASE64','KEYSTORE_PASSWORD','KEY_ALIAS','KEY_PASSWORD','GITHUB_ACTIONS')}
        env.update(RUNNER_TEMP=temp, **values)
        return subprocess.run(['bash','-ec', f'set -euo pipefail; source "{ROOT}/tools/prepare_signing.sh"; trap cleanup_signing EXIT; prepare_signing; {assertions}'], env=env, capture_output=True, text=True)

    def test_no_secrets_generates_real_private_test_key_and_cleans_up(self):
        with tempfile.TemporaryDirectory() as temp:
            r=self.run_signing(temp, {}, 'test "$TM_SIGNING_MODE" = ephemeral-test; keytool -list -keystore "$TM_KEYSTORE_FILE" -storepass:env KEYSTORE_PASSWORD -alias "$KEY_ALIAS" | grep -q PrivateKeyEntry; test "$(stat -c %a "$TM_KEYSTORE_FILE")" = 600')
            self.assertEqual(r.returncode,0,r.stderr)
            self.assertEqual(list(Path(temp).iterdir()),[])

    def test_partial_secrets_fail_without_fallback(self):
        with tempfile.TemporaryDirectory() as temp:
            r=self.run_signing(temp, {'KEYSTORE_BASE64':'invalid'}, 'false')
            self.assertNotEqual(r.returncode,0)
            self.assertIn('KEYSTORE_PASSWORD',r.stderr)
            self.assertEqual(list(Path(temp).iterdir()),[])

    def test_private_key_is_used_without_replacement(self):
        with tempfile.TemporaryDirectory() as temp:
            key=Path(temp)/'original.p12'
            subprocess.run(['keytool','-genkeypair','-keystore',str(key),'-storetype','PKCS12','-alias','test','-keyalg','RSA','-keysize','2048','-validity','365','-dname','CN=Test','-storepass','test-only-password','-keypass','test-only-password','-noprompt'],check=True,capture_output=True)
            vals=dict(KEYSTORE_BASE64=base64.b64encode(key.read_bytes()).decode(), KEYSTORE_PASSWORD='test-only-password', KEY_ALIAS='test',KEY_PASSWORD='test-only-password')
            r=self.run_signing(temp, vals, f'test "$TM_SIGNING_MODE" = private; cmp "$TM_KEYSTORE_FILE" "{key}"')
            self.assertEqual(r.returncode,0,r.stderr)
            self.assertEqual(list(Path(temp).iterdir()),[key])
            r=self.run_signing(temp, dict(vals,KEYSTORE_PASSWORD='wrong-password'), 'false')
            self.assertNotEqual(r.returncode,0)
            self.assertEqual(list(Path(temp).iterdir()),[key])
