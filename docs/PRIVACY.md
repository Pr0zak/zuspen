# Zuspen privacy policy

Last updated: 22 December 2026

Zuspen is a free, open-source Android app for setting up mountain bike suspension. It is made by one person (GitHub
user Pr0zak) and is not connected with any suspension or bike maker.

## What the developer receives

Nothing. The app has no account and no advertising, and the developer has no server. Bikes, settings and questions are
never sent to the developer.

## What stays on the phone

- Bikes, setups, profiles and sag readings, with the rider's weight, riding style and wheels.
- The app's settings and any AI key entered in them. Keys are encrypted with the Android Keystore.
- A log of the app's errors.

This data is left out of Android's cloud backup. Uninstalling the app deletes it.

## What leaves the phone

| Feature | What is sent | To whom |
|---|---|---|
| Ask AI with Claude, ChatGPT or Gemini. Off until a key is entered in Settings; sent when a question is asked | The question, the fork and shock with their sizes, dials, pressures and spacers, sag readings with their dates, rider weight, riding style, wheels, the e-bike setting and the profile's name | The chosen company, with the user's own key: [Anthropic](https://www.anthropic.com/legal/privacy), [OpenAI](https://openai.com/policies/privacy-policy/) or [Google](https://policies.google.com/privacy) |
| Ask AI with Gemini Nano, on phones that have it | Nothing from the question: the answer is made on the phone | |
| Google's ML Kit, the library that runs Gemini Nano | Diagnostics and usage data: device model and Android version, app name and version, an identifier for the installation, speed and size of requests, settings and errors. Not the question or the bikes. [Google's description](https://developers.google.com/ml-kit/android-data-disclosure) | Google |
| Update check, in the version from GitHub only | A request for the list of releases | GitHub |
| Links to makers' manuals | Opens the page in the browser | The site opened |

All of it is sent over HTTPS. The developer cannot delete data held by these companies; their policies say how to ask.

## Permissions

- **Internet and network state:** for the features in the table.
- **Install packages (version from GitHub only):** to install an update after Android asks.

## Children

The app is not directed at children.

## Changes and contact

Changes to this policy are published in this file, with the date above. Questions: open an issue at
https://github.com/Pr0zak/zuspen/issues.
