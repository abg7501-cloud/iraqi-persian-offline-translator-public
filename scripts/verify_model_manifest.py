#!/usr/bin/env python3
"""Check that the pinned NLLB JSON manifest and Kotlin metadata agree."""
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MANIFEST = ROOT / "docs/model-packages/nllb-200-distilled-600m-int8-mobile.manifest.json"
KOTLIN = ROOT / "app/src/main/java/com/iraqipersian/translator/NllbCandidatePackage.kt"


def fail(message: str) -> None:
    raise SystemExit(f"Model manifest check failed: {message}")


def main() -> None:
    manifest = json.loads(MANIFEST.read_text(encoding="utf-8"))
    kotlin = KOTLIN.read_text(encoding="utf-8")

    expected_names = {
        "encoder.onnx", "encoder.bin", "decoder.onnx",
        "decoder.bin", "shared.bin", "tokenizer.json",
    }
    if manifest.get("schemaVersion") != 1:
        fail("unsupported or missing schemaVersion")
    if manifest.get("status") != "integrated-experimental":
        fail("status must describe the connected experimental NLLB runtime")
    policy = manifest.get("distributionPolicy", {})
    if any(policy.get(key) is not False for key in ("bundledInApk", "downloadedByApp", "enabledByDefault")):
        fail("candidate package must remain optional, local-import only, and disabled by default")
    if not isinstance(manifest.get("files"), list):
        fail("files must be a JSON array")
    listed_names = [item.get("name") for item in manifest["files"] if isinstance(item, dict)]
    if len(listed_names) != len(manifest["files"]) or set(listed_names) != expected_names or len(listed_names) != len(expected_names):
        fail("JSON manifest must list exactly the six pinned candidate files")

    constants = {
        "PACKAGE_ID": manifest["packageId"],
        "SOURCE_REVISION": manifest["model"]["sourceRevision"],
        "IRAQI_LANGUAGE_CODE": manifest["model"]["languageCodes"]["iraqiArabic"],
        "PERSIAN_LANGUAGE_CODE": manifest["model"]["languageCodes"]["persian"],
        "TOTAL_SIZE_BYTES": manifest["totalSizeBytes"],
    }
    for name, expected in constants.items():
        match = re.search(rf'const val {name} = "([^"]+)"', kotlin) if isinstance(expected, str) else re.search(
            rf"const val {name} = (\d+)L", kotlin
        )
        if not match:
            fail(f"Kotlin constant {name} is missing or malformed")
        actual = match.group(1)
        if isinstance(expected, int):
            actual = int(actual)
        if actual != expected:
            fail(f"{name} differs: Kotlin={actual!r}, JSON={expected!r}")

    kotlin_files = {
        name: (int(size), digest.lower())
        for name, size, digest in re.findall(
            r'ModelFileSpec\("([^"]+)", (\d+)L, "([0-9a-fA-F]{64})"\)', kotlin
        )
    }
    manifest_files = {
        item["name"]: (item["sizeBytes"], item["sha256"].lower())
        for item in manifest["files"]
    }
    if len(kotlin_files) != len(re.findall(r"ModelFileSpec\(", kotlin)):
        fail("Kotlin file entries contain malformed or duplicate declarations")
    if len(manifest_files) != len(manifest["files"]):
        fail("JSON manifest contains duplicate file names")
    if kotlin_files != manifest_files:
        fail(f"file entries differ (Kotlin={sorted(kotlin_files)}, JSON={sorted(manifest_files)})")
    if sum(size for size, _ in manifest_files.values()) != manifest["totalSizeBytes"]:
        fail("JSON totalSizeBytes does not equal the sum of file sizes")

    print(f"Model manifest OK: {len(manifest_files)} files, {manifest['totalSizeBytes']} bytes")


if __name__ == "__main__":
    main()
