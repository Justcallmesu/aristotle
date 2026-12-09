set -e
cd /home/justcallmesu/project/personal/Aristotle
git add docs/redesign-v3/runs/RD45b/review-report.md docs/redesign-v3/tickets.md docs/redesign-v3/runs/commit-rd45b.sh docs/redesign-v3/runs/commit-rd45b-review.sh
git commit -q -m "docs redesign-v3: RD45b re-review (RD4b approved; RD5b MAJOR-A approval arm not restarted when the block moves), resume point with open questions U1/U2"
git push -q origin master
git log -1 --format='%h'
git status --short
