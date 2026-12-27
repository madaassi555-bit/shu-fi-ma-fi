// The three cards of README.md and of the release page. node tools/readme/cards.js (needs playwright)
const {chromium}=require('playwright'),fs=require('fs'),path=require('path'),R=path.join(__dirname,'../..');
const u=(f,t)=>`data:${t};base64,${fs.readFileSync(path.join(R,f)).toString('base64')}`;
const C=[['web','1','الموقع','افتحوه من أي متصفّح: تلفون، لابتوب، تلفزيون','📱','افتحو','#1f7a6c'],
 ['app','2','التطبيق لحالو','للتلفزيون. ما خصّو بالكروم، جرّبوه أوّل','📦','نزّلو','#a32528'],
 ['chrome','3','التطبيق مع كروم','للتلفزيون يلّي ما مشي عليه رقم 2','📺','نزّلو','#c98a1f']];
(async()=>{const b=await chromium.launch(),p=await b.newPage({viewport:{width:1200,height:300}});
for(const [k,n,t,s,e,go,c] of C){await p.setContent(`<style>@font-face{font-family:L;src:url(${u('android/app/src/main/assets/ld/lalezar.ttf','font/ttf')})}@font-face{font-family:I;src:url(${u('lib/fonts/icons.woff2','font/woff2')})}
*{box-sizing:border-box;margin:0}body{direction:rtl;font-family:L,I;color:#2a160b;background:none}.c{position:absolute;inset:14px;display:flex;align-items:center;gap:34px;padding:0 40px;filter:drop-shadow(0 5px 6px #0007)}
.c:before{content:"";position:absolute;inset:0;z-index:-1;background:#efe6cf;clip-path:polygon(0 3%,9% 0,22% 2.5%,38% .5%,55% 3%,71% 0,86% 2.5%,100% 0,99.4% 24%,100% 48%,99.3% 73%,100% 98%,88% 100%,73% 97.5%,57% 100%,41% 97%,25% 100%,11% 97.5%,0 100%,.7% 76%,0 51%,.6% 26%)}
.n{width:176px;height:176px;background:${c};color:#fbf3df;font-size:150px;line-height:190px;text-align:center;transform:rotate(-4deg);border:7px solid #fbf3df;flex:none;box-shadow:0 3px 8px #0005}
.x{flex:1}h1{font-size:84px;font-weight:400;line-height:1.15}p{font-size:41px;line-height:1.3;color:#5b3a22}.g{background:${c};color:#fff;font-size:56px;padding:12px 34px 6px;border-radius:10px;flex:none;transform:rotate(1.5deg)}</style>
<div class="c"><div class="n">${n}</div><div class="x"><h1>${t} ${e}</h1><p>${s}</p></div><div class="g">${go}</div></div>`);await p.evaluate(()=>document.fonts.ready);await p.screenshot({path:path.join(__dirname,`${k}.png`),omitBackground:true})}await b.close()})()
