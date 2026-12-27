<p align="center"><img src="icon-512.png" width="200" alt="شوفي مافي"></p>

# شوفي مافي 🎡

لعبة عيلة وكوزنز: عجلة، ذا فلور، أسئلة، تمثيل ورسم – بتلعبوها عالتلفزيون أو اللابتوب، وكل واحد بيفوت من تليفونو.

## نقّي نسختك

<a href="https://shu-fi-ma-fi.vercel.app"><img src="tools/readme/web.png" width="100%" alt="1. الموقع: افتحوه من أي متصفّح"></a>
<a href="https://github.com/madaassi555-bit/shu-fi-ma-fi/releases/latest/download/shu-fi-ma-fi.apk"><img src="tools/readme/app.png" width="100%" alt="2. التطبيق لحالو: للتلفزيون، ما خصّو بالكروم"></a>
<a href="https://github.com/madaassi555-bit/shu-fi-ma-fi/releases/latest/download/shu-fi-ma-fi-chrome.apk"><img src="tools/readme/chrome.png" width="100%" alt="3. التطبيق مع كروم: للتلفزيون يلّي ما مشي عليه رقم 2"></a>

| | 1. الموقع | 2. التطبيق لحالو | 3. التطبيق مع كروم |
|---|---|---|---|
| **الرابط** | [shu-fi-ma-fi.vercel.app](https://shu-fi-ma-fi.vercel.app) | [shu-fi-ma-fi.apk](https://github.com/madaassi555-bit/shu-fi-ma-fi/releases/latest/download/shu-fi-ma-fi.apk) | [shu-fi-ma-fi-chrome.apk](https://github.com/madaassi555-bit/shu-fi-ma-fi/releases/latest/download/shu-fi-ma-fi-chrome.apk) |
| **بدّو كروم** | أي متصفّح | لأ | إيه |
| **التحديث** | لحالو | زرّ «حدّث اللعبة» | لحالو |

**كيف بتركّب الـAPK:** نزّل الملف وافتحو. إذا سألك الجهاز، اسمح بـ«تثبيت من مصادر غير معروفة».
الاتنين بيركبوا حدّ بعض، واسم التالت «شوفي مافي كروم».

**عالآيفون:** افتح الموقع بـSafari ← Share ← Add to Home Screen.

## 📺 عالتلفزيون

- افتح اللعبة عالتلفزيون (أو وصّل اللابتوب)، واكبس ⛶ لتصير full screen.
- اكبس 📱 وكل واحد بيعمل scan للـQR من تليفونو.
- **الرسم:** اللي عليه الدور بيرسم عتليفونو، والرسمة بتطلع عالتلفزيون والباقيين بيحزروا.

---

### للمطوّرين

- اللعبة كلها بـ`index.html` (PWA)، والـdeploy عـVercel.
- `android/` تطبيق مستقلّ: ملفّات اللعبة بتنحطّ جوّا الـAPK وبتنفتح بشاشتو (WebView)، بلا كروم وبلا ما يفتح الموقع.
  كل push عـ`main` بيغيّر اللعبة أو `android/` بيعمل build عـGitHub Actions (`.github/workflows/android.yml`) وبينشر Release جديد فيه `shu-fi-ma-fi.apk`،
  والتطبيق عالتلفزيون بيطلّع زرّ «حدّث اللعبة».
- `android/app` هوي التطبيق لحالو، و`android/chrome` هوي نسخة الكروم (Trusted Web Activity). الاتنين بينزلوا بكل Release.
- على فروع `claude/**` بيتجرّبوا عـأجهزة وهمية (`android/test/`)، والنسخ والصور بيطلعوا بالـpre-release `apk-test`.
- التوقيع من GitHub secrets: `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`.
  ما تغيّروا المفتاح: بلاه ما بتركب نسخة جديدة فوق القديمة. (`.well-known/assetlinks.json` لنسخة الكروم: بلاه بيبيّن شريط العنوان.)
