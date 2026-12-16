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
    if "android.permission.RECORD_AUDIO" not in permissions:
        fail("RECORD_AUDIO is required for explicit user-initiated offline speech capture")

    queries = root.find("queries")
    if queries is not None:
        for intent in queries.findall("intent"):
            action = intent.find("action")
            if action is not None and action.get(ANDROID + "name") == "android.speech.RecognitionService":
                fail("Android network/service-based recognition query must remain absent; local Whisper is used")

    activity_sources = list((ROOT / "app/src/main/java").rglob("*.kt"))
    for source in activity_sources:
        text = source.read_text(encoding="utf-8")
        forbidden = (
            "import android.speech.SpeechRecognizer",
            "import android.speech.RecognizerIntent",
        )
        if any(token in text for token in forbidden):
            fail(f"Android service-based speech recognition must not be used in {source.relative_to(ROOT)}; local Whisper JNI is required")

        # Android TTS is allowed only as a device-local feature. The Activity
        # must delegate to the tested selector; the selector must exclude
        # network-required voices and prefer exact regional matches before
        # same-language offline fallback.
        if "import android.speech.tts.TextToSpeech" in text:
            selector_guard = "SpeechLocaleSupport.selectOfflineVoiceIndex("
            helper = ROOT / "app/src/main/java/com/iraqipersian/translator/SpeechLocaleSupport.kt"
            helper_text = helper.read_text(encoding="utf-8")
            offline_guard = "!it.value.requiresNetwork"
            regional_guard = "containsExactLocale(requestedTag"
            if selector_guard not in text:
                fail(f"TTS must use the tested offline voice selector in {source.relative_to(ROOT)}")
            if offline_guard not in helper_text or regional_guard not in helper_text:
                fail("TTS voice selector must reject network-required voices and prefer exact regional locales")

    application = root.find("application")
    if application is None:
        fail("application element is missing")
    if application.get(ANDROID + "allowBackup", "").lower() != "false":
        fail("application backup must remain disabled")
    if application.get(ANDROID + "usesCleartextTraffic", "").lower() == "true":
        fail("cleartext network traffic must not be enabled")

    if not any("WhisperNative" in source.read_text(encoding="utf-8") for source in activity_sources):
        fail("offline Whisper native recognizer is missing")
    controller = ROOT / "app/src/main/java/com/iraqipersian/translator/OfflineSpeechController.kt"
    capture_state = ROOT / "app/src/main/java/com/iraqipersian/translator/OfflineSpeechCaptureState.kt"
    capture_tests = ROOT / "app/src/test/java/com/iraqipersian/translator/OfflineSpeechCaptureStateTest.kt"
    if not controller.is_file() or not capture_state.is_file() or not capture_tests.is_file():
        fail("offline speech capture lifecycle implementation or tests are missing")
    controller_text = controller.read_text(encoding="utf-8")
    if "captureState.requestStart()" not in controller_text:
        fail("microphone capture must remain requested while the bundled model is loading")
    if "captureState.isCaptureRequested()" not in controller_text:
        fail("microphone capture must check the pending request before opening AudioRecord")
    if "captureState.markRecordingStarted()" not in controller_text:
        fail("recording UI must activate only after AudioRecord starts successfully")
    state_tests = capture_tests.read_text(encoding="utf-8")
    if "cancellationBeforeAudioRecordStartsPreventsRecording" not in state_tests:
        fail("capture cancellation-before-recording regression test is missing")
    activity = ROOT / "app/src/main/java/com/iraqipersian/translator/MainActivity.kt"
    activity_text = activity.read_text(encoding="utf-8")
    if "offlineSpeech.isCapturePending" not in activity_text:
        fail("the microphone button must allow cancelling while the model is loading")
    mic_instrumentation = ROOT / "app/src/androidTest/java/com/iraqipersian/translator/OfflineSpeechCaptureInstrumentedTest.kt"
    if not mic_instrumentation.is_file():
        fail("Android microphone capture instrumentation test is missing")
    mic_test_text = mic_instrumentation.read_text(encoding="utf-8")
    if "recordingStarted.await" not in mic_test_text or "operationFinished.await" not in mic_test_text or "recordingStopped.await" not in mic_test_text:
        fail("Android microphone capture test must wait for AudioRecord startup, stop completion and idle state")
    print("Offline policy OK: no INTERNET permission, microphone permission is explicit, offline Whisper is wired, TTS restricted to offline voices, backup disabled")


if __name__ == "__main__":
    main()
