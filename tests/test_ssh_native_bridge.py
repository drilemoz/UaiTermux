"""Offline native SSH public-code validation, and shell dispatch/lock regression."""
import base64
import hashlib
import os
from pathlib import Path
import struct
import subprocess
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[1]

class NativeBridge(unittest.TestCase):
    def test_java_public_code_parser(self):
        raw = struct.pack('>I',11)+b'ssh-ed25519'+struct.pack('>I',32)+bytes(range(32))
        blob=base64.b64encode(raw).decode()
        fp='SHA256:'+base64.b64encode(hashlib.sha256(raw).digest()).decode().rstrip('=')
        with tempfile.TemporaryDirectory() as tmp:
            p=Path(tmp)/'Check.java'
            p.write_text('''package com.termux.app;
public class Check {
 static void ok(boolean b){if(!b)throw new AssertionError();}
 static void bad(Runnable r){try{r.run();throw new AssertionError();}catch(IllegalArgumentException expected){}}
 public static void main(String[] a){String blob=a[0], fp=a[1];
  ok(UaiSshCode.fingerprint(blob).equals(fp));
  ok(UaiSshCode.request(" UAI-PEDIDO1  "+blob+" ").equals("UAI-PEDIDO1 "+blob));
  String code="UAI-OK1 example.com ubuntu 22 "+fp+" "+blob;
  ok(UaiSshCode.reply(code).equals(code));
  bad(()->UaiSshCode.request("UAI-PEDIDO1 "+blob+";cmd"));
  bad(()->UaiSshCode.request("UAI-PEDIDO1 "+blob+"\\nextra"));
  bad(()->UaiSshCode.fingerprint("AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"));
  bad(()->UaiSshCode.reply(code.replace("example.com","-bad")));
  bad(()->UaiSshCode.reply(code.replace(" 22 "," 99999 ")));
  bad(()->UaiSshCode.reply(code.replace(fp,"SHA256:wrong")));
  bad(()->UaiSshCode.keyName("../key"));
  bad(()->UaiSshCode.keyName(".."));
  ok(UaiSshCode.keyName("my-key.pem").equals("my-key.pem"));
 }
}''')
            subprocess.run(['javac','--release','8','-d',tmp,str(ROOT/'integration/UaiSshCode.java'),str(p)],check=True)
            subprocess.run(['java','-cp',tmp,'com.termux.app.Check',blob,fp],check=True)

    def test_graphical_bridge_fixed_actions_and_public_channel(self):
        ui=(ROOT/'integration/UaiSshNative.java').read_text()
        for marker in ['setPositiveButton("Confirmar"','UaiSshCode.fingerprint','ClipData.newPlainText','Intent.ACTION_SEND','getOutputStream()','new ProcessBuilder','"--ssh-nativo",action','BUSY.compareAndSet','getErrorStream()','p.getInputStream()','new Result(exit,s,clean(data))','protocol.split','setCancelable(false)']:
            self.assertIn(marker,ui)
        self.assertNotIn('Runtime.getRuntime',ui)
        self.assertNotIn('"-c"',ui)
        bridge=(ROOT/'manager/modules/ssh_native.sh').read_text()
        for marker in ['exec 3>&1 1>&2','"$1" >&3','adquirir_bloqueio','liberar_bloqueio','confirmar_acao() { return 1; }','SSH_ASKPASS_REQUIRE=never']:
            self.assertIn(marker,bridge)
        self.assertNotIn('eval ',bridge)

    def test_no_terminal_lock_takeover(self):
        # A live native process holds the same lock used by the classic menu.
        with tempfile.TemporaryDirectory() as d:
            home=Path(d); lock=home/'Painel/.manager.lock'; lock.mkdir(parents=True)
            p=subprocess.Popen(['bash','-c','sleep 8; :','manager.sh','--ssh-nativo','diagnose'])
            try:
                (lock/'pid').write_text(str(p.pid)+'\n')
                ticks=Path(f'/proc/{p.pid}/stat').read_text().split()[21]
                (lock/'start_ticks').write_text(ticks+'\n')
                cmd='source manager/modules/core.sh; if adquirir_bloqueio; then exit 5; fi; test -d "$INSTANCE_LOCK"'
                r=subprocess.run(['bash','-euo','pipefail','-c',cmd],cwd=ROOT,env=dict(os.environ,HOME=str(home)),capture_output=True,text=True,timeout=5)
                self.assertEqual(r.returncode,0,r.stderr)
                self.assertIn('Assistente SSH em operação',r.stderr)
                self.assertIsNone(p.poll())
                self.assertEqual((lock/'pid').read_text().strip(),str(p.pid))
            finally:
                p.terminate();p.wait(timeout=5)
