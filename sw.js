// شو في ما في — بيحفظ نسخة من اللعبة لتفتح بسرعة، وبيجيب الجديدة من الإنترنت
// Page: network first, but if the network takes more than 2.5s the saved copy opens
// (and the fresh one is saved for next time). Other files: saved copy first,
// refreshed in the background.
const C='shu-fi-ma-fi-v30';
const PRE=['/','/en.html','/manifest.json','/icon-192.png?v=3','/icon-512.png?v=3','/lib/peerjs.min.js','/lib/qrcode.min.js','/pics.json','/lib/fonts/beiruti-ar.woff2','/lib/fonts/beiruti-la.woff2','/lib/fonts/icons.woff2','/lib/fonts/lalezar-ar.woff2','/lib/fonts/lalezar-la.woff2','/lib/fonts/abril-la.woff2','/lib/fonts/tajawal-400-ar.woff2','/lib/fonts/tajawal-400-la.woff2','/lib/fonts/tajawal-700-ar.woff2','/lib/fonts/tajawal-700-la.woff2','/lib/fonts/tajawal-800-ar.woff2','/lib/fonts/tajawal-800-la.woff2'];
// صور ثيم الورق (الكلاسيك بيتحمّل وقت بينقّوه). بوسترات الهوم: كل واحد لحالو، إذا فشل واحد ما بيوقّف الباقيين
const POST='abTab act chg clTab cnTab dare draw face ffTab floor floorTab fq frz hbTab hid shad wall fruit goal laser eat mirr hum hunt hzTab luck m13Tab mem mfTab num players q kwTab ihTab hrTab rkTab scr smart stop trTab w6 w6Tab wheelTab'.split(' ').map(k=>'/img/clg/p/'+k+'.webp').concat('abTab clTab cnTab eat face ffTab floorTab frz fruit goal hbTab hid hrTab hunt ihTab kwTab laser m13Tab mfTab mirr players rkTab shad trTab w6Tab wall'.split(' ').map(k=>'/img/clg/o/'+k+'.webp'),'tex tx mid home bst bsr br iv kr wa rd'.split(' ').map(k=>'/img/clg/'+k+'.webp'),'t1 t2 t3 t4 star cream red o1 o2 o3 o4 o5 o6 o7 o8'.split(' ').map(k=>'/img/clg/ld/'+k+'.webp'),'/img/fx/q.webp','/img/fx/crown.webp','/lib/words/ar.txt','/lib/words/en.txt','/img/fx/q-en.webp','kwTab ihTab hrTab abTab wheelTab scr q num'.split(' ').map(k=>'/img/clg/p/'+k+'-en.webp'),'kwTab ihTab hrTab abTab'.split(' ').map(k=>'/img/clg/o/'+k+'-en.webp'));
self.addEventListener('install',e=>{self.skipWaiting();e.waitUntil(caches.open(C).then(c=>c.addAll(PRE).then(()=>Promise.all(POST.map(u=>c.add(u).catch(()=>{}))))).catch(()=>{}))});
self.addEventListener('activate',e=>e.waitUntil(caches.keys().then(ks=>Promise.all(ks.filter(k=>k!==C).map(k=>caches.delete(k)))).then(()=>self.clients.claim())));
const put=(r,res)=>{if(res&&res.ok){const cp=res.clone();caches.open(C).then(c=>c.put(r,cp))}return res};
self.addEventListener('fetch',e=>{
  const r=e.request,u=new URL(r.url);if(r.method!=='GET'||u.origin!==location.origin)return;
  if(r.mode==='navigate'||u.pathname==='/'||u.pathname.endsWith('.html')){
    const home=u.pathname==='/'||u.pathname==='/index.html',en=/^\/en(\.html)?$/.test(u.pathname),key=home?'/':en?'/en.html':r;
    const net=fetch(r).then(res=>put(key,res));
    e.waitUntil(net.catch(()=>{}));
    e.respondWith(new Promise(done=>{let over=false;
      const fall=()=>caches.match(key).then(m=>{if(m&&!over){over=true;done(m)}});
      const t=setTimeout(fall,2500);
      net.then(res=>{clearTimeout(t);if(!over){over=true;done(res)}}).catch(()=>{clearTimeout(t);caches.match(en?'/en.html':'/').then(m=>{if(!over){over=true;done(m||Response.error())}})});
    }));
    return;
  }
  e.respondWith(caches.match(r).then(m=>{if(m&&u.pathname.startsWith('/lib/pose/'))return m;const net=fetch(r).then(res=>put(r,res));if(m){e.waitUntil(net.catch(()=>{}));return m}return net}));
});
