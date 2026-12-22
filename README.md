# Zuspen

Mountain bike suspension setup for Android. From the fork, rear shock, rider weight and riding style it gives
starting air pressure and rebound and compression clicks, with the sag to aim for. A symptom list ("Rear kicks up on
jumps") names the dials to turn, the direction and the number of clicks. Each bike keeps its own setups as profiles.

<p align="center">
  <img src="docs/images/anim-profiles.gif" width="240" alt="Switching between two setup profiles; the dials change to match">
  &nbsp;
  <img src="docs/images/anim-dial.gif" width="240" alt="Turning the fork's low-speed compression knob one click at a time, then back to the profile's value">
  &nbsp;
  <img src="docs/images/anim-theme.gif" width="240" alt="Main screen in the dark and light themes">
</p>

## What it does

- **First start.** A new phone asks for the fork, the shock and the rider's weight with gear, then shows the
  starting values.
- **Bikes and profiles.** The bike's name at the top opens the list of bikes, to switch, add or edit one. A row of
  buttons switches the profiles saved for the bike in use. Each bike has its own fork, shock, fork travel, shock
  stroke, wheels and e-bike setting. The screen shows how far the dials are from the chosen profile.
- **Dials.** The main screen has one row for the fork and one for the shock: air, compression and rebound. Knobs
  with a published click count are drawn with their range. Hex sockets and turning levers are drawn as such, with the key size. Clicks are
  counted out from fully closed (turned fully clockwise). An open dial has a small drawing beside it that shows
  where the dial sits on the fork or shock.
- **Part details.** Tapping the fork or shock heading opens a page with its drawing (39 of the 56 parts have one), sizes, target sag,
  maximum pressure, dials and the maker's manuals.
- **Volume spacers.** The number of volume spacers (FOX, Marzocchi) or Bottomless Tokens (RockShox) in the fork and shock
  is kept with each profile, under Air, up to the maker's maximum for the travel or stroke. Forks start at the factory count.
- **Manuals.** Each part links to the maker's own manual for its model years; links open in the browser.
- **Starting values.** Fork pressure and rebound come from the maker's chart for the rider's weight, with its e-bike
  values where it gives them; RockShox's also depend on fork travel. Shock pressure starts at the makers' rule of rider
  weight in pounds as psi. Plush, Enduro and Park move air and compression from there; Park also slows rebound.
- **Sag.** A measured sag in mm is shown as a percentage of travel against the target, with a pressure to try
  next: half of the full change, since an air spring firms up as it compresses.
- **Symptoms.** Each symptom names the dials to turn, the direction and the number of clicks, or the change in
  volume spacers, with Undo.
- **Ask AI (optional).** A description of how the bike should feel gets suggested air and dial changes, from
  Claude, ChatGPT or Gemini with the rider's own API key, or from Gemini Nano on phones that have it (no key, no
  internet). Suggestions are kept inside each dial's range (0–99 clicks where the maker publishes no count).
- **Theme and units.** Light, dark, or as the phone is set; rider weight in pounds or kilograms.

## Screens

| | Dark | Light |
|---|---|---|
| Fork and shock dials | <img src="docs/images/dark-main.png" width="220" alt="Main screen, dark"> | <img src="docs/images/light-main.png" width="220" alt="Main screen, light"> |
| Switching bikes | <img src="docs/images/dark-menu.png" width="220" alt="List of bikes, dark"> | <img src="docs/images/light-menu.png" width="220" alt="List of bikes, light"> |
| Fork compression dial | <img src="docs/images/dark-dial.png" width="220" alt="Fork compression dial, dark"> | <img src="docs/images/light-dial.png" width="220" alt="Fork compression dial, light"> |
| Fork, shock and travel | <img src="docs/images/dark-bike.png" width="220" alt="Bike sheet, dark"> | <img src="docs/images/light-bike.png" width="220" alt="Bike sheet, light"> |
| Symptoms | <img src="docs/images/dark-diagnose.png" width="220" alt="Symptom list, dark"> | <img src="docs/images/light-diagnose.png" width="220" alt="Symptom list, light"> |
| Settings | <img src="docs/images/dark-settings.png" width="220" alt="Settings, dark"> | <img src="docs/images/light-settings.png" width="220" alt="Settings, light"> |

## Parts

The catalog (`app/src/main/assets/suspension-catalog.json`) has FOX forks (34 FLOAT and Rhythm, 34SL, 36 GRIP X2
and GRIP, 38 GRIP X2, 40 GRIP X2 and GRIP, AWL HD) and shocks (Float X Factory and Performance, Float Performance, Float Rhythm, Float X2);
Marzocchi forks (Super Z, Bomber Z1 and Z2) and the Bomber Air shock; and RockShox forks (ZEB, Lyrik and Pike from Base to
Ultimate, Psylo, Domain Gold) and shocks (Super Deluxe, Vivid and Deluxe). Dials
have the colors of the real ones where photos show them. Where each number comes from is in [`docs/PARTS.md`](docs/PARTS.md). A starting click the maker does not publish is shown
as "—", not guessed. Other makers are not in the catalog yet.

## Privacy

Setups, profiles and sag readings are kept on the phone; Android backup is off. API keys are stored encrypted with
the Android Keystore. Ask AI sends the question to the chosen AI with the setup: fork and shock models, travel and
stroke, dials and levers, volume spacers, sag readings with their dates, rider weight, riding style, wheels, the e-bike setting and
the active profile's name. Gemini Nano answers on the phone. The app has no account and no analytics.

## Build

```
./gradlew :app:assembleDebug :app:testDebugUnitTest
```

Release builds are signed with the key in `keystores/` (not in git). A tag `vX.Y.Z` matching `VERSION` builds the
signed APK and Play bundle in GitHub Actions; the notes come from `release-notes/X.Y.Z.md`.

Plan and decisions: [`docs/PLAN.md`](docs/PLAN.md).

Fonts: Saira Semi Condensed and JetBrains Mono, under the SIL Open Font License (`third_party/fonts/`).
