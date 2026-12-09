cd /home/justcallmesu/project/personal/Aristotle/android
pass=0; fail=0
for i in 1 2 3 4 5 6 7 8 9 10; do
  if ./gradlew --offline -q testDebugUnitTest --tests '*HomeLimitsTest' --rerun > /dev/null 2>&1; then pass=$((pass+1)); else fail=$((fail+1)); fi
done
echo "HomeLimitsTest x10: pass=$pass fail=$fail"
./gradlew --stop > /dev/null 2>&1
