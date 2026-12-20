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
        {"Iguatama Online", "Atualizar site", "iguatama"},
        {"AL Sistemas", "Gerenciar o servidor", "alsistemas"},
        {"Acesso ao servidor", "Configurar ou autorizar", "ssh"},
        {"Meus projetos", "Abrir e importar", "projetos"},
        {"Em execução", "Monitorar projetos", "execucao"},
        {"Meus arquivos", "Explorar arquivos", "arquivos"},
        {"Atualizações", "Aplicativo e Manager", "atualizacoes"},
        {"Ferramentas", "Pacotes e testes", "ferramentas"},
        {"Configurações", "Preferências", "configuracoes"},
        {"Ajuda", "Resolver problemas", "ajuda"},
        {"Menu completo", "Manager clássico", "inicio"}
    };

    private static int dp(TermuxActivity a, int n) {
        return Math.round(n * a.getResources().getDisplayMetrics().density);
    }

    private static final String HOME_PREFS = "uai_native_home";
    private static final String START_HOME = "start_home";
    private static java.lang.ref.WeakReference<com.termux.terminal.TerminalSession> returnSession = new java.lang.ref.WeakReference<>(null);
    private static final int[] HOME_ICONS = {
        android.R.drawable.ic_menu_compass, android.R.drawable.ic_menu_manage,
        android.R.drawable.ic_lock_lock, android.R.drawable.ic_menu_agenda,
        android.R.drawable.ic_menu_view, android.R.drawable.ic_menu_save,
        android.R.drawable.ic_menu_rotate, android.R.drawable.ic_menu_preferences,
        android.R.drawable.ic_menu_manage, android.R.drawable.ic_menu_help,
        android.R.drawable.ic_menu_more
    };

    /** Start the normal login shell without the bundled Bash Manager autostart in this session. */
    public static boolean startHome(TermuxActivity a, TermuxTerminalSessionActivityClient client) {
        if (a.isFinishing() || a.isDestroyed() || !a.isVisible() || client == null) return false;
        if (!a.getSharedPreferences(HOME_PREFS, 0).getBoolean(START_HOME, true)) return false;
        if (nativeBusy() || managerVersion(a) == null) return false;
        TermuxService service = a.getTermuxService();
        if (service == null || service.getTermuxSessionsSize() != 0) return false;
        File env = new File(a.getFilesDir(), "usr/bin/env");
        File login = new File(a.getFilesDir(), "usr/bin/login");
        if (!env.canExecute() || !login.canExecute()) return false;
        TermuxSession session = service.createTermuxSession(env.getAbsolutePath(),
            new String[] {"TERMUX_MANAGER_DISABLE_AUTOSTART=1", login.getAbsolutePath()}, null,
            a.getProperties().getDefaultWorkingDirectory(), false, null);
        if (session == null) return false;
        client.setCurrentSession(session.getTerminalSession());
        a.getDrawer().closeDrawers();
        show(a, client);
        return true;
    }

    static boolean dark(android.content.Context context) {
        return (context.getResources().getConfiguration().uiMode
            & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
            == android.content.res.Configuration.UI_MODE_NIGHT_YES;
    }

    static int pageBackground(android.content.Context c) { return dark(c) ? 0xff101820 : 0xfff4f7fb; }
    static int ink(android.content.Context c) { return dark(c) ? 0xffedf4fb : 0xff162b40; }
    static int accent(android.content.Context c) { return dark(c) ? 0xff83c8ff : 0xff1765a6; }

    static void styleButton(TermuxActivity a, Button b) {
        boolean night = dark(a);
        int foreground = ink(a), muted = night ? 0xff8896a5 : 0xff8491a0;
        int[][] states = {{-android.R.attr.state_enabled}, {}};
        b.setTextColor(new android.content.res.ColorStateList(states, new int[]{muted, foreground}));
        b.setTextSize(14);
        b.setAllCaps(false);
        b.setGravity(android.view.Gravity.CENTER_VERTICAL | android.view.Gravity.START);
        b.setMinHeight(dp(a,48));
        b.setMinimumHeight(dp(a,48));
        b.setPadding(dp(a,14),dp(a,8),dp(a,14),dp(a,8));
        b.setStateListAnimator(null);
        android.graphics.drawable.GradientDrawable surface = new android.graphics.drawable.GradientDrawable();
        surface.setCornerRadius(dp(a,12));
        surface.setColor(night ? 0xff1c2c3a : 0xffffffff);
        surface.setStroke(dp(a,1), night ? 0xff33495d : 0xffdce5ef);
        android.graphics.drawable.GradientDrawable disabled = new android.graphics.drawable.GradientDrawable();
        disabled.setCornerRadius(dp(a,12));
        disabled.setColor(night ? 0xff18232c : 0xffe9eef4);
        android.graphics.drawable.StateListDrawable backgrounds = new android.graphics.drawable.StateListDrawable();
        backgrounds.addState(states[0], disabled);
        backgrounds.addState(states[1], new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x221765a6), surface, null));
        b.setBackgroundTintList(null);
        b.setBackground(backgrounds);
    }

    // Primary navigation pages occupy the available window; confirmations remain modal.
    static android.content.Context pageContext(TermuxActivity a) {
        return new android.view.ContextThemeWrapper(a,dark(a)
            ? android.R.style.Theme_Material_NoActionBar : android.R.style.Theme_Material_Light_NoActionBar);
    }

    static AlertDialog.Builder pageBuilder(TermuxActivity a) {
        return new AlertDialog.Builder(a, dark(a)
            ? android.R.style.Theme_Material_NoActionBar : android.R.style.Theme_Material_Light_NoActionBar);
    }

    static void showPage(TermuxActivity a, AlertDialog page) {
        page.setCanceledOnTouchOutside(false);
        page.show();
        android.view.Window window = page.getWindow();
        if (window == null) return;
        int background = pageBackground(a);
        window.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(background));
        window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        window.setLayout(-1,-1);
        window.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
            | android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false);
            window.setStatusBarColor(background);
            window.setNavigationBarColor(background);
            android.view.View decor = window.getDecorView();
            decor.setOnApplyWindowInsetsListener((v,insets) -> {
                android.graphics.Insets safe = insets.getInsets(android.view.WindowInsets.Type.systemBars()
                    | android.view.WindowInsets.Type.displayCutout() | android.view.WindowInsets.Type.ime());
                v.setPadding(safe.left,safe.top,safe.right,safe.bottom);
                return android.view.WindowInsets.CONSUMED;
            });
            android.view.WindowInsetsController controller = window.getInsetsController();
            if (controller != null) {
                int mask = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                    | android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                controller.setSystemBarsAppearance(dark(a) ? 0 : mask, mask);
            }
            decor.requestApplyInsets();
        }
    }

    private static TextView homeText(android.content.Context a, String text, int sp, boolean bold) {
        TextView view = new TextView(a);
        view.setText(text);
        view.setTextSize(sp);
        view.setTextColor(ink(a));
        if (bold) view.setTypeface(null, android.graphics.Typeface.BOLD);
        return view;
    }

    private static void homeSection(TermuxActivity a, LinearLayout body, String label) {
        TextView heading = homeText(body.getContext(), label, 14, true);
        heading.setTextColor(accent(body.getContext()));
        heading.setPadding(dp(a,3), dp(a, 12), 0, dp(a, 5));
        body.addView(heading);
    }

    private static void homeCards(TermuxActivity a, TermuxTerminalSessionActivityClient client,
                                  android.app.Dialog dialog, LinearLayout body, int columns, int... indices) {
        LinearLayout row = null;
        android.content.SharedPreferences prefs = a.getSharedPreferences(HOME_PREFS, 0);
        boolean icons = prefs.getBoolean("home_icons", true);
        boolean descriptions = prefs.getBoolean("home_descriptions", true);
        for (int i = 0; i < indices.length; i++) {
            int index = indices[i];
            String[] action = ACTIONS[index];
            if (i % columns == 0) {
                row = new LinearLayout(pageContext(a));
                row.setOrientation(LinearLayout.HORIZONTAL);
                body.addView(row, new LinearLayout.LayoutParams(-1, -2));
            }
            android.content.Context context = dialog.getContext();
            LinearLayout tile = new LinearLayout(context);
            tile.setOrientation(LinearLayout.HORIZONTAL);
            tile.setGravity(android.view.Gravity.CENTER_VERTICAL);
            tile.setPadding(dp(a,10), dp(a,8), dp(a,10), dp(a,8));
            tile.setMinimumHeight(dp(a, descriptions ? 56 : 48));
            TextView title = homeText(context, action[0], 14, true);
            int textColor = title.getCurrentTextColor();
            android.graphics.drawable.GradientDrawable surface = new android.graphics.drawable.GradientDrawable();
            surface.setColor(dark(context) ? 0xff1c2c3a : 0xffffffff);
            surface.setCornerRadius(dp(a, 12));
            surface.setStroke(dp(a, 1), dark(context) ? 0xff33495d : 0xffdce5ef);
            tile.setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf((textColor & 0x00ffffff) | 0x30000000), surface, null));
            if (icons) {
                android.widget.ImageView icon = new android.widget.ImageView(context);
                icon.setImageResource(HOME_ICONS[index]);
                icon.setColorFilter(accent(context));
                LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dp(a,20), dp(a,20));
                iconParams.setMarginEnd(dp(a,6));
                tile.addView(icon, iconParams);
            }
            LinearLayout labels = new LinearLayout(context);
            labels.setOrientation(LinearLayout.VERTICAL);
            // Let text wrap naturally at larger accessibility font sizes; never truncate a route.
            labels.addView(title, new LinearLayout.LayoutParams(-1,-2));
            if (descriptions)
                labels.addView(homeText(context, action[1], 12, false), new LinearLayout.LayoutParams(-1,-2));
            tile.addView(labels, new LinearLayout.LayoutParams(0,-2,1));
            tile.setContentDescription(action[0] + ". " + action[1]);
            tile.setFocusable(true);
            tile.setOnClickListener(v -> navigate(a, client, dialog, action[2]));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1);
            lp.setMargins(dp(a,2), dp(a,2), dp(a,2), dp(a,2));
            row.addView(tile, lp);
            if (i == indices.length - 1 && (i + 1) % columns != 0) {
                for (int j = (i + 1) % columns; j < columns; j++)
                    row.addView(new android.view.View(a), new LinearLayout.LayoutParams(0, 1, 1));
            }
        }
    }

    public static void show(TermuxActivity activity, TermuxTerminalSessionActivityClient client) {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        // A non-floating window avoids the platform dialog's inset background and height cap.
        boolean dark = (activity.getResources().getConfiguration().uiMode
            & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
            == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        android.app.Dialog dialog = new android.app.Dialog(activity, dark
            ? android.R.style.Theme_Material_NoActionBar : android.R.style.Theme_Material_Light_NoActionBar);
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        android.content.Context context = dialog.getContext();
        LinearLayout shell = new LinearLayout(context);
        shell.setOrientation(LinearLayout.VERTICAL);
        int background = pageBackground(context);
        shell.setBackgroundColor(background);
        int horizontal = dp(activity,12), top = dp(activity,10), bottom = dp(activity,8);
        shell.setPadding(horizontal, top, horizontal, bottom);
        TextView title = homeText(context, "Uai Termux", 24, true);
        shell.addView(title);
        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(false);
        shell.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout body = new LinearLayout(context);
        body.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(body, new android.widget.FrameLayout.LayoutParams(-1,-2));
        String version = managerVersion(activity);
        boolean busy = nativeBusy() || new File(activity.getFilesDir(), "home/Painel/.manager.lock").exists();
        TextView status = homeText(context, busy ? "Manager em uso • consultas disponíveis. Conclua a sessão para iniciar outra operação."
            : version == null ? "Manager ainda não identificado." : "Manager " + version, 13, false);
        status.setTextColor(busy ? (dark ? 0xffffd28f : 0xff865400) : (dark ? 0xffa7bdd0 : 0xff51677a));
        status.setPadding(0, dp(activity,5), 0, dp(activity,4));
        body.addView(status);
        int width = activity.getResources().getConfiguration().screenWidthDp;
        float font = activity.getResources().getConfiguration().fontScale;
        int columns = width >= 600 && font <= 1.2f ? 3 : width >= 360 && font <= 1.15f ? 2 : 1;
        homeSection(activity, body, "Acesso rápido");
        homeCards(activity, client, dialog, body, columns, 3, 5, 6, 2);
        homeSection(activity, body, "Servidores");
        homeCards(activity, client, dialog, body, columns, 0, 1);
        homeSection(activity, body, "Gerenciar");
        homeCards(activity, client, dialog, body, columns, 4, 7, 8, 9, 10);
        // Startup is configured in the appearance screen, not repeated on the dashboard.
        Button terminal = new Button(context);
        styleButton(activity, terminal);
        terminal.setGravity(android.view.Gravity.CENTER);
        terminal.setTextColor(dark ? 0xff101820 : 0xffffffff);
        android.graphics.drawable.GradientDrawable terminalBg = new android.graphics.drawable.GradientDrawable();
        terminalBg.setColor(accent(context)); terminalBg.setCornerRadius(dp(activity,12));
        terminal.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x33000000),terminalBg,null));
        terminal.setText("Abrir terminal");
        terminal.setMinHeight(dp(activity,48));
        terminal.setOnClickListener(v -> dialog.dismiss());
        shell.addView(terminal, new LinearLayout.LayoutParams(-1,-2));
        dialog.setContentView(shell, new ViewGroup.LayoutParams(-1,-1));
        android.view.Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(background));
            window.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
            // Handle both gesture and three-button navigation, including enforced edge-to-edge.
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                window.setDecorFitsSystemWindows(false);
                window.setStatusBarColor(background);
                window.setNavigationBarColor(background);
                shell.setOnApplyWindowInsetsListener((view, insets) -> {
                    android.graphics.Insets safe = insets.getInsets(android.view.WindowInsets.Type.systemBars()
                        | android.view.WindowInsets.Type.displayCutout());
                    view.setPadding(horizontal + safe.left, top + safe.top,
                        horizontal + safe.right, bottom + safe.bottom);
                    return insets;
                });
            }
        }
        dialog.show();
        if (window != null) {
            window.setLayout(-1, -1);
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                android.view.WindowInsetsController controller = window.getInsetsController();
                if (controller != null) {
                    int mask = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                        | android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                    controller.setSystemBarsAppearance(dark ? 0 : mask, mask);
                }
            }
        }
        shell.requestApplyInsets();
    }

    private static void navigate(TermuxActivity activity, TermuxTerminalSessionActivityClient client,
                                 android.app.Dialog dialog, String route) {
        if ("atualizacoes".equals(route)) {
            dialog.dismiss(); showUpdates(activity, client);
        } else if ("iguatama".equals(route) || "alsistemas".equals(route)) {
            dialog.dismiss(); showServer(activity, client, route);
        } else if ("ssh".equals(route)) {
            dialog.dismiss(); showSsh(activity, client, () -> show(activity, client));
        } else if ("projetos".equals(route)) {
            dialog.dismiss(); showProjects(activity, client);
        } else if ("arquivos".equals(route)) {
            dialog.dismiss(); showFileRoots(activity, client);
        } else if ("configuracoes".equals(route)) {
            dialog.dismiss(); showSettings(activity, client);
        } else if ("ajuda".equals(route)) {
            dialog.dismiss(); showHelp(activity, client);
        } else if (open(activity, client, route)) dialog.dismiss();
    }

    private static boolean hasSettingsRoutes(TermuxActivity a) {
        String version = managerVersion(a);
        return UaiUpdateMetadata.validVersion(version) && UaiUpdateMetadata.compare(version, "1.0.156") >= 0;
    }

    private static AlertDialog preferencesDialog(TermuxActivity a, String title, LinearLayout body, Runnable back) {
        ScrollView scroll = new ScrollView(pageContext(a));
        scroll.addView(body);
        return pageBuilder(a).setTitle(title).setView(scroll)
            .setNegativeButton("Voltar", (d,w) -> back.run()).setOnCancelListener(d -> back.run()).create();
    }

    private static void showSettings(TermuxActivity a, TermuxTerminalSessionActivityClient client) {
        if (a.isFinishing() || a.isDestroyed()) return;
        boolean direct = hasSettingsRoutes(a);
        LinearLayout body = sshBody(a);
        AlertDialog dialog = preferencesDialog(a, "Configurações", body, () -> show(a,client));
        String installed = managerVersion(a);
        boolean nativeSettings = UaiUpdateMetadata.validVersion(installed) && UaiUpdateMetadata.compare(installed, "1.0.161") >= 0;
        Runnable back = () -> showSettings(a,client);
        Button appearance = updateButton(a,body,"Aparência do início do aplicativo");
        appearance.setOnClickListener(v -> {dialog.dismiss(); UaiSettingsNative.appearance(a,back);});
        if (nativeSettings) {
            homeSection(a,body,"Preferências");
            String[] groups = {"Aparência do Manager", "Importação e caminhos", "Execução de projetos", "Comportamento e atualizações", "Branch padrão do GitHub"};
            for (int i=0;i<groups.length;i++) {
                final int group=i;
                Button b=updateButton(a,body,groups[i]);
                b.setOnClickListener(v -> {dialog.dismiss(); UaiSettingsNative.edit(a,group,back);});
            }
            Button paths=updateButton(a,body,"Consultar pastas e caminhos");
            paths.setOnClickListener(v -> {dialog.dismiss(); UaiSettingsNative.paths(a,back);});
            Button ssh=updateButton(a,body,"Endereço, porta e chave do servidor");
            ssh.setOnClickListener(v -> {dialog.dismiss(); showSsh(a,client,back);});

        } else sshText(a,body,"Atualize o Manager para editar as preferências graficamente. O menu clássico continua disponível.");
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
        LinearLayout advanced = new LinearLayout(pageContext(a));
        advanced.setOrientation(LinearLayout.VERTICAL);
        if (nativeSettings) {
            Button expand = updateButton(a,body,"Ferramentas avançadas ▾");
            body.addView(advanced,new LinearLayout.LayoutParams(-1,-2));
            advanced.setVisibility(android.view.View.GONE);
            expand.setOnClickListener(v -> {
                boolean visible = advanced.getVisibility() == android.view.View.VISIBLE;
                advanced.setVisibility(visible ? android.view.View.GONE : android.view.View.VISIBLE);
                expand.setText(visible ? "Ferramentas avançadas ▾" : "Ferramentas avançadas ▴");
            });
        }
        for (String[] option : options) {
            if (nativeSettings && !option[1].matches("configfish|configatalhos|configgithub")) continue;
            serverButton(a,client,nativeSettings ? advanced : body,dialog,option[0],direct ? option[1] : "configuracoes");
        }
        Button diag = updateButton(a,body,"Problemas e relatórios");
        diag.setOnClickListener(v -> { dialog.dismiss(); showDiagnostics(a,client,() -> showSettings(a,client)); });
        serverButton(a,client,body,dialog,"Mais configurações e manutenção", "configuracoes");
        if (!direct) sshText(a,body,"Manager antigo: os ajustes abrem o menu completo.");
        showPage(a, dialog);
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
        showPage(a, dialog);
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
        TextView status = new TextView(pageContext(a));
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
        showPage(a, dialog);
    }

    // The native SSH, settings and file writers must not overlap after Activity recreation.
    static final java.util.concurrent.atomic.AtomicBoolean NATIVE_BUSY = new java.util.concurrent.atomic.AtomicBoolean();
    private static final java.util.concurrent.atomic.AtomicBoolean FILE_BUSY = NATIVE_BUSY;
    static boolean nativeBusy() { return NATIVE_BUSY.get(); }
    private static File clipboardRoot;
    private static List<File> clipboardFiles = new ArrayList<>();
    private static boolean clipboardMove;
    private interface FileWork { void run() throws Exception; }
    private static void fileWork(TermuxActivity a, AlertDialog parent, FileWork work, Runnable success, Runnable refresh) {
        if (new File(a.getFilesDir(),"home/Painel/.manager.lock").exists()) { message(a,"Manager ocupado","Encerre a operação do Manager antes de alterar arquivos."); return; }
        if (!FILE_BUSY.compareAndSet(false,true)) { message(a,"Aguarde","Há uma operação gráfica em andamento."); return; }
        AlertDialog wait = new AlertDialog.Builder(a).setTitle("Processando arquivos…")
            .setMessage("Mantenha o aplicativo aberto até a conclusão.").setCancelable(false).create();
        wait.show();
        new Thread(() -> {
            String error=null;
            try { work.run(); } catch(Exception e) { error=e.getMessage()==null?e.getClass().getSimpleName():e.getMessage(); }
            finally { FILE_BUSY.set(false); }
            final String failure=error;
            a.runOnUiThread(() -> {
                if(a.isFinishing() || a.isDestroyed()) return;
                wait.dismiss();
                if(!parent.isShowing()) return;
                if(failure==null) { if(success!=null) success.run(); }
                else message(a,"Operação não concluída",failure+"\nConfira a lista: alguns itens podem já ter sido processados.");
                if(refresh!=null) refresh.run();
            });
        },"uai-file-operation").start();
    }
    private interface NameWork { void run(String name); }
    private static void fileName(TermuxActivity a,String title,String initial,NameWork action) {
        EditText input=new EditText(pageContext(a)); input.setSingleLine(true); input.setText(initial); input.setSelectAllOnFocus(true);
        LinearLayout body=sshBody(a); body.addView(input);
        AlertDialog d=new AlertDialog.Builder(a).setTitle(title).setView(body).setNegativeButton("Cancelar",null).setPositiveButton("Confirmar",null).create();
        d.show(); d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name=input.getText().toString();
            try { UaiFileOperations.name(name); if(name.startsWith(".")) throw new java.io.IOException("Nome oculto"); }
            catch(Exception e) { input.setError("Use um nome visível, sem barras."); return; }
            d.dismiss(); action.run(name);
        });
    }
    private static void fileConfirm(TermuxActivity a,String title,String detail,Runnable action) {
        new AlertDialog.Builder(a).setTitle(title).setMessage(detail).setNegativeButton("Cancelar",null)
            .setPositiveButton("Confirmar",(d,w)->action.run()).show();
    }
    private static void importZip(TermuxActivity a,AlertDialog parent,File home,File root,File current,Runnable refresh) {
        File downloads;
        try {
            downloads=new File(home,"storage/downloads").getCanonicalFile();
            File expected=new File(android.os.Environment.getExternalStorageDirectory().getCanonicalFile(),"Download");
            if(!downloads.equals(expected)) throw new java.io.IOException("Downloads indisponível");
            UaiFileBrowser.directory(downloads,downloads);
        } catch(Exception e) { message(a,"Downloads indisponível","Conceda acesso ao armazenamento ou use o explorador clássico."); return; }
        // Listing runs on worker even when Downloads contains many files.
        final List<File> zips=new ArrayList<>();
        fileWork(a,parent,()->{for(UaiFileBrowser.Entry entry:UaiFileBrowser.list(downloads,downloads).entries)
            if(!entry.folder&&entry.file.getName().toLowerCase(Locale.ROOT).endsWith(".zip")) zips.add(entry.file);},()->{
            if(zips.isEmpty()) { message(a,"Importar ZIP","Nenhum ZIP encontrado em Downloads."); return; }
            String[] names=new String[zips.size()]; for(int i=0;i<names.length;i++) names[i]=zips.get(i).getName();
            new AlertDialog.Builder(a).setTitle("Importar ZIP de Downloads").setItems(names,(d,w)->{
                File zip=zips.get(w); fileName(a,"Extrair em nova pasta",zip.getName().substring(0,zip.getName().length()-4),n ->
                    fileWork(a,parent,()->UaiFileOperations.extract(downloads,zip,root,current,home,n),()->Toast.makeText(a,"ZIP importado",Toast.LENGTH_SHORT).show(),refresh));
            }).setNegativeButton("Cancelar",null).show();
        },null);
    }

    private static ScrollView fileRootsScroll(LinearLayout body,TermuxActivity a) {
        ScrollView scroll = new ScrollView(pageContext(a)); scroll.addView(body); return scroll;
    }

    private static void showFileRoots(TermuxActivity a, TermuxTerminalSessionActivityClient client) {
        if (a.isFinishing() || a.isDestroyed()) return;
        LinearLayout body = sshBody(a);
        sshText(a, body, "Escolha onde procurar, organizar ou importar seus arquivos.");
        AlertDialog dialog = pageBuilder(a).setTitle("Meus arquivos")
            .setView(fileRootsScroll(body,a)).setNegativeButton("Voltar", (d,w) -> show(a,client)).setOnCancelListener(d -> show(a,client)).create();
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
        showPage(a, dialog);
    }

    private static void showFiles(TermuxActivity a, TermuxTerminalSessionActivityClient client,
                                  String label, File root, File current) {
        if (a.isFinishing() || a.isDestroyed()) return;
        LinearLayout body = sshBody(a);
        ScrollView scroll = new ScrollView(pageContext(a)); scroll.addView(body);
        AlertDialog dialog = pageBuilder(a).setTitle(label).setView(scroll)
            .setNegativeButton("Locais", (d,w) -> showFileRoots(a,client)).setOnCancelListener(d -> showFileRoots(a,client)).create();
        sshText(a, body, current.getPath());
        Button up = updateButton(a, body, "↑ Pasta anterior");
        up.setEnabled(!current.equals(root));
        up.setOnClickListener(v -> { dialog.dismiss(); showFiles(a,client,label,root,current.getParentFile()); });
        EditText search = new EditText(pageContext(a)); search.setSingleLine(true); search.setHint("Pesquisar nesta pasta");
        body.addView(search); search.setEnabled(false);
        TextView status = new TextView(pageContext(a)); body.addView(status);
        ProgressBar progress = new ProgressBar(a); body.addView(progress);
        LinearLayout results = new LinearLayout(pageContext(a)); results.setOrientation(LinearLayout.VERTICAL); body.addView(results);
        LinearLayout pages = new LinearLayout(pageContext(a)); pages.setOrientation(LinearLayout.HORIZONTAL); body.addView(pages);
        Button prev = new Button(pageContext(a)); prev.setText("Anterior"); styleButton(a,prev); pages.addView(prev,new LinearLayout.LayoutParams(0,-2,1));
        Button next = new Button(pageContext(a)); next.setText("Próxima"); styleButton(a,next); pages.addView(next,new LinearLayout.LayoutParams(0,-2,1));
        prev.setEnabled(false); next.setEnabled(false);
        pages.setVisibility(android.view.View.GONE);
        Button refresh = updateButton(a, body, "Atualizar lista"); refresh.setEnabled(false);
        refresh.setOnClickListener(v -> { dialog.dismiss(); showFiles(a,client,label,root,current); });
        String version = managerVersion(a);
        boolean direct = UaiUpdateMetadata.validVersion(version) && UaiUpdateMetadata.compare(version,"1.0.155") >= 0;
        Button manage = updateButton(a, body, direct ? "Mais operações no terminal" : "Explorador completo no terminal");
        manage.setEnabled(false);
        manage.setOnClickListener(v -> { if (direct ? open(a,client,"arquivospasta",current.getPath()) : open(a,client,"arquivos")) dialog.dismiss(); });
        List<UaiFileBrowser.Entry> entries = new ArrayList<>(); int[] page = {0}; boolean[] limited = {false};
        java.util.LinkedHashSet<File> selected=new java.util.LinkedHashSet<>();
        File home=new File(a.getFilesDir(),"home");
        Runnable reload=()->{ if(dialog.isShowing()) { dialog.dismiss(); showFiles(a,client,label,root,current); } };
        boolean nativeOps=android.os.Build.VERSION.SDK_INT>=26;
        Button create=updateButton(a,body,"Nova pasta"); create.setEnabled(false);
        Button importButton=updateButton(a,body,"Importar ZIP de Downloads"); importButton.setEnabled(false);
        Button actions=updateButton(a,body,"Selecionados: 0"); actions.setEnabled(false);
        Button paste=updateButton(a,body,clipboardFiles.isEmpty()?"Colar (nenhum item)":"Colar "+clipboardFiles.size()+" item(ns)" ); paste.setEnabled(false);
        Button clear=updateButton(a,body,"Limpar itens para colar"); clear.setEnabled(!clipboardFiles.isEmpty());
        clear.setVisibility(clipboardFiles.isEmpty()?android.view.View.GONE:android.view.View.VISIBLE);
        paste.setVisibility(clipboardFiles.isEmpty()?android.view.View.GONE:android.view.View.VISIBLE);
        actions.setVisibility(android.view.View.GONE);
        clear.setOnClickListener(v->{clipboardFiles.clear(); clipboardRoot=null; paste.setText("Colar (nenhum item)"); paste.setEnabled(false); clear.setEnabled(false); clear.setVisibility(android.view.View.GONE); paste.setVisibility(android.view.View.GONE);});
        Runnable selectionChanged=()->{actions.setText("Ações • "+selected.size()+" selecionado(s)");actions.setEnabled(nativeOps&&!selected.isEmpty()); actions.setVisibility(selected.isEmpty()?android.view.View.GONE:android.view.View.VISIBLE);};
        create.setOnClickListener(v->fileName(a,"Nova pasta","",n->fileWork(a,dialog,()->UaiFileOperations.mkdir(root,current,n,home),null,reload)));
        importButton.setOnClickListener(v->importZip(a,dialog,home,root,current,reload));
        paste.setOnClickListener(v->{
            final List<File> files=new ArrayList<>(clipboardFiles); final File source=clipboardRoot; final boolean move=clipboardMove;
            if(source==null||files.isEmpty()) return;
            fileConfirm(a,move?"Mover itens?":"Copiar itens?",files.size()+" item(ns) para esta pasta. Não substitui arquivos existentes. Pastas incluem conteúdo oculto.",()->
                fileWork(a,dialog,()->UaiFileOperations.transfer(source,files,root,current,home,move),()->{clipboardFiles.clear();clipboardRoot=null;},reload));
        });
        actions.setOnClickListener(v->{
            final List<File> files=new ArrayList<>(selected); if(files.isEmpty()) return;
            final File single=files.get(0);
            List<String> options=new ArrayList<>(java.util.Arrays.asList("Copiar","Mover","Excluir","Limpar seleção"));
            if(files.size()==1) { options.add("Renomear"); if(single.isFile()) {options.add("Compartilhar"); if(single.getName().toLowerCase(Locale.ROOT).endsWith(".zip")) options.add("Extrair ZIP");} }
            new AlertDialog.Builder(a).setTitle(files.size()+" item(ns)").setItems(options.toArray(new String[0]),(d,w)->{
                String op=options.get(w);
                switch(op) {
                    case "Copiar": case "Mover": clipboardFiles=files; clipboardRoot=root; clipboardMove=op.equals("Mover"); paste.setText("Colar "+files.size()+" item(ns)"); paste.setEnabled(true); clear.setEnabled(true); clear.setVisibility(android.view.View.VISIBLE); paste.setVisibility(android.view.View.VISIBLE); message(a,"Destino","Navegue até a pasta desejada e toque em Colar."); break;
                    case "Limpar seleção": selected.clear(); reload.run(); break;
                    case "Excluir": fileConfirm(a,"Excluir definitivamente?",files.size()+" item(ns), incluindo todo o conteúdo das pastas e arquivos ocultos internos. Não há lixeira.",()->fileWork(a,dialog,()->UaiFileOperations.delete(root,files,home),null,reload)); break;
                    case "Renomear": fileName(a,"Renomear",single.getName(),n->fileWork(a,dialog,()->UaiFileOperations.rename(root,single,n,home),null,reload)); break;
                    case "Extrair ZIP": fileName(a,"Extrair em nova pasta",single.getName().substring(0,single.getName().length()-4),n->fileWork(a,dialog,()->UaiFileOperations.extract(root,single,root,current,home,n),null,reload)); break;
                    case "Compartilhar": final File[] shared={null}; fileWork(a,dialog,()->shared[0]=UaiFileOperations.share(root,single,home,new File(a.getCacheDir(),"uai-shares")),()->{
                        try { android.net.Uri uri=androidx.core.content.FileProvider.getUriForFile(a,a.getPackageName()+".uai.apk",shared[0]);
                            android.content.Intent intent=new android.content.Intent(android.content.Intent.ACTION_SEND); intent.setType("application/octet-stream"); intent.putExtra(android.content.Intent.EXTRA_STREAM,uri); intent.setClipData(android.content.ClipData.newRawUri("Arquivo",uri)); intent.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION); a.startActivity(android.content.Intent.createChooser(intent,"Compartilhar arquivo"));
                        } catch(Exception e) { message(a,"Compartilhar","Não foi possível abrir o compartilhamento."); }
                    },null); break;
                }
            }).setNegativeButton("Cancelar",null).show();
        });
        Runnable render = () -> {
            String q = search.getText().toString().trim().toLowerCase(Locale.ROOT);
            List<UaiFileBrowser.Entry> filtered = new ArrayList<>();
            for (UaiFileBrowser.Entry entry : entries) if (entry.file.getName().toLowerCase(Locale.ROOT).contains(q)) filtered.add(entry);
            int last = Math.max(0,(filtered.size()-1)/10); page[0] = Math.max(0,Math.min(page[0],last));
            status.setText(filtered.size()+" item(ns) • página "+(page[0]+1)+"/"+(last+1)+(limited[0]?" • primeiros 1000 itens":"")+(filtered.isEmpty()?" • nenhum resultado":""));
            results.removeAllViews();
            for (int i=page[0]*10; i<Math.min(filtered.size(),page[0]*10+10); i++) {
                UaiFileBrowser.Entry entry = filtered.get(i);
                LinearLayout line=new LinearLayout(pageContext(a)); line.setOrientation(LinearLayout.HORIZONTAL); results.addView(line);
                android.widget.CheckBox check=new android.widget.CheckBox(pageContext(a)); check.setContentDescription("Selecionar "+entry.file.getName()); check.setEnabled(nativeOps); check.setChecked(selected.contains(entry.file)); line.addView(check);
                check.setOnCheckedChangeListener((button,checked)->{if(checked)selected.add(entry.file);else selected.remove(entry.file);selectionChanged.run();});
                Button b=new Button(pageContext(a)); styleButton(a,b); b.setText(entry.file.getName());
                b.setCompoundDrawablesWithIntrinsicBounds(entry.folder ? android.R.drawable.ic_menu_agenda : android.R.drawable.ic_menu_save,0,0,0);
                b.setContentDescription((entry.folder?"Pasta: ":"Arquivo: ")+entry.file.getName());
                b.setCompoundDrawablePadding(dp(a,8)); b.setCompoundDrawableTintList(android.content.res.ColorStateList.valueOf(accent(a))); line.addView(b,new LinearLayout.LayoutParams(0,-2,1));
                b.setOnClickListener(v -> {
                    if (entry.folder) { dialog.dismiss(); showFiles(a,client,label,root,entry.file); }
                    else {
                        String date = entry.modified <= 0 ? "não disponível" : java.text.DateFormat.getDateTimeInstance().format(new java.util.Date(entry.modified));
                        message(a, "Detalhes do arquivo",entry.file.getName()+"\nTamanho: "+android.text.format.Formatter.formatFileSize(a,entry.size)+"\nModificado: "+date+"\nLocal: "+entry.file.getPath());
                    }
                });
            }
            prev.setEnabled(page[0]>0); next.setEnabled(page[0]<last);
            pages.setVisibility(last>0 ? android.view.View.VISIBLE : android.view.View.GONE);
        };
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s,int start,int count,int after) {}
            public void onTextChanged(CharSequence s,int start,int before,int count) { page[0]=0; render.run(); }
            public void afterTextChanged(Editable e) {}
        });
        prev.setOnClickListener(v -> {page[0]--;render.run();}); next.setOnClickListener(v -> {page[0]++;render.run();});
        sshText(a,body,"Marque caixas para selecionar vários itens. O conteúdo oculto dentro de pastas selecionadas é incluído. Links simbólicos e áreas internas do Manager são protegidos.");
        showPage(a, dialog); status.setText("Carregando arquivos…");
        new Thread(() -> {
            UaiFileBrowser.Listing listing = null;
            try { listing = android.os.Build.VERSION.SDK_INT >= 26 ? UaiFileBrowser.list(root,current) : UaiFileBrowser.listLegacy(root,current); } catch (Exception ignored) {}
            final UaiFileBrowser.Listing data = listing;
            a.runOnUiThread(() -> {
                if (a.isFinishing() || a.isDestroyed() || !dialog.isShowing()) return;
                progress.setVisibility(android.view.View.GONE); refresh.setEnabled(true);
                if (data == null) { status.setText("Pasta indisponível. Volte ou tente novamente."); return; }
                entries.addAll(data.entries); limited[0]=data.limited; search.setEnabled(true); manage.setEnabled(true); create.setEnabled(nativeOps); importButton.setEnabled(nativeOps); paste.setEnabled(nativeOps&&!clipboardFiles.isEmpty()); render.run();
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
        ScrollView scroll = new ScrollView(pageContext(a)); scroll.addView(body);
        AlertDialog dialog = pageBuilder(a).setTitle("Meus projetos")
            .setView(scroll).setNegativeButton("Voltar", (d,w) -> show(a,client)).setOnCancelListener(d -> show(a,client)).create();
        TextView status = new TextView(pageContext(a)); body.addView(status);
        EditText search = new EditText(pageContext(a)); search.setSingleLine(true); search.setHint("Pesquisar pelo nome ou pasta");
        body.addView(search); search.setEnabled(false);
        LinearLayout results = new LinearLayout(pageContext(a)); results.setOrientation(LinearLayout.VERTICAL); body.addView(results);
        LinearLayout pages = new LinearLayout(pageContext(a)); pages.setOrientation(LinearLayout.HORIZONTAL); body.addView(pages);
        Button prev = new Button(pageContext(a)); prev.setText("Anterior"); styleButton(a,prev); pages.addView(prev, new LinearLayout.LayoutParams(0, -2, 1));
        Button next = new Button(pageContext(a)); next.setText("Próxima"); styleButton(a,next); pages.addView(next, new LinearLayout.LayoutParams(0, -2, 1));
        prev.setEnabled(false); next.setEnabled(false);
        pages.setVisibility(android.view.View.GONE);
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
            pages.setVisibility(last>0 ? android.view.View.VISIBLE : android.view.View.GONE);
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
            results.removeAllViews(); pages.setVisibility(android.view.View.GONE); status.setText("Procurando projetos neste celular…");
            new Thread(() -> {
                List<ProjectEntry> found = null;
                try { found = readProjects(a); } catch (Exception ignored) {}
                final List<ProjectEntry> loaded = found;
                a.runOnUiThread(() -> {
                    if (a.isFinishing() || a.isDestroyed() || !dialog.isShowing()) return;
                    refresh.setEnabled(true); projects.clear(); page[0]=0;
                    if (loaded == null) { status.setText("Não foi possível consultar os projetos. Tente atualizar a lista; se houver atualização pendente, conclua-a no terminal."); return; }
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
        showPage(a, dialog);
        if (direct) load.run(); else { refresh.setEnabled(false); status.setText("Atualize o Manager para listar projetos aqui. Use o menu tradicional por enquanto."); }
    }

    /** Service-specific shortcuts, with a safe fallback for older Managers. */
    private static void showServer(TermuxActivity a, TermuxTerminalSessionActivityClient client, String service) {
        if (a.isFinishing() || a.isDestroyed()) return;
        if (!"iguatama".equals(service) && !"alsistemas".equals(service)) return;
        boolean site = "iguatama".equals(service);
        String installed = managerVersion(a);
        boolean direct = UaiUpdateMetadata.validVersion(installed) && UaiUpdateMetadata.compare(installed, "1.0.152") >= 0;
        LinearLayout body = new LinearLayout(pageContext(a));
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(a,16), dp(a,8), dp(a,16), dp(a,12));
        TextView intro = new TextView(pageContext(a));
        intro.setText("Servidor AWS • SSH compartilhado\nConexão: ainda não testada. Nenhuma conexão é iniciada nesta tela.");
        intro.setPadding(0,0,0,dp(a,12));
        body.addView(intro);
        ScrollView scroll = new ScrollView(pageContext(a)); scroll.addView(body);
        AlertDialog dialog = pageBuilder(a).setTitle(site ? "Iguatama Online" : "AL Sistemas")
            .setView(scroll).setNegativeButton("Voltar", (d,w) -> show(a,client)).setOnCancelListener(d -> show(a,client)).create();
        serverButton(a, client, body, dialog, "Verificar funcionamento", direct ? (site ? "iguatamaverificar" : "alverificar") : service);
        serverButton(a, client, body, dialog, site ? "Atualizar site" : "Atualizar AL Sistemas por ZIP", direct ? (site ? "iguatamaatualizar" : "alatualizar") : service);
        if (UaiUpdateMetadata.validVersion(installed) && UaiUpdateMetadata.compare(installed, "1.0.159") >= 0) {
            Button test = updateButton(a, body, "Testar acesso SSH (gráfico)");
            test.setOnClickListener(v -> { dialog.dismiss(); UaiSshNative.test(a, () -> showServer(a,client,service)); });
        } else serverButton(a, client, body, dialog, "Testar acesso SSH", direct ? "servidortestar" : "ssh");
        Button ssh = updateButton(a, body, "Configurar acesso neste celular / autorizar outro");
        ssh.setOnClickListener(v -> { dialog.dismiss(); showSsh(a, client, () -> showServer(a, client, service)); });
        serverButton(a, client, body, dialog, "Abrir terminal do servidor", direct ? "servidorterminal" : service);
        serverButton(a, client, body, dialog, "Opções avançadas", service);
        TextView note = new TextView(pageContext(a));
        note.setText(direct ? "As ferramentas abrem no terminal. Atualizações mantêm a seleção do pacote e as confirmações existentes." : "Manager anterior: as ações abrem o menu correspondente. Atualize o Manager para acessar os atalhos diretos.");
        note.setPadding(0,dp(a,8),0,0); body.addView(note);
        showPage(a, dialog);
    }

    private static void serverButton(TermuxActivity a, TermuxTerminalSessionActivityClient client,
                                     LinearLayout body, AlertDialog dialog, String label, String route) {
        Button b = updateButton(a, body, label);
        b.setOnClickListener(v -> { if (open(a, client, route)) dialog.dismiss(); });
    }

    /** Native SSH for compatible Manager versions, previous graphical guide as fallback. */
    private static void showSsh(TermuxActivity a, TermuxTerminalSessionActivityClient client, Runnable back) {
        if (a.isFinishing() || a.isDestroyed()) return;
        String installed = managerVersion(a);
        if (UaiUpdateMetadata.validVersion(installed) && UaiUpdateMetadata.compare(installed, "1.0.159") >= 0) {
            UaiSshNative.show(a, back, () -> { if (!open(a, client, "ssh")) showSsh(a, client, back); });
            return;
        }
        boolean direct = UaiUpdateMetadata.validVersion(installed) && UaiUpdateMetadata.compare(installed, "1.0.153") >= 0;
        LinearLayout body = sshBody(a);
        sshText(a, body, "Iguatama Online e AL Sistemas usam o mesmo acesso. Escolha sua situação. Nenhuma conexão é iniciada ao abrir esta tela.");
        ScrollView scroll = new ScrollView(pageContext(a)); scroll.addView(body);
        AlertDialog dialog = pageBuilder(a).setTitle("Acesso ao servidor")
            .setView(scroll).setNegativeButton("Voltar", (d,w) -> back.run()).setOnCancelListener(d -> back.run()).create();
        Button fresh = updateButton(a, body, "Este é meu celular novo");
        fresh.setOnClickListener(v -> { dialog.dismiss(); showSshSteps(a, client, direct, true, () -> showSsh(a, client, back)); });
        Button old = updateButton(a, body, "Este celular já tem acesso");
        old.setOnClickListener(v -> { dialog.dismiss(); showSshSteps(a, client, direct, false, () -> showSsh(a, client, back)); });
        sshAction(a, client, body, dialog, "Testar meu acesso", direct, "sshdiagnose");
        Button recover = updateButton(a, body, "Perdi o celular antigo / não consigo entrar");
        recover.setOnClickListener(v -> { dialog.dismiss(); showSshRecovery(a, client, direct, () -> showSsh(a, client, back)); });
        sshAction(a, client, body, dialog, "Configuração avançada", direct, "sshadvanced");
        if (!direct) sshText(a, body, "Manager antigo: os botões de ação abrem a central SSH tradicional. Atualize o Manager para executar cada etapa diretamente.");
        showPage(a, dialog);
    }

    private static LinearLayout sshBody(TermuxActivity a) {
        LinearLayout body = new LinearLayout(pageContext(a));
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(a,16), dp(a,8), dp(a,16), dp(a,12));
        return body;
    }

    private static void sshText(TermuxActivity a, LinearLayout body, String text) {
        TextView t = new TextView(pageContext(a));
        t.setText(text);
        t.setPadding(0,dp(a,8),0,dp(a,8));
        body.addView(t);
    }

    private static void showSshSteps(TermuxActivity a, TermuxTerminalSessionActivityClient client,
                                     boolean direct, boolean fresh, Runnable back) {
        if (a.isFinishing() || a.isDestroyed()) return;
        LinearLayout body = sshBody(a);
        ScrollView scroll = new ScrollView(pageContext(a)); scroll.addView(body);
        AlertDialog dialog = pageBuilder(a).setTitle(fresh ? "Configurar celular novo" : "Autorizar outro celular")
            .setView(scroll).setNegativeButton("Voltar", (d,w) -> back.run()).setOnCancelListener(d -> back.run()).create();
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
        showPage(a, dialog);
    }

    private static void showSshRecovery(TermuxActivity a, TermuxTerminalSessionActivityClient client,
                                         boolean direct, Runnable back) {
        if (a.isFinishing() || a.isDestroyed()) return;
        LinearLayout body = sshBody(a);
        sshText(a, body, "Se o aparelho antigo não estiver disponível, você precisa de uma chave ainda autorizada ou recuperar acesso pela sua conta AWS. O Manager não libera acesso sozinho.");
        ScrollView scroll = new ScrollView(pageContext(a)); scroll.addView(body);
        AlertDialog dialog = pageBuilder(a).setTitle("Recuperar acesso")
            .setView(scroll).setNegativeButton("Voltar", (d,w) -> back.run()).setOnCancelListener(d -> back.run()).create();
        sshAction(a, client, body, dialog, "Testar e explicar o erro", direct, "sshdiagnose");
        sshAction(a, client, body, dialog, "Já tenho uma chave neste celular", direct, "sshreuse");
        sshAction(a, client, body, dialog, "Corrigir permissões locais", direct, "sshrepair");
        sshAction(a, client, body, dialog, "Não tenho outra chave: ajuda pela AWS", direct, "sshrecover");
        sshText(a, body, "Nunca ignore um alerta de identidade do servidor. Nenhuma chave será apagada automaticamente.");
        showPage(a, dialog);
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
        Button b = new Button(pageContext(a));
        b.setText(label);
        styleButton(a,b);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1,-2);
        lp.setMargins(0,dp(a,3),0,dp(a,3));
        body.addView(b,lp);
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
        final boolean nativeManager = UaiUpdateMetadata.validVersion(installedManager) && UaiUpdateMetadata.compare(installedManager, "1.0.158") >= 0;
        final UaiUpdateMetadata[] selected = {null};
        LinearLayout body = new LinearLayout(pageContext(a));
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(a,16), dp(a,8), dp(a,16), dp(a,12));
        TextView installed = new TextView(pageContext(a));
        installed.setText("Aplicativo instalado: " + (installedApp < 0 ? "não identificado" : "alpha." + installedApp) +
            "\nManager instalado: " + (installedManager == null ? "não identificado" : installedManager));
        body.addView(installed);
        TextView status = new TextView(pageContext(a));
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
        TextView note = new TextView(pageContext(a));
        note.setText("Baixe com progresso, pausa e verificação SHA-256. O Android confirma a instalação do APK; o Manager usa seu instalador com backup. Nunca desinstale para atualizar.");
        body.addView(note);
        ScrollView scroll = new ScrollView(pageContext(a)); scroll.addView(body);
        AlertDialog dialog = pageBuilder(a).setTitle("Central de atualizações")
            .setView(scroll).setNegativeButton("Voltar", (d,w) -> show(a,client)).setOnCancelListener(d -> show(a,client)).create();
        check.setOnClickListener(v -> {
            selected[0] = null;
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
                    selected[0] = release;
                    apk.setEnabled(appNew); manager.setEnabled(managerNew);
                });
            }, "uai-release-check").start();
        });
        apk.setOnClickListener(v -> { if (selected[0] != null) showDownload(a,client,dialog,selected[0],true); });
        manager.setOnClickListener(v -> {
            if (nativeManager && selected[0] != null) showDownload(a,client,dialog,selected[0],false);
            else if (open(a, client, direct ? "atualizarmanager" : "atualizacoes")) dialog.dismiss();
        });
        Button classic = updateButton(a,body,"Atualizar aplicativo pelo terminal");
        classic.setOnClickListener(v -> { if (open(a, client, direct ? "atualizarapp" : "atualizacoes")) dialog.dismiss(); });
        other.setOnClickListener(v -> { if (open(a, client, direct ? "atualizacoesextras" : "atualizacoes")) dialog.dismiss(); });
        showPage(a, dialog);
    }

    private static final java.util.concurrent.atomic.AtomicBoolean DOWNLOADING = new java.util.concurrent.atomic.AtomicBoolean();

    private static String size(long n) {
        return n >= 1048576 ? String.format(Locale.US,"%.1f MB",n/1048576.0) : String.format(Locale.US,"%.1f KB",n/1024.0);
    }

    private static void showDownload(TermuxActivity a, TermuxTerminalSessionActivityClient client,
                                     AlertDialog parent, UaiUpdateMetadata release, boolean apk) {
        LinearLayout body = new LinearLayout(pageContext(a)); body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(a,16),dp(a,8),dp(a,16),dp(a,12));
        TextView status = homeText(a,release.filename(apk)+"\nToque em Baixar para começar.",15,false); body.addView(status);
        ProgressBar bar = new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);
        bar.setMax(1000); body.addView(bar,new LinearLayout.LayoutParams(-1,-2));
        Button start = updateButton(a,body,"Baixar / retomar");
        Button cancel = updateButton(a,body,"Cancelar download"); cancel.setEnabled(false);
        Button install = updateButton(a,body,apk?"Instalar atualização":"Continuar instalação do Manager"); install.setEnabled(false);
        final UaiReleaseDownload[] task = {null}; final File[] ready = {null};
        ScrollView downloadScroll = new ScrollView(pageContext(a)); downloadScroll.addView(body);
        AlertDialog dialog = pageBuilder(a).setTitle(apk?"Download do aplicativo":"Download do Manager")
            .setView(downloadScroll).setNegativeButton("Fechar",null).create();
        dialog.setOnDismissListener(d -> { if(task[0]!=null) task[0].cancel(); });
        cancel.setOnClickListener(v -> {
            if(task[0]!=null) { task[0].cancel(); cancel.setEnabled(false); status.setText("Cancelando… a parte baixada será mantida."); }
        });
        start.setOnClickListener(v -> {
            if(!DOWNLOADING.compareAndSet(false,true)) { status.setText("Há um download finalizando. Tente novamente."); return; }
            UaiReleaseDownload job = new UaiReleaseDownload(); task[0]=job; ready[0]=null;
            start.setEnabled(false); install.setEnabled(false); cancel.setEnabled(true); bar.setIndeterminate(true);
            status.setText("Conectando ao GitHub…");
            new Thread(() -> {
                File result=null; String failure=null;
                try {
                    File target=UaiReleaseDownload.target(new File(a.getFilesDir(),"uai-downloads"),release,apk);
                    result=job.download(release.asset(apk),target,apk?release.apkSha:release.zipSha,(done,total,speed,verifying) ->
                        a.runOnUiThread(() -> {
                            if(!dialog.isShowing() || a.isDestroyed() || !cancel.isEnabled()) return;
                            bar.setIndeterminate(verifying || total<=0);
                            if(total>0 && !verifying) bar.setProgress((int)(done*1000/total));
                            status.setText(verifying ? "Verificando SHA-256…" : size(done)+(total>0?" de "+size(total):"")+"\n"+(speed>0?size(speed)+"/s":"Calculando velocidade…"));
                        }));
                    if(apk) verifyApk(a,result,release.build);
                    job.check();
                } catch(Exception e) { failure=e.getMessage(); if(failure==null) failure="Falha no download ou na verificação."; result=null; }
                finally { DOWNLOADING.set(false); }
                final File file=result; final String error=failure;
                a.runOnUiThread(() -> {
                    if(!dialog.isShowing() || a.isDestroyed()) return;
                    task[0]=null; ready[0]=file; bar.setIndeterminate(false); cancel.setEnabled(false); start.setEnabled(true);
                    if(file!=null) { bar.setProgress(1000); status.setText("Arquivo verificado: "+size(file.length())+".\nPronto para instalar."); install.setEnabled(true); }
                    else status.setText(error+"\nToque em Baixar / retomar para tentar novamente.");
                });
            },"uai-release-download").start();
        });
        install.setOnClickListener(v -> {
            if(ready[0]==null) return;
            if (nativeBusy() || new File(a.getFilesDir(), "home/Painel/.manager.lock").exists()) {
                status.setText("Conclua a operação em andamento antes de instalar a atualização."); return;
            }
            if(apk) {
                try {
                    if(android.os.Build.VERSION.SDK_INT>=26 && !a.getPackageManager().canRequestPackageInstalls()) {
                        status.setText("Autorize a instalação por esta fonte e volte para tocar em Instalar atualização.");
                        a.startActivity(new android.content.Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                            android.net.Uri.parse("package:"+a.getPackageName()))); return;
                    }
                    android.net.Uri uri=androidx.core.content.FileProvider.getUriForFile(a,a.getPackageName()+".uai.apk",ready[0]);
                    android.content.Intent intent=new android.content.Intent(android.content.Intent.ACTION_VIEW);
                    intent.setDataAndType(uri,"application/vnd.android.package-archive");
                    intent.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    a.startActivity(intent);
                } catch(Exception e) { status.setText("Não foi possível abrir o instalador. Use a opção pelo terminal. Nunca desinstale."); }
            } else if(open(a,client,"atualizarmanagerzip",release.manager+":"+release.zipSha)) { dialog.dismiss(); parent.dismiss(); }
        });
        showPage(a, dialog);
    }

    @SuppressWarnings("deprecation")
    private static void verifyApk(TermuxActivity a, File file, int build) throws java.io.IOException {
        android.content.pm.PackageManager pm=a.getPackageManager();
        try {
            android.content.pm.PackageInfo candidate=pm.getPackageArchiveInfo(file.getAbsolutePath(),android.content.pm.PackageManager.GET_SIGNATURES);
            android.content.pm.PackageInfo installed=pm.getPackageInfo(a.getPackageName(),android.content.pm.PackageManager.GET_SIGNATURES);
            if(candidate==null || !a.getPackageName().equals(candidate.packageName) || candidate.versionCode!=118000+build || candidate.versionCode<=installed.versionCode ||
                candidate.signatures==null || installed.signatures==null || candidate.signatures.length==0 || installed.signatures.length==0 ||
                !new java.util.HashSet<>(java.util.Arrays.asList(candidate.signatures)).equals(new java.util.HashSet<>(java.util.Arrays.asList(installed.signatures))))
                throw new java.io.IOException("APK incompatível com a versão ou assinatura instalada. Não desinstale.");
        } catch(android.content.pm.PackageManager.NameNotFoundException e) { throw new java.io.IOException("Não foi possível validar a assinatura instalada.",e); }
    }

    private static boolean open(TermuxActivity activity, TermuxTerminalSessionActivityClient client, String route) {
        return open(activity, client, route, null);
    }

    private static boolean open(TermuxActivity activity, TermuxTerminalSessionActivityClient client, String route, String project) {
        if (FILE_BUSY.get()) { message(activity,"Operação em andamento","Aguarde a conclusão antes de abrir o Manager."); return false; }
        if (project != null && !"projetoabrir".equals(route) && !"arquivospasta".equals(route) && !"atualizarmanagerzip".equals(route)) return false;
        if ("atualizarmanagerzip".equals(route) && (project == null || !project.matches("[0-9]{1,5}\\.[0-9]{1,5}\\.[0-9]{1,5}:[a-f0-9]{64}"))) return false;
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
        if (activity.getSharedPreferences(HOME_PREFS,0).getBoolean("return_home",true))
            returnSession = new java.lang.ref.WeakReference<>(session.getTerminalSession());
        return true;
    }

    /** Called by the pinned upstream session-finished callback before its normal removal. */
    public static void onRouteFinished(TermuxActivity a, TermuxTerminalSessionActivityClient client,
                                       com.termux.terminal.TerminalSession session) {
        if (returnSession.get() != session) return;
        returnSession.clear();
        if (session.getExitStatus() != 0 || a.isFinishing() || a.isDestroyed() || !a.isVisible()
            || !a.hasWindowFocus() || a.getCurrentSession() != session
            || !a.getSharedPreferences(HOME_PREFS,0).getBoolean("return_home",true)) return;
        // Let Termux finish its normal session cleanup. Do not remove, kill or switch sessions ourselves.
        new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
            if (a.isFinishing() || a.isDestroyed() || !a.isVisible() || !a.hasWindowFocus()
                || a.getTermuxService() == null || a.getTermuxService().getTermuxSessionsSize() == 0
                || nativeBusy() || new File(a.getFilesDir(),"home/Painel/.manager.lock").exists()) return;
            show(a,client);
        });
    }

    public static void showOnLauncher(TermuxActivity a, TermuxTerminalSessionActivityClient client) {
        if (a.isVisible() && a.getSharedPreferences(HOME_PREFS,0).getBoolean(START_HOME,true))
            show(a,client);
    }

    private static void message(TermuxActivity activity, String title, String detail) {
        new AlertDialog.Builder(activity).setTitle(title).setMessage(detail)
            .setPositiveButton("Entendi", null).show();
    }
}
