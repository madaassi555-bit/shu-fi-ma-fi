// شو في ما في — بيحفظ نسخة من اللعبة لتفتح بسرعة، وبيجيب الجديدة من الإنترنت
// Page: network first, but if the network takes more than 2.5s the saved copy opens
// (and the fresh one is saved for next time). Other files: saved copy first,
// refreshed in the background.
const C='shu-fi-ma-fi-v13';
const PRE=['/','/manifest.json','/icon-192.png','/icon-512.png','/lib/peerjs.min.js','/lib/qrcode.min.js','/pics.json'];
self.addEventListener('install',e=>{self.skipWaiting();e.waitUntil(caches.open(C).then(c=>c.addAll(PRE)).catch(()=>{}))});
self.addEventListener('activate',e=>e.waitUntil(caches.keys().then(ks=>Promise.all(ks.filter(k=>k!==C).map(k=>caches.delete(k)))).then(()=>self.clients.claim())));
const put=(r,res)=>{if(res&&res.ok){const cp=res.clone();caches.open(C).then(c=>c.put(r,cp))}return res};
self.addEventListener('fetch',e=>{
  const r=e.request,u=new URL(r.url);if(r.method!=='GET'||u.origin!==location.origin)return;
  if(r.mode==='navigate'||u.pathname==='/'||u.pathname.endsWith('.html')){
    const home=u.pathname==='/'||u.pathname==='/index.html';
    const net=fetch(r).then(res=>put(home?'/':r,res));
    e.waitUntil(net.catch(()=>{}));
    e.respondWith(new Promise(done=>{let over=false;
      const fall=()=>caches.match(home?'/':r).then(m=>{if(m&&!over){over=true;done(m)}});
      const t=setTimeout(fall,2500);
      net.then(res=>{clearTimeout(t);if(!over){over=true;done(res)}}).catch(()=>{clearTimeout(t);caches.match('/').then(m=>{if(!over){over=true;done(m||Response.error())}})});
    }));
    return;
  }
  e.respondWith(caches.match(r).then(m=>{const net=fetch(r).then(res=>put(r,res));if(m){e.waitUntil(net.catch(()=>{}));return m}return net}));
});
