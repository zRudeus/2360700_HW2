#!/usr/bin/env bash
# Build the submission zip using the project's own `gradlew submission` task
# (as described in assignment.md, section 5).
#
# Usage: ./make_zip.sh <name>          e.g. ./make_zip.sh 123456789-987654321
# Output: <repo root>/<name>.zip  (".zip" is added if missing). Prints the zip's path last.
set -euo pipefail

if [[ $# -ne 1 || -z "$1" ]]; then
    echo "Usage: $0 <zip-name>   (e.g. 123456789-987654321 or submission)" >&2
    exit 1
fi

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BASE="$ROOT/skeleton/base"
NAME="${1%.zip}.zip"
OUT="$ROOT/$NAME"

cd "$BASE"
chmod +x gradlew
rm -f submission.zip
./gradlew --console=plain submission >&2

mv -f "$BASE/submission.zip" "$OUT"
echo "Created $OUT" >&2
echo "$OUT"
