#!/bin/sh
set -eu
apk=${1:?Pass a HyperCanvas APK}
tools="${ANDROID_HOME:?Set ANDROID_HOME}/build-tools/${BUILD_TOOLS_VERSION:-34.0.0}"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
entry=io.github.chris477966.hypercanvas.aod.SystemUiBridge
test "$(unzip -p "$apk" assets/xposed_init)" = "$entry"
"$tools/aapt" dump xmltree "$apk" AndroidManifest.xml > "$tmp/manifest"
for key in xposedmodule xposedminversion xposeddescription xposedscope; do
    grep -q "$key" "$tmp/manifest"
done
"$tools/aapt" dump --values resources "$apk" > "$tmp/resources"
grep -q hc_aod_scope "$tmp/resources"
grep -q com.android.systemui "$tmp/resources"
unzip -q "$apk" 'classes*.dex' -d "$tmp"
"$tools/dexdump" "$tmp"/classes*.dex > "$tmp/dump"
grep 'Class descriptor' "$tmp/dump" > "$tmp/classes"
grep -Fq "L$(echo "$entry" | tr . /);" "$tmp/classes"
if grep -Eq 'Lde/robv/android/xposed/|/aod/SleepTransition;' "$tmp/classes"; then
    echo 'Unexpected API stubs or legacy adapter' >&2
    exit 1
fi
echo "AOD module packaging OK: $apk"
