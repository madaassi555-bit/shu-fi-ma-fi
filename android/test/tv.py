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
def full(n):
    """seconds from the start until the main page is seen complete (screen = how it looks at the end)"""
    res = []
    for _ in range(n):
        adb('shell', 'am', 'force-stop', PKG); time.sleep(3); start(); t0 = time.time(); seen = []
        while time.time() - t0 < 15:
            seen.append((time.time() - t0, adb('exec-out', 'screencap', raw=True)[16::4001]))
        end = seen[-1][1]
        same = lambda b: sum(abs(x - y) < 12 for x, y in zip(b, end)) / max(1, len(end))
        k = len(seen)
        while k and same(seen[k - 1][1]) > .9:
            k -= 1
        res.append(round(seen[min(k, len(seen) - 1)][0], 1))
    return res


if os.path.exists(old):
    say('Success' in adb('install', '-r', old, t=180), 'old version installed')
    start(); time.sleep(20); lines.append(f'old version, seconds to the full main page: {full(3)}'); print(lines[-1], flush=True)
r = adb('install', '-r', rel, t=180)
say('Success' in r, 'new version installs over it', '' if 'Success' in r else r[-200:])
# فيديو لشاشة التحميل من أوّل لحظة
rec = subprocess.Popen(['adb', 'shell', 'screenrecord', '--size', '1280x720', '--time-limit', '20', '/sdcard/load.mp4'])
time.sleep(1.5); start(); time.sleep(1.2); shot('1-start'); time.sleep(14)
time.sleep(4); rec.wait(timeout=30); adb('pull', '/sdcard/load.mp4', f'{out}/load.mp4')
def opened():
    return (re.findall(r'opened after (\d+) ms', adb('logcat', '-d', '-s', 'ShuFiMaFi')) or ['-'])[0]


times = [opened()]
snd = (re.findall(r'loading sounds played: (\d+)', adb('logcat', '-d', '-s', 'ShuFiMaFi')) or ['0'])[0]
say(int(snd) >= 5, 'loading screen plays its sounds', snd)
lf = (re.findall(r'loading longest frame: (.+)', adb('logcat', '-d', '-s', 'ShuFiMaFi')) or ['-'])[0].strip()
lines.append(f'loading longest frame: {lf}')
print(lines[-1])
slow = re.findall(r'(loading slow frame .+)', adb('logcat', '-d', '-s', 'ShuFiMaFi'))
lines += slow[:12]
print('\n'.join(slow[:12]))
if slow:  # شو كان عم يصير بهاللحظة: لوغ التلفزيون قبلها بثانيتين
    log = adb('logcat', '-d', '-v', 'time').splitlines()
    at = [i for i, x in enumerate(log) if 'loading slow frame' in x]
    print('--- log around the slow frames\n' + '\n'.join(x[:200] for x in log[max(0, at[0] - 140):at[-1] + 5][-260:]) + '\n---')
ok = front(); say(ok, 'release version opens and stays open'); shot('2-home')
if not ok:  # مين سكّرو، وليش؟
    print('\n    '.join(['WHY'] + [x for x in adb('shell', 'logcat -d -b system,events').splitlines() if PKG in x and re.search('Killing|am_kill|am_crash|am_anr', x)][:8]))
    print(adb('shell', 'dumpsys activity activities | grep -E "ResumedActivity|Hist" | head -8'))
    start(); time.sleep(12); say(front(), 'release version stays open the second time')
# only our app: others on the emulator crash too (com.android.tv)
CRASH = r'FATAL EXCEPTION[^\n]*\n[^\n]*Process: app\.vercel'
say(not re.search(CRASH, adb('logcat', '-d')), 'no crash')
lines.append(f'new version, seconds to the full main page: {full(3)}'); print(lines[-1], flush=True)
lines.append(f'first start after the install: {times[0]} ms, last one: {opened()} ms'); print(lines[-1], flush=True)
tv = adb('shell', f'cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.LEANBACK_LAUNCHER {PKG}')
say('LauncherActivity' in tv, 'listed on the TV home screen')
# 2) من جوّا (نسخة الفحص، نفس الكود)
r = adb('install', '-r', dbg, t=180); say('Success' in r, 'test copy installed', '' if 'Success' in r else r[-200:])
start(); time.sleep(12)
p = Page()
lines.append('loading ms: ' + str(p.js('''JSON.stringify({html:performance.timing.responseEnd-performance.timing.navigationStart,script:Math.round(performance.getEntriesByName("ld0")[0].startTime),pictures:Math.round(performance.getEntriesByName("ld1")[0].startTime)})''')))
info = json.loads(p.js('''(async()=>{await document.fonts.ready;return JSON.stringify({url:location.href,ua:navigator.userAgent.match(/Chrome.[0-9]+/)[0],w:innerWidth+"x"+innerHeight,
 app:!!window.ShoofeeApp,ver:window.ShoofeeApp&&ShoofeeApp.version(),font:[...document.fonts].filter(f=>f.status=="loaded").length,sw:(await (navigator.serviceWorker?navigator.serviceWorker.getRegistrations():[])).length,
 fs:!document.querySelector("#fsb").classList.contains("hidden"),apk:!document.querySelector("#apkrow").hidden,imgs:[...document.images].filter(i=>i.complete&&!i.naturalWidth).length+"/"+document.images.length,
 hosts:[...new Set(performance.getEntriesByType("resource").map(r=>new URL(r.name).host))].join()})})()'''))
print(info)
say(info['app'] and info['font'] >= 4 and info['sw'] == 0, 'game runs from inside the app', json.dumps(info))
say(not info['fs'] and not info['apk'], 'no browser buttons (full screen / download app)')
say(info['imgs'].startswith('0/'), 'all pictures load', info['imgs'])
p.js('window.__same=7')
where = 'document.activeElement.id+"|"+JSON.stringify(document.activeElement.dataset)+"|"+document.activeElement.textContent.trim().slice(0,20)'
key('KEYCODE_DPAD_DOWN'); a = p.js(where); key('KEYCODE_DPAD_LEFT'); b = p.js(where)
say(a != b and a[:3] != '|{}', 'remote arrows move', f'{a} -> {b}'); shot('3-remote')
t0 = time.time(); key('KEYCODE_DPAD_CENTER', 3)
tab = p.js('document.querySelector(".tabs .sel").dataset.tab'); say(tab != 'gmTab', 'OK button opens a game', tab); shot('4-game')
key('KEYCODE_BACK', 2); say(p.js('document.querySelector(".tabs .sel").dataset.tab') == 'gmTab' and front(), 'Back returns to the main page')
time.sleep(6); r = str(p.js('document.querySelector("#phb").textContent')); p.js('document.querySelector("#phb").click()'); time.sleep(3); shot('5-qr')
q = p.js('document.querySelector("#qrcard .link").textContent+" "+(document.querySelector("#qrcard").textContent.includes("مش شغّال")?"OFFLINE":"ONLINE")+" "+!!document.querySelector("#qrc canvas,#qrc img")')
say('https://shu-fi-ma-fi.vercel.app/#join-' in q and 'ONLINE' in q and 'true' in q, 'QR for the phones, connection works', q)
key('KEYCODE_BACK', 1.5)
key('KEYCODE_HOME', 3); say(not front(), 'Home button leaves'); start(); time.sleep(3)
say(p.js('window.__same') == 7, 'coming back does not reload the game')
p.js('setTimeout(()=>{window.__c=confirm("توقّفوا اللعبة؟")},50)'); time.sleep(2.5); shot('6-question'); key('KEYCODE_BACK', 1.5)
say(p.js('String(window.__c)') == 'false', 'questions show as app messages')
p.js('window.appNew("9.9")'); time.sleep(.5); say(p.js('!document.querySelector("#upb").classList.contains("hidden")') is True, 'update button can show')
key('KEYCODE_BACK', 2); say(p.js('!!document.querySelector(".exitov")') is True, 'Back on the main page asks before leaving'); shot('7-exit')
key('KEYCODE_BACK', 3); say(not front(), 'Back again leaves the app')
# 3) الحفظ وبلا إنترنت
start(); time.sleep(8); p = Page(); p.js('localStorage.setItem("__t","1")'); time.sleep(4)
adb('shell', 'am', 'force-stop', PKG); adb('shell', 'svc wifi disable; svc data disable'); time.sleep(4); start(); time.sleep(12); p = Page()
say(p.js('localStorage.getItem("__t")') == '1', 'saved things stay after closing')
say(p.js('document.querySelector("h1").textContent.replace(/\\s/g,"")+[...document.fonts].filter(f=>f.status=="loaded").length+[...document.images].filter(i=>i.complete&&!i.naturalWidth).length').startswith('شوفيمافي'), 'opens without internet'); shot('8-offline')
# الإنجليزي من جوّا التطبيق، وبلا إنترنت كمان
p.js('document.querySelector("#lgb").click()'); time.sleep(9); p = Page()
e = p.js('document.documentElement.lang+" "+document.dir+" "+location.pathname+" "+[...document.images].filter(i=>i.complete&&!i.naturalWidth).length'); say(e == 'en ltr /en.html 0', 'English button works inside the app', e); shot('8-english')
p.js('document.querySelector("#lgb").click()'); time.sleep(7); p = Page(); say(p.js('document.documentElement.lang') == 'ar', 'and back to Arabic')
adb('shell', 'svc wifi enable; svc data enable')
# 4) زرّ التحديث الحقيقي: بينزّل آخر نسخة منشورة وبيوصل لسؤال الأندرويد
time.sleep(12); p.js('ShoofeeApp.update()'); time.sleep(25); shot('9-update')
top = adb('shell', 'dumpsys activity activities | grep -E "ResumedActivity" | head -1'); say('packageinstaller' in top.lower() or 'settings' in top.lower(), 'update reaches the Android install question', top[-120:])
log = adb('logcat', '-d'); c = re.search(CRASH, log); say(not c, 'no crash in the whole run')
if c:
    print(log[max(0, c.start() - 200):][:3000])
lines.append(f"{'ALL GOOD' if not bad else str(bad) + ' PROBLEM(S)'}")
open(f'{out}/report.txt', 'w').write('\n'.join(lines))
sys.exit(1 if bad else 0)
