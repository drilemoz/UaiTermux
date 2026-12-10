"""Static guards for dashboard compactness and system insets (not Android rendering)."""
import unittest
from pathlib import Path
ROOT = Path(__file__).resolve().parent.parent

class CompactHomeTests(unittest.TestCase):
    def setUp(self):
        s=(ROOT/'integration/UaiManagerPanel.java').read_text()
        self.cards=s.split('private static void homeCards(',1)[1].split('public static void show(',1)[0]
        self.home=s.split('public static void show(',1)[1].split('private static void navigate(',1)[0]

    def test_compact_cards_and_scalable_labels(self):
        for part in ['tile.setOrientation(LinearLayout.HORIZONTAL)', 'descriptions ? 56 : 48', 'dp(a,20), dp(a,20)', 'new LinearLayout.LayoutParams(0,-2,1)', 'homeText(context, action[0], 14, true)', 'homeText(context, action[1], 12, false)']:
            self.assertIn(part,self.cards)
        self.assertNotIn('setMaxLines',self.cards)
        self.assertNotIn('setEllipsize',self.cards)
        self.assertIn('width >= 340 && font <= 1.25f ? 2 : 1',self.home)

    def test_window_insets_and_fixed_footer(self):
        for part in ['Theme_Material_NoActionBar','Theme_Material_Light_NoActionBar','setDecorFitsSystemWindows(false)','setOnApplyWindowInsetsListener','WindowInsets.Type.systemBars()','WindowInsets.Type.displayCutout()','bottom + safe.bottom','horizontal + safe.right','top + safe.top','shell.requestApplyInsets()', 'SDK_INT >= 30']:
            self.assertIn(part,self.home)
        self.assertIn('dialog.setContentView(shell, new ViewGroup.LayoutParams(-1,-1))',self.home)
        self.assertIn('shell.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1))',self.home)
        self.assertIn('shell.addView(terminal, new LinearLayout.LayoutParams(-1,-2))',self.home)
        self.assertNotIn('body.addView(terminal',self.home)
        self.assertLess(self.home.index('dialog.show()'),self.home.index('window.setLayout(-1, -1)'))
