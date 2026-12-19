#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
java -m jdk.compiler/com.sun.tools.javac.Main -source 17 -target 17 -d "$tmp" \
  app/src/main/java/com/miui/scprivacy/Policy.java tests/PolicyTest.java
java -ea -cp "$tmp" com.miui.scprivacy.PolicyTest
