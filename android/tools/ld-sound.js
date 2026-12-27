// Makes the sounds of the app's loading screen (res/raw/ld_*.ogg) from the code in index.html (LDS).
// node android/tools/ld-sound.js   needs playwright and ffmpeg
const fs=require('fs'),path=require('path'),{execFileSync}=require('child_process'),{chromium}=require('playwright');
const root=path.join(__dirname,'../..'),out=path.join(root,'android/app/src/main/res/raw'),src=fs.readFileSync(path.join(root,'index.html'),'utf8').match(/\/\*SND\*\/([\s\S]*?)\/\*END\*\//)[1];
(async()=>{const b=await chromium.launch(),p=await b.newPage();
 for(const [k,d,g] of [['slam',.75,.55],['pop',.3,.55],['loop',4,.9],['open',1.8,.55]]){
  const a=await p.evaluate(async([src,k,d,g])=>{const LDS=eval('('+src+')'),L=k==='loop'?2:1,c=new OfflineAudioContext(1,Math.round(44100*d*L),44100),z=c.createGain();z.gain.value=g;z.connect(c.destination);const s=LDS(c,z);for(let i=0;i<L;i++)s[k](i*d);
   const r=(await c.startRendering()).getChannelData(0);return Array.from(r.slice(L===2?44100*d:0))},[src,k,d,g]); // the second round of the loop has the tail of the first in it: no gap
  const f=path.join(require('os').tmpdir(),'ld_'+k+'.f32');fs.writeFileSync(f,Buffer.from(Float32Array.from(a).buffer));
  execFileSync('ffmpeg',['-v','error','-y','-f','f32le','-ar','44100','-ac','1','-i',f,'-c:a','libvorbis','-q:a','3',path.join(out,'ld_'+k+'.ogg')]);console.log(k,a.reduce((m,x)=>Math.max(m,Math.abs(x)),0).toFixed(2),fs.statSync(path.join(out,'ld_'+k+'.ogg')).size)}
 await b.close()})()
