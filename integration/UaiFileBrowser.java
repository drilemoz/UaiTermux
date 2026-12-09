package com.termux.app;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.nio.file.DirectoryStream;
import java.nio.file.DirectoryIteratorException;
import java.nio.file.Files;
import java.nio.file.Path;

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
    // Older Android versions lack java.nio.file; retain the original read-only browser.
    static Listing listLegacy(File root, File path) throws IOException {
        File current = directory(root, path);
        File[] children = current.listFiles();
        if (children == null) throw new IOException("Não foi possível listar a pasta");
        java.util.Arrays.sort(children, Comparator.comparing(File::getName, String.CASE_INSENSITIVE_ORDER).thenComparing(File::getName));
        List<Entry> result = new ArrayList<>(); boolean limited = false;
        for (File child : children) {
            if (child.getName().startsWith(".") || !child.getCanonicalFile().equals(child.getAbsoluteFile())) continue;
            if (!child.isDirectory() && !child.isFile()) continue;
            if (result.size() == LIMIT) { limited = true; break; }
            result.add(new Entry(child));
        }
        result.sort(Comparator.comparing((Entry e) -> !e.folder).thenComparing(e -> e.file.getName(), String.CASE_INSENSITIVE_ORDER));
        return new Listing(result, limited);
    }
    static Listing list(File root, File path) throws IOException {
        File current = directory(root, path);
        // Keep the existing first 1000 alphabetical entries, without retaining every child.
        Comparator<File> order = Comparator.comparing(File::getName, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(File::getName);
        PriorityQueue<File> first = new PriorityQueue<>(LIMIT, order.reversed());
        boolean limited = false;
        try (DirectoryStream<Path> children = Files.newDirectoryStream(current.toPath())) {
            for (Path pathEntry : children) {
                if (Thread.currentThread().isInterrupted()) throw new IOException("Listagem interrompida");
                File child = pathEntry.toFile();
                if (child.getName().startsWith(".")) continue;
                // Once truncation is known, later-sorting names cannot affect the result.
                if (limited && order.compare(child, first.peek()) >= 0) continue;
                if (Files.isSymbolicLink(pathEntry) ||
                    !child.getCanonicalFile().equals(child.getAbsoluteFile())) continue;
                if (!child.isDirectory() && !child.isFile()) continue;
                if (first.size() == LIMIT) {
                    limited = true;
                    if (order.compare(child, first.peek()) >= 0) continue;
                    first.poll();
                }
                first.add(child);
            }
        } catch (DirectoryIteratorException e) { throw new IOException("Não foi possível listar a pasta", e); }
        List<File> sorted = new ArrayList<>(first);
        sorted.sort(order);
        List<Entry> result = new ArrayList<>(sorted.size());
        for (File child : sorted) result.add(new Entry(child));
        result.sort(Comparator.comparing((Entry e) -> !e.folder).thenComparing(e -> e.file.getName(), String.CASE_INSENSITIVE_ORDER));
        return new Listing(result, limited);
    }
}
