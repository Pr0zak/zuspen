# Zuspen

Mountain bike suspension setup for Android. Pick your fork and rear shock, enter rider weight and riding style, and
get starting air pressure, sag, and rebound and compression clicks. A symptom list ("rear kicks up on jumps") says
which dial to turn and by how many clicks. Setups are kept per bike as profiles. Ask AI (optional, with your own
Anthropic API key) suggests dial changes from a description of how the bike should feel.

Status: first build. The part catalog still covers one bike; making it general is the next step (see `docs/PLAN.md`).

## Build

```
./gradlew :app:assembleDebug :app:testDebugUnitTest
```

Release builds are signed with the key in `keystores/` (not in git). A tag `vX.Y.Z` matching `VERSION` builds the
signed APK and Play bundle in GitHub Actions; the notes come from `release-notes/X.Y.Z.md`.

Fonts: Saira Semi Condensed and JetBrains Mono, under the SIL Open Font License (`third_party/fonts/`).
