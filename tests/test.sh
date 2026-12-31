#!/bin/sh
set -eu
python3 tests/demo.py
src=app/src/main/java/io/github/chris477966/hypercanvas
mkdir -p app/build/check
javac -encoding UTF-8 -d app/build/check "$src/ColorSampling.java" "$src/Scene.java" "$src/Track.java" tests/Check.java
java -Xmx512m -cp app/build/check io.github.chris477966.hypercanvas.Check demo.tendies orbit.tendies large.tendies "$@"
