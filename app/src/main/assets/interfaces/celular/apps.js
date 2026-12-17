(function(){
const mk=(n,e,c,open)=>({n,e,c,open});
/* Photos */
APPS.photos=mk("Photos","🌸","linear-gradient(135deg,#ff9a9e,#fad0c4,#a1c4fd)",el=>{el.innerHTML=`<div class="hd">Photos</div><div class="sc" style="display:grid;grid-template-columns:repeat(3,1fr);gap:.2em;align-content:start">${posts().map(p=>`<div style="aspect-ratio:1;background:${grad(p.c)};display:flex;align-items:center;justify-content:center;font-size:4em">${esc(p.e)}</div>`).join("")}</div>`});
/* Contacts */
APPS.contacts=mk("Contacts","👤","linear-gradient(#a8a8a8,#6b6b6b)",el=>{const L=[...new Set([...CT,...Object.keys(S.chats)])].sort();el.innerHTML=`<div class="hd">Contacts</div><div class="sc">${L.map(n=>`<div class="cv" data-n="${esc(n)}"><i>${esc(n[0])}</i><b>${esc(n)}</b></div>`).join("")}</div>`;document.querySelectorAll(".cv").forEach(c=>c.onclick=()=>{snd.tap();const n=c.dataset.n;openApp("msg");setTimeout(()=>chat($("#app"),n),30)})});
/* Clock: stopwatch + timer */
APPS.clock=mk("Clock","⏰","linear-gradient(#222,#000)",el=>{let run=0,t0=0,acc=0,tm=0;
el.innerHTML=`<div class="hd">Clock</div><div class="sc"><div style="text-align:center;font-size:4.4em;font-weight:200;margin:.5em" id="sw2">00:00.0</div><div style="display:flex;justify-content:space-around"><span class="btn" id="sr">Start</span><span class="btn" id="rs" style="background:#333">Reset</span></div><div class="row" style="margin-top:1.6em"><span>Timer</span><span id="tl" style="color:var(--mu)">off</span></div><div style="display:flex;justify-content:space-around;margin:1em">${[1,5,10].map(x=>`<span class="btn" style="background:#333" data-t="${x}">${x} min</span>`).join("")}</div></div>`;
const f=ms=>{const s=ms/1000;return String(Math.floor(s/60)).padStart(2,"0")+":"+(s%60).toFixed(1).padStart(4,"0")};
const dr=()=>{const e=$("#sw2");if(e)e.textContent=f(acc+(run?Date.now()-t0:0))};
$("#sr").onclick=()=>{snd.tap();if(run){acc+=Date.now()-t0;run=0;$("#sr").textContent="Start"}else{t0=Date.now();run=1;$("#sr").textContent="Stop"}};
$("#rs").onclick=()=>{snd.tap();run=0;acc=0;$("#sr").textContent="Start";dr()};
const iv=setInterval(dr,100);
document.querySelectorAll("[data-t]").forEach(b=>b.onclick=()=>{snd.tap();tm=Date.now()+b.dataset.t*60000;clearInterval(window.tiv);window.tiv=setInterval(()=>{const r=tm-Date.now(),e=$("#tl");if(r<=0){clearInterval(window.tiv);if(e)e.textContent="off";notify("Timer","Time is up");tone(900,.2,"square",.2);tone(900,.2,"square",.2,.3)}else if(e)e.textContent=f(r).slice(0,5)},500)});
window.onClose=()=>clearInterval(iv)});
/* Weather (demo values) */
APPS.weather=mk("Weather","⛅","linear-gradient(#4facfe,#00c6fb)",el=>{el.style.background="linear-gradient(#2b6cb0,#63b3ed)";const H=["Now","1pm","2pm","3pm","4pm","5pm"],E=["☀️","☀️","🌤","🌤","⛅","🌇"];el.innerHTML=`<div style="text-align:center;margin-top:3em"><div style="font-size:1.8em">Los Santos</div><div style="font-size:8em;font-weight:200">28°</div><div style="font-size:1.5em">Sunny · H:31° L:21°</div></div><div class="row" style="background:rgba(255,255,255,.18);margin-top:3em;justify-content:space-around;gap:.4em">${H.map((h,i)=>`<div style="text-align:center;font-size:.8em">${h}<br><span style="font-size:1.6em">${E[i]}</span><br>${28-i}°</div>`).join("")}</div>`});
/* Calendar */
APPS.cal=mk("Calendar","📅","linear-gradient(#fff,#ddd)",el=>{let d=new Date();const dr=()=>{const y=d.getFullYear(),m=d.getMonth(),f=new Date(y,m,1).getDay(),n=new Date(y,m+1,0).getDate(),t=new Date();let c="";for(let i=0;i<f;i++)c+="<span></span>";for(let i=1;i<=n;i++)c+=`<span style="padding:.5em 0;${i==t.getDate()&&m==t.getMonth()&&y==t.getFullYear()?"background:#ff3b30;border-radius:50%":""}">${i}</span>`;
el.innerHTML=`<div class="hd"><span id="pv2" style="color:#ff3b30">‹</span><span style="font-size:.8em">${d.toLocaleDateString("en",{month:"long",year:"numeric"})}</span><span id="nx2" style="color:#ff3b30">›</span></div><div style="display:grid;grid-template-columns:repeat(7,1fr);text-align:center;font-size:1.4em;gap:.3em;padding:1em">${"SMTWTFS".split("").map(x=>`<b style="color:var(--mu)">${x}</b>`).join("")}${c}</div>`;
$("#pv2").onclick=()=>{snd.tap();d=new Date(d.getFullYear(),d.getMonth()-1,1);dr()};$("#nx2").onclick=()=>{snd.tap();d=new Date(d.getFullYear(),d.getMonth()+1,1);dr()}};dr()});
/* Wallet (balance is demo until the server sends PhoneReceive("bal",{v:N})) */
APPS.wallet=mk("Wallet","💳","linear-gradient(#111,#333)",el=>{const b=S.bal==null?5000:S.bal;el.innerHTML=`<div class="hd">Wallet</div><div style="margin:1em 1.4em;padding:1.6em;border-radius:1.4em;background:linear-gradient(135deg,#0a84ff,#5e5ce6);aspect-ratio:1.6;display:flex;flex-direction:column;justify-content:space-between"><b style="font-size:1.4em">Bank</b><div><div style="font-size:3em;font-weight:600">$${b.toLocaleString()}</div><div style="opacity:.8;font-size:1.2em">${esc(ME)}</div></div></div><div class="row"><span>Salary</span><span style="color:#30d158">+$1,200</span></div><div class="row"><span>Gas station</span><span>−$45</span></div>`});
/* Snake */
APPS.snake=mk("Snake","🐍","linear-gradient(#11998e,#38ef7d)",el=>{el.innerHTML=`<div class="hd">Snake <span id="sc2" style="font-size:.7em">0</span></div><canvas id="cv" width="324" height="324" style="width:94%;margin:0 3%;background:#111;border-radius:1em"></canvas><div style="display:grid;grid-template-columns:repeat(3,1fr);gap:.6em;padding:1.4em 5em;font-size:2.4em;text-align:center"><span></span><span class="btn" data-d="0,-1">▲</span><span></span><span class="btn" data-d="-1,0">◀</span><span class="btn" data-d="0,1">▼</span><span class="btn" data-d="1,0">▶</span></div>`;
const c=$("#cv").getContext("2d"),N=18,Z=18;let s=[[9,9]],d=[1,0],f=[5,5],sc=0;
document.querySelectorAll("[data-d]").forEach(b=>b.onclick=()=>{const n=b.dataset.d.split(",").map(Number);if(n[0]!=-d[0]||n[1]!=-d[1])d=n;snd.tap()});
const tick=()=>{const h=[s[0][0]+d[0],s[0][1]+d[1]];if(h[0]<0||h[1]<0||h[0]>=N||h[1]>=N||s.some(p=>p[0]==h[0]&&p[1]==h[1])){s=[[9,9]];d=[1,0];sc=0;tone(180,.3,"sawtooth",.2)}else{s.unshift(h);if(h[0]==f[0]&&h[1]==f[1]){sc++;snd.pop();f=[Math.random()*N|0,Math.random()*N|0]}else s.pop()}
c.fillStyle="#111";c.fillRect(0,0,324,324);c.fillStyle="#ff453a";c.fillRect(f[0]*Z,f[1]*Z,Z-2,Z-2);c.fillStyle="#30d158";s.forEach(p=>c.fillRect(p[0]*Z,p[1]*Z,Z-2,Z-2));$("#sc2").textContent=sc};
const iv=setInterval(tick,140);window.onClose=()=>clearInterval(iv)});
/* Server hook for balance */
const old=window.PhoneReceive;window.PhoneReceive=(t,d)=>{try{if(typeof d==="string")d=JSON.parse(d);if(t==="bal"){S.bal=+d.v;save();notify("Wallet","Balance: $"+S.bal.toLocaleString())}}catch(e){}old(t,d)};
/* Lock screen */
const L=document.createElement("div");L.style.cssText="position:absolute;inset:0;z-index:45;transition:transform .5s cubic-bezier(.2,.9,.25,1);text-align:center;padding-top:9em;text-shadow:0 1px 8px rgba(0,0,0,.4);background:"+WP[S.wp];
L.innerHTML=`<div id="lt" style="font-size:8em;font-weight:200"></div><div id="ld" style="font-size:1.6em"></div><div style="position:absolute;bottom:4em;left:0;right:0;font-size:1.2em;opacity:.8">Swipe up to open</div>`;
$("#ph").appendChild(L);
const lc=()=>{$("#lt").textContent=$("#wt").textContent;$("#ld").textContent=$("#wdt").textContent};lc();setInterval(lc,5000);
let y0=0;L.onpointerdown=e=>y0=e.clientY;L.onpointerup=e=>{if(y0-e.clientY>30||Math.abs(y0-e.clientY)<8){snd.open();L.style.transform="translateY(-100%)"}};
})();
