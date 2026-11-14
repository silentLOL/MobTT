#!/usr/bin/env bash
# Prints store/google-play/<locale>/release-notes.txt as one block in Play Console's
# multi-language release notes format (<de-DE>...</de-DE>), default language first.
# Usage: scripts/play-release-notes.sh [| pbcopy]
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)/store/google-play"
locales=(de-DE en-US hr hu-HU ro tr-TR uk)

for locale in "${locales[@]}"; do
  file="$root/$locale/release-notes.txt"
  text="$(cat "$file")"
  if [ "${#text}" -gt 500 ]; then
    echo "$locale release notes are ${#text} characters; Play allows 500." >&2
    exit 1
  fi
  printf '<%s>\n%s\n</%s>\n' "$locale" "$text" "$locale"
done
