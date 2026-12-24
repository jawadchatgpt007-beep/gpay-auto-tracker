# GPay Auto Tracker (Android)

A simple, offline Android app that automatically captures **Google Pay, PhonePe, Paytm, BHIM, and bank/SMS payment notifications** and sorts your expenses into categories.

> **Why no GPay login?** Google Pay does not provide a personal transaction API. This app uses Android's built-in `NotificationListenerService` to read payment notifications **locally on your phone** — no account linking, no cloud, no tracking.

## Features
- **Simple 3-tab interface** (Material 3, light & dark mode)
  - **Home** — This month's total spent, received, transaction count, top category bars, and recent expenses.
  - **History** — Search expenses, filter by category chips, tap any item to re-categorize or delete, and export to **CSV**.
  - **Rules** — Add custom keyword → category rules (e.g., `chai → Food`, `gym → Health`) that automatically tag past and future expenses.
- **Smart auto-categorizer** — Pre-loaded with common Indian merchants (Zomato, Swiggy, Blinkit, Zepto, Uber, Rapido, Ola, Jio, Airtel, Amazon, Flipkart, Myntra, Netflix, Apollo, DMart, and more).
- **Duplicate protection** — Ignores duplicate alerts posted within 90 seconds (e.g. when both GPay and your bank notify for the same payment).
- **Promo/OTP filter** — Skips OTPs, cashback ads, collect requests, and failed payments.
- **Built-in tester** — Tap `+` → **Paste Alert** to test any GPay notification or bank SMS.

## Download & Install the APK (via GitHub Actions)
1. Open the **Actions** tab in this repository.
2. Click the latest green **Build Android APK** workflow run.
3. Under **Artifacts**, download **GPay-Auto-Tracker-APK**.
4. Unzip it on your phone and install `app-debug.apk`.
5. Open **GPay Auto Tracker** and tap **Enable Notification Access**.

*(On Android 13+, if "Notification access" is greyed out for a sideloaded app, go to **Settings → Apps → GPay Auto Tracker → ⋮ (top-right) → Allow restricted settings**, then enable Notification Access.)*

## Build Locally
Requires JDK 17 and Android SDK (API 34).

```bash
gradle testDebugUnitTest assembleDebug
```
*(Or open the folder directly in Android Studio.)*

The APK will be generated at:
`app/build/outputs/apk/debug/app-debug.apk`
