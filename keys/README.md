# FolioPDF Signing Key & Unlimited Google Drive Access Setup

This folder is checked by `.github/workflows/build-apk.yml` when building APKs on GitHub Actions so every APK build keeps the exact same SHA-1 fingerprint for Google Drive sign-in.

> **Security Note:** Never commit private signing keystores or OAuth client secrets to a **public** GitHub repository. Prefer **Option A (GitHub Actions Secret)** below so your signing key stays encrypted and private.

---

## 1. Keystore Setup for GitHub Actions (Fixes `APK signing key mismatch (code 10)`)

`.github/workflows/build-apk.yml` resolves the signing keystore in this priority order:

1. **GitHub Actions Secret `DEBUG_KEYSTORE_BASE64`** *(Recommended & most secure)*
2. `keys/debug.keystore` *(only if using a private repository)*
3. `keys/debug.keystore.base64` *(only if using a private repository)*
4. Root `debug.keystore.base64`

### Option A — Recommended (Encrypted GitHub Secret)
1. Encode your keystore on your computer:
   ```bash
   base64 -w 0 debug.keystore
   ```
2. In your GitHub repo, open **Settings → Secrets and variables → Actions → New repository secret**.
3. Create secret name `DEBUG_KEYSTORE_BASE64` and paste the base64 output.
4. Trigger **Build and Release APK** in the **Actions** tab and note the `SHA1:` printed in the **"Ensure debug keystore exists"** log step.

### Option B — Private Repo `keys/` Folder
Only in a **private** repository, you may place either `debug.keystore` or `debug.keystore.base64` inside this `keys/` directory (with alias `androiddebugkey`, storepass/keypass `android`).

---

## 2. Enable Unlimited Google Drive Users (Google Cloud Console)

FolioPDF supports unlimited Google accounts in-app. To allow **any Google user** (not just 100 test accounts) to sign in to Google Drive:

1. Open [Google Cloud Console](https://console.cloud.google.com/) and select your project.
2. Enable **Google Drive API** under **APIs & Services → Library**.
3. Go to **APIs & Services → Credentials → Create Credentials → OAuth client ID**:
   - **Application type:** `Android`
   - **Package name:** `com.aistudio.foliopdf.kxmvtr`
   - **SHA-1 certificate fingerprint:** paste the exact `SHA1` printed by the GitHub Actions workflow (or shown in FolioPDF's sign-in error screen).
4. Go to **Google Auth Platform → Audience** (OAuth Consent Screen):
   - Set **User Type** to **External**.
   - Click **Publish App** to move the status from **Testing** (capped at 100 test users) to **In Production** (unlimited users).
   - If requested by Google for the Drive scope, submit the OAuth app verification form (privacy policy URL + short demo video).
