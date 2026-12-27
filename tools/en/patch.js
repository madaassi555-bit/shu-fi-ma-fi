// الكود اللي بيختلف بالنسخة الإنجليزي (الباقي كلّو ترجمة نصوص من dict.json)
const B=require('./banks.js'),J=JSON.stringify;
// [القديم، الجديد، كم مرّة]
exports.patch=[
["var L=['عم منحمّي الدولاب…','عم منخبّي الأجوبة عن الغشّاشين…','عم مندوّر عالريموت تحت الكنباية…','القهوة عالنار، دقيقة وواصلة…','عم منذكّر الحكم يكون عادل…','عم منلمّع الكاس للفايز…','تيتا عم تراجع الأسئلة…','عم منقنع الخسران إنها مجرّد لعبة…','جيبوا البزورات، قرّبنا…','مين أخد محلّي عالكنباية؟','عم منعدّ اللاعبين… واحد بعدو بالمطبخ…','سامحونا يا جيران، رح يعلى الصوت…','خدوا نفس، رح نبلّش…','عم منجرّب الجرس… زابط!'],k=0;", "var L=[\"Warming up the wheel…\", \"Hiding the answers from the cheaters…\", \"Looking for the remote under the couch…\", \"The coffee is on the stove, one minute…\", \"Reminding the judge to be fair…\", \"Polishing the cup for the winner…\", \"Teta is checking the questions…\", \"Telling the loser it is only a game…\", \"Bring the bzourat, almost there…\", \"Who took my place on the couch?\", \"Counting players… one is still in the kitchen…\", \"Sorry neighbours, it is about to get loud…\", \"Take a deep breath, here we go…\", \"Testing the buzzer… it works!\"],k=0;"],
['<html lang="ar" dir="rtl">','<html lang="en" dir="ltr">'],
['"RKQ_LETTERS"','',0],
['[["ج","5"],["ر","10"],["ط","16"],["ل","23"],["ن","25"]]','[["C","3"],["H","8"],["M","13"],["S","19"],["Y","25"]]'],
["/^ال/.test(n)?'لل'+n.slice(2):'لـ'+n","'for '+n"],
["l=[...(ABS.ord==='alf'?ABA:ABG.join(''))]","l=[...(ABS.ord==='alf'?ABA:ABG.join(''))]"],
["/^(حقيقة|كذبة|\\d)/","/^(True|False|\\d)/"],
["/تلفون|📱/","/phone|📱/i"],["/لاعب/.test(w)&&NP","/player/i.test(w)&&NP"],["/تلفون/.test(w)","/phone/i.test(w)",2],
["/[^\\u0600-\\u06FF\\s0-9.،؟!…]/g","/[^A-Za-z\\s0-9.,?!'…-]/g",2],["/^ar/i.test(x.lang)","/^en/i.test(x.lang)"],
["WD.lt.join(' و ')","WD.lt.map(c=>c.toUpperCase()).join(' و ')"],
["fetch('/lib/words/ar.txt')","fetch('/lib/words/en.txt')"],
["'abj','أبجد هوز'","'abj','A → Z'"],["'alf','أ ب ت ث'","'alf','Z → A'"],
["join(' و')","join(' و ')"],['href="/lib/fonts/lalezar-ar.woff2"','href="/lib/fonts/lalezar-la.woff2"'],["d:pick('aw'+k,X).replace('#',f(c.v))","d:pick('aw'+k,X).replace('#',f(c.v)).replace(/^[a-z]/,x=>x.toUpperCase())"],['<span class="hbarr">←</span>','<span class="hbarr">→</span>'],["من <b>${m13Fmt(1)}</b> لـ <b>","من <b>${m13Fmt(1)}</b> to <b>"],["CLOSE","",0]
].filter(p=>p[2]!==0);
exports.keep=[];
// تعريفات كاملة بتتبدّل: {الاسم: الكود الجديد}
const pl=f=>`s=>String(s||'').toLowerCase().normalize('NFD').replace(/[\\u0300-\\u036f]/g,'')${f}`;
exports.ov={
cntAr:"(v,o,t,p)=>v+' '+(v===1?p.replace(/s$/,''):p)",awG:"v=>v+(v===1?' game':' games')",awM:"v=>v===1?'once':v===2?'twice':v+' times'",awP:"v=>v+(v===1?' place':' places')",
MGW:J(B.MGW.map(w=>w[0].toUpperCase()+w.slice(1).toLowerCase())),KWB:J(B.KWB),CNW:J([...new Set(B.CNW)]),ABL:J(B.ABL),IHX:J(B.IHX),
ABG:J(['ABCDE','FGHIJ','KLMNO','PQRST','UVWXYZ']),ABA:J('ZYXWVUTSRQPONMLKJIHGFEDCBA'),ABHARD:J('QVXZ'),
HRL:"[...'abcdefghijklmnopqrstuvwxyz']",
DEFO:J(['لاعب ١','لاعب ٢','لاعب ٣','لاعب ٤','لاعب ٥','لاعب ٦','لاعب ٧','لاعب ٨']),
KIDQ:`/^(What's the opposite of "|What does ".+" mean in English|What is this|What's this|What dish is this|What animal is this|What sport is this|What job or character|Which animal: |What's a baby |What's the bees' home|What's an? [a-z]+'s (home|sound)|How do you say|How many letters are)/`,
KDRAW:`/snowman|dinosaur|rainbow|\\bkite\\b|cake|penguin|moon and stars|teta's house|ice cream|snail|elephant|school bus|giraffe|rabbit|frog|\\bbee\\b|banana|gift with|\\bcat sleep|dog chas|\\\\bwitch|santa|starfish|carrot|her chicks|turtle|\\bant carry/i`,
ffNorm:pl(`.replace(/['’]s\\b/g,'').replace(/[^a-z0-9 ]/g,' ').replace(/(^| )(the|a|an|my|your|their|his|her|some|to)(?= )/g,' ').replace(/\\b([a-z]{3,}?)(ing|es|ed|s)\\b/g,'$1').replace(/\\s+/g,' ').trim()`),
fqNorm:pl(`.replace(/['’]s\\b/g,'').replace(/[^a-z0-9 ]/g,' ').split(/\\s+/).filter(w=>w&&!/^(the|a|an|my|your|their|some|to)$/.test(w)).map(w=>w.length>3?w.replace(/(ie|e)?s$/,''):w).join('')`),
wdN:"w=>String(w??'').toLowerCase().normalize('NFD').replace(/[^a-z]/g,'')",wdT:'c=>wdN(c)',wdAl:'()=>false',
ihLt:"a=>{const n=wdN(a);return n.length>1&&(n[0]===WD.L||n.startsWith('the')&&n.length>4&&n[3]===WD.L)}",ihK:"a=>wdN(a).replace(/^the(?=...)/,'')"};
exports.css=s=>s.replace('</style>',`
/* ===== الإنجليزي: من الشمال لليمين ===== */
.wt,.hrab button,.hrl b,.hrph b,.ihl{text-transform:uppercase}
.ban .bt{padding-inline-end:0;padding-inline-start:calc(max(21vh,var(--bh,0px) + 3vh)*1.2)}
.ppr .ban .bt{padding-inline-start:0;padding-inline-end:calc(max(21vh,var(--bh,0px) + 3vh)*1.2)}
.ppr .banimg{left:auto;right:1.2vw}
.mgletters span{text-transform:uppercase}#trv .trset{padding-block:9px}#trv .trset .trgs{margin:3px 0}.cnbar{white-space:nowrap}@media (orientation:landscape) and (min-width:900px) and (max-height:1100px){#legend{display:none}}.cnph button{font-size:11px;overflow-wrap:normal;letter-spacing:-.02em}
@keyframes hbarr{50%{transform:translateX(12px)}}
@media (orientation:landscape) and (min-width:900px) and (max-height:800px){.cnhow p{font-size:.76em;line-height:1.28}.cnhow>div{padding:4px 9px}.hdset .hdpl{gap:4px}.hdset .hdpl button{padding-inline:7px;font-size:13px}.hdset .l{margin-top:.3vh}}
</style>`);
