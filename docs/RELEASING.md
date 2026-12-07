# Releasing

Push a version tag and GitHub Actions builds the APK and attaches it to a Release:

```bash
git tag v1.0.0
git push origin v1.0.0
```

The tag name becomes the app's version (`v1.0.0` gives versionName `1.0.0`); the CI run number is the versionCode.

## Signing (recommended)

Android only installs an update over an existing install when both APKs are signed with the same key. Without
signing secrets the workflow signs with a throwaway debug key, so each release has a different key and
people must uninstall before updating. To keep one key:

```bash
keytool -genkeypair -v -keystore release.jks -alias linkshelf -keyalg RSA -keysize 2048 -validity 10000
base64 -i release.jks | pbcopy   # macOS; on Linux: base64 -w0 release.jks
```

Add these in GitHub: Settings > Secrets and variables > Actions:

| Secret | Value |
|---|---|
| `KEYSTORE_BASE64` | the base64 text from above |
| `KEYSTORE_PASSWORD` | the keystore password |
| `KEY_ALIAS` | `linkshelf` |
| `KEY_PASSWORD` | the key password |

Keep `release.jks` somewhere safe and never commit it (`.gitignore` already skips `*.jks`).
