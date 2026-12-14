set -e
cd /home/justcallmesu/project/personal/Aristotle
J=android/app/src/main/java/io/github/justcallmesu/aristotle
T=android/app/src/test/java/io/github/justcallmesu/aristotle
git add -A -- $J/ui/chat $T/ui/chat docs/design.md docs/redesign-v3/spec.md docs/redesign-v3/tickets.md docs/redesign-v3/runs/RD5c docs/redesign-v3/runs/RD5d
if git diff --cached --name-only | grep -q 'ui/sessions/\|ui/pcs/'; then echo "abort"; exit 1; fi
git diff --cached --name-only | wc -l
git commit -q -m "android redesign-v3 RD5c: docked approval re-arms (existing hide/openSheet) when its layout changes: stack folds/rows, live line, keyboard, host switch to the subagent page (RD45b MAJOR-A, P17); dock memory saved across rotation; window-count source test; spec P17-P19. PM gate GREEN, M11 KILLED"
git push -q origin master
git log -1 --format='%h'
git status --short
