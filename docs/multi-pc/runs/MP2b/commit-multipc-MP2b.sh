#!/usr/bin/env bash
# Commit MP2b (android + its run docs + board), push.
set -eu
cd /home/justcallmesu/project/personal/Aristotle
if git status --porcelain | grep -v ' android/\|docs/multi-pc/' ; then echo "unexpected paths"; exit 1; fi
git add -A -- android docs/multi-pc
if git diff --cached --name-only | grep -q '^server/'; then echo "server staged"; exit 1; fi
git commit -q -m "android multi-pc MP2b (red-team B1): every PC session's LinkState names its PC (Online/Offline/HermesDown/HermesUpdated/Revoked carry pcId), helpers forPc/serverEndpointFor/onlineFor; a revoke removes exactly the PC that was revoked (PcForget.revoked -> credentials.remove(pcId), never wipeActive); updater, stock long-poll, terminal, stocks screens, PC status, Settings rows and LAN finds check the PC; found reset per session; history events carry pcId in memory. PM gate GREEN (android), M17/M18 KILLED, PcStatusPollerTest 0/10"
git push -q origin master
git log --oneline -1
git status --short
