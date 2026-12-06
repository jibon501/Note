# রিমাইন্ডার ও নোটস (Reminders & Notes)

Kotlin + Jetpack Compose + Material 3 + Firebase Firestore। ঠিক সময়ে বাজে এমন অ্যালার্মসহ রিমাইন্ডার ও নোট অ্যাপ।

## শর্টকাট / নেভিগেশন গাইড
| কী করবেন | কোথায় |
|---|---|
| নতুন রিমাইন্ডার | নিচে ডানের **+** বাটন |
| তালিকা বদলানো | উপরের ট্যাব: **সক্রিয় / আসন্ন / সম্পন্ন** |
| সম্পন্ন চিহ্ন | কার্ডের ✓ আইকন (আবার চাপলে ফেরত) |
| সম্পাদনা / মুছা | কার্ডের ✎ / 🗑 আইকন |
| স্নুজ (১০ মিনিট) | **সক্রিয়** ট্যাবের কার্ডে "স্নুজ" বাটন |
| ভাষা বদল | Settings → Apps → এই অ্যাপ → Language |

## ব্যবহারের ধাপ
1. অ্যাপ খুলে উপরের কার্ডের সব অনুমতিতে **অনুমতি দিন** চাপুন।
2. **+** চাপুন → শিরোনাম লিখুন, চাইলে বিবরণ দিন।
3. তারিখ ও সময় বাছাই করে **সংরক্ষণ** চাপুন (সাথে সাথে ক্লাউডে সেভ ও তালিকায় দেখা যাবে)।
4. নির্ধারিত সময়ে ফোনে অ্যালার্ম বাজবে (লক স্ক্রিনেও)। **Snooze** বা **Dismiss** দিন।
5. Dismiss করা আইটেম **সক্রিয়** ট্যাবে থাকে; কাজ শেষ হলে ✓ দিন।

## Setup (সংক্ষেপে)
1. Firebase প্রজেক্ট বানিয়ে package `com.example.remindernotes` দিয়ে Android app যোগ করুন, `google-services.json` কে `app/` ফোল্ডারে রাখুন।
2. Authentication → Anonymous চালু করুন; Firestore Database তৈরি করে রুলস দিন:
```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /users/{uid}/reminders/{id} {
      allow read, write: if request.auth != null && request.auth.uid == uid;
    }
  }
}
```
3. GitHub Secrets: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`।
4. `main`-এ push করলে Actions signed universal APK বানাবে।

## New Features / Changelog
### v1.1
- প্রথম রিলিজ: নোট/রিমাইন্ডার, Firestore real-time sync, exact অ্যালার্ম, Snooze/Dismiss, বাংলা ও ইংরেজি UI
