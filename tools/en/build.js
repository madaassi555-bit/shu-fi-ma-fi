// node tools/en/build.js  ← بيعمل en.html من index.html (بدّو: npm i acorn، أو NODE_PATH)
// dict.json = الترجمة (all للكل، sect لتعريف معيّن)، patch.js = الكود اللي بيتغيّر بالإنجليزي
// أي نصّ بلا ترجمة بينكتب بآخر التقرير وبيضلّ عربي، والخروج بيكون 1
const fs=require('fs'),path=require('path'),X=require('./ex.js'),R=path.join(__dirname,'../..');
const D=JSON.parse(fs.readFileSync(path.join(__dirname,'dict.json'),'utf8')),P=require('./patch.js');
let h=fs.readFileSync(path.join(R,'index.html'),'utf8');
for(const[a,b,n]of P.patch){const c=h.split(a).length-1;if(c!==(n||1)){console.error('PATCH',c,a.slice(0,90));process.exit(2)}h=h.split(a).join(b)}
const m=[...h.matchAll(/<script(?![^>]*src)[^>]*>([\s\S]*?)<\/script>/g)].sort((a,b)=>b[1].length-a[1].length)[0];
let s=m[1];
const decl=a=>a.body.find(n=>n.type==='BlockStatement').body.flatMap(n=>n.type==='VariableDeclaration'?n.declarations.map(d=>[d.id.name||'?',d.init||d]):[[n.id?n.id.name:n.type==='ExpressionStatement'&&n.expression.type==='CallExpression'&&n.expression.callee.object&&n.expression.callee.object.name?n.expression.callee.object.name+'+':'?',n]]);
{const L=decl(X.parse(s)).filter(([k])=>k in P.ov);if(L.length!==Object.keys(P.ov).length){console.error('OV',Object.keys(P.ov).filter(k=>!L.some(l=>l[0]===k)));process.exit(2)}L.sort((a,b)=>b[1].start-a[1].start).forEach(([k,n])=>{s=s.slice(0,n.start)+P.ov[k]+s.slice(n.end)})}
const ast=X.parse(s);
const top=decl(ast);
const miss=new Map(),at=p=>{let a=0,b=top.length-1;while(a<=b){const c=a+b>>1,n=top[c][1];if(p<n.start)b=c-1;else if(p>=n.end)a=c+1;else return top[c]}return['?',null]};
const one=(t,k)=>{const S=D.sect[k];if(S&&S[t]!==undefined)return S[t];if(D.all[t]!==undefined)return D.all[t];return null};
const qa=x=>{const o=one(x,'W6X')||one(x,'W6');if(o!==null)return o;const m=x.match(/^شو هالحيوان: (.*)؟$/);if(m){const r=one(m[1],'ANI');return r&&one('شو هالحيوان: {0}؟','').replace('{0}',r)}if(x.endsWith('؟')){const r=one(x.slice(0,-1),'');return r&&(/[?…]$/.test(r)?r:r+'?')}return null};
const tr=(t,pos)=>{const[k]=at(pos);if(P.keep.includes(k)||k==='DEFO')return t;const r=one(t,k);if(r!==null)return r;
 if(k==='PICQ'&&t.includes('|')){const p=t.split('|').map(x=>X.AR.test(x)?qa(x):x);if(p.every(x=>x!==null))return p.join('|')}
 if(!miss.has(t))miss.set(t,k);return t};
s=X.walk(s,ast,tr);
const out=t=>{let o='',l=0;for(const[a,b]of X.segs(t)){const c=t.slice(a,b),r=one(c,'HTML');if(r===null&&!miss.has(c))miss.set(c,'HTML');o+=t.slice(l,a)+(r===null?c:r);l=b}return o+t.slice(l)};
const A=h.slice(0,m.index),B=h.slice(m.index+m[0].length),st=A.match(/<style[\s\S]*<\/style>/);
let r=out(A.slice(0,st.index))+P.css(st[0])+out(A.slice(st.index+st[0].length))+m[0].slice(0,m[0].indexOf('>')+1)+s+'</script>'+out(B);
r=r.replace(/ and<b>/g,' and <b>');
fs.writeFileSync(path.join(R,'en.html'),r);
const g={};for(const[t,k]of miss)(g[k]=g[k]||[]).push(t);
console.log('en.html',(r.length/1e6).toFixed(2)+'MB','missing',miss.size,Object.entries(g).map(([k,v])=>k+':'+v.length).join(' '));
if(process.argv[2]==='-v')for(const k in g)if(g[k].length<60)console.log(k,JSON.stringify(g[k]).slice(0,1500));
process.exit(miss.size?1:0);
