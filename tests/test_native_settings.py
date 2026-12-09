import os, subprocess, tempfile, unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parent.parent
ROUTES={'configaparencia':'menu_config_aparencia','configpastas':'menu_config_caminhos','configimportacao':'menu_config_importacao','configexecucao':'menu_config_execucao','configcomportamento':'menu_config_comportamento','configfish':'menu_config_fish','configatalhos':'menu_atalhos_manager','configgithub':'menu_github_global','diagambiente':'verificar_ambiente_termux','diagmanager':'menu_erros_manager','diagprojetos':'menu_logs_projetos','diagtermux':'menu_logs_termux','diagresumo':'status_central_diagnosticos','diagandroid':'coletar_android_shizuku','diagnosticos':'menu_central_diagnosticos'}
class NativeSettingsTests(unittest.TestCase):
    def shell(self,script):
        with tempfile.TemporaryDirectory() as td:
            r=subprocess.run(['bash','-euo','pipefail','-c',script],cwd=ROOT,env=dict(os.environ,HOME=td),capture_output=True,text=True,timeout=10)
            self.assertEqual(r.returncode,0,r.stderr);return r.stdout
    def test_routes(self):
        script='source manager/modules/app.sh\npause(){ :; }\n'
        for f in ROUTES.values(): script+=f'{f}() {{ echo {f}; }}\n'
        for r in ROUTES: script+=f'painel_rota_valida {r}; painel_abrir_rota {r}\n'
        self.assertEqual(self.shell(script).splitlines(),list(ROUTES.values()))
    def test_routes_reject_extra_arguments(self):
        self.shell('source manager/modules/app.sh\nif main --painel configaparencia extra; then exit 1; fi\nif main --painel diagresumo extra; then exit 1; fi\nif painel_rota_valida "diagresumo; touch BAD"; then exit 1; fi\n')
    def test_native_settings_and_fallback(self):
        s=(ROOT/'integration/UaiManagerPanel.java').read_text()
        for marker in ['showSettings(activity, client)','showHelp(activity, client)','showDiagnostics(a,client','"1.0.156"','direct ? option[1] : "configuracoes"','direct ? option[1] : "ajuda"']:
            self.assertIn(marker,s)
        for route in ROUTES: self.assertIn('"'+route+'"',s)
    def test_local_summary_no_process_network_or_log_reads(self):
        s=(ROOT/'integration/UaiManagerPanel.java').read_text().split('private static String localStatus(',1)[1].split('private static void showDiagnostics(',1)[0]
        for marker in ['getUsableSpace','managerVersion','canExecute','Painel/.manager.lock','VERSION.SDK_INT']:
            self.assertIn(marker,s)
        for marker in ['ProcessBuilder','FileInputStream','HttpURLConnection','delete(','open(a,','authorized_keys']:
            self.assertNotIn(marker,s)
