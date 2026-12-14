set -e
cd /home/justcallmesu/project/personal/Aristotle
J=android/app/src/main/java/io/github/justcallmesu/aristotle
T=android/app/src/test/java/io/github/justcallmesu/aristotle
git add -A -- $J/ui/chat $T/ui/chat docs/design.md docs/redesign-v3/tickets.md docs/redesign-v3/runs/RD5d docs/redesign-v3/runs/RD5cd docs/redesign-v3/runs/commit-rd5c.sh docs/redesign-v3/runs/commit-rd5d.sh
git diff --cached --name-only | wc -l
git commit -q -m "android redesign-v3 RD5d: approval answer buttons accept a tap only after the block's window position has been still for 600 ms, any cause, checked again at tap time (P19; removes the 'moved under the finger' class). PM gate GREEN, M12 KILLED"
git push -q origin master
git log -1 --format='%h'
git status --short
