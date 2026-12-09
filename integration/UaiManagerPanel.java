package com.termux.app;

import android.app.AlertDialog;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.view.ViewGroup;
import com.termux.app.terminal.TermuxTerminalSessionActivityClient;
import com.termux.shared.termux.shell.command.runner.terminal.TermuxSession;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import android.widget.EditText;
import android.text.TextWatcher;
import android.text.Editable;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;
import java.util.regex.Matcher;
import android.widget.ProgressBar;

/** Native navigation only: existing Manager retains its interactive confirmations. */
public final class UaiManagerPanel {
    private UaiManagerPanel() {}
    private static final String[][] ACTIONS = {
        {"Iguatama Online", "Atualizar e verificar o site", "iguatama"},
        {"AL Sistemas", "Gerenciar o servidor", "alsistemas"},
        {"Acesso ao servidor", "Configurar este celular ou autorizar outro", "ssh"},
        {"Meus projetos", "Abrir, importar e organizar", "projetos"},
        {"Aplicativos em execução", "Acompanhar seus projetos", "execucao"},
        {"Meus arquivos", "Abrir o explorador", "arquivos"},
        {"Atualizações", "Aplicativo e Manager", "atualizacoes"},
        {"Ferramentas", "Pacotes e diagnóstico", "ferramentas"},
        {"Configurações", "Preferências do Manager", "configuracoes"},
        {"Preciso de ajuda", "Resolver problemas", "ajuda"},
        {"Menu completo", "Abrir o Manager no terminal", "inicio"}
    };

    private static int dp(TermuxActivity a, int n) {
        return Math.round(n * a.getResources().getDisplayMetrics().density);
    }

    public static void show(TermuxActivity activity, TermuxTerminalSessionActivityClient client) {
        if (activity.isFinishing()) return;
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(activity, 16), dp(activity, 8), dp(activity, 16), dp(activity, 12));
        TextView intro = new TextView(activity);
        intro.setText("Escolha o que deseja fazer. A ferramenta abre no terminal e mantém as confirmações de segurança.");
        intro.setPadding(0, 0, 0, dp(activity, 12));
        body.addView(intro);
        ScrollView scroll = new ScrollView(activity);
        scroll.addView(body);
        AlertDialog dialog = new AlertDialog.Builder(activity).setTitle("Uai Termux • Manager")
            .setView(scroll).setNegativeButton("Voltar ao terminal", null).create();
        for (String[] action : ACTIONS) {
            Button button = new Button(activity);
            button.setAllCaps(false);
            button.setText(action[0] + "\n" + action[1]);
            button.setMinHeight(dp(activity, 60));
            button.setContentDescription(action[0] + ". " + action[1]);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.bottomMargin = dp(activity, 4);
            body.addView(button, params);
            button.setOnClickListener(v -> {
                if ("atualizacoes".equals(action[2])) {
                    dialog.dismiss();
                    showUpdates(activity, client);
                } else if ("iguatama".equals(action[2]) || "alsistemas".equals(action[2])) {
                    dialog.dismiss();
                    showServer(activity, client, action[2]);
                } else if ("ssh".equals(action[2])) {
                    dialog.dismiss();
                    showSsh(activity, client, () -> show(activity, client));
                } else if ("projetos".equals(action[2])) {
                    dialog.dismiss();
                    showProjects(activity, client);
                } else if ("arquivos".equals(action[2])) {
                    dialog.dismiss();
                    showFileRoots(activity, client);
                } else if ("configuracoes".equals(action[2])) {
                    dialog.dismiss(); showSettings(activity, client);
                } else if ("ajuda".equals(action[2])) {
                    dialog.dismiss(); showHelp(activity, client);
                } else if (open(activity, client, action[2])) dialog.dismiss();
            });
        }
        dialog.show();
    }

    private static boolean hasSettingsRoutes(TermuxActivity a) {
        String version = managerVersion(a);
        return UaiUpdateMetadata.validVersion(version) && UaiUpdateMetadata.compare(version, "1.0.156") >= 0;
    }

    private static AlertDialog preferencesDialog(TermuxActivity a, String title, LinearLayout body, Runnable back) {
        ScrollView scroll = new ScrollView(a);
        scroll.addView(body);
        return new AlertDialog.Builder(a).setTitle(title).setView(scroll)
            .setNegativeButton("Voltar", (d,w) -> back.run()).create();
    }

    private static void showSettings(TermuxActivity a, TermuxTerminalSessionActivityClient client) {
        if (a.isFinishing() || a.isDestroyed()) return;
        boolean direct = hasSettingsRoutes(a);
        LinearLayout body = sshBody(a);
        AlertDialog dialog = preferencesDialog(a, "Configurações", body, () -> show(a,client));
        sshText(a, body, "Escolha o que deseja ajustar. As mudanças são feitas no terminal, com as confirmações habituais.");
        String[][] options = {
            {"Aparência — cores, ícones e menus", "configaparencia"},
            {"Pastas e caminhos — projetos e Downloads", "configpastas"},
            {"Importar projetos", "configimportacao"},
            {"Executar projetos — navegador, portas e logs", "configexecucao"},
            {"Comportamento — inicialização e avisos", "configcomportamento"},
            {"Teclado e shell Fish", "configfish"},
            {"Atalhos do Manager", "configatalhos"},
            {"GitHub — conta e repositórios", "configgithub"}
        };
        for (String[] option : options) serverButton(a,client,body,dialog,option[0],direct ? option[1] : "configuracoes");
        Button diag = updateButton(a,body,"Problemas e relatórios");
        diag.setOnClickListener(v -> { dialog.dismiss(); showDiagnostics(a,client,() -> showSettings(a,client)); });
        serverButton(a,client,body,dialog,"Mais configurações e manutenção", "configuracoes");
        if (!direct) sshText(a,body,"Manager antigo: os ajustes abrem o menu completo.");
        dialog.show();
    }

    private static void showHelp(TermuxActivity a, TermuxTerminalSessionActivityClient client) {
        if (a.isFinishing() || a.isDestroyed()) return;
        LinearLayout body = sshBody(a);
        AlertDialog dialog = preferencesDialog(a,"Preciso de ajuda",body,() -> show(a,client));
        sshText(a,body,"Escolha o problema que deseja resolver.");
        Button ssh = updateButton(a,body,"Não consigo acessar o servidor");
        ssh.setOnClickListener(v -> { dialog.dismiss(); showSsh(a,client,() -> showHelp(a,client)); });
        Button updates = updateButton(a,body,"Não consigo atualizar");
        updates.setOnClickListener(v -> { dialog.dismiss(); showUpdates(a,client); });
        boolean direct = hasSettingsRoutes(a);
        serverButton(a,client,body,dialog,"Um projeto apresenta erro",direct ? "diagprojetos" : "ajuda");
        serverButton(a,client,body,dialog,"Termux ou pacotes apresentam erro",direct ? "diagambiente" : "ajuda");
        Button diag = updateButton(a,body,"Ver resumo do aparelho e relatórios");
        diag.setOnClickListener(v -> { dialog.dismiss(); showDiagnostics(a,client,() -> showHelp(a,client)); });
        serverButton(a,client,body,dialog,"Ajuda completa no terminal","ajuda");
        dialog.show();
    }

    /** Local metadata only. No log reads, network calls or automatic repairs. */
    private static String localStatus(TermuxActivity a) {
        File files = a.getFilesDir();
        File home = new File(files,"home");
        String version = managerVersion(a);
        long free = files.getUsableSpace();
        return "Android: " + android.os.Build.VERSION.RELEASE + " (API " + android.os.Build.VERSION.SDK_INT + ")"
            + "\nManager: " + (version == null ? "Não identificado" : version)
            + "\nBash: " + (new File(files,"usr/bin/bash").canExecute() ? "Disponível" : "Não disponível")
            + "\nProjetos: " + (new File(home,"Painel/projetos").isDirectory() ? "Pasta encontrada" : "Pasta não encontrada")
            + "\nEspaço livre: " + (free > 0 ? String.format(Locale.ROOT,"%.1f GB", free / 1_000_000_000.0) : "Indisponível")
            + "\nBloqueio do Manager: " + (new File(home,"Painel/.manager.lock").exists() ? "Presente — verifique a sessão" : "Não encontrado");
    }

    private static void showDiagnostics(TermuxActivity a, TermuxTerminalSessionActivityClient client, Runnable back) {
        if (a.isFinishing() || a.isDestroyed()) return;
        boolean direct = hasSettingsRoutes(a);
        LinearLayout body = sshBody(a);
        AlertDialog dialog = preferencesDialog(a,"Problemas e relatórios",body,back);
        sshText(a,body,"Resumo local. Não confirma conectividade SSH nem a saúde dos projetos.");
        TextView status = new TextView(a);
        body.addView(status);
        status.setText(localStatus(a));
        Button refresh = updateButton(a,body,"Atualizar resumo");
        refresh.setOnClickListener(v -> status.setText(localStatus(a)));
        String[][] options = {
            {"Verificar ambiente Termux", "diagambiente"},
            {"Erros do Manager", "diagmanager"},
            {"Erros dos projetos", "diagprojetos"},
            {"Erros do Termux", "diagtermux"},
            {"Resumo dos registros", "diagresumo"},
            {"Diagnóstico Android (Shizuku)", "diagandroid"},
            {"Relatórios, exportação e outras opções", "diagnosticos"}
        };
        for (String[] option : options) serverButton(a,client,body,dialog,option[0],direct ? option[1] : "ajuda");
        sshText(a,body,"Os relatórios detalhados abrem no terminal. Nenhum relatório é exportado nesta tela.");
        dialog.show();
    }

    private static void showFileRoots(TermuxActivity a, TermuxTerminalSessionActivityClient client) {
        if (a.isFinishing() || a.isDestroyed()) return;
        LinearLayout body = sshBody(a);
        sshText(a, body, "Escolha onde procurar. A lista não abre nem altera o conteúdo dos arquivos.");
        AlertDialog dialog = new AlertDialog.Builder(a).setTitle("Meus arquivos")
            .setView(body).setNegativeButton("Voltar", (d,w) -> show(a,client)).create();
        File home = new File(a.getFilesDir(), "home");
        String[][] roots = {{"Downloads", "storage/downloads"}, {"Meus projetos", "Painel/projetos"},
            {"Pasta pessoal do Termux", ""}, {"Armazenamento do celular", "storage/shared"}};
        for (String[] item : roots) {
            Button b = updateButton(a, body, item[0]);
            b.setOnClickListener(v -> {
                try {
                    File base = new File(home, item[1]).getCanonicalFile();
                    File expected;
                    if (item[1].startsWith("storage/")) {
                        File shared = android.os.Environment.getExternalStorageDirectory().getCanonicalFile();
                        expected = "storage/downloads".equals(item[1]) ? new File(shared, "Download") : shared;
                    } else expected = new File(home.getCanonicalFile(), item[1]);
                    if (!base.equals(expected)) throw new java.io.IOException("Pasta redirecionada");
                    UaiFileBrowser.directory(base, base);
                    dialog.dismiss(); showFiles(a, client, item[0], base, base);
                } catch (Exception e) {
                    message(a, "Pasta indisponível", "Verifique se a pasta existe e se o Termux tem acesso ao armazenamento. Você também pode usar o explorador clássico.");
                }
            });
        }
        Button classic = updateButton(a, body, "Explorador completo no terminal");
        classic.setOnClickListener(v -> { if (open(a, client, "arquivos")) dialog.dismiss(); });
        dialog.show();
    }

    private static void showFiles(TermuxActivity a, TermuxTerminalSessionActivityClient client,
                                  String label, File root, File current) {
        if (a.isFinishing() || a.isDestroyed()) return;
        LinearLayout body = sshBody(a);
        ScrollView scroll = new ScrollView(a); scroll.addView(body);
        AlertDialog dialog = new AlertDialog.Builder(a).setTitle(label).setView(scroll)
            .setNegativeButton("Locais", (d,w) -> showFileRoots(a,client)).create();
        sshText(a, body, current.getPath());
        Button up = updateButton(a, body, "Subir uma pasta");
        up.setEnabled(!current.equals(root));
        up.setOnClickListener(v -> { dialog.dismiss(); showFiles(a,client,label,root,current.getParentFile()); });
        EditText search = new EditText(a); search.setSingleLine(true); search.setHint("Pesquisar nesta pasta");
        body.addView(search); search.setEnabled(false);
        TextView status = new TextView(a); body.addView(status);
        ProgressBar progress = new ProgressBar(a); body.addView(progress);
        LinearLayout results = new LinearLayout(a); results.setOrientation(LinearLayout.VERTICAL); body.addView(results);
        LinearLayout pages = new LinearLayout(a); pages.setOrientation(LinearLayout.HORIZONTAL); body.addView(pages);
        Button prev = new Button(a); prev.setText("Anterior"); prev.setAllCaps(false); pages.addView(prev,new LinearLayout.LayoutParams(0,-2,1));
        Button next = new Button(a); next.setText("Próxima"); next.setAllCaps(false); pages.addView(next,new LinearLayout.LayoutParams(0,-2,1));
        prev.setEnabled(false); next.setEnabled(false);
        Button refresh = updateButton(a, body, "Atualizar lista"); refresh.setEnabled(false);
        refresh.setOnClickListener(v -> { dialog.dismiss(); showFiles(a,client,label,root,current); });
        String version = managerVersion(a);
        boolean direct = UaiUpdateMetadata.validVersion(version) && UaiUpdateMetadata.compare(version,"1.0.155") >= 0;
        Button manage = updateButton(a, body, direct ? "Copiar, mover, renomear ou excluir nesta pasta" : "Explorador completo no terminal");
        manage.setEnabled(false);
        manage.setOnClickListener(v -> { if (direct ? open(a,client,"arquivospasta",current.getPath()) : open(a,client,"arquivos")) dialog.dismiss(); });
        List<UaiFileBrowser.Entry> entries = new ArrayList<>(); int[] page = {0}; boolean[] limited = {false};
        Runnable render = () -> {
            String q = search.getText().toString().trim().toLowerCase(Locale.ROOT);
            List<UaiFileBrowser.Entry> filtered = new ArrayList<>();
            for (UaiFileBrowser.Entry entry : entries) if (entry.file.getName().toLowerCase(Locale.ROOT).contains(q)) filtered.add(entry);
            int last = Math.max(0,(filtered.size()-1)/10); page[0] = Math.max(0,Math.min(page[0],last));
            status.setText(filtered.size()+" item(ns) • página "+(page[0]+1)+"/"+(last+1)+(limited[0]?" • primeiros 1000 itens":"")+(filtered.isEmpty()?" • nenhum resultado":""));
            results.removeAllViews();
            for (int i=page[0]*10; i<Math.min(filtered.size(),page[0]*10+10); i++) {
                UaiFileBrowser.Entry entry = filtered.get(i);
                Button b = updateButton(a,results,(entry.folder?"Pasta: ":"Arquivo: ")+entry.file.getName());
                b.setOnClickListener(v -> {
                    if (entry.folder) { dialog.dismiss(); showFiles(a,client,label,root,entry.file); }
                    else {
                        String date = entry.modified <= 0 ? "não disponível" : java.text.DateFormat.getDateTimeInstance().format(new java.util.Date(entry.modified));
                        message(a, "Detalhes do arquivo",entry.file.getName()+"\nTamanho: "+android.text.format.Formatter.formatFileSize(a,entry.size)+"\nModificado: "+date+"\nLocal: "+entry.file.getPath());
                    }
                });
            }
            prev.setEnabled(page[0]>0); next.setEnabled(page[0]<last);
        };
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s,int start,int count,int after) {}
            public void onTextChanged(CharSequence s,int start,int before,int count) { page[0]=0; render.run(); }
            public void afterTextChanged(Editable e) {}
        });
        prev.setOnClickListener(v -> {page[0]--;render.run();}); next.setOnClickListener(v -> {page[0]++;render.run();});
        sshText(a,body,"Arquivos ocultos e links simbólicos não aparecem. Alterações usam o explorador do terminal, com as confirmações existentes.");
        dialog.show(); status.setText("Carregando arquivos…");
        new Thread(() -> {
            UaiFileBrowser.Listing listing = null;
            try { listing = UaiFileBrowser.list(root,current); } catch (Exception ignored) {}
            final UaiFileBrowser.Listing data = listing;
            a.runOnUiThread(() -> {
                if (a.isFinishing() || a.isDestroyed() || !dialog.isShowing()) return;
                progress.setVisibility(android.view.View.GONE); refresh.setEnabled(true);
                if (data == null) { status.setText("Pasta indisponível. Volte ou tente novamente."); return; }
                entries.addAll(data.entries); limited[0]=data.limited; search.setEnabled(true); manage.setEnabled(true); render.run();
            });
        },"uai-file-list").start();
    }

    private static final class ProjectEntry {
        final String path, name;
        ProjectEntry(String path, String name) { this.path = path; this.name = name; }
    }

    // Runs only the read-only discovery mode; no project code or command strings.
    private static List<ProjectEntry> readProjects(TermuxActivity a) throws Exception {
        // Same HOME spelling as the Termux shell (important for Manager aliases).
        File files = new File("/data/data/" + a.getPackageName() + "/files");
        File home = new File(files, "home");
        File prefix = new File(files, "usr");
        File bin = new File(prefix, "bin");
        File script = new File(home, "scripts/manager/manager.sh");
        ProcessBuilder builder = new ProcessBuilder(new File(bin, "timeout").getAbsolutePath(),
            "-k", "2", "15", new File(bin, "bash").getAbsolutePath(), script.getAbsolutePath(), "--listar-projetos-nativo");
        builder.directory(home);
        builder.environment().remove("BASH_ENV");
        builder.environment().remove("ENV");
        builder.environment().remove("NODE_OPTIONS");
        builder.environment().put("HOME", home.getAbsolutePath());
        builder.environment().put("PREFIX", prefix.getAbsolutePath());
        builder.environment().put("PATH", bin.getAbsolutePath() + ":/system/bin");
        builder.redirectError(new File("/dev/null"));
        Process process = builder.start();
        try {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            try (InputStream in = process.getInputStream()) {
                byte[] buffer = new byte[4096]; int n;
                while ((n = in.read(buffer)) != -1) {
                    if (output.size() + n > 1024 * 1024) throw new java.io.IOException("Lista grande demais");
                    output.write(buffer, 0, n);
                }
            }
            if (process.waitFor() != 0) throw new java.io.IOException("Consulta indisponível");
            List<ProjectEntry> result = new ArrayList<>();
            String data = new String(output.toByteArray(), StandardCharsets.UTF_8);
            if (data.isEmpty()) return result;
            String[] parts = data.split("\\x00", -1);
            if (parts.length % 2 != 1 || !parts[parts.length-1].isEmpty() || parts.length > 1001)
                throw new java.io.IOException("Lista inválida");
            for (int i = 0; i < parts.length-1; i+=2) {
                if (parts[i].isEmpty() || parts[i+1].isEmpty()) throw new java.io.IOException("Entrada inválida");
                result.add(new ProjectEntry(parts[i], parts[i+1]));
            }
            return result;
        } finally { process.destroy(); }
    }

    private static void showProjects(TermuxActivity a, TermuxTerminalSessionActivityClient client) {
        if (a.isFinishing() || a.isDestroyed()) return;
        String version = managerVersion(a);
        boolean direct = UaiUpdateMetadata.validVersion(version) && UaiUpdateMetadata.compare(version, "1.0.154") >= 0;
        LinearLayout body = sshBody(a);
        ScrollView scroll = new ScrollView(a); scroll.addView(body);
        AlertDialog dialog = new AlertDialog.Builder(a).setTitle("Meus projetos")
            .setView(scroll).setNegativeButton("Voltar", (d,w) -> show(a,client)).create();
        TextView status = new TextView(a); body.addView(status);
        EditText search = new EditText(a); search.setSingleLine(true); search.setHint("Pesquisar pelo nome ou pasta");
        body.addView(search); search.setEnabled(false);
        LinearLayout results = new LinearLayout(a); results.setOrientation(LinearLayout.VERTICAL); body.addView(results);
        LinearLayout pages = new LinearLayout(a); pages.setOrientation(LinearLayout.HORIZONTAL); body.addView(pages);
        Button prev = new Button(a); prev.setText("Anterior"); prev.setAllCaps(false); pages.addView(prev, new LinearLayout.LayoutParams(0, -2, 1));
        Button next = new Button(a); next.setText("Próxima"); next.setAllCaps(false); pages.addView(next, new LinearLayout.LayoutParams(0, -2, 1));
        prev.setEnabled(false); next.setEnabled(false);
        List<ProjectEntry> projects = new ArrayList<>(); int[] page = {0};
        Runnable render = () -> {
            String q = search.getText().toString().trim().toLowerCase(Locale.ROOT);
            List<ProjectEntry> filtered = new ArrayList<>();
            for (ProjectEntry entry : projects)
                if (entry.name.toLowerCase(Locale.ROOT).contains(q) || entry.path.toLowerCase(Locale.ROOT).contains(q)) filtered.add(entry);
            int last = Math.max(0, (filtered.size()-1)/8); page[0] = Math.max(0, Math.min(page[0], last));
            results.removeAllViews();
            status.setText(filtered.isEmpty() ? (q.isEmpty() ? "Nenhum projeto encontrado. Importe um projeto abaixo." : "Nenhum resultado para a pesquisa.") :
                filtered.size() + " projeto(s) • página " + (page[0]+1) + "/" + (last+1) + (projects.size()==500 ? " • até 500 exibidos" : ""));
            for (int i = page[0]*8; i < Math.min(filtered.size(), page[0]*8+8); i++) {
                ProjectEntry entry = filtered.get(i);
                String folder = new File(entry.path).getName();
                Button b = updateButton(a, results, entry.name + "\n" + folder);
                b.setOnClickListener(v -> { if (open(a, client, "projetoabrir", entry.path)) dialog.dismiss(); });
            }
            prev.setEnabled(page[0]>0); next.setEnabled(page[0]<last);
        };
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) { page[0]=0; render.run(); }
            public void afterTextChanged(Editable e) {}
        });
        prev.setOnClickListener(v -> { page[0]--; render.run(); });
        next.setOnClickListener(v -> { page[0]++; render.run(); });
        Button refresh = updateButton(a, body, "Atualizar lista de projetos");
        Runnable load = () -> {
            refresh.setEnabled(false); search.setEnabled(false); prev.setEnabled(false); next.setEnabled(false);
            results.removeAllViews(); status.setText("Procurando projetos neste celular…");
            new Thread(() -> {
                List<ProjectEntry> found = null;
                try { found = readProjects(a); } catch (Exception ignored) {}
                final List<ProjectEntry> loaded = found;
                a.runOnUiThread(() -> {
                    if (a.isFinishing() || a.isDestroyed() || !dialog.isShowing()) return;
                    refresh.setEnabled(true); projects.clear(); page[0]=0;
                    if (loaded == null) { status.setText("Não foi possível listar. Se o Manager estiver em uso, termine a operação, ou abra o menu tradicional."); return; }
                    projects.addAll(loaded); search.setEnabled(true); render.run();
                });
            }, "uai-project-list").start();
        };
        refresh.setOnClickListener(v -> load.run());
        serverButton(a, client, body, dialog, "Importar projeto", direct ? "projetoimportar" : "projetos");
        serverButton(a, client, body, dialog, "Restaurar backup", direct ? "projetorestaurar" : "projetos");
        serverButton(a, client, body, dialog, "Aplicativos em execução", "execucao");
        serverButton(a, client, body, dialog, "Organizar e limpar projetos", direct ? "projetoorganizar" : "projetos");
        serverButton(a, client, body, dialog, "Menu tradicional de projetos", "projetos");
        sshText(a, body, "A lista e a pesquisa são gráficas. Abrir, importar e organizar usam as ferramentas e confirmações do terminal.");
        dialog.show();
        if (direct) load.run(); else { refresh.setEnabled(false); status.setText("Atualize o Manager para listar projetos aqui. Use o menu tradicional por enquanto."); }
    }

    /** Service-specific shortcuts, with a safe fallback for older Managers. */
    private static void showServer(TermuxActivity a, TermuxTerminalSessionActivityClient client, String service) {
        if (a.isFinishing() || a.isDestroyed()) return;
        if (!"iguatama".equals(service) && !"alsistemas".equals(service)) return;
        boolean site = "iguatama".equals(service);
        String installed = managerVersion(a);
        boolean direct = UaiUpdateMetadata.validVersion(installed) && UaiUpdateMetadata.compare(installed, "1.0.152") >= 0;
        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(a,16), dp(a,8), dp(a,16), dp(a,12));
        TextView intro = new TextView(a);
        intro.setText("Servidor AWS • acesso SSH compartilhado pelos dois serviços.\nConexão ainda não testada. Nenhuma conexão é iniciada nesta tela.");
        intro.setPadding(0,0,0,dp(a,12));
        body.addView(intro);
        ScrollView scroll = new ScrollView(a); scroll.addView(body);
        AlertDialog dialog = new AlertDialog.Builder(a).setTitle(site ? "Iguatama Online" : "AL Sistemas")
            .setView(scroll).setNegativeButton("Voltar", (d,w) -> show(a,client)).create();
        serverButton(a, client, body, dialog, "Verificar funcionamento", direct ? (site ? "iguatamaverificar" : "alverificar") : service);
        serverButton(a, client, body, dialog, site ? "Atualizar site" : "Atualizar AL Sistemas por ZIP", direct ? (site ? "iguatamaatualizar" : "alatualizar") : service);
        serverButton(a, client, body, dialog, "Testar acesso SSH", direct ? "servidortestar" : "ssh");
        Button ssh = updateButton(a, body, "Configurar acesso neste celular / autorizar outro");
        ssh.setOnClickListener(v -> { dialog.dismiss(); showSsh(a, client, () -> showServer(a, client, service)); });
        serverButton(a, client, body, dialog, "Abrir terminal do servidor", direct ? "servidorterminal" : service);
        serverButton(a, client, body, dialog, "Opções avançadas", service);
        TextView note = new TextView(a);
        note.setText(direct ? "As ferramentas abrem no terminal. Atualizações mantêm a seleção do pacote e as confirmações existentes." : "Manager anterior: as ações abrem o menu correspondente. Atualize o Manager para acessar os atalhos diretos.");
        note.setPadding(0,dp(a,8),0,0); body.addView(note);
        dialog.show();
    }

    private static void serverButton(TermuxActivity a, TermuxTerminalSessionActivityClient client,
                                     LinearLayout body, AlertDialog dialog, String label, String route) {
        Button b = updateButton(a, body, label);
        b.setOnClickListener(v -> { if (open(a, client, route)) dialog.dismiss(); });
    }

    /** A graphical guide. All SSH operations still use the audited terminal assistant. */
    private static void showSsh(TermuxActivity a, TermuxTerminalSessionActivityClient client, Runnable back) {
        if (a.isFinishing() || a.isDestroyed()) return;
        String installed = managerVersion(a);
        boolean direct = UaiUpdateMetadata.validVersion(installed) && UaiUpdateMetadata.compare(installed, "1.0.153") >= 0;
        LinearLayout body = sshBody(a);
        sshText(a, body, "Iguatama Online e AL Sistemas usam o mesmo acesso. Escolha sua situação. Nenhuma conexão é iniciada ao abrir esta tela.");
        ScrollView scroll = new ScrollView(a); scroll.addView(body);
        AlertDialog dialog = new AlertDialog.Builder(a).setTitle("Acesso ao servidor")
            .setView(scroll).setNegativeButton("Voltar", (d,w) -> back.run()).create();
        Button fresh = updateButton(a, body, "Este é meu celular novo");
        fresh.setOnClickListener(v -> { dialog.dismiss(); showSshSteps(a, client, direct, true, () -> showSsh(a, client, back)); });
        Button old = updateButton(a, body, "Este celular já tem acesso");
        old.setOnClickListener(v -> { dialog.dismiss(); showSshSteps(a, client, direct, false, () -> showSsh(a, client, back)); });
        sshAction(a, client, body, dialog, "Testar meu acesso", direct, "sshdiagnose");
        Button recover = updateButton(a, body, "Perdi o celular antigo / não consigo entrar");
        recover.setOnClickListener(v -> { dialog.dismiss(); showSshRecovery(a, client, direct, () -> showSsh(a, client, back)); });
        sshAction(a, client, body, dialog, "Configuração avançada", direct, "sshadvanced");
        if (!direct) sshText(a, body, "Manager antigo: os botões de ação abrem a central SSH tradicional. Atualize o Manager para executar cada etapa diretamente.");
        dialog.show();
    }

    private static LinearLayout sshBody(TermuxActivity a) {
        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(a,16), dp(a,8), dp(a,16), dp(a,12));
        return body;
    }

    private static void sshText(TermuxActivity a, LinearLayout body, String text) {
        TextView t = new TextView(a);
        t.setText(text);
        t.setPadding(0,dp(a,8),0,dp(a,8));
        body.addView(t);
    }

    private static void showSshSteps(TermuxActivity a, TermuxTerminalSessionActivityClient client,
                                     boolean direct, boolean fresh, Runnable back) {
        if (a.isFinishing() || a.isDestroyed()) return;
        LinearLayout body = sshBody(a);
        ScrollView scroll = new ScrollView(a); scroll.addView(body);
        AlertDialog dialog = new AlertDialog.Builder(a).setTitle(fresh ? "Configurar celular novo" : "Autorizar outro celular")
            .setView(scroll).setNegativeButton("Voltar", (d,w) -> back.run()).create();
        if (fresh) {
            sshText(a, body, "1. Crie ou reutilize a chave deste celular. Se já tiver acesso, o teste confirma e não será preciso pedir autorização.");
            sshAction(a, client, body, dialog, "1 — Gerar pedido de acesso", direct, "sshrequest");
            sshText(a, body, "2. Copie somente o código UAI-PEDIDO1 mostrado no terminal e envie ao seu celular antigo. Nele, abra UAI > Acesso ao servidor > Este celular já tem acesso.");
            sshText(a, body, "3. Quando receber o código UAI-OK1, volte a esta tela e toque abaixo. O assistente pedirá o código, verificará a identidade do servidor e testará a conexão.");
            sshAction(a, client, body, dialog, "3 — Recebi a autorização", direct, "sshfinish");
            sshAction(a, client, body, dialog, "Testar acesso novamente", direct, "sshdiagnose");
        } else {
            sshText(a, body, "1. No celular novo, gere um pedido de acesso. Receba dele o código UAI-PEDIDO1.");
            sshText(a, body, "2. Abra a ferramenta abaixo, cole o código e confirme somente se ele veio de um aparelho seu. O assistente preserva as outras chaves do servidor.");
            sshAction(a, client, body, dialog, "2 — Autorizar aparelho novo", direct, "sshauthorize");
            sshText(a, body, "3. Copie o código UAI-OK1 mostrado após a autorização e envie de volta ao celular novo para concluir o teste.");
            sshAction(a, client, body, dialog, "Testar acesso deste celular", direct, "sshdiagnose");
        }
        sshText(a, body, "Os códigos são públicos; nunca envie a chave privada. As etapas de copiar, colar e confirmar são feitas no terminal. Para retornar, conclua a etapa, pressione Enter quando solicitado e reabra o botão UAI.");
        dialog.show();
    }

    private static void showSshRecovery(TermuxActivity a, TermuxTerminalSessionActivityClient client,
                                         boolean direct, Runnable back) {
        if (a.isFinishing() || a.isDestroyed()) return;
        LinearLayout body = sshBody(a);
        sshText(a, body, "Se o aparelho antigo não estiver disponível, você precisa de uma chave ainda autorizada ou recuperar acesso pela sua conta AWS. O Manager não libera acesso sozinho.");
        ScrollView scroll = new ScrollView(a); scroll.addView(body);
        AlertDialog dialog = new AlertDialog.Builder(a).setTitle("Recuperar acesso")
            .setView(scroll).setNegativeButton("Voltar", (d,w) -> back.run()).create();
        sshAction(a, client, body, dialog, "Testar e explicar o erro", direct, "sshdiagnose");
        sshAction(a, client, body, dialog, "Já tenho uma chave neste celular", direct, "sshreuse");
        sshAction(a, client, body, dialog, "Corrigir permissões locais", direct, "sshrepair");
        sshAction(a, client, body, dialog, "Não tenho outra chave: ajuda pela AWS", direct, "sshrecover");
        sshText(a, body, "Nunca ignore um alerta de identidade do servidor. Nenhuma chave será apagada automaticamente.");
        dialog.show();
    }

    private static void sshAction(TermuxActivity a, TermuxTerminalSessionActivityClient client,
                                  LinearLayout body, AlertDialog dialog, String label, boolean direct, String route) {
        Button button = updateButton(a, body, label);
        button.setOnClickListener(v -> { if (open(a, client, direct ? route : "ssh")) dialog.dismiss(); });
    }

    private static String managerVersion(TermuxActivity activity) {
        File script = new File(activity.getFilesDir(), "home/scripts/manager/manager.sh");
        try (FileInputStream in = new FileInputStream(script)) {
            byte[] data = new byte[8192]; int n = in.read(data);
            if (n <= 0) return null;
            Matcher m = Pattern.compile("(?m)^MANAGER_VERSION=\"([0-9]{1,5}\\.[0-9]{1,5}\\.[0-9]{1,5})\"$")
                .matcher(new String(data, 0, n, StandardCharsets.UTF_8));
            return m.find() ? m.group(1) : null;
        } catch (Exception e) { return null; }
    }

    private static Button updateButton(TermuxActivity a, LinearLayout body, String label) {
        Button b = new Button(a);
        b.setAllCaps(false);
        b.setText(label);
        b.setMinHeight(dp(a, 48));
        body.addView(b, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return b;
    }

    private static void showUpdates(TermuxActivity a, TermuxTerminalSessionActivityClient client) {
        if (a.isFinishing() || a.isDestroyed()) return;
        int detected = -1;
        try { detected = UaiUpdateMetadata.appBuild(a.getPackageManager().getPackageInfo(a.getPackageName(), 0).versionName); }
        catch (Exception ignored) {}
        final int installedApp = detected;
        final String installedManager = managerVersion(a);
        final boolean direct = UaiUpdateMetadata.validVersion(installedManager) && UaiUpdateMetadata.compare(installedManager, "1.0.151") >= 0;
        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(a,16), dp(a,8), dp(a,16), dp(a,12));
        TextView installed = new TextView(a);
        installed.setText("Aplicativo instalado: " + (installedApp < 0 ? "não identificado" : "alpha." + installedApp) +
            "\nManager instalado: " + (installedManager == null ? "não identificado" : installedManager));
        body.addView(installed);
        TextView status = new TextView(a);
        status.setPadding(0,dp(a,12),0,dp(a,12));
        status.setText("Toque em Verificar novas versões.");
        body.addView(status);
        ProgressBar progress = new ProgressBar(a);
        progress.setVisibility(android.view.View.GONE);
        body.addView(progress);
        Button check = updateButton(a, body, "Verificar novas versões");
        Button apk = updateButton(a, body, "Atualizar aplicativo");
        Button manager = updateButton(a, body, "Atualizar Manager");
        Button other = updateButton(a, body, "ZIP, histórico e outras opções");
        apk.setEnabled(false); manager.setEnabled(false);
        TextView note = new TextView(a);
        note.setText("A consulta não altera arquivos. O download e a instalação continuam no terminal, com confirmação e verificação de integridade. Nunca desinstale para atualizar.");
        body.addView(note);
        ScrollView scroll = new ScrollView(a); scroll.addView(body);
        AlertDialog dialog = new AlertDialog.Builder(a).setTitle("Central de atualizações")
            .setView(scroll).setNegativeButton("Fechar", null).create();
        check.setOnClickListener(v -> {
            check.setEnabled(false); apk.setEnabled(false); manager.setEnabled(false);
            progress.setVisibility(android.view.View.VISIBLE);
            status.setText("Consultando publicações no GitHub…");
            new Thread(() -> {
                UaiUpdateMetadata result = null;
                try { result = UaiUpdateMetadata.fetch(); } catch (Exception ignored) {}
                final UaiUpdateMetadata release = result;
                a.runOnUiThread(() -> {
                    if (a.isFinishing() || a.isDestroyed() || !dialog.isShowing()) return;
                    progress.setVisibility(android.view.View.GONE); check.setEnabled(true);
                    if (release == null) {
                        status.setText("Não foi possível consultar uma publicação compatível. Tente novamente ou use ZIP e outras opções.");
                        return;
                    }
                    boolean appNew = installedApp >= 0 && release.build > installedApp;
                    boolean managerNew = UaiUpdateMetadata.validVersion(installedManager) && UaiUpdateMetadata.compare(release.manager, installedManager) > 0;
                    status.setText("Publicado: alpha." + release.build + " / Manager " + release.manager +
                        "\nAplicativo: " + (installedApp < 0 ? "versão desconhecida" : appNew ? "atualização disponível" : "em dia") +
                        "\nManager: " + (installedManager == null ? "versão desconhecida" : managerNew ? "atualização disponível" : "em dia"));
                    apk.setEnabled(appNew); manager.setEnabled(managerNew);
                });
            }, "uai-release-check").start();
        });
        apk.setOnClickListener(v -> { if (open(a, client, direct ? "atualizarapp" : "atualizacoes")) dialog.dismiss(); });
        manager.setOnClickListener(v -> { if (open(a, client, direct ? "atualizarmanager" : "atualizacoes")) dialog.dismiss(); });
        other.setOnClickListener(v -> { if (open(a, client, direct ? "atualizacoesextras" : "atualizacoes")) dialog.dismiss(); });
        dialog.show();
    }

    private static boolean open(TermuxActivity activity, TermuxTerminalSessionActivityClient client, String route) {
        return open(activity, client, route, null);
    }

    private static boolean open(TermuxActivity activity, TermuxTerminalSessionActivityClient client, String route, String project) {
        if (project != null && !"projetoabrir".equals(route) && !"arquivospasta".equals(route)) return false;
        File files = activity.getFilesDir();
        File home = new File(files, "home");
        File bash = new File(files, "usr/bin/bash");
        File script = new File(home, "scripts/manager/manager.sh");
        if (!bash.canExecute() || !script.isFile() || !script.canRead()) {
            message(activity, "Manager ainda não disponível", "Conclua a instalação inicial do Termux e tente novamente.");
            return false;
        }
        // Never inject commands into a session: it may be running SSH or an installer.
        // Never terminate the current Manager or bypass its global operation lock.
        if (new File(home, "Painel/.manager.lock").exists()) {
            message(activity, "Manager em uso", "Volte à sessão do Manager pelo botão SESS. Termine a operação e saia pelo menu 0 antes de abrir outra ferramenta. Se a sessão anterior foi interrompida, use o menu clássico para recuperar o bloqueio.");
            return false;
        }
        TermuxService service = activity.getTermuxService();
        if (service == null || client == null) {
            message(activity, "Terminal não está pronto", "Aguarde a inicialização do terminal e tente novamente.");
            return false;
        }
        if (service.getTermuxSessionsSize() >= 8) {
            message(activity, "Limite de sessões", "Encerre uma sessão que não esteja em uso e tente novamente.");
            return false;
        }
        TermuxSession session = service.createTermuxSession(bash.getAbsolutePath(),
            project == null ? new String[] {script.getAbsolutePath(), "--painel", route} :
                new String[] {script.getAbsolutePath(), "--painel", route, project}, null,
            home.getAbsolutePath(), false, "Uai Manager");
        if (session == null) {
            Toast.makeText(activity, "Não foi possível abrir a ferramenta.", Toast.LENGTH_LONG).show();
            return false;
        }
        client.setCurrentSession(session.getTerminalSession());
        activity.getDrawer().closeDrawers();
        return true;
    }

    private static void message(TermuxActivity activity, String title, String detail) {
        new AlertDialog.Builder(activity).setTitle(title).setMessage(detail)
            .setPositiveButton("Entendi", null).show();
    }
}
