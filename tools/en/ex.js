// بيطلّع كل النصوص العربية من index.html (بلا التعليقات) مع مكانها. بيستعملو build.js
// نصّ جوّا template: الـ ${} بتصير {0} {1}، والتاغات بتقسم النصّ لقطع
const fs=require('fs'),path=require('path'),acorn=require('acorn');
const AR=/[\u0600-\u06ff]/,TAG=/<\/?[a-zA-Z!][^<>]*>/g;
// بيقسم نصّ (فيه ثقوب \uE000+i) لقطع: [بداية, نهاية] بلا التاغات، وقيم الصفات العربية جوّا التاغ لحالها
function segs(t){const o=[];let l=0,m;const add=(a,b)=>{let s=t.slice(a,b);if(!AR.test(s))return;a+=s.length-s.trimStart().length;b-=s.length-s.trimEnd().length;o.push([a,b])};
 TAG.lastIndex=0;while(m=TAG.exec(t)){add(l,m.index);if(AR.test(m[0])){const r=/="([^"]*)"/g;let k;while(k=r.exec(m[0]))if(AR.test(k[1]))add(m.index+k.index+2,m.index+k.index+2+k[1].length)}l=m.index+m[0].length}
 add(l,t.length);return o}
const norm=s=>{let n=0;const mp={};return[s.replace(/[\uE000-\uF000]/g,c=>{if(!(c in mp))mp[c]=n++;return'{'+mp[c]+'}'}),Object.keys(mp)]};
// بيمشي عالكود وبينده cb(نصّ, نوع, عقدة)؛ وبيرجّع الكود بعد التبديل
function walk(src,ast,tr){
 const E=[];const vis=(n,p)=>{if(!n||typeof n.type!=='string')return;
  if(n.type==='Literal'&&typeof n.value==='string'&&AR.test(n.value)){E.push([n.start,n.end,lit(n,p)]);return}
  if(n.type==='TemplateLiteral'){E.push([n.start,n.end,tpl(n)]);return}
  for(const k in n){if(k==='type'||k==='start'||k==='end')continue;const v=n[k];if(Array.isArray(v))v.forEach(x=>vis(x,n));else if(v&&typeof v==='object'&&v.type)vis(v,n)}};
 const lit=(n,p)=>{const v=n.value;let o='',l=0;for(const[a,b]of segs(v)){o+=v.slice(l,a)+tr(v.slice(a,b),n.start,p);l=b}o+=v.slice(l);return JSON.stringify(o).replace(/<\/script/gi,'<\\/script')};
 const sub=e=>walkNode(e);
 const tpl=n=>{const ex=n.expressions.map(sub);let t='';n.quasis.forEach((q,i)=>{t+=q.value.raw;if(i<ex.length)t+=String.fromCharCode(0xE000+i)});
  let o='',l=0;for(const[a,b]of segs(t)){const[k,h]=norm(t.slice(a,b));const x=tr(k,n.start,n).replace(/\{(\d)\}/g,(m,d)=>h[d]!==undefined?h[d]:m);o+=t.slice(l,a)+x;l=b}o+=t.slice(l);
  return'`'+o.replace(/[\uE000-\uF000]/g,c=>'${'+ex[c.charCodeAt(0)-0xE000]+'}')+'`'};
 const walkNode=e=>{const keep=E.length;vis(e,null);const mine=E.splice(keep);return apply(src,e.start,e.end,mine)};
 const apply=(s,a,b,L)=>{L.sort((x,y)=>x[0]-y[0]);let o='',l=a;for(const[x,y,r]of L){o+=s.slice(l,x)+r;l=y}return o+s.slice(l,b)};
 vis(ast,null);return apply(src,0,src.length,E)}
module.exports={AR,segs,walk,parse:s=>acorn.parse(s,{ecmaVersion:'latest',sourceType:'script'})};
