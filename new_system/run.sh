#!/bin/sh
set -eu

project_dir=$(CDPATH= cd "$(dirname "$0")" && pwd)
cd "$project_dir"

compiler_version() {
    "$1" -version 2>&1 | awk '$1 == "javac" { split($2, part, /[.-]/); print part[1]; exit }'
}

jdk_path=${JAVA_HOME:-}
if [ -z "$jdk_path" ] && [ -x /usr/libexec/java_home ]; then
    mac_jdk=$(/usr/libexec/java_home -F -v 17 2>/dev/null || /usr/libexec/java_home -F 2>/dev/null || true)
    if [ -n "$mac_jdk" ] && [ -x "$mac_jdk/bin/javac" ]; then
        mac_major=$(compiler_version "$mac_jdk/bin/javac")
        if [ "${mac_major:-0}" -ge 17 ]; then
            jdk_path=$mac_jdk
        fi
    fi
fi
javac_bin=${jdk_path:+"$jdk_path/bin/"}javac
java_bin=${jdk_path:+"$jdk_path/bin/"}java

if ! command -v "$javac_bin" >/dev/null 2>&1 || ! command -v "$java_bin" >/dev/null 2>&1; then
    printf '%s\n' 'HotelHub requires a JDK 17 or newer. Set JAVA_HOME or put its bin directory on PATH.' >&2
    exit 1
fi
compiler_major=$(compiler_version "$javac_bin")
if [ -z "$compiler_major" ] || [ "$compiler_major" -lt 17 ]; then
    printf '%s\n' 'HotelHub requires a JDK 17 or newer. Check the JDK selected by JAVA_HOME.' >&2
    exit 1
fi

mkdir -p build/classes
find src/main/java -name '*.java' -type f | LC_ALL=C sort > build/sources.txt
"$javac_bin" --release 17 -encoding UTF-8 -d build/classes @build/sources.txt
exec "$java_bin" -cp 'build/classes:src/main/resources' application.Main
