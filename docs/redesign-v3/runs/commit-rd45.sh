set -e
cd /home/justcallmesu/project/personal/Aristotle
J=android/app/src/main/java/io/github/justcallmesu/aristotle
T=android/app/src/test/java/io/github/justcallmesu/aristotle
R=docs/redesign-v3/runs
# RD4 Home
git add -A -- $J/ui/sessions $J/ui/pcs $J/data/HomeApproval.kt \
  android/app/src/main/res/drawable/ic_chat.xml android/app/src/main/res/drawable/ic_chat_filled.xml \
  $T/ui/sessions $T/ui/pcs $T/data/HomeApprovalTest.kt $R/RD4 $R/common-rd4-rd5.md $R/commit-rd3.sh
if git diff --cached --name-only | grep -q 'ui/chat/'; then echo "chat staged in RD4, abort"; exit 1; fi
git diff --cached --name-only | wc -l
git commit -q -m "android redesign-v3 RD4: Home v3 (option B) - head with mode title, PC block (name button with the PC chip's a11y contract, meters, limits text row, New chat disabled while offline), Live now with 'Needs your approval' from session.active_list (Q175, failure-silent P10), History block, FloatingBar (Chats/Stocks tabs, Scheduled/More buttons); PcStatusCard/HomeModeSwitch removed. PM gate GREEN, M3 KILLED"
# RD5 Chat
git add -A -- $J/ui/chat $T/ui/chat $R/RD5 $R/RD45-gate $R/RD3/review-brief.md $R/RD3/review-report.md docs/redesign-v3/spec.md docs/redesign-v3/tickets.md
if git diff --cached --name-only | grep -q 'ui/sessions/\|ui/pcs/'; then echo "home staged in RD5, abort"; exit 1; fi
git diff --cached --name-only | wc -l
git commit -q -m "android redesign-v3 RD5: Chat v3 (option B) - top bar with profile/model/effort line opening the model sheet, dock of blocks: approval dock (Q41 order, not dismissible, shared PromptSheet logic, auto-raise P12), status stack with live/link first line (P13), composer block without the model chip; notification as a quiet line. PM gate GREEN, M4/M5 KILLED; spec P11-P16, RD3 review report"
git push -q origin master
git log -3 --format='%h %s' | cut -c1-70
git status --short
