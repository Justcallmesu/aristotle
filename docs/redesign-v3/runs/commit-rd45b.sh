set -e
cd /home/justcallmesu/project/personal/Aristotle
J=android/app/src/main/java/io/github/justcallmesu/aristotle
T=android/app/src/test/java/io/github/justcallmesu/aristotle
R=docs/redesign-v3/runs
git add -A -- $J/ui/chat $T/ui/chat $R/RD5b docs/design.md docs/redesign-v3/spec.md
if git diff --cached --name-only | grep -q 'ui/sessions/\|ui/pcs/'; then echo "home staged in RD5b, abort"; exit 1; fi
git diff --cached --name-only | wc -l
git commit -q -m "android redesign-v3 RD5b: approval dock disarmed while any window covers the chat and re-armed from zero when the last one closes (ChatDock.covered/step, existing hide()/openSheet() only; RD45 BLOCKER-1); composer Stop/Queue/slash usable during an approval (MAJOR-1); title+model line one 48 dp button (MAJOR-2); stack keeps its first row; lowered sheets stay lowered; survivor tests; design.md + P12 amended. PM gate GREEN, M8/M9 KILLED"
git add -A -- $J/ui/sessions $J/ui/pcs $T/ui/sessions $T/ui/pcs $T/data/HomeApprovalTest.kt $R/RD4b $R/RD45b-gate $R/RD45b $R/commit-rd3b.sh docs/redesign-v3/tickets.md
if git diff --cached --name-only | grep -q 'ui/chat/'; then echo "chat staged in RD4b, abort"; exit 1; fi
git diff --cached --name-only | wc -l
git commit -q -m "android redesign-v3 RD4b: one Switch PC sheet host for Home (survives list/error-page flips, RD45 MAJOR-3); approval read cleared on link loss, coalesced instead of cancelled by list bursts, real not-held-back test, survivor tests 7-10; nits. PM gate GREEN, M10 KILLED; deferred F1-F3"
git push -q origin master
git log -2 --format='%h %s' | cut -c1-60
git status --short
