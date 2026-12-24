# Publishing to Samsung Galaxy Store (Free)

Samsung Galaxy Store has **no developer registration fee** and lets you upload a signed APK directly at [seller.samsungapps.com](https://seller.samsungapps.com/).

---

## Step 1: Turn on the Free Privacy Policy (GitHub Pages)
1. Open your repo on GitHub → **Settings → Pages**.
2. Under **Build and deployment**, select **Deploy from a branch** → branch **`main`**, folder **`/docs`** → click **Save**.
3. Your privacy policy URL will be live at:
   `https://jawadchatgpt007-beep.github.io/gpay-auto-tracker/privacy-policy.html`

---

## Step 2: Create a Permanent Signing Keystore (One Time)
Store reviews require a **permanently signed Release APK** (not a temporary debug key).

Run this on any computer with Java installed (or in GitHub Codespaces):
```bash
keytool -genkey -v -keystore release.jks -alias upi-tracker \
  -keyalg RSA -keysize 2048 -validity 10000
```
Convert it to base64:
```bash
base64 -w 0 release.jks
```
Then add these 4 **Repository Secrets** in GitHub → **Settings → Secrets and variables → Actions**:
- `RELEASE_KEYSTORE_BASE64` — the base64 output above
- `RELEASE_KEYSTORE_PASSWORD` — your keystore password
- `RELEASE_KEY_ALIAS` — `upi-tracker`
- `RELEASE_KEY_PASSWORD` — your key password

> Keep a safe backup of `release.jks` and the passwords—you need the same key for every future update.

---

## Step 3: Download the Signed Release APK
After pushing (or clicking **Run workflow** in the **Actions** tab), download **`Auto-UPI-Tracker-Release-APK`** from the run's **Artifacts**.

---

## Step 4: Submit on Samsung Seller Portal
Go to [seller.samsungapps.com](https://seller.samsungapps.com/) → **Add New App** → **Android**.

### Suggested Store Listing (Trademark-Safe)
*Avoid using "GPay" or "Google Pay" in the public store title.*
- **App Title:** `Auto UPI Expense Tracker`
- **Category:** `Finance`
- **Price:** `Free`
- **Short Description:** `Automatically log & categorize UPI and bank alerts offline.`
- **Full Description:**
  > Track your daily UPI and bank spending automatically — without linking your bank account or sharing any data online.
  >
  > Auto UPI Expense Tracker reads payment notifications locally on your phone (using Android Notification Access) and neatly sorts expenses into Food, Groceries, Transport, Bills, Shopping, Health, and custom categories.
  >
  > Key features:
  > • 100% offline & private — no cloud, no ads, no trackers
  > • Automatic categorization with editable keyword rules
  > • Month switcher & Today's spending summary
  > • Instant capture alerts to fix a category in 1 tap
  > • App Lock (Fingerprint / Face / PIN)
  > • Home screen widget showing Today & This month spend
  > • Light, Dark & System theme + CSV export
- **Privacy Policy URL:** `https://jawadchatgpt007-beep.github.io/gpay-auto-tracker/privacy-policy.html`
- **Support Email / URL:** your email or GitHub issues URL

### Required Assets
- **App Icon:** `512 × 512` PNG
- **Screenshots:** 2–8 phone screenshots (you can use screenshots directly from your Samsung phone!)
- **Binary:** Upload the signed `app-release.apk`
