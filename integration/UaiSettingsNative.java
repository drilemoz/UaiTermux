package com.termux.app;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.text.InputType;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/** Edits the existing Manager config through a locked, revision-checked bridge. */
final class UaiSettingsNative {
    private UaiSettingsNative() {}
    private static final AtomicBoolean BUSY = UaiManagerPanel.NATIVE_BUSY;
    private static final String[][][] GROUPS = {
        {{"CORES_ATIVADAS","Cores no terminal","bool"},{"MENU_COMPACTO","Menus compactos","bool"},{"DESCRICOES_ATIVADAS","Descrições no menu","bool"},{"ICONES_ATIVADOS","Ícones no menu","bool"}},
        {{"EXCLUSOES_PADRAO","Excluir da cópia (separe por espaços)","text"},{"DESTINO_IMPORTACAO_PADRAO","Destino padrão","choice","perguntar","painel","projetos"},{"CONFLITO_PADRAO","Quando já existir um arquivo","choice","perguntar","substituir","pular","renomear"},{"CONFIRMAR_COPIA","Confirmar antes de copiar","bool"},{"LIMPAR_TEMPORARIOS_AUTO","Limpar temporários automaticamente","bool"}},
        {{"ABRIR_NAVEGADOR_AUTO","Abrir navegador ao executar","bool"},{"CONFIRMAR_EXECUCAO","Confirmar execução","bool"},{"MOSTRAR_LOG_FALHA","Mostrar log em caso de falha","bool"},{"TEMPO_DETECTAR_PORTA","Espera pela porta (5–120 s)","number","5","120"}},
        {{"DIAGNOSTICO_NA_ABERTURA","Diagnóstico ao iniciar Manager","bool"},{"LOG_MAX_MB","Limite de logs (1–100 MB)","number","1","100"},{"PAUSA_ERRO_SEGUNDOS","Pausa após erro (0–5 s)","number","0","5"},{"MODO_ECONOMICO","Modo econômico","bool"},{"AUTO_UPDATE_ENABLED","Consultar atualizações ao iniciar Manager","bool"}},
        {{"GITHUB_BRANCH_PADRAO","Branch padrão do GitHub","text"}}
    };
    private static final String[] TITLES = {"Aparência do Manager","Importação e caminhos","Execução de projetos","Comportamento e atualizações","GitHub"};
    private static boolean alive(TermuxActivity a){return !a.isFinishing()&&!a.isDestroyed();}
    private static int dp(Context a,int n){return Math.round(n*a.getResources().getDisplayMetrics().density);}
    private static LinearLayout body(TermuxActivity a){LinearLayout l=new LinearLayout(UaiManagerPanel.pageContext(a));l.setOrientation(LinearLayout.VERTICAL);l.setPadding(dp(a,16),dp(a,8),dp(a,16),dp(a,12));return l;}
    private static ScrollView scroll(TermuxActivity a,LinearLayout l){ScrollView s=new ScrollView(UaiManagerPanel.pageContext(a));s.addView(l);return s;}
    private static void text(TermuxActivity a,LinearLayout l,String s){TextView v=new TextView(UaiManagerPanel.pageContext(a));v.setText(s);v.setPadding(0,dp(a,8),0,dp(a,4));l.addView(v);}
    private static void button(TermuxActivity a,LinearLayout l,String s,Runnable r){Button b=new Button(UaiManagerPanel.pageContext(a));b.setText(s);b.setAllCaps(false);UaiManagerPanel.styleButton(a,b);l.addView(b);b.setOnClickListener(v->r.run());}
    private static Switch toggle(TermuxActivity a,LinearLayout l,String label,boolean value){Switch s=new Switch(UaiManagerPanel.pageContext(a));s.setText(label);s.setChecked(value);s.setMinHeight(dp(a,48));l.addView(s);return s;}
    private static void message(TermuxActivity a,String title,String detail,Runnable back){if(alive(a))new AlertDialog.Builder(a).setTitle(title).setMessage(detail).setPositiveButton("OK",(d,w)->back.run()).setOnCancelListener(d->back.run()).show();}
    static void appearance(TermuxActivity a,Runnable back){
        if(!alive(a))return;
        SharedPreferences p=a.getSharedPreferences("uai_native_home",0);LinearLayout l=body(a);
        Switch start=toggle(a,l,"Abrir início gráfico automaticamente",p.getBoolean("start_home",true));
        Switch autoReturn=toggle(a,l,"Voltar ao gráfico ao concluir",p.getBoolean("return_home",true));
        Switch icons=toggle(a,l,"Mostrar ícones nos cartões",p.getBoolean("home_icons",true));
        Switch desc=toggle(a,l,"Mostrar descrições nos cartões",p.getBoolean("home_descriptions",true));
        text(a,l,"A aparência será atualizada ao retornar ao início. O tema do terminal não será modificado.");
        AlertDialog screen=UaiManagerPanel.pageBuilder(a).setTitle("Início do aplicativo").setView(scroll(a,l)).setNegativeButton("Cancelar",(d,w)->back.run())
            .setPositiveButton("Salvar",(d,w)->{p.edit().putBoolean("return_home",autoReturn.isChecked()).putBoolean("start_home",start.isChecked()).putBoolean("home_icons",icons.isChecked()).putBoolean("home_descriptions",desc.isChecked()).apply();back.run();}).setOnCancelListener(d->back.run()).create();
        UaiManagerPanel.showPage(a,screen);
    }
    static void paths(TermuxActivity a,Runnable back){
        if(!alive(a))return;LinearLayout l=body(a);File home=new File(a.getFilesDir(),"home");
        text(a,l,"Painel: ~/Painel\nProjetos: ~/Painel/projetos\nBackups: ~/Painel/backups");
        text(a,l,"Esses caminhos são protegidos pelo Manager para preservar projetos e processos existentes. Escolha o destino padrão em Importação e caminhos.");
        File downloads=new File(home,"storage/downloads");text(a,l,"Atalho Downloads: "+(downloads.isDirectory()&&downloads.canRead()?"disponível":"não acessível; confira a permissão de armazenamento no Android"));
        AlertDialog screen=UaiManagerPanel.pageBuilder(a).setTitle("Pastas e caminhos").setView(scroll(a,l)).setPositiveButton("Voltar",(d,w)->back.run()).setOnCancelListener(d->back.run()).create();
        UaiManagerPanel.showPage(a,screen);
    }
    static void edit(TermuxActivity a,int group,Runnable back){
        if(group<0||group>=GROUPS.length)return;
        run(a,"read","",r->{if(r.exit!=0){message(a,"Não foi possível ler",r.error,back);return;}
            try{form(a,group,Snapshot.parse(r.output),back);}catch(IllegalArgumentException e){message(a,"Preferências indisponíveis","Resposta incompatível. Atualize o Manager ou use o menu clássico.",back);}},back);
    }
    private interface Value{String get();}
    private static void form(TermuxActivity a,int group,Snapshot snap,Runnable back){
        LinearLayout l=body(a); Map<String,Value> fields=new LinkedHashMap<>();
        for(String[] f:GROUPS[group]){
            String key=f[0], value=snap.values.get(key);if(value==null)throw new IllegalArgumentException();
            if(f[2].equals("bool")){Switch s=toggle(a,l,f[1],value.equals("true"));fields.put(key,()->Boolean.toString(s.isChecked()));}
            else if(f[2].equals("choice")){
                text(a,l,f[1]);Spinner s=new Spinner(UaiManagerPanel.pageContext(a));String[] choices=java.util.Arrays.copyOfRange(f,3,f.length);
                ArrayAdapter<String> adapter=new ArrayAdapter<>(a,android.R.layout.simple_spinner_item,choices);adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(adapter);
                int idx=java.util.Arrays.asList(choices).indexOf(value);if(idx<0)throw new IllegalArgumentException();s.setSelection(idx);s.setContentDescription(f[1]);l.addView(s);fields.put(key,()->String.valueOf(s.getSelectedItem()));
            }else{
                text(a,l,f[1]);EditText e=new EditText(UaiManagerPanel.pageContext(a));e.setSingleLine(true);e.setInputType(f[2].equals("number")?InputType.TYPE_CLASS_NUMBER:InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);e.setContentDescription(f[1]);e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(f[2].equals("number")?3:512)});e.setText(value);l.addView(e);fields.put(key,()->e.getText().toString());
            }
        }
        if(group==1)text(a,l,"Substituir pode sobrescrever arquivos durante importações futuras. Mantenha Perguntar e confirmar cópia se tiver dúvidas.");
        text(a,l,"As mudanças valem na próxima abertura do Manager. Cancelar descarta os ajustes desta tela.");
        AlertDialog d=UaiManagerPanel.pageBuilder(a).setTitle(TITLES[group]).setView(scroll(a,l)).setNegativeButton("Cancelar",(v,w)->back.run()).setPositiveButton("Salvar",null).setOnCancelListener(v->back.run()).create();
        d.setOnShowListener(v->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(w->{
            StringBuilder input=new StringBuilder(snap.revision).append('\n');boolean changed=false;
            for(String[] f:GROUPS[group]){String key=f[0],value=fields.get(key).get();if(value.equals(snap.values.get(key)))continue;
                if(!valid(f,value)){new AlertDialog.Builder(a).setTitle("Valor inválido").setMessage(f[1]).setPositiveButton("OK",null).show();return;}
                input.append(key).append('\t').append(value).append('\n');changed=true;
            }
            if(!changed){d.dismiss();back.run();return;}
            Runnable save=()->{d.dismiss();run(a,"write",input.toString(),r->message(a,r.exit==0&&r.output.trim().equals("UAI-SETTINGS-SAVED")?"Preferências salvas":"Não foi possível salvar",r.exit==0&&r.output.trim().equals("UAI-SETTINGS-SAVED")?"Ajustes aplicados. Nenhum projeto ou chave foi alterado.":r.error,back),back);};
            if(group==1&&(!fields.get("CONFIRMAR_COPIA").get().equals("true")||fields.get("CONFLITO_PADRAO").get().equals("substituir")))new AlertDialog.Builder(a).setTitle("Revisar proteção de arquivos").setMessage("Essas preferências podem permitir sobrescritas sem revisão em importações futuras.").setNegativeButton("Cancelar",null).setPositiveButton("Confirmar",(x,y)->save.run()).show();else save.run();
        }));UaiManagerPanel.showPage(a,d);
    }
    private static boolean valid(String[] f,String v){
        if(v.length()>512||v.matches("(?s).*[\\p{Cntrl}\"].*"))return false;
        if(f[2].equals("number")){if(!v.matches("0|[1-9][0-9]{0,2}"))return false;int n=Integer.parseInt(v);return n>=Integer.parseInt(f[3])&&n<=Integer.parseInt(f[4]);}
        if(f[0].equals("GITHUB_BRANCH_PADRAO"))return v.matches("[A-Za-z0-9._/-]{1,200}")&&!v.startsWith("-")&&!v.contains("..")&&!v.startsWith("/")&&!v.endsWith("/");
        return true;
    }
    private static final class Snapshot{
        final String revision;final Map<String,String> values=new LinkedHashMap<>();Snapshot(String r){revision=r;}
        static Snapshot parse(String s){String[] lines=s.split("\n");if(lines.length!=20||!lines[0].matches("UAI-SETTINGS1\\t(absent|[a-f0-9]{64})"))throw new IllegalArgumentException();Snapshot out=new Snapshot(lines[0].substring("UAI-SETTINGS1\t".length()));
            for(int i=1;i<lines.length;i++){int t=lines[i].indexOf('\t');if(t<1||out.values.put(lines[i].substring(0,t),lines[i].substring(t+1))!=null)throw new IllegalArgumentException();}return out;}
    }
    private static final class Result{final int exit;final String output,error;Result(int e,String o,String m){exit=e;output=o;error=m.isEmpty()?"Confira a instalação e tente novamente.":m;}}
    private interface Done{void accept(Result r);}
    private static void run(TermuxActivity a,String action,String input,Done done,Runnable back){
        if(!alive(a))return;if(!BUSY.compareAndSet(false,true)){message(a,"Configurações ocupadas","Termine a operação anterior.",back);return;}
        LinearLayout l=body(a);l.addView(new ProgressBar(a));text(a,l,"Processando preferências…");AlertDialog wait=new AlertDialog.Builder(a).setTitle("Configurações").setView(l).setCancelable(false).create();wait.show();
        new Thread(()->{Result result;try{result=invoke(a,action,input);}catch(Exception e){result=new Result(1,"","Não foi possível executar o Manager.");}finally{BUSY.set(false);}final Result r=result;a.runOnUiThread(()->{if(alive(a)){wait.dismiss();done.accept(r);}});},"uai-settings").start();
    }
    private static String read(InputStream stream)throws Exception{try(InputStream in=stream;ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1){int remain=32768-out.size();if(remain>0)out.write(b,0,Math.min(remain,n));}return new String(out.toByteArray(),StandardCharsets.UTF_8);}}
    private static Result invoke(TermuxActivity a,String action,String input)throws Exception{
        if(!action.matches("read|write")||input.length()>16384)throw new IllegalArgumentException();
        File files=a.getFilesDir(),home=new File(files,"home"),prefix=new File(files,"usr"),bin=new File(prefix,"bin");
        ProcessBuilder b=new ProcessBuilder(new File(bin,"timeout").getAbsolutePath(),"-k","5","20",new File(bin,"bash").getAbsolutePath(),new File(home,"scripts/manager/manager.sh").getAbsolutePath(),"--settings-nativo",action);
        b.directory(home);b.environment().remove("BASH_ENV");b.environment().remove("ENV");b.environment().put("HOME",home.getAbsolutePath());b.environment().put("PREFIX",prefix.getAbsolutePath());b.environment().put("PATH",bin.getAbsolutePath()+":/system/bin");b.environment().put("TMPDIR",new File(prefix,"tmp").getAbsolutePath());b.redirectErrorStream(false);
        Process p=b.start();try{String[] err={""};Thread drain=new Thread(()->{try{err[0]=read(p.getErrorStream());}catch(Exception ignored){}},"uai-settings-errors");drain.start();try(OutputStream os=p.getOutputStream()){os.write(input.getBytes(StandardCharsets.UTF_8));}String out=read(p.getInputStream());int exit=p.waitFor();drain.join();return new Result(exit,out,err[0]);}finally{p.destroy();}
    }
}
