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
                if (open(activity, client, action[2])) dialog.dismiss();
            });
        }
        dialog.show();
    }

    private static boolean open(TermuxActivity activity, TermuxTerminalSessionActivityClient client, String route) {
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
            new String[] {script.getAbsolutePath(), "--painel", route}, null,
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
