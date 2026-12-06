#!/usr/bin/env bash
# Compile against the baseline JVM jar once, then run against each library version.
# The dependencies classpath must contain the JVM runtime dependencies but no kotaml jar.
set -euo pipefail
if [[ $# != 3 ]]; then
    echo "Usage: $0 baseline.jar evolved.jar dependencies-classpath" >&2
    exit 2
fi
fixture_dir=$(cd "$(dirname "$0")" && pwd)
work_dir=$(mktemp -d)
trap 'rm -rf "$work_dir"' EXIT
kotlinc -jvm-target 11 -classpath "$1:$3" "$fixture_dir/Consumer.kt" -d "$work_dir/consumer.jar"
for library in "$1" "$2"; do
    "${JAVA_HOME:+$JAVA_HOME/bin/}java" -classpath "$work_dir/consumer.jar:$library:$3" ConsumerKt
done

if kotlinc -jvm-target 11 -Xrender-internal-diagnostic-names -classpath "$2:$3" \
    "$fixture_dir/ImplicitOuterReceiver.kt" -d "$work_dir/invalid.jar" >"$work_dir/compiler.log" 2>&1; then
    echo "The nested alias policy unexpectedly allowed implicit access to the outer YAML builder." >&2
    exit 1
fi
if ! grep -Fq '[DSL_SCOPE_VIOLATION]' "$work_dir/compiler.log"; then
    cat "$work_dir/compiler.log" >&2
    exit 1
fi
