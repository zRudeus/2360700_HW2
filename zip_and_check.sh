#!/usr/bin/env bash
# Create the submission zip (make_zip.sh), then grade it with selfCheck.py.
#
# Usage: ./zip_and_check.sh [name (default 326227352-342743036)] [extra selfCheck.py args, e.g. --java-home /path/to/jdk21]
#
# selfCheck.py runs inside ./check, which must contain:
#   App-test/grades-test/src/test, App-test/books-test/src/test   (the tests to run)
#   storage/                                                      (LineStorage impl + LineStorageModule)
# If these are missing, they are created from the skeleton's example tests and from
# your own library/.../books/external code. Replace them with the staff's versions if you get them.
# Results are written to ./check/selfCheck-results/.
set -euo pipefail


ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BASE="$ROOT/skeleton/base"
CHECK="$ROOT/check"
NAME="${1:-326227352-342743036}"
[[ $# -gt 0 ]] && shift

# 1. Zip
ZIP="$("$ROOT/make_zip.sh" "$NAME")"

# 2. Prepare the check directory
mkdir -p "$CHECK"
for module in grades-test books-test; do
    if [[ ! -d "$CHECK/App-test/$module/src/test" ]]; then
        mkdir -p "$CHECK/App-test/$module/src"
        cp -r "$BASE/$module/src/test" "$CHECK/App-test/$module/src/test"
        echo "Created App-test/$module from the skeleton's example tests" >&2
    fi
done
if [[ ! -d "$CHECK/storage" ]]; then
    mkdir -p "$CHECK/storage/src/main/kotlin"
    cp -r "$BASE/library/src/main/kotlin/il" "$CHECK/storage/src/main/kotlin/"
    # keep only the storage package
    find "$CHECK/storage/src/main/kotlin" -name '*.kt' ! -path '*/books/external/*' -delete
    find "$CHECK/storage/src/main/kotlin" -type d -empty -delete
    echo "Created storage/ from your library's books/external package" >&2
fi
cp -f "$ROOT/selfCheck.py" "$CHECK/selfCheck.py"

# selfCheck grades every zip in the directory, so keep only this one.
rm -f "$CHECK"/*.zip "$CHECK"/*.ZIP
cp -f "$ZIP" "$CHECK/"

# 3. Self check
cd "$CHECK"
python3 selfCheck.py "$@"
