#!/bin/bash
# Gibt die nächste Version aus: höchster Tag vX.Y.Z, erhöht um patch (Standard), minor oder major.
set -euo pipefail
last=$(git tag -l 'v*' --sort=-v:refname | grep -Em1 '^v[0-9]+\.[0-9]+\.[0-9]+$' || true)
[ -n "$last" ] || { echo 1.0.0; exit; }
IFS=. read -r major minor patch <<< "${last#v}"
case ${1:-patch} in
  major) echo "$((major + 1)).0.0" ;;
  minor) echo "$major.$((minor + 1)).0" ;;
  patch) echo "$major.$minor.$((patch + 1))" ;;
  *) echo "Unbekannte Stufe: $1" >&2; exit 1 ;;
esac
