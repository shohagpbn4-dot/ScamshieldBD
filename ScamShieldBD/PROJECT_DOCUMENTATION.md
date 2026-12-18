# ScamShield BD — Complete Project File & Development Log

> **Project Name:** ScamShield BD  
> **Package ID:** `com.scamshieldbd.app`  
> **Version:** `1.1.0` (`versionCode = 2`)  
> **Repository:** `https://github.com/shohagpbn4-dot/ScamshieldBD`  
> **Date Created:** 2026-12-10  
> **Platform:** Android (minSdk 26 / targetSdk 35) — Kotlin + Jetpack Compose + Material 3  
> **AI Engine (Optional Deep Check):** Meta `Muse Ember 1.1` via OpenRouter (`meta/muse-ember-1.1:free`)

---

## ১. প্রজেক্ট ওভারভিউ ও আইডিয়া সিলেকশন

### কেন **ScamShield BD** বানানো হয়েছে?
- সাধারণ চ্যাট-ভিত্তিক AI অ্যাপ মানুষ ChatGPT দিয়েই করে ফেলতে পারে। কিন্তু **ফোনের ব্যাকগ্রাউন্ড সিস্টেম ও অটোমেশন** (রিয়েল-টাইম SMS ইন্টারসেপশন, অফলাইন ইনস্ট্যান্ট স্ক্যানিং, লাল ওয়ার্নিং নোটিফিকেশন) কোনো চ্যাটবট করতে পারে না।
- বাংলাদেশে প্রতিদিন ভুয়া বিকাশ/নগদ/রকেট/ব্যাংক OTP প্রতারণা, KYC ব্লকের হুমকি, ভুয়া লটারি, কুরিয়ার চার্জ, ভুয়া লোন ও চাকরির ফিশিং লিংক SMS আসে।
- **ScamShield BD** ১০০% অফলাইনে রিয়েল-টাইমে প্রতিটি আসা SMS চেক করে, ঝুঁকির স্কোর (`0–100`) হিসাব করে এবং ঝুঁকি `50+` হলে সাথে সাথে হাই-প্রায়োরিটি লাল সতর্কতা নোটিফিকেশন দেয়। পাশাপাশি চাইলে ফ্রি **Muse Ember 1.1** AI দিয়ে মেসেজটির বাংলা ব্যাখ্যা ও নিরাপদ উত্তর জানা যায়।

---

## ২. আইডিয়া থেকে GitHub Release পর্যন্ত সম্পূর্ণ ধাপ (Conversation Summary)

1. **AI মডেল যাচাই:** OpenRouter-এ Meta-র ফ্রি মডেল **`meta/muse-ember-1.1:free`** (১ মিলিয়ন কনটেক্সট উইন্ডো) বাছাই করা হয়।
2. **আইডিয়া ব্রেইনস্টর্মিং:** HisabVoice, DocMind এবং ScamShield BD—এই তিনটি আইডিয়ার মধ্যে ফোনের সিস্টেম-ইন্টিগ্রেটেড হওয়ায় **ScamShield BD** চূড়ান্ত করা হয়।
3. **মাস্টার প্রম্পট ও কোড জেনারেশন:** Kotlin + Jetpack Compose + Material 3-এর জন্য একটি সম্পূর্ণ মাস্টার প্রম্পট তৈরি করে Muse Ember 1.1-এ দেওয়া হয়, যেখান থেকে ৬টি Kotlin ফাইল, Gradle কনফিগ ও `AndroidManifest.xml` পাওয়া যায়।
4. **লোকাল প্রজেক্ট সেটআপ:** পিসিতে `C:\Users\SHOHAG\.gemini\antigravity\scratch\ScamShieldBD` ফোল্ডারে সম্পূর্ণ অ্যান্ড্রয়েড প্রজেক্ট স্ট্রাকচার তৈরি করা হয় এবং অ্যাডাপ্টিভ লঞ্চার আইকন (`ic_launcher` ও `ic_launcher_round`) যোগ করা হয়।
5. **ক্লাউড APK বিল্ড (GitHub Actions):** পিসিতে Android Studio ইনস্টল না করেই প্রজেক্টটি GitHub-এ (`shohagpbn4-dot/ScamshieldBD`) আপলোড করা হয়।
   - *সমস্যা ১:* প্রথম বিল্ডে `android-actions/setup-android@v3` পুরোনো `tools` প্যাকেজ খুঁজতে গিয়ে ফেল করে।
   - *সমাধান:* `ubuntu-latest`-এ Android SDK আগে থেকেই ইনস্টল থাকায় `setup-android` স্টেপ বাদ দিয়ে সরাসরি JDK 17 + Gradle 8.7 দিয়ে বিল্ড চালানো হয় এবং APK সফলভাবে তৈরি হয়।
6. **GitHub Release ও ফোনে ইনস্টল:** `ScamShieldBD-debug-apk` আর্টিফ্যাক্ট ডাউনলোড ও আনজিপ করে `app-debug.apk` ফাইলটি GitHub Releases (`v1.0.0` — `ScamShieldBD v1.0.0 Release`) হিসেবে পাবলিশ করা হয় এবং অ্যান্ড্রয়েড ফোনে ইনস্টল করে পরীক্ষা করা হয়।

---

## ৩. প্রজেক্ট ফাইল স্ট্রাকচার ও প্রতিটি ফাইলের কাজ

```text
ScamShieldBD/
├── build.gradle.kts                      # Root plugins (AGP 8.5.2, Kotlin 2.0.20, Compose)
├── settings.gradle.kts                   # Project name & repositories
├── gradle.properties                     # JVM args, AndroidX, optional OPENROUTER_API_KEY
├── PROJECT_DOCUMENTATION.md              # This project documentation file
└── app/
    ├── build.gradle.kts                  # App config (compileSdk 35, minSdk 26, Compose, OkHttp)
    ├── proguard-rules.pro                # Release ProGuard rules
    └── src/main/
        ├── AndroidManifest.xml           # Permissions (RECEIVE_SMS, POST_NOTIFICATIONS, INTERNET, VIBRATE)
        ├── java/com/scamshieldbd/app/
        │   ├── ScamDetector.kt                       # Offline Bangla/English scam rules, regex & phishing URL analyzer
        │   ├── SmsReceiver.kt                        # Background BroadcastReceiver for incoming SMS
        │   ├── ChatNotificationListenerService.kt    # Real-time WhatsApp, Messenger, Telegram & imo phishing scanner
        │   ├── NotificationHelper.kt                 # High-priority red scam alert notifications (score >= 50)
        │   ├── ScanHistoryStore.kt                   # Local SharedPreferences JSON store (up to 100 scans + stats)
        │   ├── AiAnalyzer.kt                         # Optional OpenRouter (meta/muse-ember-1.1:free) deep check
        │   └── MainActivity.kt                       # Material 3 dark dashboard, Chat Guard toggle, manual scanner & history UI
        └── res/
            ├── drawable/
            │   ├── ic_launcher_background.xml
            │   └── ic_launcher_foreground.xml
            └── mipmap-anydpi-v26/
                ├── ic_launcher.xml
                └── ic_launcher_round.xml
```

### রিস্ক স্কোরিং থ্রেশহোল্ড (`ScamDetector.kt`)
- `0 – 39`: **SAFE** (সবুজ)
- `40 – 69`: **SUSPICIOUS** (হলুদ/কমলা)
- `70 – 100`: **SCAM** (লাল)
- **`>= 50`**: স্বয়ংক্রিয় হাই-প্রায়োরিটি লাল নোটিফিকেশন ট্রিগার হয়।

---

## ৪. কার্যকরী GitHub Actions ওয়ার্কফ্লো (`.github/workflows/main.yml`)

```yaml
name: Build ScamShield BD APK

on:
  push:
    branches: [ "main" ]
  workflow_dispatch:

jobs:
  build:
    runs-on: ubuntu-latest

    steps:
      - name: Checkout repository
        uses: actions/checkout@v4

      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: 17

      - name: Set up Gradle 8.7
        uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: 8.7

      - name: Build Debug APK
        working-directory: ScamShieldBD
        run: gradle assembleDebug --stacktrace

      - name: Upload APK
        uses: actions/upload-artifact@v4
        with:
          name: ScamShieldBD-debug-apk
          path: ScamShieldBD/app/build/outputs/apk/debug/*.apk
```

---

## ৫. AI Deep Check চালু করার নিয়ম (অপশনাল)

1. [openrouter.ai/keys](https://openrouter.ai/keys) থেকে ফ্রি API Key নিন।
2. `gradle.properties` ফাইলে নিচের লাইনটি আনকমেন্ট করে আপনার কী বসান:
   ```properties
   OPENROUTER_API_KEY=sk-or-v1-your-key-here
   ```
   *(নিরাপত্তার জন্য পাবলিক GitHub রিপোতে সরাসরি কী না দিয়ে GitHub Secrets ব্যবহার করা ভালো।)*

---

## ৬. পরবর্তী ভার্সনের (v1.1+) রোডম্যাপ

- **WhatsApp ও Messenger স্ক্যাম অ্যালার্ট:** ঝুঁকিপূর্ণ `AccessibilityService`-এর বদলে নিরাপদ **`NotificationListenerService`** ব্যবহার করে WhatsApp/Messenger-এর ইনকামিং নোটিফিকেশন থেকে স্ক্যাম ও ফিশিং লিংক শনাক্ত করা।
- **সাইনড রিলিজ APK (Signed Release Build):** Keystore তৈরি করে রিলিজ APK সাইন করা ও Play Protect ওয়ার্নিং কমানো।
- **ইউজার কাস্টম ব্লকলিস্ট:** সন্দেহজনক সেন্ডার বা ডোমেইন ম্যানুয়ালি ব্লকলিস্টে যোগ করার অপশন।
- **ক্লাউড সিঙ্ক ছাড়াই JSON ব্যাকআপ/এক্সপোর্ট:** স্ক্যান হিস্টরি এক্সপোর্ট করার সুবিধা।
