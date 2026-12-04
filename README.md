# VortexBoost — Game Booster & Floating Side Window

**VortexBoost** হলো Kotlin এবং Jetpack Compose-এ তৈরি একটি আধুনিক অ্যান্ড্রয়েড গেম বুস্টার অ্যাপ, যেখানে রয়েছে ফ্লোটিং সাইড উইন্ডো, রিয়েল-টাইম ভয়েস চেঞ্জার স্টুডিও, কাস্টম ক্রসহেয়ার ওভারলে এবং লাইভ পারফরম্যান্স মনিটর।

## প্রধান ফিচারসমূহ
- **ফ্লোটিং সাইড উইন্ডো (Floating Side Window):** গেম চলাকালীন স্ক্রিনের বাম বা ডান পাশে ড্র্যাগেবল এজ ট্যাব থেকে পুরো কন্ট্রোল প্যানেল স্লাইড করে খোলা যায়।
- **রিয়েল-টাইম ভয়েস চেঞ্জার ও সাউন্ডবোর্ড:** ৮টি DSP ভয়েস প্রিসেট (`Normal`, `Robot`, `Deep Titan`, `Anime/Kid`, `Alien`, `Arena Echo`, `Tactical Radio`, `Dark Demon`), লাইভ স্পেকট্রাম ভিজ্যুয়ালাইজার, **Hold-to-Check** ইনস্ট্যান্ট ভয়েস প্রিভিউ এবং ৬টি সাউন্ডবোর্ড SFX।
- **ওয়ান-ট্যাপ র‍্যাম বুস্ট ও পারফরম্যান্স প্রোফাইল:** `Eco Chill`, `Balanced`, `Pro Turbo`, এবং `Ultra Beast` মোডসহ রিয়েল-টাইম RAM ক্লিনিং।
- **লাইভ টেলিমেট্রি:** FPS, ডিসপ্লে রিফ্রেশ রেট, ব্যাটারি ও থার্মাল তাপমাত্রা (°C), এবং লাইভ TCP পিং (ms)।
- **প্রো গেমিং টুলস:** টাচ-থ্রু কাস্টম ক্রসহেয়ার ওভারলে, ফ্লোটিং FPS HUD পিল, DND শিল্ড, ম্যাচ টাইমার, রিফ্লেক্স রিঅ্যাকশন টেস্ট এবং DPI সেন্সিটিভিটি কনভার্টার।
- **দ্বিভাষিক ইন্টারফেস:** বাংলা এবং ইংরেজি (টপ বার থেকে এক ট্যাপে পরিবর্তনযোগ্য)।

## GitHub Actions ও লোকাল বিল্ড নির্দেশনা

এই প্রজেক্টে `.github/workflows/android-ci.yml` যুক্ত করা আছে—GitHub-এ পুশ করলেই স্বয়ংক্রিয়ভাবে ইউনিট টেস্ট রান হয়ে ডাউনলোডযোগ্য **Debug APK** তৈরি হয়ে যাবে (Actions ট্যাবে Artifacts হিসেবে পাবেন)।

লোকাল পিসি বা Android Studio-তে ক্লোন করে বিল্ড করতে:
```bash
git clone <your-repo-url>
cd <repo-folder>
base64 -d debug.keystore.base64 > debug.keystore
./gradlew :app:assembleDebug
```
> **Requirements:** JDK 21, Android SDK 36 (`compileSdk = 36`, `minSdk = 24`).
