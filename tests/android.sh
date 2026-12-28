#!/bin/sh
set -eu
: "${ANDROID_SERIAL:?Select a disposable emulator}"
case "$ANDROID_SERIAL" in emulator-*) ;; *) echo "Use an emulator"; exit 1;; esac
pkg=io.github.chris477966.hypercanvas.testbed
./gradlew --offline -PisolatedTest assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell run-as "$pkg" mkdir -p files
for path in "$@"; do
    name=$(basename "$path" | tr -cd 'a-zA-Z0-9._-')
    adb shell -T "run-as $pkg tee files/$name >/dev/null" < "$path"
    expected=$(shasum -a 256 "$path" | cut -d' ' -f1)
    actual=$(adb shell run-as "$pkg" sha256sum "files/$name" | cut -d' ' -f1)
    test "$actual" = "$expected" || { echo "Transfer failed: $name"; exit 1; }
done
adb shell am instrument -w "$pkg/io.github.chris477966.hypercanvas.RenderBench"
