<p align="center">
  <img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.webp" width="94" alt="BDictionary book icon">
</p>

<h1 align="center">BDictionary</h1>

<p align="center">
  <strong>English ↔ বাংলা</strong><br>
  An offline dictionary for Android, with both languages in one search box.<br>
  ইংরেজি থেকে বাংলা, বাংলা থেকে ইংরেজি। ইন্টারনেট ছাড়াই।
</p>

<p align="center">
  <img alt="Android 7.0 and up" src="https://img.shields.io/badge/Android-7.0%2B-087f70?style=flat-square">
  <img alt="Java 17" src="https://img.shields.io/badge/Java-17-17334d?style=flat-square">
  <img alt="Offline lookup" src="https://img.shields.io/badge/Lookup-offline-ffcc66?style=flat-square">
</p>

<p align="center">
  <a href="#try-it">Try it</a> ·
  <a href="#privacy">Privacy</a> ·
  <a href="#build-from-source">Build from source</a> ·
  <a href="https://github.com/acpSiam/BDictionary/issues">Report an issue</a>
</p>

## Try it

Reading *“The last boat disappeared beyond the horizon”* on your phone? Select **horizon** in a compatible app and choose **BDictionary**. Quick Lookup shows **দিগন্ত** in a small window. Close it and carry on reading.

| Search | What you can do next |
| --- | --- |
| **horizon** → দিগন্ত | Read the definition and explore related words. |
| **স্বাধীনতা** → freedom, independence, liberty | Tap an English result to compare meanings. |
| **A word you saved yesterday** | Tap it in Favourites or History to open the entry again. |

The app includes **163,220 English entries** and **134,508 indexed Bangla terms**. It looks up words and phrases. For a full sentence, select the word you want to understand.

## More ways to learn

- **Word of the day** — Read an example, guess the meaning and reveal the answer.
- **Practice** — Take a short quiz or browse idioms, proverbs and prepositions.
- **Personalise your reading** — Switch between English and বাংলা menus, adjust definition size and choose a light or dark theme.
- **Listen and search** — Hear a word with an installed offline voice or use Android voice input.

## Privacy

The dictionaries ship with the app. Setup prepares them locally, and search uses indexed SQLite queries. BDictionary has no account system, advertising, analytics or developer-operated backend. It requests no Android internet permission.

Favourites and optional search history stay on your device. You can turn off history or clear it in Settings.

Voice search asks Android to prefer offline recognition. Your speech provider may process audio online. Google Play handles updates for Play installs. The in-app privacy policy explains these services and local storage.

## Build from source

Use Android Studio with Android SDK Platform 36 and a Gradle JDK of 17 or 21. The app runs on Android 7.0 (API 24) and later.

```bash
git clone https://github.com/acpSiam/BDictionary.git
cd BDictionary
./gradlew :app:assembleDebug
```

On Windows, use `gradlew.bat`. Alternatively, open the project root in Android Studio, sync Gradle and run the **app** configuration. The first build downloads dependencies. You do not need API keys or a server.

The debug APK is in `app/build/outputs/apk/debug/`. It installs as **BDictionary Preview**, alongside the Play edition.

| Variant | Application ID |
| --- | --- |
| Release | `top.acpsiam.bdictionary` |
| Debug | `top.acpsiam.bdictionary.preview` |

### Run the checks

```bash
./gradlew :app:testDebugUnitTest :app:lintRelease
```

### Contribute

Found a translation that could be clearer? [Open an issue](https://github.com/acpSiam/BDictionary/issues/new) with the search term, the result you saw and a suggested correction. For a bug, include the Android version and steps to reproduce it. Please remove personal information from screenshots.

<p align="center">
  Built by <a href="https://github.com/acpSiam">acpSiam</a> ·
  <a href="https://acpsiam.top">Website</a> ·
  <a href="mailto:acpsiam@gmail.com">Email</a>
</p>
