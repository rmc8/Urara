# AGENTS.md

## Commands
| Task | Command |
|------|---------|
| Single unit test | `./gradlew testDebugUnitTest --tests "com.rmc8.android.urara.ui.util.RichTextParserTest"` |
| All unit & UI tests | `./gradlew testDebugUnitTest` |
| Android lint | `./gradlew lintDebug` |
| Kotlin formatting | `./gradlew ktlintFormat` / `./gradlew ktlintCheck` |
| Build debug APK | `./gradlew assembleDebug` |
| Full CI check | `./gradlew testDebugUnitTest lintDebug ktlintCheck assembleDebug assembleRelease` |

- After changes, run `./gradlew testDebugUnitTest lintDebug ktlintCheck`; PR CI also runs `assembleDebug`, and `main` CI also runs `assembleRelease`.
- Set `JAVA_HOME` to Android Studio's bundled JBR if unset.

## External References
| Need | File |
|------|------|
| Setup & stack | `README.md` |
| Profiling guide | `docs/performance-profiling.md` |
| Debug env template | `.example.env` |
| License (GPLv3) | `LICENSE` |
| Japanese instructions | `docs/JA/AGENTS.ja.md` |

## Key Conventions
- Use GitHub Flow: create short-lived branches from `main` and merge via pull requests.
- After changes, run `./gradlew testDebugUnitTest lintDebug ktlintCheck`; PR CI also runs `assembleDebug`, and `main` CI also runs `assembleRelease`.
- Keep data boundaries testable via interfaces and fakes. ViewModel and API tests use Ktor `MockEngine`, `FakeSessionStore`, and `MainDispatcherRule`.
- Preserve `Mutex`-guarded token refresh and `didDoc` PDS URL resolution.
- Persist sessions through `SessionCipher` (Android Keystore AES-GCM); never store JWTs or DPoP keys as plaintext. Keep the `enc:v1:` legacy-plaintext read fallback.
- Add user-facing strings to `app/src/main/res/values/strings.xml` and every `app/src/main/res/values-<locale>/strings.xml` (`de`, `es`, `fr`, `ja`, `ko`, `pt`); missing translations fail lint.
- Keep large screens/components in focused same-package files (e.g. `ProfileComponents.kt`, `ComposePostComponents.kt`) instead of growing a single file.
- `AtProtoClient` is the public facade; domain XRPC calls live in internal `AtProto*Api` classes, shared auth/refresh/error handling in `AtProtoTransport`, and models are split by domain under `data/remote/model/AtProto*Models.kt`.
- Never commit `.env`, keystores, or credentials.
- Never include Bluesky trademarks or proprietary assets.
- Pushing a `v*` tag triggers `.github/workflows/release.yml` to build a signed release APK using GitHub Secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) and publish it to GitHub Releases.
