"""Exercise wizard using isolated HOME directories and simulated SSH transport.
No external host is contacted. The remote authorization Bash runs locally.
"""
import base64, os, pathlib, struct, subprocess, tempfile, unittest
ROOT = pathlib.Path(__file__).resolve().parents[1]

def blob(n):
    return base64.b64encode(struct.pack('>I',11)+b'ssh-ed25519'+struct.pack('>I',32)+bytes([n])*32).decode()

class EasySSH(unittest.TestCase):
    def test_pairing_and_rejection(self):
        self.exercise_pairing(False)

    def test_native_pairing_and_rejection(self):
        self.exercise_pairing(True)

    def exercise_pairing(self, native):
        with tempfile.TemporaryDirectory() as td:
            t=pathlib.Path(td); bin=t/'bin'; bin.mkdir()
            new=t/'new'; old=t/'old'; remote=t/'remote'
            for home in (new,old,remote): (home/'.ssh').mkdir(parents=True)
            hostblob=blob(3); newblob=blob(2); oldblob=blob(1)
            hostpub=t/'host.pub'; hostpub.write_text(f'ssh-ed25519 {hostblob} host\n')
            for home,b in ((old,oldblob),):
                k=home/'.ssh/iguatamaonline'; k.write_text(b); k.chmod(0o600)
            auth=remote/'.ssh/authorized_keys'; auth.write_text(f'ssh-ed25519 {oldblob} old\n')
            keygen=bin/'ssh-keygen'; keygen.write_text('''#!/usr/bin/python3
import sys,pathlib,hashlib,base64,struct
args=sys.argv[1:]
if '-F' in args:
    path=pathlib.Path(args[args.index('-f')+1]); host=args[args.index('-F')+1]
    lines=[l for l in path.read_text().splitlines() if l.split() and l.split()[0]==host]
    print('\\n'.join(lines)); sys.exit(0 if lines else 1)
if '-lf' in args:
    try:
        typ,b,*_=pathlib.Path(args[args.index('-lf')+1]).read_text().split()
        raw=base64.b64decode(b,validate=True)
        assert typ=='ssh-ed25519' and raw[:19]==struct.pack('>I',11)+b'ssh-ed25519'+struct.pack('>I',32) and len(raw)==51
        print('256 SHA256:'+base64.b64encode(hashlib.sha256(raw).digest()).decode().rstrip('=')+' test (ED25519)')
    except Exception: sys.exit(1)
    sys.exit(0)
if '-y' in args:
    print('ssh-ed25519 '+pathlib.Path(args[args.index('-f')+1]).read_text());sys.exit(0)
p=pathlib.Path(args[args.index('-f')+1]);b='''+repr(newblob)+''';p.write_text(b);p.chmod(0o600);p.with_suffix('.pub').write_text('ssh-ed25519 '+b+'\\n')
''');keygen.chmod(0o755)
            ssh=bin/'ssh'; ssh.write_text('''#!/usr/bin/python3
import os,sys,pathlib,subprocess
args=sys.argv[1:]; key=pathlib.Path(args[args.index('-i')+1]).read_text(); remote=pathlib.Path(os.environ['REMOTE_HOME']); auth=remote/'.ssh/authorized_keys'; hostpub=pathlib.Path(os.environ['HOST_PUB']); hostkey=hostpub.read_text().split()[1]
if key not in auth.read_text(): sys.exit(255)
if args[-1].startswith('bash -s -- '):
    import shlex
    script=sys.stdin.read().replace('/etc/ssh/ssh_host_ed25519_key.pub',str(hostpub))
    sys.exit(subprocess.run(shlex.split(args[-1]),input=script,text=True,env=dict(os.environ,HOME=str(remote))).returncode)
known=next((a.split('=',1)[1] for a in args if a.startswith('UserKnownHostsFile=')),None)
if known is None: known=str(pathlib.Path.home()/'.ssh/known_hosts')
if not pathlib.Path(known).exists() or hostkey not in pathlib.Path(known).read_text(): sys.exit(255)
''');ssh.chmod(0o755)
            (old/'.ssh/known_hosts').write_text(f'18.217.192.20 ssh-ed25519 {hostblob}\n')
            env=dict(os.environ,PATH=str(bin)+':'+os.environ['PATH'],REMOTE_HOME=str(remote),HOST_PUB=str(hostpub),ROOT=str(ROOT))
            stub='''set -euo pipefail
source "$ROOT/manager/modules/projects_aws.sh"
source "$ROOT/manager/modules/projects_ssh_easy.sh"
info(){ echo "$*"; }; error(){ echo "$*" >&2; }; ok(){ echo "$*"; }; cabecalho_tela(){ :; }; confirmar_acao(){ return 0; }; caminho_home_relativo(){ echo "$1"; }
'''
            def run(home,fn,inp=''):
                if native:
                    action=fn.removeprefix('ssh_easy_')
                    if action=='authorize': inp+='ubuntu@18.217.192.20:22\n'
                    return bridge(home,action,inp)
                return subprocess.run(['bash','-c',stub+'\n'+fn],input=inp,text=True,capture_output=True,env=dict(env,HOME=str(home)),timeout=15)
            def bridge(home,action,inp=''):
                return subprocess.run(['bash',str(ROOT/'manager/manager.sh'),'--ssh-nativo',action],input=inp,text=True,capture_output=True,env=dict(env,HOME=str(home)),timeout=15)
            req=run(new,'ssh_easy_request');self.assertEqual(req.returncode,0,req.stderr)
            code=next(l for l in req.stdout.splitlines() if l.startswith('UAI-PEDIDO1 '))
            self.assertEqual(code,'UAI-PEDIDO1 '+newblob)
            secret=(new/'.ssh/iguatamaonline').read_bytes()
            bad=run(old,'ssh_easy_authorize','UAI-PEDIDO1 bad;cmd\n');self.assertNotEqual(bad.returncode,0)
            if native:
                before=auth.read_bytes()
                for bad in (code+'\nMoto-G60\nubuntu@different.example:22\n',code+'\nMoto-G60;bad\nubuntu@18.217.192.20:22\n',code+'\nMoto-G60\nubuntu@18.217.192.20:22\nextra\n'):
                    self.assertNotEqual(bridge(old,'authorize',bad).returncode,0)
                self.assertEqual(auth.read_bytes(),before)
                lock=old/'Painel/.manager.lock';lock.mkdir(parents=True)
                self.assertNotEqual(bridge(old,'authorize',code+'\nMoto-G60\nubuntu@18.217.192.20:22\n').returncode,0)
                self.assertTrue(lock.is_dir());lock.rmdir()
                self.assertIn('UAI-STATUS1 18.217.192.20 ubuntu 22',bridge(old,'status').stdout)
            a=run(old,'ssh_easy_authorize',code+'\nMoto-G60\n');self.assertEqual(a.returncode,0,a.stderr)
            reply=next(l for l in a.stdout.splitlines() if l.startswith('UAI-OK1 '))
            self.assertIn(oldblob,auth.read_text()); self.assertEqual(auth.read_text().count(newblob),1)
            backups=list(auth.parent.glob('authorized_keys.uai-backup.*'));self.assertEqual(len(backups),1);self.assertNotIn(newblob,backups[0].read_text())
            a=run(old,'ssh_easy_authorize',code+'\nMoto-G60\n');self.assertEqual(a.returncode,0,a.stderr);self.assertEqual(auth.read_text().count(newblob),1)
            wrong=reply.split();wrong[4]='SHA256:wrong';self.assertNotEqual(run(new,'ssh_easy_finish',' '.join(wrong)+'\n').returncode,0)
            self.assertFalse((new/'.ssh/known_hosts').exists())
            (new/'.ssh/known_hosts').write_text(f'18.217.192.20 ssh-ed25519 {oldblob}\n')
            self.assertNotEqual(run(new,'ssh_easy_finish',reply+'\n').returncode,0)
            self.assertIn(oldblob,(new/'.ssh/known_hosts').read_text());(new/'.ssh/known_hosts').unlink()
            finish=run(new,'ssh_easy_finish',reply+'\n');self.assertEqual(finish.returncode,0,finish.stderr)
            self.assertIn(hostblob,(new/'.ssh/known_hosts').read_text())
            self.assertIn('host=18.217.192.20',(new/'.config/termux-manager/alsistemas-aws.conf').read_text())
            self.assertEqual(run(new,'ssh_easy_request').returncode,0);self.assertEqual((new/'.ssh/iguatamaonline').read_bytes(),secret)
            if native:
                self.assertEqual(bridge(new,'diagnose').returncode,0)
                self.assertEqual(bridge(new,'repair').returncode,0)
                self.assertFalse((new/'Painel/.manager.lock').exists())
                self.assertNotEqual(bridge(new,'configure','bad;command\nubuntu\n22\niguatamaonline\n').returncode,0)
                self.assertNotEqual(bridge(new,'configure','example.com\nubuntu\n22\n../iguatamaonline\n').returncode,0)
                self.assertEqual(bridge(new,'configure','example.com\nubuntu\n22\niguatamaonline\n').returncode,0)
                self.assertIn('UAI-STATUS1 example.com ubuntu 22',bridge(new,'status').stdout)
                self.assertEqual((new/'.ssh/iguatamaonline').read_bytes(),secret)
                self.assertNotEqual(bridge(new,'bad;action').returncode,0)
                (new/'.ssh/known_hosts').unlink();(new/'.ssh/known_hosts').symlink_to(auth)
                self.assertNotEqual(bridge(new,'diagnose').returncode,0)
                self.assertFalse((new/'Painel/.manager.lock').exists())

if __name__=='__main__': unittest.main()
