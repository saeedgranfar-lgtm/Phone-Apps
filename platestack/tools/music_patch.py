"""Add background music (on/off button + volume slider) and turn the crowd down.

Usage: python3 music_patch.py in.html out.html music.mp3
Works on the built game page (assets already inlined). Every anchor must be found
exactly once, otherwise the script stops, so nothing is patched blind.
"""
import base64, re, sys

src, dst, mp3 = sys.argv[1:4]
h = open(src, encoding='utf-8').read()
assert 'platestack.music' not in h, 'music already added'


def once(old, new, count=1):
    global h
    n = h.count(old)
    assert n == count, (old[:60], n)
    h = h.replace(old, new)


# ---------- CSS ----------
CSS = r"""
#bmus{position:absolute;z-index:6;top:calc(max(2.2%,env(safe-area-inset-top)) + min(6.4vw,3.8vh));right:3%;font-size:min(2.6vw,1.6vh)}
#bmus .x{display:none}
#bmus.off svg{opacity:.55}#bmus.off .x{display:block}
.musrow{display:flex;align-items:center;justify-content:center;gap:.9em;width:78%;margin-top:3%;font-size:min(3vw,1.8vh)}
.musrow .mtog{font-size:inherit;opacity:.85;white-space:nowrap;min-width:7.2em}
.musrow input[type=range]{flex:1;min-width:0;height:2.4em;margin:0;accent-color:#e9b872;background:none;touch-action:none}
.musrow.off input[type=range]{opacity:.4}
#paused .musrow{margin-top:7%;width:70%}
"""
once('</style>', CSS + '</style>')

# ---------- HTML ----------
NOTE = ('<svg viewBox="0 0 20 20"><path d="M16 2v11.2a2.8 2.8 0 1 1-1.6-2.5V5.6L8 7v8.2A2.8 2.8 0 1 1 6.4 12.7V4.4z"/>'
        '<path class="x" d="M2.4 3.5 3.5 2.4l14.1 14.1-1.1 1.1z"/></svg>')
once('<div id="tl">', '<button id="bmus" class="mini" aria-label="Music on or off" aria-pressed="true">' + NOTE + '</button>\n  <div id="tl">')
ROW = ('<div class="musrow"><button class="mtog txt" type="button">Music: on</button>'
       '<input class="mvol" type="range" min="0" max="100" step="1" aria-label="Music volume"></div>')
# title screen: under the Leaderboard / Remove ads links
m = re.search(r'<div id="extras">.*?</div>', h)
assert m and h.count('<div id="extras">') == 1
h = h[:m.end()] + '\n    ' + ROW + h[m.end():]
# pause screen: under Resume
once('<button id="resume">Resume</button>', '<button id="resume">Resume</button>\n    ' + ROW)

# ---------- crowd volume: about half (-6 dB) ----------
if 'ambOut' in h:
    once('ambOut.gain.value=1.09', 'ambOut.gain.value=.55')
else:
    once('exponentialRampToValueAtTime(.6,ac.currentTime+1.5)', 'exponentialRampToValueAtTime(.3,ac.currentTime+1.5)')

# ---------- engine ----------
music_uri = 'data:audio/mpeg;base64,' + base64.b64encode(open(mp3, 'rb').read()).decode()
JS = r"""
/* ---------- background music ---------- */
const MUSIC="__MUSIC__";
let mus={on:true,vol:55};try{Object.assign(mus,JSON.parse(localStorage.getItem('platestack.music')||'{}')||{})}catch(e){}
mus.vol=Math.max(0,Math.min(100,+mus.vol||0));mus.on=!!mus.on;
let musBuf=null,musSrc=null,musG=null,musT0=0,musOff=0,musLoading=false;
function saveMus(){try{localStorage.setItem('platestack.music',JSON.stringify({on:mus.on,vol:mus.vol}))}catch(e){}}
function musLevel(){return mus.on&&mus.vol>0?.6*Math.pow(mus.vol/100,1.6):0}
function musicInit(){
  if(!ac)return;
  if(!musG){musG=ac.createGain();musG.gain.value=0;let dest=out;try{if(master)dest=master}catch(e){}musG.connect(dest)}
  if(!musBuf&&!musLoading){musLoading=true;decode(MUSIC).then(b=>{musBuf=b;musApply(2.5)}).catch(()=>{musLoading=false})}}
function musApply(fade){
  musUI();if(!ac||!musG)return;
  const t=ac.currentTime,lv=musLevel(),f=fade||.25,g=musG.gain;
  g.cancelScheduledValues(t);g.setValueAtTime(g.value,t);g.linearRampToValueAtTime(lv,t+f);
  if(lv>0&&musBuf&&!musSrc){
    const s=ac.createBufferSource();s.buffer=musBuf;s.loop=true;s.connect(musG);
    const off=musOff%musBuf.duration;s.start(t,off);musSrc=s;musT0=t-off;
  }else if(lv===0&&musSrc){
    const s=musSrc;musSrc=null;musOff=(t-musT0)%musBuf.duration;try{s.stop(t+f+.05)}catch(e){}
  }}
function musUI(){
  const on=mus.on&&mus.vol>0,b=document.getElementById('bmus');
  if(b){b.classList.toggle('off',!on);b.setAttribute('aria-pressed',String(on))}
  document.querySelectorAll('.musrow').forEach(r=>{r.classList.toggle('off',!mus.on);
    r.querySelector('.mtog').textContent='Music: '+(mus.on?'on':'off');
    const v=r.querySelector('.mvol');if(document.activeElement!==v)v.value=mus.vol})}
function musToggle(){
  if(!mus.on||mus.vol===0){mus.on=true;if(mus.vol===0)mus.vol=40}else mus.on=false;
  saveMus();if(!ac&&typeof initAudio==='function')initAudio();musicInit();musApply(.35)}
(function(){
  const b=document.getElementById('bmus');
  b.addEventListener('pointerdown',e=>e.stopPropagation());
  b.addEventListener('click',e=>{e.stopPropagation();musToggle()});
  document.querySelectorAll('.musrow').forEach(r=>{
    const t=r.querySelector('.mtog'),v=r.querySelector('.mvol');
    r.addEventListener('pointerdown',e=>e.stopPropagation());
    t.addEventListener('click',e=>{e.stopPropagation();musToggle()});
    /* while paused the sound is suspended; let it play while the slider moves so the level can be heard */
    const wake=()=>{try{if(ac&&ac.state==='suspended')ac.resume()}catch(e){}};
    v.addEventListener('pointerdown',wake);
    v.addEventListener('input',()=>{mus.vol=+v.value;if(mus.vol>0)mus.on=true;if(!ac&&typeof initAudio==='function')initAudio();musicInit();musApply(.08)});
    v.addEventListener('change',()=>{saveMus();musUI();
      try{if(ac&&typeof S!=='undefined'&&S.paused)setTimeout(()=>{if(S.paused)ac.suspend()},250)}catch(e){}});
  });
  musUI();
})();
"""
JS = JS.replace('__MUSIC__', music_uri)

# start the music whenever the sound engine starts (first tap)
once('function startAmbient(){', 'function startAmbient(){musicInit();')
# engine goes in just before startAmbient's definition
i = h.index('function startAmbient(){musicInit();')
h = h[:i] + JS + '\n' + h[i:]

open(dst, 'w', encoding='utf-8').write(h)
print('ok', len(h) // 1024, 'KB')
