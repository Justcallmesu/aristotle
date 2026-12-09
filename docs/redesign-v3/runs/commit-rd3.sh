set -e
cd /home/justcallmesu/project/personal/Aristotle
A=android/app/src/main/java/io/github/justcallmesu/aristotle/ui
T=android/app/src/test/java/io/github/justcallmesu/aristotle/ui
git add $A/theme/Shape.kt $A/theme/Spacing.kt $A/theme/Theme.kt $A/theme/Type.kt $A/theme/Surfaces.kt \
  $A/components/Block.kt $A/components/FloatingBar.kt $A/components/LargePrimaryButton.kt $A/components/SquareIconButton.kt \
  $T/components/V3ComponentsTest.kt $T/theme/V3ThemeTokensTest.kt \
  docs/design.md docs/redesign-v3/tickets.md docs/redesign-v3/runs/RD3 docs/redesign-v3/runs/commit-rd2.sh
git diff --cached --name-only | wc -l
git commit -q -m "android redesign-v3 RD3: v3 foundation - BlockShape 28/LargeButton/Bar/BarItem shapes, SquareIconButton 14, block spacing + bar clearance, displaySmall + pcName/blockTitle/meterValue (global slots unchanged, P1), AristotleSurfaces block/onBlock, Block/SquareIconButton/FloatingBar (modes = tabs, actions = buttons, P9)/LargePrimaryButton; design.md §5 matches the API. PM gate GREEN, M1/M2 KILLED"
git push -q origin master
git log -1 --format='%h'
git status --short
