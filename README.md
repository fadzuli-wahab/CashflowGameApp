# Player ledger

A one-page ledger and balance sheet for cash-flow board game players, built for Android tablets.

## Features

- Income statement, balance sheet and a running cash ledger that update after every action
- Actions: payday, buy/sell stock (with splits), buy/sell real estate and businesses, doodads, charity, baby, downsized, bank loans, paying off debts, collect/pay
- A meter showing passive income against total expenses
- Fast Track mode with cash flow days, a goal and buying your dream
- Undo, a searchable ledger, and a save code to move a game between devices
- Saved profession and dream presets
- **Scan a card**: Claude reads a photo of your own profession card and fills in the new game form

## Files

- `index.html`: the whole app (HTML, CSS and JavaScript in one file)

## Android app (APK)

`PlayerLedger.apk` is a real Android app that runs fully offline (no browser, no internet permission).

Install on a tablet:
1. On the tablet, open https://github.com/fadzuli-wahab/CashflowGameApp/raw/main/PlayerLedger.apk to download it (or copy the file over by USB / Google Drive).
2. Tap the downloaded file. Allow "Install unknown apps" for Chrome or Files when Android asks.
3. Tap Install. "Player Ledger" appears in the app list.

**Scan a card** in the app uses the tablet's camera (or gallery) and Google ML Kit's on-device text recognition, so it works offline. The page matches each label on the card to its number; always check the result against the card.

To rebuild after changing `index.html`: run `android\build-apk.ps1` (needs Java 21, Gradle and the Android SDK in `C:\Users\PROLIVE\android-build`; build output goes to `C:\Users\PROLIVE\android-build\out`, outside OneDrive).

## Running it

- **On claude.ai (full features):** the published artifact supports card scanning (Claude reads the photo) and presets that sync across devices signed in to the same Claude account.
- **Anywhere else** (opened as a local file or on any static host such as GitHub Pages): everything works except card scanning, and presets are saved only in that browser.

The game in progress is always saved in the browser on each device. Use the save code at the bottom of the page to back it up or move it.
