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
adb('shell', f'am force-stop {CH}; pm disable-user --user 0 {CH}'); time.sleep(2); start(); time.sleep(6)
shot('chrome-5-no-chrome'); lines.append('without Chrome: ' + top()[-110:]); print(lines[-1])
log = adb('logcat', '-d'); i = log.find('FATAL EXCEPTION')
say(not (i >= 0 and PKG in log[i:i + 600]), 'no crash', log[i:i + 900] if i >= 0 else '')
open(f'{out}/chrome.txt', 'w').write('\n'.join(lines))
sys.exit(1 if bad else 0)
