#!/bin/sh
# Checks the reports of connectedDebugAndroidTest. Gradle reports success even when the app was killed before its tests.
total=0
for tests in */src/androidTest; do
    module=${tests%%/*}
    reports="$module/build/outputs/androidTest-results/connected/debug"
    set -- "$reports"/TEST-*.xml
    if [ ! -f "$1" ]; then
        echo "$module: no test report" >&2
        exit 1
    fi
    if grep -hE '<(failure|error)[ >]' "$@" >&2; then
        echo "$module: tests failed or did not finish" >&2
        exit 1
    fi
    count=$(cat "$@" | grep -c '<testcase ')
    echo "$module: $count tests"
    total=$((total + count))
done
[ "$total" -gt 0 ] || { echo "No tests ran" >&2; exit 1; }
