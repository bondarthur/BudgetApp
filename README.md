# BudgetApp

A light, fast, local-only budget tracker for Android. You log a spending in a few
taps, see a color-coded donut of the month, keep per-category budgets with
warning colors, feed savings pots, and export everything to a styled multi-sheet
Excel workbook.

## Install on your phone (no app store needed)

1. Open this repo's **Actions** tab and click the latest **Build APK** run.
2. Download the **BudgetApp-debug-apk** artifact from the run page.
3. Unzip it on your phone (or download it directly on the phone).
4. When Android asks, allow **Install unknown apps** for the app you used to
   open the file (Settings → Apps → Special access → Install unknown apps).
5. Tap the APK → Install.

Everything is stored locally on the phone. No account, no internet needed.

## Build

CI builds automatically on every push to `main` (`.github/workflows/build.yml`).
Locally: `gradle assembleDebug` (JDK 17, Android SDK 35).

## Features

- Add spending: amount keypad first, date/time pre-filled, recent-3 categories,
  full category grid, optional note, instant category feedback card.
- Main screen: donut with total spent in the center, per-category budget bars
  with green/orange/red states, month switcher.
- Categories: create with color + optional monthly budget (quick chips + slider).
- Recurring expenses and savings deposits, with catch-up when the phone was off.
- Savings tab: pots, manual and automatic recurring deposits.
- History: month browsing, search, edit/delete (long-press).
- Monthly review card on the 1st (previous month total + biggest increase).
- Home-screen widget opening straight on "Add spending".
- Excel export (.xlsx): yearly summary sheet with bar chart, one color-coded
  sheet per month with a pie chart, and a savings sheet.
