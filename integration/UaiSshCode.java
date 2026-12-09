package com.termux.app;

import java.security.MessageDigest;
import java.util.Base64;
import java.util.Arrays;

/** Public enrollment data only. No private key is read by Java. */
final class UaiSshCode {
    private UaiSshCode() {}
    static boolean endpoint(String host, String user, String port) {
        if (!host.matches("[A-Za-z0-9][A-Za-z0-9.-]{0,252}") || !user.matches("[a-z_][a-z0-9_-]*") || !port.matches("[0-9]{1,5}")) return false;
        int n = Integer.parseInt(port); return n >= 1 && n <= 65535;
    }
    static String fingerprint(String blob) {
        if (!blob.matches("[A-Za-z0-9+/]{68}")) throw new IllegalArgumentException("Chave pública inválida");
        byte[] raw = Base64.getDecoder().decode(blob);
        byte[] header = {0,0,0,11,115,115,104,45,101,100,50,53,53,49,57,0,0,0,32};
        if (raw.length != 51 || !Arrays.equals(header, Arrays.copyOf(raw,19))) throw new IllegalArgumentException("Chave pública inválida");
        try { return "SHA256:" + Base64.getEncoder().withoutPadding().encodeToString(MessageDigest.getInstance("SHA-256").digest(raw)); }
        catch (java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
    static String request(String value) {
        String[] p = value.trim().split(" +", -1);
        if (p.length != 2 || !"UAI-PEDIDO1".equals(p[0])) throw new IllegalArgumentException("Pedido inválido");
        fingerprint(p[1]); return String.join(" ",p);
    }
    static String reply(String value) {
        String[] p = value.trim().split(" +",-1);
        if (p.length != 6 || !"UAI-OK1".equals(p[0]) || !endpoint(p[1],p[2],p[3]) || !p[4].matches("SHA256:[A-Za-z0-9+/]{43}")) throw new IllegalArgumentException("Autorização inválida");
        fingerprint(p[5]); return String.join(" ",p);
    }
    static String keyName(String name) {
        if (!name.matches("[A-Za-z0-9_.-]{1,120}") || ".".equals(name) || "..".equals(name)) throw new IllegalArgumentException("Nome de chave inválido");
        return name;
    }
}
