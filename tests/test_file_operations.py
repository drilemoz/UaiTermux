import subprocess,tempfile,unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parent.parent
class FileOperationTests(unittest.TestCase):
    def test_java_file_operations(self):
        with tempfile.TemporaryDirectory() as td:
            p=Path(td); java=p/'Ops.java'; java.write_text(r'''package com.termux.app;
import java.io.*; import java.nio.file.*; import java.util.*; import java.util.zip.*;
public class Ops {
 interface Work {void run() throws Exception;}
 static void fail(Work w)throws Exception{try{w.run();throw new AssertionError("accepted invalid operation");}catch(IOException expected){}}
 static void ok(boolean b){if(!b)throw new AssertionError();}
 static File f(File root,String n){return new File(root,n);}
 static void zip(File target,String... names)throws Exception{try(ZipOutputStream z=new ZipOutputStream(new FileOutputStream(target))){for(String n:names){z.putNextEntry(new ZipEntry(n));z.write("test".getBytes());z.closeEntry();}}}
 public static void main(String[] args)throws Exception{
  File base=new File(args[0]).getCanonicalFile(),home=f(base,"home"),dest=f(base,"downloads"),src=f(home,"project"); home.mkdir();dest.mkdir();src.mkdir();
  File a=f(src,"a.txt"),b=f(src,"b.txt");Files.write(a.toPath(),new byte[]{1});Files.write(b.toPath(),new byte[]{2});Files.write(f(src,".gitignore").toPath(),new byte[]{3});
  UaiFileOperations.mkdir(home,home,"new folder",home);ok(f(home,"new folder").isDirectory());
  fail(()->UaiFileOperations.mkdir(home,home,"../escape",home));fail(()->UaiFileOperations.mkdir(home,home,".ssh",home));
  UaiFileOperations.transfer(home,Arrays.asList(a,b),dest,dest,home,false);ok(f(dest,"a.txt").isFile()&&a.isFile());
  fail(()->UaiFileOperations.transfer(home,Arrays.asList(a,b),dest,dest,home,false));ok(Files.readAllBytes(f(dest,"a.txt").toPath())[0]==1);
  UaiFileOperations.rename(dest,f(dest,"a.txt"),"renamed.txt",home);ok(!f(dest,"a.txt").exists());
  UaiFileOperations.transfer(dest,Arrays.asList(f(dest,"renamed.txt")),home,f(home,"new folder"),home,true);ok(!f(dest,"renamed.txt").exists());
  UaiFileOperations.transfer(home,Arrays.asList(src),dest,dest,home,false);ok(f(dest,"project/.gitignore").isFile());
  fail(()->UaiFileOperations.transfer(home,Arrays.asList(src),home,src,home,false));
  File protectedDir=f(home,"Painel");protectedDir.mkdir();f(protectedDir,"projetos").mkdir();f(home,"scripts").mkdir();f(home,"scripts/manager").mkdir();
  fail(()->UaiFileOperations.delete(home,Arrays.asList(protectedDir),home));fail(()->UaiFileOperations.delete(home,Arrays.asList(f(home,"scripts")),home));
  UaiFileOperations.mkdir(home,f(protectedDir,"projetos"),"site",home);
  File outside=f(base,"outside");Files.write(outside.toPath(),new byte[]{9});Files.createSymbolicLink(f(src,"link").toPath(),outside.toPath());
  fail(()->UaiFileOperations.delete(home,Arrays.asList(src),home));ok(a.exists()&&outside.exists());Files.delete(f(src,"link").toPath());
  UaiFileOperations.delete(dest,Arrays.asList(f(dest,"project"),f(dest,"b.txt")),home);ok(!f(dest,"project").exists()&&!f(dest,"b.txt").exists());
  File archive=f(dest,"safe.zip");zip(archive,"folder/item.txt",".github/workflow.yml");UaiFileOperations.extract(dest,archive,home,home,home,"imported");ok(f(home,"imported/folder/item.txt").isFile()&&f(home,"imported/.github/workflow.yml").isFile());
  for(String bad:new String[]{"../outside","/absolute","a/../../outside","a\\b","a//b"}){File z=f(dest,"bad.zip");zip(z,"first.txt",bad);fail(()->UaiFileOperations.extract(dest,z,home,home,home,"bad"));ok(!f(home,"bad").exists());}
  File z=f(dest,"bad.zip");Files.write(z.toPath(),new byte[]{1,2,3});fail(()->UaiFileOperations.extract(dest,z,home,home,home,"bad"));
  File shared=UaiFileOperations.share(home,a,home,f(base,"cache"));ok(shared.isFile()&&shared.getCanonicalPath().startsWith(f(base,"cache").getCanonicalPath())&&Files.readAllBytes(shared.toPath())[0]==1);
  for(File item:home.listFiles())ok(!item.getName().startsWith(".uai-"));
 }
}''')
            subprocess.run(['javac','--release','8','-d',td,str(ROOT/'integration/UaiFileBrowser.java'),str(ROOT/'integration/UaiFileOperations.java'),str(java)],check=True,timeout=30)
            subprocess.run(['java','-cp',td,'com.termux.app.Ops',td],check=True,timeout=20)
    def test_ui_and_scoped_sharing(self):
        s=(ROOT/'integration/UaiManagerPanel.java').read_text()
        for marker in ['UaiFileOperations.transfer','UaiFileOperations.delete','UaiFileOperations.rename','UaiFileOperations.mkdir','UaiFileOperations.extract','UaiFileOperations.share','Excluir definitivamente?','FLAG_GRANT_READ_URI_PERMISSION','FILE_BUSY.compareAndSet','uai-file-operation','Importar ZIP de Downloads','LinkedHashSet<File>']:
            self.assertIn(marker,s)
        import xml.etree.ElementTree as ET
        paths=ET.parse(ROOT/'integration/branding/xml/uai_apk_paths.xml').getroot()
        self.assertEqual([(x.tag,x.attrib['path']) for x in paths],[('files-path','uai-downloads/apk/'),('cache-path','uai-shares/')])
