package com.termux.app;

import java.io.*;
import java.net.*;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Bounded, resumable transfer. Only a fully verified file is promoted. */
final class UaiReleaseDownload {
    static final long LIMIT = 512L * 1024 * 1024;
    interface Progress { void report(long done, long total, long bytesPerSecond, boolean verifying); }
    interface Connector { HttpURLConnection connect(URL url) throws IOException; }
    private volatile boolean cancelled;
    void cancel() { cancelled = true; }
    void check() throws IOException { if (cancelled || Thread.currentThread().isInterrupted()) throw new IOException("Download cancelado"); }
    static String digest(File file) throws IOException { return digest(file, null); }
    private static String digest(File file, UaiReleaseDownload job) throws IOException {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            try (InputStream in = new FileInputStream(file)) {
                byte[] b = new byte[65536]; int n;
                while ((n = in.read(b)) != -1) {
                    if (job != null) job.check();
                    md.update(b,0,n);
                }
                if (job != null) job.check();
            }
            StringBuilder s = new StringBuilder();
            for (byte v : md.digest()) s.append(String.format(Locale.US,"%02x",v & 255));
            return s.toString();
        } catch (java.security.NoSuchAlgorithmException e) { throw new IOException(e); }
    }
    static File target(File root, UaiUpdateMetadata release, boolean apk) {
        return new File(new File(new File(root, apk ? "apk" : "manager"), apk ? release.apkSha : release.zipSha), release.filename(apk));
    }
    File download(URL url, File target, String sha, Progress progress) throws IOException {
        return download(url,target,sha,progress,u -> (HttpURLConnection)u.openConnection());
    }
    File download(URL url, File target, String sha, Progress progress, Connector connector) throws IOException {
        if (!sha.matches("[a-f0-9]{64}")) throw new IOException("Hash inválido");
        File dir = target.getParentFile();
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("Não foi possível criar pasta privada");
        File partial = new File(dir,target.getName()+".part");
        check();
        if (target.isFile()) {
            progress.report(target.length(),target.length(),0,true);
            if (target.length() <= LIMIT && sha.equals(digest(target,this))) { check(); return target; }
            if (!target.delete()) throw new IOException("Arquivo inválido não pôde ser removido");
        }
        if (partial.length() > LIMIT && !partial.delete()) throw new IOException("Arquivo excede limite");
        // A completed partial can remain if the process stopped just before promotion.
        if (partial.isFile() && partial.length()>0) {
            progress.report(partial.length(),partial.length(),0,true);
            if (sha.equals(digest(partial,this))) return promote(partial,target);
        }
        long offset = partial.length();
        for (int redirects=0; redirects<=5; redirects++) {
            check();
            if (!UaiUpdateMetadata.allowed(url)) throw new IOException("Destino não permitido");
            HttpURLConnection c = connector.connect(url);
            c.setInstanceFollowRedirects(false); c.setConnectTimeout(10000); c.setReadTimeout(10000);
            c.setUseCaches(false); c.setRequestProperty("Accept-Encoding","identity");
            if (offset>0) c.setRequestProperty("Range","bytes="+offset+"-");
            try {
                int code = c.getResponseCode(); check();
                if (code==301 || code==302 || code==303 || code==307 || code==308) {
                    String location=c.getHeaderField("Location");
                    if (location==null) throw new IOException("Redirecionamento inválido");
                    url=new URL(url,location); continue;
                }
                if (code==416 && offset>0) {
                    if (!partial.delete()) throw new IOException("Não foi possível reiniciar o download");
                    offset=0; continue;
                }
                long total=c.getContentLengthLong();
                if (code==206 && offset>0) {
                    String range=c.getHeaderField("Content-Range");
                    Matcher m=Pattern.compile("bytes ([0-9]{1,12})-([0-9]{1,12})/([0-9]{1,12})").matcher(range==null?"":range);
                    if (!m.matches() || Long.parseLong(m.group(1))!=offset) throw new IOException("Retomada inválida");
                    long end=Long.parseLong(m.group(2)), size=Long.parseLong(m.group(3));
                    if (end!=size-1 || end<offset || (total>=0 && total!=size-offset)) throw new IOException("Intervalo inválido");
                    total=size;
                } else if (code==200) { offset=0; } // Server ignored Range: restart safely.
                else throw new IOException("Download indisponível (HTTP "+code+")");
                if (total>LIMIT || (total>=0 && total<offset)) throw new IOException("Tamanho inválido");
                long done=offset, previous=offset, stamp=System.nanoTime(), deadline=stamp+1800000000000L;
                progress.report(done,total,0,false);
                try (InputStream in=c.getInputStream(); FileOutputStream out=new FileOutputStream(partial,offset>0)) {
                    byte[] b=new byte[65536]; int n;
                    while ((n=in.read(b))!=-1) {
                        check();
                        if (System.nanoTime()-deadline>=0) throw new IOException("Tempo limite; retome o download.");
                        if (done+n>LIMIT || (total>=0 && done+n>total)) throw new IOException("Limite de tamanho excedido");
                        out.write(b,0,n); done+=n;
                        long now=System.nanoTime();
                        if (now-stamp>=250000000L) {
                            progress.report(done,total,(long)((done-previous)*1e9/(now-stamp)),false);
                            previous=done; stamp=now;
                        }
                    }
                }
                check();
                if (total>=0 && done!=total) throw new IOException("Download incompleto; tente retomar");
                progress.report(done,total,0,true);
                String actual = digest(partial,this);
                check();
                if (!sha.equals(actual)) {
                    if (!partial.delete()) throw new IOException("Arquivo corrompido não pôde ser removido");
                    throw new IOException("SHA-256 divergente. Tente novamente.");
                }
                return promote(partial,target);
            } finally { c.disconnect(); }
        }
        throw new IOException("Redirecionamentos em excesso");
    }
    private File promote(File partial, File target) throws IOException {
        check();
        if (!partial.renameTo(target)) throw new IOException("Não foi possível finalizar o arquivo");
        return target;
    }
}
