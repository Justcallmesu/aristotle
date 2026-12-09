set -e
cd /home/justcallmesu/project/personal/Aristotle
sed -i 's/| — | DONE (uncommitted) |/| — | DONE (845fa8f) |/' docs/redesign-v3/tickets.md
git add docs/design.md docs/redesign-v3/spec.md docs/redesign-v3/tickets.md docs/redesign-v3/runs/RD2 docs/redesign-v3/runs/commit-rd1.sh
if git diff --cached --name-only | grep -q '^android/\|^server/\|^desktop/'; then echo "code staged, abort"; exit 1; fi
git diff --cached --stat | tail -2
git commit -q -m "redesign-v3 RD2: design.md v3 for Home B + Chat B (blocks, floating bar, approval dock, model under title, PC block, approval on Home); PM P1-P10 (global M3 slots unchanged, pcName/blockTitle styles, bar actions as buttons, Stocks keeps PC chip line, New chat disabled not hidden)"
git push -q origin master
git log -1 --format='%h'
git status --short
