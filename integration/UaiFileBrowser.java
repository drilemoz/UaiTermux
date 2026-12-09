package com.termux.app;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Local, metadata-only browser. Never reads file contents or follows child symlinks. */
final class UaiFileBrowser {
    static final int LIMIT = 1000;
    static File directory(File root, File path) throws IOException {
        File base = root.getCanonicalFile();
        File absolute = path.getAbsoluteFile();
        File real = absolute.getCanonicalFile();
        if (!real.equals(absolute) || !real.isDirectory() || !real.canRead()) throw new IOException("Pasta indisponível");
        String prefix = base.getPath() + File.separator;
        if (!real.equals(base)) {
            if (!real.getPath().startsWith(prefix)) throw new IOException("Pasta fora do local selecionado");
            for (String component : real.getPath().substring(prefix.length()).split("/"))
                if (component.startsWith(".")) throw new IOException("Pasta oculta");
        }
        return real;
    }
    static final class Entry {
        final File file;
        final boolean folder;
        final long size, modified;
        Entry(File file) { this.file = file; folder = file.isDirectory(); size = folder ? -1 : file.length(); modified = file.lastModified(); }
    }
    static final class Listing {
        final List<Entry> entries;
        final boolean limited;
        Listing(List<Entry> entries, boolean limited) { this.entries = entries; this.limited = limited; }
    }
    static Listing list(File root, File path) throws IOException {
        File current = directory(root, path);
        File[] children = current.listFiles();
        if (children == null) throw new IOException("Não foi possível listar a pasta");
        List<Entry> result = new ArrayList<>();
        java.util.Arrays.sort(children, Comparator.comparing(File::getName, String.CASE_INSENSITIVE_ORDER).thenComparing(File::getName));
        boolean limited = false;
        for (File child : children) {
            if (child.getName().startsWith(".") || !child.getCanonicalFile().equals(child.getAbsoluteFile())) continue;
            if (!child.isDirectory() && !child.isFile()) continue;
            if (result.size() == LIMIT) { limited = true; break; }
            result.add(new Entry(child));
        }
        result.sort(Comparator.comparing((Entry e) -> !e.folder).thenComparing(e -> e.file.getName(), String.CASE_INSENSITIVE_ORDER));
        return new Listing(result, limited);
    }
}
