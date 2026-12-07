# Gelders: family app

An Android app for the Gelder family, built with Kotlin, Jetpack Compose and Firebase, in a soft pastel style.

## What it does

* **Today**: the day's schedule. Shared Google Calendar appointments, plus lighter "remember" notes such as PE day. Notes stay in the app only. They can repeat every week, move to another day (just this week, or permanently change the weekday), or be skipped.
* **Calendar**: month view with dots for appointments (lavender) and notes (peach). Tap a day to see and add things.
* **Shopping**: one shared list, grouped into sections (Bakery, Dairy & Alternatives, and so on). Anyone can add or swipe-to-delete items and tick them off in the shop. Updates appear live on every phone. The menu can hide ticked items, untick everything or remove ticked items.
* **7am summary**: every morning at 7am a notification lists what's on today.

## One-time setup (about 20 minutes)

You need Android Studio and a Google account.

### 1. Firebase (shared data and sign-in)
1. Go to https://console.firebase.google.com, choose **Add project**, name it `gelder-family-app`. Analytics can be off.
2. Click **Add app → Android**. Package name: `com.gelder.familyapp`.
3. Add your debug SHA-1. In Android Studio's terminal run `./gradlew signingReport` and copy the `SHA1` line for `debug`.
4. Download `google-services.json` and put it in the `app/` folder. It is git-ignored on purpose.
5. **Build → Authentication → Get started → Google**, then enable it and save.
6. **Build → Firestore Database → Create database**, production mode, region `europe-west2` (London).
7. In Firestore **Rules**, paste in `firestore.rules` from this repo, replace the example emails with the family's Gmail addresses, and **Publish**.

### 2. Google Calendar API
1. Open https://console.cloud.google.com and pick the same project Firebase created.
2. **APIs & Services → Library → Google Calendar API → Enable**.
3. **APIs & Services → OAuth consent screen**: user type *External*, fill in the app name and your email. Under **Test users**, add every family member's Gmail.
4. Firebase already created the Android OAuth client from your SHA-1, so nothing else is needed.

### 3. The shared calendar
Use an existing shared Google Calendar, or create one at calendar.google.com (**Other calendars → + → Create new calendar**, e.g. "Gelder Family"). Share it with each family member and give them *Make changes to events*. After the first sign-in, a welcome screen asks which calendar is the family's main one. It lists the calendars that the signed-in Google account can edit. The choice is saved for everyone, so other family members skip this step. You can change it any time from the ⚙️ Settings button on the Today screen.

### 4. Run it
Open the folder in Android Studio, let Gradle sync, plug in a phone (with USB debugging on) and press **Run**. On first launch the shopping list fills with the starter items.

## Project layout
* `data/`: Firestore repositories (shopping, notes), Google Calendar REST client, starter shopping list
* `auth/`: Google sign-in (Credential Manager → Firebase) and Calendar authorisation
* `ui/`: Compose screens and pastel theme
* `notify/`: the 7am WorkManager job
