#!/usr/bin/env bash
# Download only the official Gradle 8.13 wrapper, then verify its published SHA-256.
set -euo pipefail
cd "$(dirname "$0")"
target=gradle/wrapper/gradle-wrapper.jar
sha=81a82aaea5abcc8ff68b3dfcb58b3c3c429378efd98e7433460610fecd7ae45f
if [[ -f "$target" ]] && printf '%s  %s\n' "$sha" "$target" | sha256sum --check --status; then
  echo "Gradle Wrapper ist bereits vorhanden und geprüft."
else
  tmp=$(mktemp)
  trap 'rm -f "$tmp"' EXIT
  if command -v curl >/dev/null; then
    curl --fail --location --retry 2 --proto '=https' --tlsv1.2 -o "$tmp" 'https://raw.githubusercontent.com/gradle/gradle/v8.13.0/gradle/wrapper/gradle-wrapper.jar'
  else
    wget --https-only -O "$tmp" 'https://raw.githubusercontent.com/gradle/gradle/v8.13.0/gradle/wrapper/gradle-wrapper.jar'
  fi
  printf '%s  %s\n' "$sha" "$tmp" | sha256sum --check
  install -m 644 "$tmp" "$target"
fi
chmod +x gradlew
echo "Fertig. Öffne diesen Ordner in Android Studio: $PWD"
