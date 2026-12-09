import subprocess, tempfile, unittest, hashlib
from pathlib import Path
ROOT=Path(__file__).resolve().parent.parent
class NativeDownloadTests(unittest.TestCase):
    def test_transfer_java(self):
        with tempfile.TemporaryDirectory() as tmp:
            p=Path(tmp)/'Transfer.java'
            p.write_text(r'''package com.termux.app;
import java.net.*; import java.io.*; import java.nio.file.*;
public class Transfer {
 static class Fake extends HttpURLConnection {
  int code; byte[] data; String range; long len;
  Fake(URL u,int code,String data,String range,long len){super(u);this.code=code;this.data=data.getBytes();this.range=range;this.len=len;}
  public int getResponseCode(){return code;} public long getContentLengthLong(){return len;}
  public String getHeaderField(String k){return "Content-Range".equals(k)?range:null;}
  public InputStream getInputStream(){return new ByteArrayInputStream(data);}
  public void disconnect(){} public boolean usingProxy(){return false;} public void connect(){}
 }
 static void ok(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] a)throws Exception{
  File dir=Files.createTempDirectory("uai-transfer").toFile(),target=new File(dir,"asset.zip"),part=new File(dir,"asset.zip.part"), original=new File(dir,"original");
  Files.write(original.toPath(),"abcdef".getBytes()); String sha=UaiReleaseDownload.digest(original);
  URL url=new URL("https://github.com/test"); UaiReleaseDownload.Progress progress=(d,t,s,v)->{};
  Files.write(part.toPath(),"abc".getBytes());
  new UaiReleaseDownload().download(url,target,sha,progress,u->new Fake(u,206,"def","bytes 3-5/6",3));ok(target.isFile()&&!part.exists());target.delete();
  Files.write(part.toPath(),"old".getBytes());
  new UaiReleaseDownload().download(url,target,sha,progress,u->new Fake(u,200,"abcdef",null,6));ok(target.isFile());target.delete();
  try{new UaiReleaseDownload().download(url,target,sha,progress,u->new Fake(u,200,"abc",null,6));throw new AssertionError();}catch(IOException expected){}ok(part.length()==3&&!target.exists());
  try{new UaiReleaseDownload().download(url,target,sha,progress,u->new Fake(u,206,"def","bytes 2-5/6",3));throw new AssertionError();}catch(IOException expected){}ok(part.length()==3&&!target.exists());
  try{new UaiReleaseDownload().download(url,target,sha,progress,u->new Fake(u,206,"xxx","bytes 3-5/6",3));throw new AssertionError();}catch(IOException expected){}ok(!part.exists()&&!target.exists());
  UaiReleaseDownload cancelled=new UaiReleaseDownload();cancelled.cancel();
  try{cancelled.download(url,target,sha,progress,u->{throw new AssertionError();});throw new AssertionError();}catch(IOException expected){}ok(!target.exists());
  try{new UaiReleaseDownload().download(new URL("https://example.com/a"),target,sha,progress,u->{throw new AssertionError();});throw new AssertionError();}catch(IOException expected){}
  new UaiReleaseDownload().download(url,target,sha,progress,u->new Fake(u,200,"abcdef",null,-1));ok(target.isFile());
  new UaiReleaseDownload().download(url,target,sha,progress,u->{throw new AssertionError();});
 }
}''')
            subprocess.run(['javac','--release','8','-d',tmp,str(ROOT/'integration/UaiReleaseDownload.java'),str(ROOT/'integration/UaiUpdateMetadata.java'),str(p)],check=True)
            subprocess.run(['java','-cp',tmp,'com.termux.app.Transfer'],check=True)
    def test_manager_handoff(self):
        with tempfile.TemporaryDirectory() as tmp:
            home=Path(tmp)/'home';home.mkdir(); data=b'fixture';h=hashlib.sha256(data).hexdigest(); target=home.parent/'uai-downloads'/'manager'/h/'TermuxManager-v1.0.159.zip';target.parent.mkdir(parents=True);target.write_bytes(data)
            script='''source manager/modules/updater_release.sh
HOME="$1"; MANAGER_VERSION=1.0.158
warn(){ :; }; pause(){ :; }; versao_semver_maior(){ [[ "$1" == 1.0.159 ]]; }
instalar_pacote_manager(){ printf '%s' "$1"; }
uai_release_native_manager "1.0.159:$2"
if uai_release_native_manager '../../bad'; then exit 3; fi
if uai_release_native_manager "1.0.158:$2"; then exit 4; fi
printf bad > "$1/../uai-downloads/manager/$2/TermuxManager-v1.0.159.zip"
if uai_release_native_manager "1.0.159:$2"; then exit 5; fi
'''
            r=subprocess.run(['bash','-euo','pipefail','-c',script,'test',str(home),h],cwd=ROOT,capture_output=True,text=True);self.assertEqual(r.returncode,0,r.stderr);self.assertIn('TermuxManager-v1.0.159.zip',r.stdout)
    def test_install_guards(self):
        s=(ROOT/'integration/UaiManagerPanel.java').read_text()
        for marker in ['canRequestPackageInstalls()', 'FLAG_GRANT_READ_URI_PERMISSION','candidate.versionCode!=118000+build','candidate.signatures','atualizarmanagerzip','DOWNLOADING.compareAndSet','job.download','dialog.setOnDismissListener']:
            self.assertIn(marker,s)
        self.assertIn('path="uai-downloads/apk/"',(ROOT/'integration/branding/xml/uai_apk_paths.xml').read_text())
