set -e
cd /home/justcallmesu/project/personal/Aristotle
git add docs/design/v3-redesign docs/redesign-v3/spec.md docs/redesign-v3/tickets.md docs/redesign-v3/runs/RD1 docs/spec.md docs/v2-stocks/spec.md
if git diff --cached --name-only | grep -q '^android/\|^server/\|^desktop/'; then echo "code staged, abort"; exit 1; fi
git diff --cached --stat | tail -3
git commit -q -m "redesign-v3 RD1: Home + Chat options board (3 compositions each, light/dark, tweaks), design notes, shots; spec Q165-Q175 (user picked Home B + Chat B, Soft corners, 28 dp blocks, floating bar, approval dock, model under title, PC block first, approval on Home); Q41/Q75/Q92 marked superseded"
git push -q origin master
git log -1 --format='%h %s' | cut -c1-80
git status --short
