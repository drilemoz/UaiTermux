"""Alpha.27 regressions: bounded native listings/batches, cancellation, startup and interlocks."""
import os, subprocess, tempfile, unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parent.parent

class StabilityTests(unittest.TestCase):
    def test_bounded_list_and_batch(self):
        with tempfile.TemporaryDirectory() as td:
            base=Path(td); java=base/'StabilityFiles.java'
            java.write_text(r'''package com.termux.app;
import java.io.*; import java.nio.file.*; import java.util.*;
public class StabilityFiles {
 static void ok(boolean b){if(!b)throw new AssertionError();}
 interface Work{void run()throws Exception;}
 static void fail(Work w)throws Exception{try{w.run();throw new AssertionError();}catch(IOException expected){}}
 public static void main(String[] args)throws Exception{
  File home=new File(args[0],"home"),dest=new File(args[0],"dst");home.mkdir();dest.mkdir();
  File listing=new File(home,"listing");listing.mkdir();
  for(int i=1200;i>=0;i--)new File(listing,String.format("f%04d",i)).createNewFile();
  new File(listing,"A-dir").mkdir();new File(listing,".hidden").createNewFile();
  Files.createSymbolicLink(new File(listing,"A-link").toPath(),dest.toPath());
  UaiFileBrowser.Listing a=UaiFileBrowser.list(home,listing),b=UaiFileBrowser.listLegacy(home,listing);
  ok(a.limited&&b.limited&&a.entries.size()==1000&&b.entries.size()==1000);
  for(int i=0;i<1000;i++)ok(a.entries.get(i).file.equals(b.entries.get(i).file));
  Thread.currentThread().interrupt();fail(()->UaiFileBrowser.list(home,listing));Thread.interrupted();
  File x=new File(home,"x"),y=new File(home,"y");x.mkdir();y.mkdir();
  for(int i=0;i<5000;i++){new File(x,"f"+i).createNewFile();new File(y,"f"+i).createNewFile();}
  fail(()->UaiFileOperations.delete(home,Arrays.asList(x,y),home));ok(x.list().length==5000&&y.list().length==5000);
  fail(()->UaiFileOperations.transfer(home,Arrays.asList(x,y),dest,dest,home,false));ok(dest.list().length==0);
  fail(()->UaiFileOperations.delete(home,Arrays.asList(x,new File(x,"f0")),home));ok(new File(x,"f0").exists());
 }
}''')
            subprocess.run(['javac','--release','8','-d',td,*[str(ROOT/'integration'/n) for n in ('UaiFileBrowser.java','UaiFileOperations.java')],str(java)],check=True,timeout=30)
            subprocess.run(['java','-cp',td,'com.termux.app.StabilityFiles',td],check=True,timeout=40)
    def test_cancel_verification_preserves_partial(self):
        with tempfile.TemporaryDirectory() as td:
            p=Path(td)/'CancelHash.java';p.write_text(r'''package com.termux.app;
import java.io.*; import java.net.*; import java.nio.file.*;
public class CancelHash{
 public static void main(String[]args)throws Exception{
  File target=new File(args[0],"asset"),partial=new File(args[0],"asset.part");
  Files.write(partial.toPath(),new byte[1048576]);String hash=UaiReleaseDownload.digest(partial);
  UaiReleaseDownload job=new UaiReleaseDownload();
  try{job.download(new URL("https://github.com/test"),target,hash,(d,t,s,v)->{if(v)job.cancel();},u->{throw new AssertionError();});throw new AssertionError();}
  catch(IOException expected){if(!expected.getMessage().contains("cancelado"))throw expected;}
  if(!partial.isFile()||target.exists()||partial.length()!=1048576)throw new AssertionError();
  new UaiReleaseDownload().download(new URL("https://github.com/test"),target,hash,(d,t,s,v)->{},u->{throw new AssertionError();});
  if(!target.isFile()||partial.exists())throw new AssertionError();
 }
}''')
            subprocess.run(['javac','--release','8','-d',td,*[str(ROOT/'integration'/n) for n in ('UaiReleaseDownload.java','UaiUpdateMetadata.java')],str(p)],check=True,timeout=30)
            subprocess.run(['java','-cp',td,'com.termux.app.CancelHash',td],check=True,timeout=20)
    def test_locale_probe_once(self):
        with tempfile.TemporaryDirectory() as td:
            p=Path(td); (p/'Painel').mkdir(); bin=p/'bin';bin.mkdir(); log=p/'locale.log'
            locale=bin/'locale';locale.write_text('#!/bin/bash\nprintf "x\\n" >> "$LOCALE_TEST_LOG"\nprintf "en_US.UTF-8\\n"\n');locale.chmod(0o755)
            r=subprocess.run(['bash',str(ROOT/'manager/manager.sh'),'--settings-nativo','read'],env=dict(os.environ,HOME=td,PATH=str(bin)+':'+os.environ['PATH'],LOCALE_TEST_LOG=str(log)),capture_output=True,text=True,timeout=10)
            self.assertEqual(r.returncode,0,r.stderr);self.assertEqual(log.read_text().splitlines(),['x']);self.assertIn('UAI-SETTINGS1',r.stdout)
    def test_native_interlock_and_small_download(self):
        s=(ROOT/'integration/UaiManagerPanel.java').read_text()
        self.assertIn('FILE_BUSY = NATIVE_BUSY',s)
        for name in ('UaiSshNative.java','UaiSettingsNative.java'):
            code=(ROOT/'integration'/name).read_text();self.assertIn('BUSY = UaiManagerPanel.NATIVE_BUSY',code);self.assertIn('BUSY.set(false)',code)
        download=s.split('private static void showDownload(',1)[1].split('private static void verifyApk(',1)[0]
        self.assertIn('setView(downloadScroll)',download);self.assertIn('nativeBusy() || new File',download)
        self.assertIn('SDK_INT >= 26 ? UaiFileBrowser.list(root,current) : UaiFileBrowser.listLegacy(root,current)',s)
        self.assertIn('sha256sum -c SOURCE_SHA256SUMS',(ROOT/'.github/workflows/build-personal-apk.yml').read_text())
