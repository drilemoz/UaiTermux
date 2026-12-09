package com.termux.app;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import javax.net.ssl.HttpsURLConnection;
import java.nio.charset.StandardCharsets;

/** Strict metadata for an immutable release tag and its verified assets. */
final class UaiUpdateMetadata {
    private static final String ENDPOINT = "https://github.com/drilemoz/UaiTermux/releases/latest/download/uai-update.tsv";
    final int build;
    final String manager;
    final String zipSha, apkSha;
    private UaiUpdateMetadata(int build, String manager, String zipSha, String apkSha) {
        this.build = build; this.manager = manager; this.zipSha = zipSha; this.apkSha = apkSha;
    }
    String filename(boolean apk) { return apk ? "Uai-Termux-alpha."+build+".apk" : "TermuxManager-v"+manager+".zip"; }
    URL asset(boolean apk) throws IOException { return new URL("https://github.com/drilemoz/UaiTermux/releases/download/v0.1.0-alpha."+build+"/"+filename(apk)); }

    static UaiUpdateMetadata parse(String text) throws IOException {
        if (text.length() > 4096 || !text.endsWith("\n") || text.indexOf('\n') != text.length()-1)
            throw new IOException("Formato inválido");
        String[] p = text.substring(0, text.length()-1).split("\t", -1);
        if (p.length != 6 || !p[0].equals("1") || !p[2].matches("[1-9][0-9]{0,2}") ||
            !p[1].equals("v0.1.0-alpha." + p[2]) || !validVersion(p[3]) ||
            !p[4].matches("[a-f0-9]{64}") || !p[5].matches("[a-f0-9]{64}"))
            throw new IOException("Formato inválido");
        return new UaiUpdateMetadata(Integer.parseInt(p[2]), p[3], p[4], p[5]);
    }

    static boolean validVersion(String s) { return s != null && s.matches("[0-9]{1,5}\\.[0-9]{1,5}\\.[0-9]{1,5}"); }
    static int compare(String a, String b) {
        if (!validVersion(a) || !validVersion(b)) throw new IllegalArgumentException("Versão desconhecida");
        String[] x = a.split("\\."), y = b.split("\\.");
        for (int i=0; i<3; i++) {
            int c = Integer.compare(Integer.parseInt(x[i]), Integer.parseInt(y[i]));
            if (c != 0) return c;
        }
        return 0;
    }
    static int appBuild(String versionName) {
        return versionName != null && versionName.matches("0\\.118\\.0\\+uai\\.[1-9][0-9]{0,2}")
            ? Integer.parseInt(versionName.substring(versionName.lastIndexOf('.')+1)) : -1;
    }
    static boolean allowed(URL url) {
        String host = url.getHost();
        return "https".equals(url.getProtocol()) && url.getUserInfo() == null &&
            (url.getPort() == -1 || url.getPort() == 443) &&
            ("github.com".equalsIgnoreCase(host) || "release-assets.githubusercontent.com".equalsIgnoreCase(host) ||
             "objects.githubusercontent.com".equalsIgnoreCase(host));
    }
    static UaiUpdateMetadata fetch() throws IOException {
        URL url = new URL(ENDPOINT);
        for (int redirects=0; redirects<=4; redirects++) {
            if (!allowed(url)) throw new IOException("Destino não permitido");
            HttpsURLConnection connection = (HttpsURLConnection) url.openConnection();
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(4000);
            connection.setReadTimeout(5000);
            connection.setUseCaches(false);
            try {
                int code = connection.getResponseCode();
                if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                    String location = connection.getHeaderField("Location");
                    if (location == null) throw new IOException("Redirecionamento inválido");
                    url = new URL(url, location);
                    continue;
                }
                if (code != 200) throw new IOException("Publicação indisponível");
                try (InputStream in = connection.getInputStream(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                    byte[] buffer = new byte[512]; int n;
                    long deadline = System.nanoTime() + 12_000_000_000L;
                    while ((n = in.read(buffer)) != -1) {
                        if (out.size() + n > 4096 || System.nanoTime() > deadline) throw new IOException("Resposta inválida");
                        out.write(buffer, 0, n);
                    }
                    return parse(new String(out.toByteArray(), StandardCharsets.US_ASCII));
                }
            } finally { connection.disconnect(); }
        }
        throw new IOException("Redirecionamentos em excesso");
    }
}
