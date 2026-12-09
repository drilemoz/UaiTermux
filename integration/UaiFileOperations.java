package com.termux.app;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

/** Local file operations. No shell, no overwrite or symlink traversal. Hidden descendants of selected folders are included. */
final class UaiFileOperations {
    private static final int MAX_ITEMS=10000, MAX_DEPTH=64;
    private static final long MAX_ZIP=1024L*1024*1024;
    static String name(String value) throws IOException {
        if(value==null || value.isEmpty() || value.equals(".") || value.equals("..") || value.length()>255 || value.contains("/") || value.contains("\\")) throw new IOException("Nome inválido");
        for(int i=0;i<value.length();i++) if(Character.isISOControl(value.charAt(i))) throw new IOException("Nome inválido");
        return value;
    }
    static void protect(File home, File file) throws IOException {
        Path h=home.getCanonicalFile().toPath(), p=file.getAbsoluteFile().toPath();
        // Never modify the Manager, shell infrastructure or their containing directories.
        for(String s:new String[]{"scripts/manager","Painel/config","Painel/.manager.lock","storage"}) {
            Path x=h.resolve(s);
            if(p.startsWith(x)||x.startsWith(p)) throw new IOException("Local protegido do Termux");
        }
        Path panel=h.resolve("Painel"), projects=panel.resolve("projetos");
        if(p.startsWith(panel) && !p.startsWith(projects)) throw new IOException("Local protegido do Manager");
        if(p.equals(projects)) throw new IOException("Pasta de projetos protegida");
    }
    static File entry(File root,File file) throws IOException {
        if(file.getName().startsWith(".")) throw new IOException("Item oculto");
        if(file.equals(root)) throw new IOException("Selecione um item, não a pasta principal");
        name(file.getName()); UaiFileBrowser.directory(root,file.getParentFile());
        if(!file.getCanonicalFile().equals(file.getAbsoluteFile()) || Files.isSymbolicLink(file.toPath()) || (!file.isFile()&&!file.isDirectory())) throw new IOException("Item indisponível ou link simbólico");
        return file;
    }
    static File target(File root,File dir,String n,File home) throws IOException {
        if(n==null || n.startsWith(".")) throw new IOException("Nome oculto não permitido");
        File f=new File(UaiFileBrowser.directory(root,dir),name(n)); protect(home,f);
        if(Files.exists(f.toPath(),LinkOption.NOFOLLOW_LINKS)) throw new IOException("Já existe: "+n);
        return f;
    }
    static void mkdir(File root,File dir,String n,File home) throws IOException { Files.createDirectory(target(root,dir,n,home).toPath()); }
    private static List<File> tree(File root,File file,File home,boolean modifying) throws IOException {
        entry(root,file); List<File> items=new ArrayList<>(); scan(root,file,home,modifying,items,0); return items;
    }
    private static void scan(File root,File f,File home,boolean modifying,List<File> items,int depth) throws IOException {
        if(depth>MAX_DEPTH || items.size()>=MAX_ITEMS) throw new IOException("Pasta muito grande para esta operação");
        checkChild(root,f); if(modifying) protect(home,f); items.add(f);
        if(f.isDirectory()) {
            try(DirectoryStream<Path> children=Files.newDirectoryStream(f.toPath())) {
                for(Path child:children) scan(root,child.toFile(),home,modifying,items,depth+1);
            } catch(DirectoryIteratorException e) { throw new IOException("Não foi possível listar a pasta",e); }
        }
    }
    private static void checkChild(File root,File f) throws IOException {
        name(f.getName());
        if(!f.getAbsoluteFile().equals(f.getCanonicalFile()) || !f.toPath().startsWith(root.toPath()) || Files.isSymbolicLink(f.toPath()) || (!f.isDirectory()&&!f.isFile())) throw new IOException("Item indisponível ou link simbólico");
    }
    static void rename(File root,File f,String n,File home) throws IOException {
        tree(root,f,home,true); Files.move(f.toPath(),target(root,f.getParentFile(),n,home).toPath());
    }
    static void delete(File root,List<File> files,File home) throws IOException {
        List<File> all=new ArrayList<>();
        for(File f:files) {
            List<File> items=tree(root,f,home,true);
            if(items.size()>MAX_ITEMS-all.size()) throw new IOException("Seleção muito grande para esta operação");
            all.addAll(items);
        }
        if(new HashSet<>(all).size()!=all.size()) throw new IOException("Seleção contém itens repetidos ou sobrepostos");
        Collections.reverse(all); for(File f:all) { checkChild(root,f); protect(home,f); Files.delete(f.toPath()); }
    }
    static void transfer(File srcRoot,List<File> sources,File dstRoot,File dst,File home,boolean move) throws IOException {
        List<List<File>> trees=new ArrayList<>(); List<File> targets=new ArrayList<>(); Set<String> names=new HashSet<>(); int totalItems=0;
        for(File f:sources) {
            List<File> t=tree(srcRoot,f,home,true);
            if(t.size()>MAX_ITEMS-totalItems) throw new IOException("Seleção muito grande para esta operação");
            totalItems+=t.size(); File out=target(dstRoot,dst,f.getName(),home);
            if(out.toPath().startsWith(f.toPath()) || !names.add(out.getName())) throw new IOException("Destino inválido ou dentro da origem");
            trees.add(t); targets.add(out);
        }
        for(int i=0;i<sources.size();i++) {
            File f=sources.get(i),out=targets.get(i); List<File> t=trees.get(i);
            if(move) { tree(srcRoot,f,home,true); Files.move(f.toPath(),out.toPath()); }
            else copyTree(srcRoot,f,t,dst,out,home);
        }
    }
    private static void copyTree(File root,File f,List<File> tree,File dst,File out,File home) throws IOException {
        if(!dst.getCanonicalFile().equals(dst.getAbsoluteFile())) throw new IOException("Destino redirecionado");
        Path temp=Files.createTempDirectory(dst.toPath(),".uai-copy-");
        try {
            Path stage=temp.resolve("item");
            for(File item:tree) {
                checkChild(root,item); protect(home,item);
                Path to=stage.resolve(f.toPath().relativize(item.toPath()));
                if(item.isDirectory()) Files.createDirectory(to); else Files.copy(item.toPath(),to,LinkOption.NOFOLLOW_LINKS);
                if(Files.isSymbolicLink(to)) throw new IOException("Link simbólico não permitido");
            }
            if(!dst.getCanonicalFile().equals(dst.getAbsoluteFile())) throw new IOException("Destino redirecionado");
            Files.move(stage,out.toPath());
        } finally { cleanup(temp); }
    }
    private static void cleanup(Path path) throws IOException {
        if(!Files.exists(path,LinkOption.NOFOLLOW_LINKS)) return;
        try(java.util.stream.Stream<Path> paths=Files.walk(path)) {
            for(Path p:(Iterable<Path>)paths.sorted(Comparator.reverseOrder())::iterator) Files.deleteIfExists(p);
        }
    }
    static File extract(File root,File zip,File dstRoot,File dst,File home,String folder) throws IOException {
        entry(root,zip); protect(home,zip); if(!zip.isFile()) throw new IOException("Selecione um ZIP");
        File out=target(dstRoot,dst,folder,home); Path stage=Files.createTempDirectory(dst.toPath(),".uai-zip-");
        long total=0; int count=0; byte[] buf=new byte[65536]; Set<Path> seen=new HashSet<>();
        try {
            // ZipFile validates central directory before any extraction.
            try(ZipFile archive=new ZipFile(zip)) {
                Enumeration<? extends ZipEntry> entries=archive.entries();
                while(entries.hasMoreElements()) {
                    ZipEntry e=entries.nextElement(); if(++count>MAX_ITEMS) throw new IOException("ZIP com itens demais");
                    String raw=e.getName(); if(raw.endsWith("/")) raw=raw.substring(0,raw.length()-1);
                    String[] parts=raw.split("/",-1); if(parts.length>MAX_DEPTH) throw new IOException("ZIP muito profundo");
                    Path p=stage; for(String part:parts) p=p.resolve(name(part));
                    if(!p.startsWith(stage)||!seen.add(p)) throw new IOException("Caminho ZIP inválido ou duplicado");
                    if(e.isDirectory()) Files.createDirectories(p); else {
                        Files.createDirectories(p.getParent()); CRC32 crc=new CRC32(); long bytes=0;
                        try(InputStream in=archive.getInputStream(e); OutputStream os=Files.newOutputStream(p,StandardOpenOption.CREATE_NEW)) {
                            int n; while((n=in.read(buf))!=-1) { total+=n; bytes+=n; if(total>MAX_ZIP) throw new IOException("ZIP excede 1 GiB extraído"); crc.update(buf,0,n); os.write(buf,0,n); }
                        }
                        if(bytes!=e.getSize() || crc.getValue()!=e.getCrc()) throw new IOException("ZIP corrompido");
                    }
                }
            }
            if(count==0) throw new IOException("ZIP vazio"); Files.move(stage,out.toPath()); return out;
        } finally { cleanup(stage); }
    }
    static File share(File root,File file,File home,File cache) throws IOException {
        entry(root,file); protect(home,file); if(!file.isFile()||file.length()>128L*1024*1024) throw new IOException("Compartilhe arquivos de até 128 MiB por vez");
        Files.createDirectories(cache.toPath());
        File[] old=cache.listFiles(); if(old!=null) for(File item:old) if(item.getName().startsWith("share-") && item.lastModified()<System.currentTimeMillis()-86400000L) cleanup(item.toPath());
        Path dir=Files.createTempDirectory(cache.toPath(),"share-");
        try { Path out=dir.resolve(name(file.getName()));
            try(InputStream in=Files.newInputStream(file.toPath(),LinkOption.NOFOLLOW_LINKS); OutputStream os=Files.newOutputStream(out,StandardOpenOption.CREATE_NEW)) {
                byte[] buf=new byte[65536]; long total=0; int n;
                while((n=in.read(buf))!=-1) { total+=n; if(total>128L*1024*1024) throw new IOException("Arquivo excede 128 MiB"); os.write(buf,0,n); }
            }
            return out.toFile(); }
        catch(IOException e) { cleanup(dir); throw e; }
    }
}
