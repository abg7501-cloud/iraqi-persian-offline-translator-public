# Installing future app updates

Android only accepts an in-place update when the package ID and signing certificate match the installed app. The package ID is kept as `com.iraqipersian.translator`. Earlier GitHub Actions debug APKs were signed with temporary runner-generated debug keys, so a newly built APK cannot reliably replace one of those older installs.

The Android version code is now `3` (the visible version name remains `0.1.0`). The workflow supports a persistent release signing key through GitHub Actions repository secrets.

The app currently declares Android 7.0 (API 24) as its minimum supported OS. This enables installation on older devices, but speech recognition and text-to-speech language availability still depend on each device's installed services and language packs. Do not describe all speech features as universally offline.

## One-time signing setup

Create a private upload/signing keystore on a trusted computer. Keep a secure backup and never commit the keystore or passwords to this repository.

```bash
keytool -genkeypair -v -keystore iraqi-persian-release.jks -alias iraqi-persian -keyalg RSA -keysize 2048 -validity 10000
base64 -w 0 iraqi-persian-release.jks
```

On macOS, use `base64 < iraqi-persian-release.jks | tr -d '\\n'` for the Base64 command. On Windows PowerShell, use `[Convert]::ToBase64String([IO.File]::ReadAllBytes("iraqi-persian-release.jks"))`.

In GitHub, open **Settings → Secrets and variables → Actions** and add these repository secrets:

- `ANDROID_KEYSTORE_BASE64`: the Base64 output
- `ANDROID_KEYSTORE_PASSWORD`: the keystore password
- `ANDROID_KEY_ALIAS`: `iraqi-persian` (or the alias chosen above)
- `ANDROID_KEY_PASSWORD`: the key password

After these secrets are set, each workflow run builds and uploads a signed release APK using the same key, so later updates can install over that signed release.

## Important first installation

The previous debug APKs do not share the new persistent release key. Android cannot update across different signing certificates. To move from an old debug installation to the first stable-signed release, back up anything important and uninstall the old app once, then install the signed release APK. After that one-time switch, keep the keystore and secrets unchanged for every future update.

Until the signing secrets are configured, the workflow deliberately builds a debug APK only; it is not guaranteed to update an APK installed from a previous GitHub Actions run.
