# ArenaX Native Android App

এটি ArenaX FastAPI backend-এর জন্য Kotlin + Jetpack Compose Native Android app source project। এটি WebView নয়।

## Backend

`app/build.gradle.kts`-এ API base URL সেট করা আছে:

`https://arenax-69a6.onrender.com/`

URL-এর শেষে `/` রাখতে হবে।

## যুক্ত করা Native ফিচার

### Player
- Login / Registration এবং DataStore-এ session token সংরক্ষণ
- Home dashboard, tournament list, live / upcoming / completed status
- Completed বা cancelled tournament-এ join/payment বন্ধ
- Free tournament registration
- Paid tournament-এর payment settings, sender account, TrxID জমা এবং guardian/account-holder authorization confirmation
- Payment history ও admin review status
- Tournament community: admin notice, chat, team তৈরি এবং team invite পাঠানো
- Team invitation accept / reject
- Notifications এবং mark-all-as-read
- Support message পাঠানো ও reply দেখা
- Profile update, leaderboard, YouTube Community link
- Live YouTube link বাহ্যিক YouTube/browser-এ খোলা

### Admin
- Admin role থাকলে Admin dashboard দেখা যায়
- Tournament create
- Tournament status (upcoming/live/completed/cancelled) এবং YouTube Live URL update
- Global announcement প্রকাশ
- Manual payment চালু/বন্ধ, method, receiver account ও instructions সেট
- Payment approve / reject
- Support inbox দেখা ও reply পাঠানো
- YouTube Community URL সংরক্ষণ

## APK তৈরি

এই ZIP-এ Android Studio source project আছে, APK ফাইল নয়। এই রানটাইমে Android SDK/Gradle build environment নেই, তাই এখানে APK compile করা সম্ভব হয়নি।

1. Android Studio-তে `arenax-android` folder Open করো।
2. Gradle Sync সম্পন্ন হতে দাও। প্রথমবার internet লাগবে, কারণ Android Gradle Plugin ও libraries download হবে।
3. `Build > Build Bundle(s) / APK(s) > Build APK(s)` চাপো।
4. সফল হলে `app/build/outputs/apk/debug/app-debug.apk` পাওয়া যাবে।

## গুরুত্বপূর্ণ
- Admin screen শুধু backend থেকে `role=admin` পাওয়া account-এ দেখাবে; UI লুকানোই security নয়—backend-এর admin authorization-ই আসল সুরক্ষা।
- Payment submit করার সময় guardian/account-holder authorization checkbox বাধ্যতামূলক রাখা হয়েছে। বাস্তব payment করার আগে অভিভাবকের অনুমতি নিতে হবে।
- App-এর payment flow backend-এর manual payment review-এর উপর নির্ভর করে। কোনো payment স্বয়ংক্রিয়ভাবে verified হয় না।
- এই source-এ push notification service নেই; Notifications screen backend-এর in-app notification feed দেখায়।
- Tournament community/chat/team endpoints কেবল backend-approved participant-দের জন্য কাজ করবে।
- Release APK প্রকাশের আগে Android Studio-তে build ও real device testing করো এবং signing key নিরাপদে backup রাখো।
