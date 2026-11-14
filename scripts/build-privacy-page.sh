#!/usr/bin/env bash
# Fills the placeholders in store/google-play/web/*.html and writes the result to
# store/google-play/web/out/ (git-ignored, so the postal address stays out of history).
# Usage: scripts/build-privacy-page.sh "Full Name" "Street 1" "1234 City" "mail@example.com" 2
set -euo pipefail

if [ "$#" -ne 5 ]; then
  echo "usage: $0 NAME STREET 'POSTCODE CITY' EMAIL EVENT_RETENTION_MONTHS" >&2
  exit 1
fi

name="$1" street="$2" city="$3" email="$4" retention="$5"
web="$(cd "$(dirname "$0")/.." && pwd)/store/google-play/web"
mkdir -p "$web/out"

# Fed through the environment, not interpolated into code, so quotes in values are harmless.
NAME="$name" ADDRESS="$street, $city" ADDRESS_HTML="$street<br>$city" EMAIL="$email" \
RETENTION="$retention" DATE_DE="$(LC_ALL=de_AT.UTF-8 date '+%-d. %B %Y')" DATE_EN="$(LC_ALL=en_US.UTF-8 date '+%-d %B %Y')" \
python3 -I - "$web" <<'PY'
import os, sys, html
web = sys.argv[1]
values = {k: html.escape(os.environ[k], quote=False) if k != "ADDRESS_HTML" else os.environ[k].replace("&", "&amp;")
          for k in ["NAME", "ADDRESS", "ADDRESS_HTML", "EMAIL", "RETENTION", "DATE_DE", "DATE_EN"]}
for page in ["privacy.html", "impressum.html"]:
    text = open(f"{web}/{page}", encoding="utf-8").read()
    for key, value in values.items():
        text = text.replace(f"@@{key}@@", value)
    assert "@@" not in text, f"unfilled placeholder in {page}"
    open(f"{web}/out/{page}", "w", encoding="utf-8").write(text)
PY
echo "Wrote $web/out/privacy.html and impressum.html"
