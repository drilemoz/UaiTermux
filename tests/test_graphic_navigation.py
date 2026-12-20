"""Regression guards for the alpha.30 layout and session completion hooks (not Android rendering)."""
import sys, unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parent.parent
sys.path.insert(0,str(ROOT/'tools'))
import integrate

class GraphicNavigationTests(unittest.TestCase):
    def setUp(self):
        self.s=(ROOT/'integration/UaiManagerPanel.java').read_text()
    def test_primary_pages_use_full_window_and_back(self):
        helper=self.s.split('static void showPage(',1)[1].split('private static TextView homeText(',1)[0]
        for token in ['window.setLayout(-1,-1)','FLAG_DIM_BEHIND','setCanceledOnTouchOutside(false)','WindowInsets.Type.ime()','WindowInsets.Type.displayCutout()']:
            self.assertIn(token,helper)
        for title in ['"Meus arquivos"','"Meus projetos"','site ? "Iguatama Online" : "AL Sistemas"','"Central de atualizações"']:
            self.assertIn('pageBuilder(a).setTitle('+title+')',self.s)
        self.assertIn('setOnCancelListener(d -> show(a,client))',self.s)
        self.assertIn('fileConfirm(a,"Excluir definitivamente?"',self.s)
        self.assertIn('new AlertDialog.Builder(a).setTitle(title).setMessage(detail)',self.s)
    def test_return_only_matching_successful_foreground_session(self):
        code=self.s.split('public static void onRouteFinished(',1)[1].split('public static void showOnLauncher(',1)[0]
        for token in ['returnSession.get() != session','returnSession.clear()','getExitStatus() != 0','!a.hasWindowFocus()','a.getCurrentSession() != session','"return_home",true','Painel/.manager.lock','getTermuxSessionsSize() == 0','show(a,client)']:
            self.assertIn(token,code)
        for token in ['finishIfRunning','removeFinishedSession(','setCurrentSession(','delete(','kill(']:
            self.assertNotIn(token,code)
        src='int index = service.getIndexOfSession(finishedSession);'
        patched=integrate.add_native_home_return(src)
        self.assertLess(patched.index('onRouteFinished'),patched.index(src))
        for invalid in [patched,src+src,'different']:
            with self.assertRaises(RuntimeError): integrate.add_native_home_return(invalid)
    def test_launcher_preference_and_compact_actions(self):
        anchor='mTermuxTerminalSessionActivityClient.setCurrentSession(mTermuxTerminalSessionActivityClient.getCurrentStoredSessionOrLast());'
        patched=integrate.add_native_home_existing_sessions(anchor)
        self.assertIn('Intent.CATEGORY_LAUNCHER',patched)
        self.assertIn('!mIsActivityRecreated',patched)
        self.assertIn('showOnLauncher',patched)
        self.assertIn('actions.setVisibility(selected.isEmpty()',self.s)
        self.assertIn('pages.setVisibility(last>0',self.s)
        self.assertIn('Ferramentas avançadas ▾',self.s)
        self.assertIn('putBoolean("return_home",autoReturn.isChecked())',(ROOT/'integration/UaiSettingsNative.java').read_text())
