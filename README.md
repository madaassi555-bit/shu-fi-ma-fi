<p align="center"><img src="icon-512.png" width="200" alt="شوفي مافي"></p>

# شوفي مافي 🎡

لعبة عيلة وكوزنز: عجلة، ذا فلور، أسئلة، تمثيل ورسم – بتلعبوها عالتلفزيون أو اللابتوب، وكل واحد بيفوت من تليفونو.

## 📲 نزّل تطبيق الأندرويد

### 👉 [**اكبس هون لتنزّل الـAPK**](https://github.com/madaassi555-bit/shu-fi-ma-fi/releases/latest/download/shu-fi-ma-fi.apk) 👈

1. افتح الرابط من التليفون (Android) وبيبلّش ينزل `shu-fi-ma-fi.apk`.
2. افتح الملف. إذا سألك، اسمح بـ«تثبيت من مصادر غير معروفة» للمتصفّح.
3. ركّب – وخلص، بتلاقي «شوفي مافي» بين التطبيقات.

كل النسخ القديمة: [صفحة الـReleases](https://github.com/madaassi555-bit/shu-fi-ma-fi/releases)

## 🌐 العب من المتصفّح

**https://shu-fi-ma-fi.vercel.app** – بيشتغل عالتلفزيون، اللابتوب، الآيباد والتليفون.
على الآيفون: افتحو بـSafari ← Share ← Add to Home Screen.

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
- على فروع `claude/**` بيتجرّب عـAndroid TV وهمي (`android/test/tv.py`)، والنسخة والصور بيطلعوا بالـpre-release `apk-test`.
- التوقيع من GitHub secrets: `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`.
  ما تغيّروا المفتاح: بلاه ما بتركب نسخة جديدة فوق القديمة. (`.well-known/assetlinks.json` بعدو للنسخ القديمة، ≤ 2.11.)
