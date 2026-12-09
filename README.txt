SMS Hub Forwarder - নিজের Android অ্যাপ (GitHub দিয়ে APK)

১) github.com এ ফ্রি অ্যাকাউন্ট খুলুন / লগইন করুন।
২) ডানে উপরে + > New repository > নাম দিন (যেমন sms-hub-app) > Create repository.
৩) "uploading an existing file" লিংকে ক্লিক করুন।
৪) এই zip কম্পিউটারে extract করুন। ভেতরের সব ফাইল ও ফোল্ডার (app, .github, build.gradle, settings.gradle, gradle.properties) একসাথে টেনে আপলোড বক্সে ছাড়ুন > Commit changes.
   খেয়াল: .github ফোল্ডার লুকানো থাকতে পারে। Windows এ View > Hidden items চালু করুন। এটা না গেলে APK বানবে না।
   বিকল্প: Add file > Create new file > নাম লিখুন .github/workflows/build.yml > এই zip এর build.yml এর লেখা পেস্ট করে Commit.
৫) উপরে Actions ট্যাব > বামে "Build APK" > Run workflow > Run workflow.
৬) ৩-৫ মিনিট পর সবুজ টিক ✅ হলে রানটিতে ক্লিক করুন > নিচে Artifacts এ "SMS-Hub-APK" ডাউনলোড করুন (zip) > ভেতরে app-debug.apk.
৭) APK ফোনে নিয়ে ইনস্টল করুন ("Unknown apps" অনুমতি চাইলে দিন; Play Protect সতর্ক করলে "Install anyway").

ফোনে সেটআপ:
- অ্যাপ খুলে SMS permission Allow দিন।
- Panel URL: আপনার প্যানেলের ডোমেইন (যেমন https://sms.yourdomain.com)
- Device Token: প্যানেলের Mobile Connect পেজে ডিভাইস বানিয়ে টোকেন কপি করুন।
- Save & Connect চাপুন -> "Connected" দেখালে কাজ শেষ।
- "Battery Optimization বন্ধ করুন" চেপে Allow দিন। Xiaomi/Oppo/Vivo/Realme ফোনে Settings > Apps > SMS Hub > Autostart চালু ও Battery > No restrictions দিন।

কাজ: SMS আসলেই অ্যাপ বন্ধ থাকলেও প্যানেলে যায়। নেট না থাকলে জমা রাখে, নেট এলে পাঠায়। ফোন রিস্টার্টেও চলে।
নাম/প্যাকেজ বদলাতে: app/src/main/res/values/strings.xml এ app_name।
