#!/usr/bin/env bash
set -euo pipefail

PACKAGE="com.iraqipersian.translator"
MODEL_ID="nllb-200-distilled-600m-int8-mobile"
SOURCE_DIR="build/nllb-model"
DEST_REL="files/model-candidates/$MODEL_ID"

test -s "$SOURCE_DIR/encoder.onnx"
test -s "$SOURCE_DIR/encoder.bin"
test -s "$SOURCE_DIR/decoder.onnx"
test -s "$SOURCE_DIR/decoder.bin"
test -s "$SOURCE_DIR/shared.bin"
test -s "$SOURCE_DIR/tokenizer.json"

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

gradle connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.iraqipersian.translator.NllbOnnxRuntimeInstrumentedTest

echo "## NLLB Android inference log"
adb logcat -d -s NllbRuntimeSmoke:I '*:S' | tail -n 50
