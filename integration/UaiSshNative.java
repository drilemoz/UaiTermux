package com.termux.app;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.text.InputType;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;

/** SSH screens use the existing Bash implementation through fixed actions and stdin. */
final class UaiSshNative {
    private static final AtomicBoolean BUSY = UaiManagerPanel.NATIVE_BUSY;
    private UaiSshNative() {}
    private static boolean alive(TermuxActivity a) { return !a.isFinishing() && !a.isDestroyed(); }
    private static int dp(Context a, int n) { return Math.round(n * a.getResources().getDisplayMetrics().density); }
    private static LinearLayout body(TermuxActivity a) {
        LinearLayout l = new LinearLayout(UaiManagerPanel.pageContext(a)); l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(a,16),dp(a,8),dp(a,16),dp(a,12)); return l;
    }
    private static ScrollView scroll(TermuxActivity a, LinearLayout l) { ScrollView s = new ScrollView(UaiManagerPanel.pageContext(a)); s.addView(l); return s; }
    private static TextView text(TermuxActivity a, LinearLayout l, String value) {
        TextView t = new TextView(UaiManagerPanel.pageContext(a)); t.setText(value); t.setPadding(0,dp(a,8),0,dp(a,8)); l.addView(t); return t;
    }
    private static void button(TermuxActivity a, LinearLayout l, String label, Runnable action) {
        Button b = new Button(UaiManagerPanel.pageContext(a)); b.setAllCaps(false); b.setText(label); UaiManagerPanel.styleButton(a,b);
        l.addView(b,new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT));
        b.setOnClickListener(v -> action.run());
    }
    private static EditText field(TermuxActivity a, LinearLayout l, String hint, String value, int max) {
        text(a,l,hint); EditText e = new EditText(UaiManagerPanel.pageContext(a)); e.setSingleLine(true); e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(max)});
        e.setText(value); l.addView(e); return e;
    }
    private static void message(TermuxActivity a,String title,String value) {
        if (alive(a)) new AlertDialog.Builder(a).setTitle(title).setMessage(value).setPositiveButton("OK",null).show();
    }
    private static void confirm(TermuxActivity a, String title, String detail, Runnable yes) {
        if (alive(a)) new AlertDialog.Builder(a).setTitle(title).setMessage(detail).setNegativeButton("Cancelar",null)
            .setPositiveButton("Confirmar",(d,w)->yes.run()).show();
    }
    static void show(TermuxActivity a, Runnable back, Runnable classic) {
        if (!alive(a)) return;
        LinearLayout l = body(a); text(a,l,"Iguatama Online e AL Sistemas compartilham o acesso. Nenhuma conexão é iniciada ao abrir esta tela.");
        AlertDialog d = UaiManagerPanel.pageBuilder(a).setTitle("Acesso ao servidor").setView(scroll(a,l))
            .setNegativeButton("Voltar",(v,w)->back.run()).setOnCancelListener(v->back.run()).create();
        Runnable home = () -> show(a,back,classic);
        button(a,l,"Gerar pedido neste celular",()->confirm(a,"Preparar acesso","Será reutilizada a chave existente ou criada uma chave ED25519 sem senha, na área privada. Proteja o celular com bloqueio de tela. O acesso será testado.",()->{d.dismiss(); execute(a,"request","",home);}));
        button(a,l,"Autorizar outro celular",()->{d.dismiss(); run(a,"status","",r->{if (r.endpoint()==null) result(a,r,home); else authorize(a,r.endpoint(),home);},home);});
        button(a,l,"Recebi a autorização",()->{d.dismiss(); finish(a,home);});
        button(a,l,"Testar e diagnosticar acesso",()->{d.dismiss(); execute(a,"diagnose","",home);});
        button(a,l,"Servidor e chave existente",()->{d.dismiss(); run(a,"status","",r->configure(a,r,home),home);});
        button(a,l,"Corrigir permissões da chave",()->confirm(a,"Reparar permissões","Apenas a pasta SSH e a chave privada selecionada serão protegidas. Nenhuma chave será apagada.",()->{d.dismiss();execute(a,"repair","",home);}));
        button(a,l,"Instalar ferramenta SSH",()->confirm(a,"Instalar OpenSSH","Instala a ferramenta oficial pelo gerenciador de pacotes do Termux. Requer internet. Não feche o aplicativo durante a operação.",()->{d.dismiss();execute(a,"install","",home);}));
        button(a,l,"Perdi o celular antigo",()->message(a,"Recuperar acesso","Se tiver uma chave autorizada, restaure-a na área privada e selecione em Servidor e chave existente. Caso contrário, recupere o acesso pelo console oficial da AWS (EC2 Instance Connect ou Session Manager, se disponíveis). O aplicativo não pode liberar acesso sozinho. Nunca ignore alertas de identidade do servidor."));
        button(a,l,"Assistente clássico no terminal",()->{d.dismiss(); classic.run();});
        UaiManagerPanel.showPage(a,d);
    }
    private static void paste(TermuxActivity a, EditText field) {
        ClipboardManager cm = (ClipboardManager)a.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm == null || !cm.hasPrimaryClip()) return;
        ClipData clip = cm.getPrimaryClip();
        if (clip != null && clip.getItemCount()>0) field.setText(clip.getItemAt(0).coerceToText(a));
    }
    private static void authorize(TermuxActivity a, String endpoint, Runnable back) {
        LinearLayout l=body(a); text(a,l,"Servidor: "+endpoint+"\nAutorize apenas um celular seu, após receber o pedido diretamente dele.");
        EditText code=field(a,l,"Pedido UAI-PEDIDO1","",512); button(a,l,"Colar pedido",()->paste(a,code));
        EditText name=field(a,l,"Nome do celular (letras, números, hífen)","Novo-celular",40);
        AlertDialog d=UaiManagerPanel.pageBuilder(a).setTitle("Autorizar celular").setView(scroll(a,l)).setNegativeButton("Voltar",(v,w)->back.run()).setOnCancelListener(v->back.run()).create();
        button(a,l,"Conferir e autorizar",()->{
            try {
                String request=UaiSshCode.request(code.getText().toString()), n=name.getText().toString().trim();
                if (!n.matches("[A-Za-z0-9_-]{1,40}")) throw new IllegalArgumentException();
                confirm(a,"Conceder acesso ao servidor","Celular: "+n+"\nServidor: "+endpoint+"\nChave pública: "+UaiSshCode.fingerprint(request.split(" ")[1])+"\nO celular poderá administrar o servidor com as permissões da conta SSH. Confirme somente se reconhece a origem.",()->{d.dismiss();execute(a,"authorize",request+"\n"+n+"\n"+endpoint+"\n",back);});
            } catch (IllegalArgumentException e) { message(a,"Pedido inválido","Cole o código completo e informe um nome válido."); }
        }); UaiManagerPanel.showPage(a,d);
    }
    private static void finish(TermuxActivity a, Runnable back) {
        LinearLayout l=body(a); text(a,l,"Cole a autorização enviada diretamente pelo celular que já tem acesso.");
        EditText code=field(a,l,"Código UAI-OK1","",512); button(a,l,"Colar autorização",()->paste(a,code));
        AlertDialog d=UaiManagerPanel.pageBuilder(a).setTitle("Concluir autorização").setView(scroll(a,l)).setNegativeButton("Voltar",(v,w)->back.run()).setOnCancelListener(v->back.run()).create();
        button(a,l,"Conferir e testar",()->{
            try {
                String reply=UaiSshCode.reply(code.getText().toString()); String[] p=reply.split(" ");
                confirm(a,"Confiar neste servidor","Servidor: "+p[2]+"@"+p[1]+":"+p[3]+"\nIdentidade: "+UaiSshCode.fingerprint(p[5])+"\nConfirme apenas se recebeu o código diretamente do celular autorizado. A identidade será verificada e registros divergentes serão preservados.",()->{d.dismiss();execute(a,"finish",reply+"\n",back);});
            } catch (IllegalArgumentException e) { message(a,"Autorização inválida","Cole o código UAI-OK1 completo."); }
        }); UaiManagerPanel.showPage(a,d);
    }
    private static void configure(TermuxActivity a, Result r, Runnable back) {
        LinearLayout l=body(a); String[] p=r.status();
        text(a,l,"Use uma chave que já existe na área privada. Nenhuma senha será solicitada ou armazenada. Para gerar uma chave, volte e escolha Gerar pedido.");
        EditText h=field(a,l,"Endereço ou IP",p==null?"":p[1],253);
        EditText u=field(a,l,"Usuário SSH",p==null?"ubuntu":p[2],80);
        EditText port=field(a,l,"Porta",p==null?"22":p[3],5); port.setInputType(InputType.TYPE_CLASS_NUMBER);
        EditText key=field(a,l,"Nome do arquivo na pasta SSH",r.keyName(),120);
        for(String candidate:r.keys()) button(a,l,"Selecionar "+candidate,()->key.setText(candidate));
        AlertDialog d=UaiManagerPanel.pageBuilder(a).setTitle("Servidor e chave").setView(scroll(a,l)).setNegativeButton("Voltar",(v,w)->back.run()).setOnCancelListener(v->back.run()).create();
        button(a,l,"Salvar configuração",()->{
            try {
                String hs=h.getText().toString().trim(),us=u.getText().toString().trim(),ps=port.getText().toString().trim(),ks=UaiSshCode.keyName(key.getText().toString().trim());
                if(!UaiSshCode.endpoint(hs,us,ps)) throw new IllegalArgumentException();
                confirm(a,"Salvar acesso","Servidor: "+us+"@"+hs+":"+ps+"\nChave: "+ks+"\nA configuração é compartilhada pelos dois serviços. Teste a conexão depois de salvar.",()->{d.dismiss();execute(a,"configure",hs+"\n"+us+"\n"+ps+"\n"+ks+"\n",back);});
            } catch(IllegalArgumentException e) { message(a,"Dados inválidos","Confira o endereço, usuário, porta e nome do arquivo de chave."); }
        }); UaiManagerPanel.showPage(a,d);
    }
    private interface Done { void accept(Result r); }
    private static final class Result {
        final int exit; final String output, protocol;
        Result(int e,String o){this(e,o,"");}
        Result(int e,String o,String data){exit=e;output=o;protocol=data;}
        String[] status(){for(String l:protocol.split("\n")){String[] p=l.split(" ");if(p.length==4 && "UAI-STATUS1".equals(p[0]) && UaiSshCode.endpoint(p[1],p[2],p[3])) return p;}return null;}
        String endpoint(){String[] p=status();return exit!=0||p==null?null:p[2]+"@"+p[1]+":"+p[3];}
        String keyName(){for(String l:protocol.split("\n")) if(l.startsWith("Chave selecionada: ")) {try{return UaiSshCode.keyName(l.substring("Chave selecionada: ".length()));}catch(IllegalArgumentException ignored){}} return "iguatamaonline";}
        java.util.List<String> keys(){java.util.List<String> list=new java.util.ArrayList<>();for(String l:protocol.split("\n"))if(l.startsWith("UAI-KEY1 ")){try{list.add(UaiSshCode.keyName(l.substring(9)));}catch(IllegalArgumentException ignored){}}return list;}
        String code(){if(exit!=0)return null;for(String l:protocol.split("\n")){try{if(l.startsWith("UAI-PEDIDO1 "))return UaiSshCode.request(l);if(l.startsWith("UAI-OK1 "))return UaiSshCode.reply(l);}catch(IllegalArgumentException ignored){}}return null;}
    }
    static void test(TermuxActivity a,Runnable back){execute(a,"diagnose","",back);}
    private static void execute(TermuxActivity a,String action,String input,Runnable back){run(a,action,input,r->result(a,r,back),back);}
    private static void result(TermuxActivity a,Result r,Runnable back){
        LinearLayout l=body(a); text(a,l,r.output.isEmpty()?"Nenhum detalhe disponível.":r.output);
        String code=r.code(); if(code!=null){
            text(a,l,"Código público — envie somente ao seu outro celular.\n"+code);
            button(a,l,"Copiar código",()->{ClipboardManager cm=(ClipboardManager)a.getSystemService(Context.CLIPBOARD_SERVICE);if(cm!=null)cm.setPrimaryClip(ClipData.newPlainText("Código público UAI",code));});
            button(a,l,"Compartilhar código",()->{Intent i=new Intent(Intent.ACTION_SEND);i.setType("text/plain");i.putExtra(Intent.EXTRA_TEXT,code);a.startActivity(Intent.createChooser(i,"Compartilhar código público"));});
        }
        new AlertDialog.Builder(a).setTitle(r.exit==0?"Operação concluída":"Acesso não confirmado / operação não concluída")
            .setView(scroll(a,l)).setPositiveButton("Voltar",(d,w)->back.run()).setOnCancelListener(d->back.run()).show();
    }
    private static void run(TermuxActivity a,String action,String input,Done done,Runnable back){
        if(!alive(a))return;
        if(!BUSY.compareAndSet(false,true)){message(a,"Assistente ocupado","Aguarde a operação anterior terminar.");back.run();return;}
        LinearLayout l=body(a); l.addView(new ProgressBar(a)); text(a,l,"Operação em andamento. Não feche o aplicativo.");
        AlertDialog wait=new AlertDialog.Builder(a).setTitle("Acesso SSH").setView(l).setCancelable(false).create(); wait.show();
        new Thread(()->{
            Result r;
            try {r=invoke(a,action,input);} catch(Exception e){r=new Result(1,"Não foi possível executar a ferramenta. Confira a instalação do Manager e tente novamente.");}
            finally { BUSY.set(false); }
            final Result out=r;
            a.runOnUiThread(()->{if(alive(a)){wait.dismiss();done.accept(out);}});
        },"uai-ssh-native").start();
    }
    private static void readBounded(InputStream stream,ByteArrayOutputStream output) throws java.io.IOException {
        try(InputStream in=stream){byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1){int remaining=32768-output.size();if(remaining>0)output.write(buf,0,Math.min(n,remaining));}}
    }
    private static String clean(ByteArrayOutputStream output){return new String(output.toByteArray(),StandardCharsets.UTF_8).replaceAll("[\\p{Cntrl}&&[^\\n\\t]]","");}
    private static Result invoke(TermuxActivity a,String action,String input) throws Exception {
        if(!action.matches("status|request|authorize|finish|diagnose|repair|configure|install") || input.length()>2048) throw new IllegalArgumentException();
        File files=new File("/data/data/"+a.getPackageName()+"/files"),home=new File(files,"home"),prefix=new File(files,"usr"),bin=new File(prefix,"bin");
        File script=new File(home,"scripts/manager/manager.sh");
        ProcessBuilder b=new ProcessBuilder(new File(bin,"timeout").getAbsolutePath(),"-k","10","install".equals(action)?"600":"120",new File(bin,"bash").getAbsolutePath(),script.getAbsolutePath(),"--ssh-nativo",action);
        b.directory(home);
        b.environment().remove("BASH_ENV"); b.environment().remove("ENV"); b.environment().remove("SSH_ASKPASS");
        b.environment().put("HOME",home.getAbsolutePath()); b.environment().put("PREFIX",prefix.getAbsolutePath()); b.environment().put("PATH",bin.getAbsolutePath()+":/system/bin");
        b.environment().put("TMPDIR",new File(prefix,"tmp").getAbsolutePath()); b.environment().put("SSH_ASKPASS_REQUIRE","never");
        Process p=b.start();
        try{
            try(OutputStream os=p.getOutputStream()){os.write(input.getBytes(StandardCharsets.UTF_8));}
            final ByteArrayOutputStream errors=new ByteArrayOutputStream();
            Thread drain=new Thread(()->{try{readBounded(p.getErrorStream(),errors);}catch(java.io.IOException ignored){}},"uai-ssh-messages");
            drain.start();
            ByteArrayOutputStream data=new ByteArrayOutputStream(); readBounded(p.getInputStream(),data);
            int exit=p.waitFor(); drain.join();
            String s=clean(errors);
            if(exit==124||exit==137)s+="\nTempo limite atingido. Se a autorização foi interrompida, teste ou repita a mesma chave; não gere outra.";
            return new Result(exit,s,clean(data));
        } finally {p.destroy();}
    }
}
