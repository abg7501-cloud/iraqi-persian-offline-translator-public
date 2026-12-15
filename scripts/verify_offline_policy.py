#!/usr/bin/env python3
"""Guard the app's declared offline/privacy manifest contract."""
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MANIFEST = ROOT / "app/src/main/AndroidManifest.xml"
ANDROID = "{http://schemas.android.com/apk/res/android}"
TOOLS = "{http://schemas.android.com/tools}"


def fail(message: str) -> None:
    raise SystemExit(f"Offline policy check failed: {message}")


def main() -> None:
    try:
        root = ET.parse(MANIFEST).getroot()
    except (ET.ParseError, OSError) as exc:
        fail(f"cannot parse Android manifest: {exc}")

    # A tools:node="remove" entry is a manifest-merger directive, not a
    # permission granted to the app. Ignore these directives when checking
    # permissions explicitly requested by the app's own manifest.
    permissions = {
        node.get(ANDROID + "name")
        for node in root.findall("uses-permission")
        if node.get(TOOLS + "node") != "remove"
    }
    if "android.permission.INTERNET" in permissions:
        fail("INTERNET permission must not be declared")
    if "android.permission.RECORD_AUDIO" in permissions:
        fail("RECORD_AUDIO must remain absent while speech recognition is disabled")

    queries = root.find("queries")
    if queries is not None:
        for intent in queries.findall("intent"):
            action = intent.find("action")
            if action is not None and action.get(ANDROID + "name") == "android.speech.RecognitionService":
                fail("speech recognition service query must remain absent while speech is disabled")

    activity_sources = list((ROOT / "app/src/main/java").rglob("*.kt"))
    for source in activity_sources:
        text = source.read_text(encoding="utf-8")
        forbidden = (
            "import android.speech.SpeechRecognizer",
            "import android.speech.RecognizerIntent",
        )
        if any(token in text for token in forbidden):
            fail(f"speech recognition API must remain disabled in {source.relative_to(ROOT)}")

        # Android TTS is allowed only as a device-local feature: the app must
        # reject network-required voices and require an exact regional locale.
        if "import android.speech.tts.TextToSpeech" in text:
            offline_guard = "!it.isNetworkConnectionRequired"
            regional_guard = "SpeechLocaleSupport.containsExactLocale(localeTag"
            if offline_guard not in text or regional_guard not in text:
                fail(f"TTS must require an exact regional voice with no network in {source.relative_to(ROOT)}")

    application = root.find("application")
    if application is None:
        fail("application element is missing")
    if application.get(ANDROID + "allowBackup", "").lower() != "false":
        fail("application backup must remain disabled")
    if application.get(ANDROID + "usesCleartextTraffic", "").lower() == "true":
        fail("cleartext network traffic must not be enabled")

    print("Offline policy OK: no INTERNET or microphone permission, speech recognition absent, TTS restricted to exact offline voices, backup disabled")


if __name__ == "__main__":
    main()
