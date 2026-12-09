"""Offline regression checks for the new dashboard and fail-closed upstream patch."""
import re
import sys
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / 'tools'))
import integrate


class NativeHomeTests(unittest.TestCase):
    def setUp(self):
        self.java = (ROOT / 'integration/UaiManagerPanel.java').read_text()
        self.fixture = '''mTermuxTerminalSessionActivityClient.addNewSession(launchFailsafe, null);
menu.add(Menu.NONE, CONTEXT_MENU_SETTINGS_ID, Menu.NONE, R.string.action_open_settings);'''

    def test_all_routes_have_one_card_and_icon(self):
        actions = self.java.split('String[][] ACTIONS = {', 1)[1].split('};', 1)[0]
        routes = re.findall(r'\{"[^"\n]+", "[^"\n]+", "([a-z]+)"\}', actions)
        cards = re.findall(r'homeCards\(activity, client, dialog, body, columns, ([\d, ]+)\);', self.java)
        indices = [int(i.strip()) for group in cards for i in group.split(',')]
        self.assertEqual(sorted(indices), list(range(len(routes))))
        self.assertEqual(len(routes), 11)
        icons = self.java.split('int[] HOME_ICONS = {', 1)[1].split('};', 1)[0]
        self.assertEqual(icons.count('android.R.drawable.'), len(routes))

    def test_normal_launcher_only_and_classic_fallback(self):
        patched = integrate.add_native_home_startup(self.fixture)
        for guard in ['launchFailsafe', 'mIsActivityRecreated', '!mIsVisible', 'intent == null',
                      '!Intent.ACTION_MAIN.equals(intent.getAction())', '!intent.hasCategory(Intent.CATEGORY_LAUNCHER)',
                      '!UaiManagerPanel.startHome(']:
            self.assertIn(guard, patched)
        self.assertEqual(patched.count('addNewSession(launchFailsafe, null)'), 1)
        self.assertIn('menu.add("Início UAI")', patched)

    def test_patch_fails_closed_on_changed_upstream(self):
        for original in [self.fixture.replace('launchFailsafe, null', 'changed, null'),
                         self.fixture.replace('CONTEXT_MENU_SETTINGS_ID', 'CHANGED'),
                         self.fixture + '\n' + self.fixture]:
            with self.assertRaises(RuntimeError):
                integrate.add_native_home_startup(original)
        with self.assertRaises(RuntimeError):
            integrate.add_native_home_startup(integrate.add_native_home_startup(self.fixture))

    def test_startup_respects_operation_and_preserves_login(self):
        startup = self.java.split('public static boolean startHome(', 1)[1].split('private static TextView homeText', 1)[0]
        for guard in ['isFinishing()', 'isDestroyed()', '!a.isVisible()', 'client == null',
                      'getBoolean(START_HOME, true)', 'Painel/.manager.lock', 'getTermuxSessionsSize() != 0',
                      '!env.canExecute() || !login.canExecute()', 'session == null']:
            self.assertIn(guard, startup)
        self.assertIn('new String[] {"TERMUX_MANAGER_DISABLE_AUTOSTART=1", login.getAbsolutePath()}', startup)
        self.assertIn('getDefaultWorkingDirectory()', startup)
        self.assertLess(startup.index('Painel/.manager.lock'), startup.index('service.createTermuxSession'))
        for forbidden in ['delete(', 'finishIfRunning(', 'FileOutputStream', 'Runtime.getRuntime()', '.bash_profile', 'authorized_keys']:
            self.assertNotIn(forbidden, startup)

    def test_dashboard_is_responsive_and_terminal_is_outside_scroll(self):
        home = self.java.split('public static void show(', 1)[1].split('private static void navigate(', 1)[0]
        self.assertIn('screenWidthDp', home)
        self.assertIn('fontScale', home)
        self.assertIn('scroll, new LinearLayout.LayoutParams(-1, 0, 1)', home)
        self.assertIn('shell.addView(terminal', home)
        self.assertIn('terminal.setOnClickListener(v -> dialog.dismiss())', home)
        self.assertIn('putBoolean(START_HOME, checked).apply()', home)
        self.assertNotIn('createTermuxSession', home)
        self.assertNotIn('fetch()', home)

    def test_update_center_returns_to_dashboard(self):
        updates = self.java.split('private static void showUpdates(', 1)[1].split('private static boolean open(', 1)[0]
        self.assertIn('setNegativeButton("Voltar", (d,w) -> show(a,client))', updates)


if __name__ == '__main__':
    unittest.main()
