#!/usr/bin/env bash
# Install the pinned model into app-private storage, then run all instrumentation tests.
set -euo pipefail

PACKAGE="com.iraqipersian.translator.standalone"
MODEL_ID="nllb-200-distilled-600m-int8-mobile"
SOURCE_DIR="build/nllb-model"
DEST_REL="files/model-candidates/$MODEL_ID"

for name in encoder.onnx encoder.bin decoder.onnx decoder.bin shared.bin tokenizer.json; do
  test -s "$SOURCE_DIR/$name"
done

cat > "$SOURCE_DIR/SHA256SUMS" <<'SUMS'
c776129b906fff1a29cddde26d7f6b1980fba3a91da5963ff759e8aba338f192  encoder.onnx
17b46e94fb7bf5cce244356d3a45d4d2c99b22791d82d0a9d3bda937406da85b  encoder.bin
2ff9baa71ae0ff15f848fc71e7e30c2753afffa4c1481cd42e6bca671f76d6bb  decoder.onnx
a5a9a6cfcbb7bcccf09bef86ead95ba0e6e6bfb993b005631e4fc57b72e6f053  decoder.bin
db4bec614ad38a9aacbb3c5be9e7dffb55630050b9e3994025759c5668bfd60a  shared.bin
8ac789ad7dabea44d41537822d48c516ba358374c51813e2cba78c006e150c94  tokenizer.json
SUMS
(cd "$SOURCE_DIR" && sha256sum -c SHA256SUMS)

gradle installDebug
adb shell mkdir -p /data/local/tmp/nllb-model
adb push "$SOURCE_DIR/." /data/local/tmp/nllb-model/
adb shell run-as "$PACKAGE" mkdir -p "$DEST_REL"
for name in encoder.onnx encoder.bin decoder.onnx decoder.bin shared.bin tokenizer.json; do
  adb shell run-as "$PACKAGE" cp "/data/local/tmp/nllb-model/$name" "$DEST_REL/$name"
done

set +e
gradle connectedDebugAndroidTest
test_status=$?

echo "## Android emulator diagnostics"
echo "### Relevant logcat crash, native-signal and instrumentation lines"
adb logcat -b all -d -v threadtime | grep -E "FATAL EXCEPTION|AndroidRuntime|am_crash|am_anr|am_proc_died|INSTRUMENTATION|Instrumentation|Process:|ClassNotFoundException|NoClassDefFoundError|Fatal signal|crash_dump|tombstoned|libc|DEBUG|Force finishing|died:" | tail -n 800 || true
echo "### Connected device state"
adb devices -l || true
adb shell getprop sys.boot_completed || true
echo "### Android test result files"
find app/build/outputs/androidTest-results app/build/reports/androidTests -type f 2>/dev/null | sort | head -n 100 || true

echo "### Validate instrumentation XML results"
python3 - <<'PY'
from pathlib import Path
import sys
import xml.etree.ElementTree as ET

root = Path("app/build/outputs/androidTest-results/connected/debug")
reports = sorted(root.glob("TEST-*.xml"))
if not reports:
    print(f"ERROR: no instrumentation XML report found under {root}")
    sys.exit(1)

total = failures = errors = skipped = 0
names = []
for report in reports:
    try:
        tree = ET.parse(report)
    except ET.ParseError as exc:
        print(f"ERROR: malformed instrumentation report {report}: {exc}")
        sys.exit(1)
    suite = tree.getroot()
    cases = suite.findall(".//testcase")
    total += len(cases)
    failures += len(suite.findall(".//failure"))
    errors += len(suite.findall(".//error"))
    skipped += len(suite.findall(".//skipped"))
    names.extend(case.get("name", "<unnamed>") for case in cases)

print(f"Instrumentation XML summary: tests={total}, failures={failures}, errors={errors}, skipped={skipped}")
for name in names:
    print(f"INSTRUMENTATION TEST: {name}")

if total != 13 or failures or errors or skipped:
    print("ERROR: expected exactly 13 completed instrumentation tests with no failures, errors, or skips.")
    sys.exit(1)
PY
report_status=$?

if [ "$test_status" -ne 0 ]; then
  exit "$test_status"
fi
exit "$report_status"
