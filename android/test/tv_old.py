"""An old Android TV (its display engine is older than the game needs): the app must say what to do, not run away to a browser.
usage: tv_old.py RELEASE.apk OUTDIR"""
import os, re, subprocess, sys, time

rel, out = sys.argv[1:3]
PKG = 'app.vercel.shu_fi_ma_fi.twa'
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
    return adb('shell', 'dumpsys activity activities | grep -E "mResumedActivity|ResumedActivity" | head -1')


print(adb('shell', 'getprop ro.build.version.release; dumpsys webviewupdate | grep -i "current webview"'), flush=True)
time.sleep(20)
r = adb('install', '-r', rel, t=180); say('Success' in r, 'installs', '' if 'Success' in r else r[-200:])
adb('logcat', '-c'); adb('shell', 'am', 'start', '-W', '-n', f'{PKG}/{PKG}.LauncherActivity'); time.sleep(10)
log = adb('logcat', '-d', '-s', 'ShuFiMaFi'); m = re.search(r'old engine: (\d+)', log)
say(bool(m), 'the old engine is noticed', m.group(1) if m else log[-200:])
say(PKG in top(), 'the app stays open and explains', top()[-90:]); shot('old-1-screen')
adb('shell', 'input', 'keyevent', 'KEYCODE_DPAD_LEFT'); time.sleep(1); shot('old-2-second-button')
adb('shell', 'input', 'keyevent', 'KEYCODE_DPAD_RIGHT'); time.sleep(1)
adb('shell', 'input', 'keyevent', 'KEYCODE_DPAD_CENTER'); time.sleep(5); shot('old-3-update'); b = re.search(r'store opened: (\w+)', adb('logcat', '-d', '-s', 'ShuFiMaFi')); say(bool(b), 'the update button works', (b.group(1) if b else '-') + ' ' + top()[-110:])
adb('shell', 'am', 'start', '-n', f'{PKG}/{PKG}.LauncherActivity'); time.sleep(4)
say(PKG in top(), 'coming back shows the same screen'); shot('old-4-back')
adb('shell', 'input', 'keyevent', 'KEYCODE_BACK'); time.sleep(2); say(PKG not in top(), 'Back leaves the app')
# only our app: others on the emulator crash too (com.android.tv)
full = adb('logcat', '-d'); c = re.search(r'FATAL EXCEPTION[^\n]*\n[^\n]*Process: app\.vercel', full); say(not c, 'no crash')
if c:
    print(full[max(0, c.start() - 200):][:3000])
open(f'{out}/old.txt', 'w').write('\n'.join(lines))
sys.exit(1 if bad else 0)
