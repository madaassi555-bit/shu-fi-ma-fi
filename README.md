<p align="center"><img src="icon-512.png" width="200" alt="Shu Fi Ma Fi"></p>

# Shu Fi Ma Fi 🎡

A Lebanese party game for family and cousins: a spinning wheel, The Floor, quizzes, acting and drawing. Play it on the TV or a laptop, and everyone joins from their phone.

## Pick your version

<a href="https://shu-fi-ma-fi.vercel.app"><img src="tools/readme/web.png" width="100%" alt="1. Website: open it in any browser"></a>
<a href="https://github.com/madaassi555-bit/shu-fi-ma-fi/releases/latest/download/shu-fi-ma-fi.apk"><img src="tools/readme/app.png" width="100%" alt="2. Standalone app: for the TV, no Chrome needed"></a>
<a href="https://github.com/madaassi555-bit/shu-fi-ma-fi/releases/latest/download/shu-fi-ma-fi-chrome.apk"><img src="tools/readme/chrome.png" width="100%" alt="3. Chrome app: for TVs where number 2 does not work"></a>

| | 1. Website | 2. Standalone app | 3. Chrome app |
|---|---|---|---|
| **Link** | [shu-fi-ma-fi.vercel.app](https://shu-fi-ma-fi.vercel.app) | [shu-fi-ma-fi.apk](https://github.com/madaassi555-bit/shu-fi-ma-fi/releases/latest/download/shu-fi-ma-fi.apk) | [shu-fi-ma-fi-chrome.apk](https://github.com/madaassi555-bit/shu-fi-ma-fi/releases/latest/download/shu-fi-ma-fi-chrome.apk) |
| **Needs Chrome** | Any browser | No | Yes |
| **Updates** | Automatic | With the update button in the game | Automatic |

**How to install an APK:** download the file and open it. If the device asks, allow installing from unknown sources.
Both apps can be installed side by side.

**On iPhone:** open the website in Safari, then Share → Add to Home Screen.

## 📺 On the TV

- Open the game on the TV (or connect a laptop) and press ⛶ for full screen.
- Press 📱, and everyone scans the QR code with their phone.
- **Drawing:** the player whose turn it is draws on their phone, the drawing shows on the TV, and the others guess.
- The game is in Lebanese Arabic and English. Switch with the button in the top corner.

---

### For developers

- The whole game is in `index.html` (a PWA), deployed on Vercel. `en.html` is the English version, generated from it.
- `android/app` is the standalone app: the game files are packed inside the APK and shown in its own WebView, without Chrome and without loading the website.
- `android/chrome` is the Chrome app (Trusted Web Activity): it opens the website in full screen.
- Every push to `main` that changes the game or `android/` builds both apps with GitHub Actions (`.github/workflows/android.yml`) and publishes them in a new release. The standalone app then shows its update button.
- On `claude/**` branches the apps are tried on emulators (`android/test/`). The test copies and pictures are in the `apk-test` pre-release.
- Signing uses GitHub secrets: `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`.
  Do not change the key: without it a new version cannot be installed over the old one. The Chrome app also needs it in `.well-known/assetlinks.json`, otherwise Chrome shows its address bar.
