<p align="center">
  <img src="design/logo/zuspen-valve-z-512.png" width="128" alt="Zuspen logo">
</p>

<h1 align="center">Zuspen</h1>

Mountain bike suspension setup for Android. From the fork, rear shock, rider weight and riding style it gives
starting air pressure and rebound and compression clicks, with the sag to aim for. A symptom list ("Rear kicks up on
jumps") names the dials to turn, the direction and the number of clicks. Each bike keeps its own setups as profiles.

<p align="center">
  <img src="docs/images/anim-profiles.gif" width="240" alt="Switching between two setup profiles; the dials change to match">
  &nbsp;
  <img src="docs/images/anim-dial.gif" width="240" alt="Turning the fork's low-speed compression knob one click at a time, then back to the profile's value">
  &nbsp;
  <img src="docs/images/anim-part.gif" width="240" alt="Main screen, then the pages of the fork and the shock, each with a drawing of where its dials are">
</p>

## Install

Zuspen runs on Android 11 or newer. It is not on Google Play yet, so the phone installs it from a file:

1. On the phone, open the [latest release](https://github.com/Pr0zak/zuspen/releases/latest).
2. Under **Assets**, tap the file ending in `.apk`.
3. Open the downloaded file. The first time, Android asks to allow installs from the browser: tap **Settings**, turn on
   **Allow from this source** and go back.
4. Tap **Install**. If Google Play Protect offers to scan the app, tap **Scan app**.
5. Open Zuspen, choose the fork and shock, set the weight with riding gear on, and tap **Show starting values**.

The wording differs between phones.

### Updates

Zuspen looks for a new release once a day and shows it at the top of the main screen. Tap that line, then **Update**.
The first time, Android asks to allow installs from Zuspen. Saved bikes and profiles stay. **Settings** also has a
**Check for updates** button and a switch for the daily check. Versions before 0.2.0 have no update check: install the
new file over them with the steps above.

## What it does

- **First start.** The app asks for the fork, the shock and the rider's weight with gear, then shows the starting
  values.
- **Bikes and profiles.** The bike's name at the top opens the list of bikes, to switch, add or edit one. Each bike has
  its own fork, shock, fork travel, shock stroke and e-bike setting. A row of buttons switches the profiles saved for the
  bike in use, and Edit beside them changes a profile's name, riding style or wheels. When the dials differ from the
  profile, the screen lists the changes with a Save button.
- **Rider.** The Rider line on the main screen sets the rider weight, riding style and wheels, and shows the starting
  values for them. The weight is the same for every bike and profile.
- **Dials.** The main screen has one row for the fork and one for the shock: air, compression and rebound. Knobs
  with a published click count are drawn with their range. Dials turned with a hex key or a lever are drawn that way, with the key size. Clicks are
  counted out from fully closed (turned fully clockwise). An open dial has a small drawing beside it that shows
  where the dial sits on the fork or shock.
- **Part details.** Tapping the fork or shock heading opens a page with its drawing, sizes, target sag,
  maximum pressure, dials and the maker's manuals.
- **Volume spacers.** The number of volume spacers (FOX, Marzocchi) or Bottomless Tokens (RockShox) in the fork and shock
  is kept with each profile, up to the maker's maximum for the travel or stroke. Forks start at the factory count. The spacer button in the Air tile sets it.
- **Manuals.** A part's page links to the maker's own manual for its model years; links open in the browser.
- **Starting values.** Fork pressure and rebound come from the maker's chart for the rider's weight, with the
  maker's e-bike values where there are any; RockShox values also depend on fork travel. Shock pressure starts at the makers' rule of rider
  weight in pounds as psi. Plush, Enduro and Park move air and compression from there; Park also slows rebound.
- **Sag.** A measured sag in mm is shown as a percentage of travel against the target, with a pressure to try
  next, half of the calculated change.
- **Symptoms.** Each symptom names the dials to turn, the direction and the number of clicks, or the change in
  volume spacers, with Undo.
- **Ask AI (optional).** A description of how the bike should feel gets suggested air and dial changes, from
  Claude, ChatGPT or Gemini with the rider's own API key, or from Gemini Nano on phones that have it (no key, no
  internet). Gemini Nano picks the problem from a list and the app sets the dials; the others suggest the values
  themselves. One answer changes a dial by at most 3 clicks and air by at most 20%, inside each dial's range (0–99
  clicks where the maker publishes no count).
- **Theme and units.** Light, dark, or as the phone is set; rider weight in pounds or kilograms.

## Screens

| | Dark | Light |
|---|---|---|
| Fork and shock dials | <img src="docs/images/dark-main.png" width="220" alt="Main screen, dark"> | <img src="docs/images/light-main.png" width="220" alt="Main screen, light"> |
| Switching bikes | <img src="docs/images/dark-menu.png" width="220" alt="List of bikes, dark"> | <img src="docs/images/light-menu.png" width="220" alt="List of bikes, light"> |
| Fork page | <img src="docs/images/dark-part.png" width="220" alt="Page about the fork, dark"> | <img src="docs/images/light-part.png" width="220" alt="Page about the fork, light"> |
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
as "—". Other makers are not in the catalog yet.

## Privacy

Setups, profiles and sag readings are kept on the phone; Android backup is off. API keys are stored encrypted with
the Android Keystore. Ask AI sends the question to the chosen AI with the setup: fork and shock models, travel and
stroke, dials and levers, volume spacers, sag readings with their dates, rider weight, riding style, wheels, the e-bike setting and
the active profile's name. Gemini Nano answers on the phone. The daily update check asks GitHub for this repo's list of releases and sends nothing
about the rider or the bikes. The app has no account and no analytics of its own;
Google's ML Kit, the library behind Gemini Nano, sends Google diagnostics about the device and its own use. The full
[privacy policy](docs/PRIVACY.md) lists what is sent and to whom.

## Build

```
./gradlew :app:assembleGithubDebug :app:testGithubDebugUnitTest
```

There are two builds: `github` updates itself from the releases here, and `play` is for Google Play and has no updater.
Release builds are signed with the key in `keystores/` (not in git). A tag `vX.Y.Z` matching `VERSION` builds the
signed APK and Play bundle in GitHub Actions; the notes come from `release-notes/X.Y.Z.md`.

## Credits

Zuspen was built with [Claude Code](https://claude.com/claude-code), including the logo and the drawings.

## License

[GPL-3.0](LICENSE). FOX, RockShox, Marzocchi and the other product names belong to their owners; Zuspen is not
connected with them. The drawings are Zuspen's own.

Fonts: Saira Semi Condensed and JetBrains Mono, under the SIL Open Font License (`third_party/fonts/`).
