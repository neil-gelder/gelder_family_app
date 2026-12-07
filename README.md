# Gelders: family app

An Android app for the Gelder family, built with Kotlin, Jetpack Compose and Firebase, in a soft pastel style.

## What it does

* **Today**: the day's schedule. Shared Google Calendar appointments, plus lighter "remember" notes such as PE day. Notes stay in the app only. They can repeat every week, move to another day (just this week, or permanently change the weekday), or be skipped.
* **Calendar**: month view with dots for appointments (lavender) and notes (peach). Tap a day to see and add things.
* **Shopping**: one shared list, grouped into sections (Bakery, Dairy & Alternatives, and so on). Anyone can add or swipe-to-delete items and tick them off in the shop. Updates appear live on every phone. The menu can hide ticked items, untick everything or remove ticked items.
* **7am summary**: every morning at 7am a notification lists what's on today.

## One-time setup (about 30 minutes, no Android Studio needed)

GitHub builds the app in the cloud, and Firebase App Distribution sends each new version to everyone's phone.

### 1. Firebase project
1. Go to https://console.firebase.google.com, choose **Add project**, name it `gelder-family-app`. Analytics can be off.
2. Click the **Android** icon to add an app. Package name: `com.gelder.familyapp`, nickname `Gelders`. Click **Register app**, then just click **Next / Continue** through the remaining steps. Skip the config-file and SDK steps, because the code already has them.
3. **Build → Authentication → Get started → Sign-in method → Google → Enable → Save**.
4. ⚙️ **Project settings → General → Your apps → Gelders → Add fingerprint**, and paste the SHA-1 from `private-signing/README-PRIVATE.txt`. Add the SHA-256 from the same file too.
5. Still on that page, click **google-services.json** to download it. Do this *after* steps 3 and 4, because the file includes the sign-in settings. Don't put it in the repo: it goes into the `GOOGLE_SERVICES_JSON` GitHub secret (section 4).
6. **Build → Firestore Database → Create database**, production mode, region `europe-west2` (London).
7. In Firestore **Rules**, paste `firestore.rules` from this repo, put the family's Gmail addresses in, and **Publish**. Edit the addresses only in the Firebase console, not in the public repo.
8. **Release & Monitor → App Distribution → Get started**. Under **Testers & Groups**, create a group (this project uses the group id `users`) and add everyone's email.

### 2. Google Calendar API
1. https://console.cloud.google.com, then pick the same project.
2. **APIs & Services → Library → Google Calendar API → Enable**.
3. **APIs & Services → OAuth consent screen**: *External*, app name "Gelders", your email. Add each family member as a **Test user**.

### 3. A key so GitHub can send builds to Firebase
1. Google Cloud console → **IAM & Admin → Service accounts → Create service account**, name it `github-builds`.
2. Give it the role **Firebase App Distribution Admin**.
3. Open it → **Keys → Add key → JSON**. A file downloads.

### 4. GitHub secrets
Repo → **Settings → Secrets and variables → Actions → New repository secret**, then add:

| Secret | Value |
|---|---|
| `GOOGLE_SERVICES_JSON` | whole contents of `google-services.json` |
| `FIREBASE_APP_ID` | Firebase → Project settings → Your apps → *App ID* (starts `1:`) |
| `FIREBASE_SERVICE_ACCOUNT_JSON` | whole contents of the key file from step 3 |
| `SIGNING_KEYSTORE_BASE64` | contents of `private-signing/KEYSTORE_BASE64.txt` |
| `SIGNING_STORE_PASSWORD` | from `private-signing/README-PRIVATE.txt` |
| `SIGNING_KEY_ALIAS` | `gelders` |
| `SIGNING_KEY_PASSWORD` | from `private-signing/README-PRIVATE.txt` |

Back up the `private-signing/` folder somewhere safe. It is never pushed to GitHub, and if it's lost, updates can't install over the existing app.

### 5. Build and install
1. GitHub → **Actions → Build app → Run workflow**. It also runs on every push to `main`.
2. Each family member gets an email from Firebase. On their Android phone they accept it, install **Firebase App Tester** when asked, then tap **Download** on Gelders. Android will ask to allow installs from App Tester once.
3. New versions show up in App Tester with a notification. Tap **Update**.

Each build's APK can also be downloaded from the run's page on the Actions tab.

### The shared calendar
Use an existing shared Google Calendar, or create one at calendar.google.com (**Other calendars → + → Create new calendar**). Share it with each family member and give them *Make changes to events*. After the first sign-in, a welcome screen asks which calendar is the family's main one. It lists the calendars the signed-in Google account can edit. The choice is saved for everyone, and you can change it later from ⚙️ Settings on the Today screen.

## Project layout
* `data/`: Firestore repositories (shopping, notes), Google Calendar REST client, starter shopping list
* `auth/`: Google sign-in (Credential Manager → Firebase) and Calendar authorisation
* `ui/`: Compose screens and pastel theme
* `notify/`: the 7am WorkManager job
