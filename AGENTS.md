# AGENTS.md

## Commands
| Task | Command |
|------|---------|
| Single unit test | `./gradlew testDebugUnitTest --tests "com.rmc8.android.urara.ui.util.RichTextParserTest"` |
| All unit & UI tests | `./gradlew testDebugUnitTest` |
| Build debug APK | `./gradlew assembleDebug` |

- Set `JAVA_HOME` to Android Studio's bundled JBR if unset.

## External References
| Need | File |
|------|------|
| Setup & stack | `README.md` |
| Debug env template | `.example.env` |
| License (GPLv3) | `LICENSE` |
| Japanese instructions | `docs/JA/AGENTS.ja.md` |

## Key Conventions
- Use GitHub Flow: create short-lived branches from `main` and merge via pull requests.
- Keep data boundaries testable via interfaces and fakes, and run `./gradlew testDebugUnitTest` after changes.
- Preserve `Mutex`-guarded token refresh and `didDoc` PDS URL resolution.
- Never commit `.env`, keystores, or credentials.
- Never include Bluesky trademarks or proprietary assets.
