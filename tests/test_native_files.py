import os, subprocess, tempfile, unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parent.parent

class NativeFilesTests(unittest.TestCase):
    def test_java_browser(self):
        with tempfile.TemporaryDirectory() as td:
            p=Path(td); root=p/'root'; root.mkdir(); (root/'z folder').mkdir(); (root/'a.zip').write_bytes(b'123'); (root/'.secret').mkdir(); (p/'outside').mkdir(); (root/'link').symlink_to(p/'outside',target_is_directory=True)
            harness=p/'TestFiles.java'; harness.write_text('''package com.termux.app;
import java.io.File;
public class TestFiles {
 public static void main(String[] args) throws Exception {
  File root=new File(args[0]);
  UaiFileBrowser.Listing list=UaiFileBrowser.list(root,root);
  if(list.entries.size()!=2 || !list.entries.get(0).folder || list.entries.get(1).size!=3 || list.limited) throw new AssertionError();
  for(String path:new String[]{".secret","link",".."}) {
   try { UaiFileBrowser.list(root,new File(root,path)); throw new AssertionError(path); } catch(java.io.IOException expected) {}
  }
  if(!UaiFileBrowser.list(root,new File(root,"z folder")).entries.isEmpty()) throw new AssertionError();
  for(int i=0;i<1002;i++) new File(root,"f"+i).createNewFile();
  list=UaiFileBrowser.list(root,root);
  if(list.entries.size()!=1000 || !list.limited) throw new AssertionError();
 }
}''')
            subprocess.run(['javac','-d',td,str(ROOT/'integration/UaiFileBrowser.java'),str(harness)],check=True,timeout=30)
            subprocess.run(['java','-cp',td,'com.termux.app.TestFiles',str(root)],check=True,timeout=15)
    def test_folder_route_revalidates(self):
        with tempfile.TemporaryDirectory() as td:
            p=Path(td); home=p/'home'; home.mkdir(); folder=home/'site $(echo nao)'; folder.mkdir(); (home/'.ssh').mkdir(); outside=p/'outside'; outside.mkdir(); (home/'link').symlink_to(outside,target_is_directory=True)
            script='''source manager/modules/explorer.sh
menu_explorer(){ printf 'OPEN:%s\\n' "$EXPLORER_DIR"; }
explorer_nativo_pasta "$1" || exit 2
for bad in "$2" "$3" "$4" "$5"; do if explorer_nativo_pasta "$bad"; then exit 3; fi; done
'''
            r=subprocess.run(['bash','-euo','pipefail','-c',script,'test',str(folder),str(home/'.ssh'),str(outside),str(home/'link'),str(home/'missing')],cwd=ROOT,env=dict(os.environ,HOME=str(home)),capture_output=True,text=True,timeout=10)
            self.assertEqual(r.returncode,0,r.stderr);self.assertEqual(r.stdout.strip(),'OPEN:'+str(folder))
    def test_native_route_arguments(self):
        script='''source manager/modules/app.sh
explorer_nativo_pasta(){ printf '%s\\n' "$1"; }
painel_rota_valida arquivospasta; painel_abrir_rota arquivospasta 'a b'
if main --painel arquivospasta; then exit 1; fi
if main --painel arquivos extra; then exit 1; fi
'''
        r=subprocess.run(['bash','-euo','pipefail','-c',script],cwd=ROOT,capture_output=True,text=True,timeout=10)
        self.assertEqual(r.returncode,0,r.stderr);self.assertEqual(r.stdout.strip(),'a b')
    def test_native_ui(self):
        s=(ROOT/'integration/UaiManagerPanel.java').read_text()
        for marker in ['showFileRoots(activity, client)','UaiFileBrowser.list(root,current)','"uai-file-list"','Pesquisar nesta pasta','"1.0.155"','"arquivospasta",current.getPath()','dialog.isShowing()','Copiar, mover, renomear ou excluir nesta pasta','getExternalStorageDirectory()']:
            self.assertIn(marker,s)
        self.assertIn('Painel/.manager.lock',s)
