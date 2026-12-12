#!/usr/bin/env bash
# ./build.sh [test]     unit tests of the core (JUnit 4 in JUNIT_DIR), no DBeaver needed
# ./build.sh compile    compile core + editor adapter against DBEAVER_DIR (unpacked DBeaver) into build/classes
set -euo pipefail
cd "$(dirname "$0")"
JUNIT_DIR=${JUNIT_DIR:-/opt/gradle-8.14.3/lib}
case "${1:-test}" in
  test)
    CP="$JUNIT_DIR/junit-4.13.2.jar:$(ls $JUNIT_DIR/hamcrest-core-*.jar | head -1)"
    rm -rf out && mkdir -p out
    javac -d out -cp "$CP" $(find src test -name '*.java' -not -path '*/ui/*')
    java -cp "out:$CP" org.junit.runner.JUnitCore dev.multicaret.TextEditsTest dev.multicaret.CaretSetTest ;;
  compile)
    : "${DBEAVER_DIR:?set DBEAVER_DIR to an unpacked DBeaver}"
    rm -rf build/classes && mkdir -p build/classes
    javac --release 21 -nowarn -proc:none -cp "$DBEAVER_DIR/plugins/*" -d build/classes $(find src -name '*.java') ;;
  *) echo "unknown target"; exit 2 ;;
esac
