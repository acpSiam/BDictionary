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
  <strong><a href="https://bdictionary.acpsiam.top/">Visit BDictionary</a></strong> ·
  <a href="#try-it">Try it</a> ·
  <a href="#practise-offline">Practise offline</a> ·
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

## Practise offline

| Learning tool | Try it in BDictionary |
| --- | --- |
| **Timed quizzes** | Pick 10, 20 or 30 questions. Mix vocabulary, idioms, proverbs and prepositions, then review the answers you missed. |
| **Prepositions** | Compare *abide by* (মেনে চলা) with *abide in* (বাস করা) to see how one word changes the meaning. |
| **Idioms** | Browse by letter, look up *a bed of roses* and save the phrase with its Bangla meaning. |
| **Proverbs** | Find *A bad penny always turns up*, read its Bangla meaning and add it to your favourites. |

[Explore the four learning tools in the screenshot gallery](https://bdictionary.acpsiam.top/#learn)

## More ways to learn

- **Home screen flashcards** — Choose **Settings → Learning → Home screen flashcards** to practise 120 words offline. Switch languages with the arrows, tap a word for Quick Lookup, or reveal the answer. **Again** brings difficult words back sooner. **Got it** spaces reviews across days.
- **Word of the day** — Read an example, guess the meaning and reveal the answer.
- **Personalise your reading** — Switch between English and বাংলা menus, adjust definition size and choose a light or dark theme.
- **Listen and search** — Hear a word with an installed offline voice or use Android voice input.

## Privacy

The dictionaries ship with the app. Setup prepares them locally, and search uses indexed SQLite queries. BDictionary has no account system, advertising, analytics or developer-operated backend. It requests no Android internet permission.

Favourites and optional search history stay on your device. The widget only shows words from its practice deck. Each widget stores its own progress locally until you remove it. You can turn off history or clear it in Settings.

Voice search asks Android to prefer offline recognition. Your speech provider may process audio online. Google Play handles updates for Play installs. Read the [Privacy Policy](https://bdictionary.acpsiam.top/privacy.html) for details about these services and local storage.

## Build from source

BDictionary runs on Android 7.0 (API 24) and later. The release application ID is `top.acpsiam.bdictionary`.

1. Clone the repository and open its root folder in Android Studio.
2. Install Android SDK Platform 36 and select JDK 17 or 21 for Gradle.
3. Sync Gradle, choose the **app** configuration and run it on a device or emulator.

The first build downloads dependencies. You do not need API keys or a server.

To run the unit tests and check the release build, use the Gradle wrapper from the project root.

```bash
./gradlew :app:test :app:lintRelease
```

On Windows, use `gradlew.bat`.

### Contribute

Found a translation that could be clearer? [Open an issue](https://github.com/acpSiam/BDictionary/issues/new) with the search term, the result you saw and a suggested correction. For a bug, include the Android version and steps to reproduce it. Please remove personal information from screenshots.

<p align="center">
  Built by <a href="https://github.com/acpSiam">acpSiam</a> ·
  <a href="https://bdictionary.acpsiam.top/">Website</a> ·
  <a href="https://bdictionary.acpsiam.top/terms.html">Terms &amp; Conditions</a> ·
  <a href="mailto:acpsiam@gmail.com">Email</a>
</p>
