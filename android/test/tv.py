"""Runs the finished app on an Android TV emulator (GitHub Actions) and checks it like a person with a remote.
usage: tv.py OLD.apk DEBUG.apk RELEASE.apk OUTDIR   (OLD may be missing)"""
import json, os, re, subprocess, sys, time, urllib.request
import websocket  # pip install websocket-client

old, dbg, rel, out = sys.argv[1:5]
PKG = 'app.vercel.shu_fi_ma_fi.twa'
ACT = PKG + '/' + PKG + '.LauncherActivity'
os.makedirs(out, exist_ok=True)
lines, bad = [], 0


def adb(*a, raw=False, t=60):
    r = subprocess.run(['adb', *a], capture_output=True, timeout=t)
    return r.stdout if raw else (r.stdout + r.stderr).decode(errors='replace').strip()


def say(ok, what, extra=''):
    global bad
    bad += not ok
    s = f"{'OK ' if ok else 'BAD'} {what} {extra}".strip()
    lines.append(s)
    print(s, flush=True)


def shot(n):
    open(f'{out}/{n}.png', 'wb').write(adb('exec-out', 'screencap', '-p', raw=True))


def key(k, wait=.7):
    adb('shell', 'input', 'keyevent', k)
    time.sleep(wait)


def front():
    return PKG in adb('shell', 'dumpsys activity activities | grep -E "ResumedActivity" | head -2')


class Page:
    def __init__(self):
        pid = adb('shell', 'pidof', PKG).split()[0]
        adb('forward', 'tcp:9333', f'localabstract:webview_devtools_remote_{pid}')
        for _ in range(20):
            try:
                t = json.load(urllib.request.urlopen('http://localhost:9333/json', timeout=5))
                p = [x for x in t if x.get('type') == 'page' and x['url'].startswith('https://')]
                if p:
                    break
            except OSError:
                pass
            time.sleep(1)
        self.ws = websocket.create_connection(p[0]['webSocketDebuggerUrl'], timeout=30, suppress_origin=True)
        self.n = 0

    def js(self, code):
        self.n += 1
        self.ws.send(json.dumps({'id': self.n, 'method': 'Runtime.evaluate', 'params': {
            'expression': code, 'returnByValue': True, 'awaitPromise': True}}))
        while True:
            m = json.loads(self.ws.recv())
            if m.get('id') == self.n:
                r = m['result']
                return r['result'].get('value') if 'exceptionDetails' not in r else 'ERR ' + str(r['exceptionDetails'])[:200]


def start():
    adb('logcat', '-c')
    adb('shell', 'am', 'start', '-W', '-n', ACT)


print(adb('shell', 'getprop ro.build.version.release; dumpsys webviewupdate | grep -i "current webview"; pm list features | grep -i leanback'))
# On a brand-new emulator Google Play services restarts itself once, about half a minute after boot, and Android
# closes every app that uses its fonts (old versions of the game too). Wait for that first.
gms = lambda: adb('shell', 'pidof', 'com.google.android.gms.persistent')
g0, t0 = gms(), time.time()
while time.time() - t0 < 80 and (gms() or g0) == g0:
    time.sleep(2)
time.sleep(8)
print(f'Play services restarted: {gms() != g0}, waited {time.time() - t0:.0f}s', flush=True)
# 1) فوق النسخة القديمة
if os.path.exists(old):
    say('Success' in adb('install', '-r', old, t=180), 'old version installed')
r = adb('install', '-r', rel, t=180)
say('Success' in r, 'new version installs over it', '' if 'Success' in r else r[-200:])
start(); time.sleep(25)
for rnd in range(2):
    for v in (0, 1, 2, 3):
        adb('shell', 'am', 'force-stop', PKG); time.sleep(2); adb('logcat', '-c')
        rec = rnd and subprocess.Popen(['adb', 'shell', 'screenrecord', '--size', '640x360', '--time-limit', '14', f'/sdcard/v{v}.mp4'])
        adb('shell', 'am', 'start', '-W', '-n', ACT, '--ei', 'ldv', str(v)); time.sleep(16)
        if rec: rec.wait(timeout=30); adb('pull', f'/sdcard/v{v}.mp4', f'{out}/v{v}.mp4')
        lines.append(f'--- {v} rec={bool(rec)}'); lines += [x.split('LDX')[-1] for x in adb('logcat', '-d', '-s', 'LDX').splitlines() if 'LDX' in x]
open(f'{out}/report.txt', 'w').write('\n'.join(lines)); sys.exit(0)
