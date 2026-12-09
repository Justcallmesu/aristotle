set -e
cd /home/justcallmesu/project/personal/Aristotle
J=android/app/src/main/java/io/github/justcallmesu/aristotle
T=android/app/src/test/java/io/github/justcallmesu/aristotle
R=docs/redesign-v3/runs
git add -A -- $J/ui/chat/ChatScreen.kt $J/ui/chat/Composer.kt $J/ui/components $J/ui/sessions/HomeBar.kt $J/ui/sessions/SessionsScreen.kt \
  $J/ui/stocks/StocksHome.kt $J/ui/theme android/app/src/main/res/values/strings.xml android/app/src/main/res/values-in/strings.xml \
  $T/ui/components $T/ui/theme $T/ui/chat/ComposerButtonsAndModelLineTest.kt $T/ui/sessions/HomeBarActionsTest.kt \
  docs/design.md $R/RD3b $R/RD45 $R/RD4b $R/RD5b $R/commit-rd45.sh docs/redesign-v3/tickets.md
git diff --cached --name-only | wc -l
git commit -q -m "android redesign-v3 RD3b: SquareIconButton tones (disabled ghost transparent, Send primary / Stop errorContainer on it, P16), surfaces from the theme, FloatingBar one item type with pure colours, LargePrimaryButton optional icon; Stocks actions move into the floating bar, StocksBottomBar removed (P15); model line TalkBack description (P14); ComposerShape + 2 unused strings removed; design.md synced; RD45 review report. PM gate GREEN, M6/M7 KILLED"
git push -q origin master
git log -1 --format='%h'
git status --short
