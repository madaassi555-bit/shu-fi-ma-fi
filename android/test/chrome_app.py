"""The Chrome-based app (android/chrome) on a device that has Chrome: opens the site in full screen, asks nothing.
usage: chrome_app.py CHROME.apk OUTDIR"""
import os, re, subprocess, sys, time

apk, out = sys.argv[1:3]
PKG = 'app.vercel.shu_fi_ma_fi.chrome'
CH = 'com.android.chrome'
os.makedirs(out, exist_ok=True)
lines, bad = [], 0


def adb(*a, raw=False, t=60):
    r = subprocess.run(['adb', *a], capture_output=True, timeout=t)
    return r.stdout if raw else (r.stdout + r.stderr).decode(errors='replace').strip()


def say(ok, what, extra=''):
    global bad
    bad += not ok
    lines.append(f"{'OK ' if ok else 'BAD'} {what} {extra}".strip())
    print(lines[-1], flush=True)


def shot(n):
    open(f'{out}/{n}.png', 'wb').write(adb('exec-out', 'screencap', '-p', raw=True))


def top():
    return adb('shell', 'dumpsys activity activities | grep -E "ResumedActivity" | head -1')


def black():
    """part of the screen that is pure black"""
    d = adb('exec-out', 'screencap', raw=True)[16:]
    n = len(d) // 4
    return round(sum(d[i * 4:i * 4 + 3] == b'\0\0\0' for i in range(0, n, 97)) / (n // 97), 2)


def start():
    adb('shell', 'am', 'start', '-n', f'{PKG}/.OpenActivity')


def screen():
    adb('shell', 'uiautomator dump /sdcard/u.xml')
    return adb('shell', 'cat /sdcard/u.xml')


print(adb('shell', f'getprop ro.build.version.release; dumpsys package {CH} | grep -m1 versionName'), flush=True)
# The size of most Android TVs (960x540), and no «Viewing full screen» message from Android over the game.
adb('shell', 'settings put system accelerometer_rotation 0; wm size 1920x1080; wm density 320; '
             'settings put secure immersive_mode_confirmations confirmed')
# The link between the app and the site is read from the live site, which knows the app only after the release:
# this flag skips that one check. The welcome pages of a brand-new Chrome are skipped too.
adb('shell', "echo '_ --disable-fre --no-default-browser-check --no-first-run "
             "--disable-digital-asset-link-verification-for-url=\"https://shu-fi-ma-fi.vercel.app\"' > /data/local/tmp/chrome-command-line")
adb('shell', f'pm grant {CH} android.permission.POST_NOTIFICATIONS')  # else Chrome asks over the game
adb('shell', f'am set-debug-app --persistent {CH}')
time.sleep(25)
r = adb('install', '-r', apk, t=180); say('Success' in r, 'installs', '' if 'Success' in r else r[-200:])
adb('logcat', '-c'); start(); time.sleep(2); shot('chrome-1-start'); time.sleep(28); t = top()
say(CH in t, 'opens straight in Chrome, no question', t[-110:]); shot('chrome-2-home')
for _ in range(8):  # Chrome gives the texts of the page only from the second question on
    x = screen()
    if re.search('الدولاب|البطولة', x):
        break
    time.sleep(3)
say(CH in t and 'url_bar' not in x and 'toolbar' not in x, 'no address bar', ' '.join(sorted(set(re.findall(CH + r':id/(\w+)', x))))[:200])
say(CH in t and re.search('الدولاب|البطولة', x) is not None, 'the game is on the screen', '' if re.search('الدولاب|البطولة', x) else str(re.findall('text="([^"]+)', x))[:300])
for k in ('DPAD_DOWN', 'DPAD_LEFT', 'DPAD_CENTER'):
    adb('shell', 'input', 'keyevent', 'KEYCODE_' + k); time.sleep(1)
time.sleep(2); shot('chrome-3-remote')
adb('shell', 'input', 'keyevent', 'KEYCODE_HOME'); time.sleep(2); start(); time.sleep(6)
say(CH in top(), 'opens again after Home'); shot('chrome-4-again'); time.sleep(12); shot('chrome-4b-again-later')
# The app shows the live site. The page of this branch, in the same Chrome: is the background still there after Home?
lines.append(f'live site, black after coming back: {black()}'); print(lines[-1])
open('bgt.html', 'w').write('''<body style="margin:0;background:#fff;font:20px sans-serif"><script>
const N=['redraw now','redraw +700','new now','new +700','cpu canvas','restored event'],C=[],L=[],say=t=>{L.push(t);o.textContent=L.join(' | ')};
const o=document.createElement('p');document.body.append(o);
const mk=i=>{const c=document.createElement('canvas');c.width=1280;c.height=720;c.style='width:32%;height:200px';c.x=c.getContext('2d',{alpha:false,willReadFrequently:i===4});dr(c);return c};
const dr=c=>{c.x.fillStyle='#2a8';c.x.fillRect(0,0,1280,720)};
N.forEach((n,i)=>{C[i]=mk(i);document.body.append(C[i])});
C[5].addEventListener('contextrestored',()=>{say('restored');dr(C[5])});C[5].addEventListener('contextlost',()=>say('lost'));
const nw=i=>{const n=mk(i);C[i].replaceWith(n);C[i]=n};
document.addEventListener('visibilitychange',()=>{say(document.visibilityState);if(document.hidden)return;dr(C[0]);nw(2);setTimeout(()=>{dr(C[1]);nw(3)},700)});
</script>''')
web = subprocess.Popen([sys.executable, '-m', 'http.server', '8099'], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
adb('reverse', 'tcp:8099', 'tcp:8099')
adb('shell', f'am start -a android.intent.action.VIEW -d http://localhost:8099/index.html -p {CH}'); time.sleep(35)
b0 = black(); shot('chrome-6-branch')
adb('shell', 'input', 'keyevent', 'KEYCODE_HOME'); time.sleep(4)
adb('shell', f'am start -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n {CH}/com.google.android.apps.chrome.Main'); time.sleep(8)
b1 = black(); shot('chrome-7-branch-again')
adb('shell', f'am start -a android.intent.action.VIEW -d http://localhost:8099/bgt.html -p {CH}'); time.sleep(6)
adb('shell', 'input', 'keyevent', 'KEYCODE_HOME'); time.sleep(4)
adb('shell', f'am start -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n {CH}/com.google.android.apps.chrome.Main'); time.sleep(6)
shot('chrome-8-canvas'); web.terminate()
say(CH in top() and b0 < .15 and b1 < .15, 'this branch: background still there after coming back', f'{b0} {b1}')
adb('shell', f'am force-stop {CH}; pm disable-user --user 0 {CH}'); time.sleep(2); start(); time.sleep(6)
shot('chrome-5-no-chrome'); lines.append('without Chrome: ' + top()[-110:]); print(lines[-1])
log = adb('logcat', '-d'); i = log.find('FATAL EXCEPTION')
say(not (i >= 0 and PKG in log[i:i + 600]), 'no crash', log[i:i + 900] if i >= 0 else '')
open(f'{out}/chrome.txt', 'w').write('\n'.join(lines))
sys.exit(1 if bad else 0)
