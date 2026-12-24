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
# DIAG (temporary): which version keeps a hold on Google's font provider, and when does Play services restart?
def gms():
    return adb('shell', 'cat /proc/uptime | cut -d" " -f1; pidof com.google.android.gms.persistent; pidof com.google.android.gms').replace('\n', ' ')


def hold():
    t = adb('shell', 'dumpsys activity providers').splitlines()
    out_, on = [], False
    for x in t:
        if '* ContentProviderRecord' in x:
            on = 'FontsProvider' in x
        if on and ('->' in x or 'Connection' in x):
            out_.append(x.strip())
    return out_


for v in ('2.15', '2.18', 'new', '2.15', '2.18', 'new'):
    f = rel
    if v != 'new':
        f = f'/tmp/{v}.apk'
        if not os.path.exists(f):
            urllib.request.urlretrieve(f'https://github.com/madaassi555-bit/shu-fi-ma-fi/releases/download/apk-v{v}/shu-fi-ma-fi.apk', f)
    adb('uninstall', PKG); i = adb('install', '-r', f, t=180)
    adb('logcat', '-c'); adb('shell', 'am', 'start', '-W', '-n', ACT)
    for n in (3, 9, 12):
        time.sleep(n); print('DIAG', v, i[-8:], 'front' if front() else 'GONE', '| gms', gms(), '| hold', [h for h in hold() if PKG in h or 'webview' in h], flush=True)
    print('\n'.join('DIAG   ' + x[:260] for x in adb('shell', 'logcat -d -b main,system,events').splitlines() if ('am_kill' in x and PKG in x) or ('am_proc_died' in x and 'gms' in x) or 'cr_AndroidFont' in x or ('FontLookup' in x)), flush=True)
adb('uninstall', PKG)
# 1) فوق النسخة القديمة
if os.path.exists(old):
    say('Success' in adb('install', '-r', old, t=180), 'old version installed')
r = adb('install', '-r', rel, t=180)
say('Success' in r, 'new version installs over it', '' if 'Success' in r else r[-200:])
start(); time.sleep(1.2); shot('1-start'); time.sleep(14)
ok = front(); shot('2-home')
if not ok:
    # Google Play services restarts itself while a new TV is being set up, and Android then closes every app
    # that was using it. Only that exact reason, written by Android in its log, is not counted against the game.
    why = [x for x in adb('shell', 'logcat -d -b system,events').splitlines() if PKG in x and ('Killing' in x or 'am_kill' in x or 'am_crash' in x or 'am_anr' in x)]
    print('WHY', '\n    '.join(why[:8]) or 'not in the log')
    if why and all('in dying proc com.google.android.gms' in x for x in why):
        lines.append('NOTE Google Play services restarted and Android closed the app with it; opened again')
        print(lines[-1]); time.sleep(20); start(); time.sleep(14); ok = front(); shot('2-home')
    else:
        print(adb('shell', 'pidof', PKG), adb('shell', 'dumpsys activity activities | grep -E "ResumedActivity|Hist" | head -8'))
        print(adb('shell', 'logcat -d -b system,events,crash,main | grep -E "' + PKG + '|wm_|am_proc_died|am_low_memory|lowmemorykiller|START u0|DEBUG  " | tail -60')[-14000:])
say(ok, 'release version opens and stays open')
if not ok:
    start(); time.sleep(12); say(front(), 'release version stays open the second time')
say('FATAL EXCEPTION' not in adb('logcat', '-d'), 'no crash')
tv = adb('shell', f'cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.LEANBACK_LAUNCHER {PKG}')
say('LauncherActivity' in tv, 'listed on the TV home screen')
# 2) من جوّا (نسخة الفحص، نفس الكود)
r = adb('install', '-r', dbg, t=180); say('Success' in r, 'test copy installed', '' if 'Success' in r else r[-200:])
start(); time.sleep(12)
p = Page()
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
say(p.js('document.querySelector("h1").textContent+[...document.fonts].filter(f=>f.status=="loaded").length+[...document.images].filter(i=>i.complete&&!i.naturalWidth).length').startswith('شوفي مافي'), 'opens without internet'); shot('8-offline')
adb('shell', 'svc wifi enable; svc data enable')
# 4) زرّ التحديث الحقيقي: بينزّل آخر نسخة منشورة وبيوصل لسؤال الأندرويد
time.sleep(12); p.js('ShoofeeApp.update()'); time.sleep(25); shot('9-update')
top = adb('shell', 'dumpsys activity activities | grep -E "ResumedActivity" | head -1'); say('packageinstaller' in top.lower() or 'settings' in top.lower(), 'update reaches the Android install question', top[-120:])
log = adb('logcat', '-d'); say('FATAL EXCEPTION' not in log, 'no crash in the whole run')
if 'FATAL EXCEPTION' in log:
    print(log[log.index('FATAL EXCEPTION') - 200:][:3000])
lines.append(f"{'ALL GOOD' if not bad else str(bad) + ' PROBLEM(S)'}")
open(f'{out}/report.txt', 'w').write('\n'.join(lines))
sys.exit(1 if bad else 0)
