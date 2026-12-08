const $=s=>document.querySelector(s),$$=s=>[...document.querySelectorAll(s)];
const calm=matchMedia('(prefers-reduced-motion: reduce)').matches;
const cv=$('#liquid'),g=cv.getContext('2d');let color='#ff3d8b',slosh=8,t=0,px=0;
const fizz=Array.from({length:60},()=>[Math.random(),Math.random(),2+Math.random()*7]);
function draw(){
  const w=cv.width=innerWidth,h=cv.height=innerHeight,top=h*(.68-.25*scrollY/(document.body.scrollHeight||1));
  g.font=`900 ${w/5}px Fredoka,system-ui`;g.fillStyle=color+'22';g.textAlign='center';g.fillText(document.body.dataset.word||'',w/2+Math.sin(t/3)*30,top);
  for(let k=0;k<2;k++){g.beginPath();g.moveTo(0,h);for(let x=0;x<=w+20;x+=20)g.lineTo(x,top+k*18+Math.sin(x/110+t*(k?-1.4:2))*slosh*(1+Math.exp(-((x-px)**2)/2e4)));g.lineTo(w,h);g.fillStyle=color+(k?'99':'55');g.fill()}
  g.fillStyle='#fff9';for(const b of fizz){b[1]=(b[1]-.002*b[2]/4+1)%1;g.beginPath();g.arc(b[0]*w,top+30+b[1]*(h-top),b[2],0,7);g.fill()}
  slosh+=(8-slosh)*.03;if(!calm){t+=.03;requestAnimationFrame(draw)}
}
draw();
let rx=0,ry=0,drag=false;const orb=$('.orb');
addEventListener('pointermove',e=>{
  slosh=Math.min(45,slosh+Math.hypot(e.movementX,e.movementY)*.08);px=e.clientX;
  if(drag){ry+=e.movementX;rx-=e.movementY}
  if(!calm)$$('.card').forEach(c=>{const r=c.getBoundingClientRect(),x=(e.clientX-r.left)/r.width-.5,y=(e.clientY-r.top)/r.height-.5;c.style.transform=Math.abs(x)<.5&&Math.abs(y)<.5?`rotateY(${x*8}deg) rotateX(${-y*8}deg)`:''});
});
addEventListener('pointerdown',e=>{slosh=40;px=e.clientX;if(e.target.closest('.orb'))drag=true;if(calm)return;
  for(let i=0;i<8;i++){const b=document.createElement('i');b.className='bubble';b.style.cssText=`left:${e.clientX}px;top:${e.clientY}px;--x:${Math.random()*160-80}px`;document.body.append(b);setTimeout(()=>b.remove(),1000)}});
addEventListener('pointerup',()=>drag=false);addEventListener('pointercancel',()=>drag=false);
if(orb&&!calm)(function spin(){if(!drag)ry+=.6;orb.style.transform=`rotateX(${rx}deg) rotateY(${ry}deg)`;requestAnimationFrame(spin)})();
// Flavour picker on the dashboard
const hues=['#ff3d8b','#ffa514','#18b879','#4b6bff'];
$$('.can').forEach((c,i)=>{c.style.setProperty('--c',hues[i%4]);c.onclick=()=>{color=hues[i%4];$$('.can').forEach(x=>x.classList.toggle('on',x===c));$('#category').value=c.dataset.name;document.body.dataset.word=c.dataset.name;if(calm)draw()}});
$('.can.on')?.click();
// Quiz player
const form=$('#quiz');
if(form){
  const qs=$$('.q'),pal=$$('.pal button');let n=0,left=+form.dataset.left;
  const paint=()=>{qs.forEach((q,i)=>q.hidden=i!==n);let done=0;qs.forEach((q,i)=>{const a=[...q.querySelectorAll('input')].some(x=>x.type==='radio'?x.checked:x.value.trim());done+=a;pal[i].classList.toggle('done',a);pal[i].classList.toggle('now',i===n)});$('progress').value=100*done/qs.length};
  const go=i=>{n=Math.max(0,Math.min(qs.length-1,i));slosh=45;paint()};
  pal.forEach((b,i)=>b.onclick=()=>go(i));$('#prev').onclick=()=>go(n-1);$('#next').onclick=()=>go(n+1);$('#flag').onclick=()=>pal[n].classList.toggle('flag');
  form.oninput=paint;form.onkeydown=e=>{if(e.key==='Enter'&&e.target.type==='text')e.preventDefault()};
  form.onsubmit=e=>{if(!confirm('Lock in your answers?'))e.preventDefault()};
  if(left>=0){const end=Date.now()+left*1000,tick=()=>{const s=Math.max(0,Math.ceil((end-Date.now())/1000));$('#time').textContent=s+'s';if(!s){clearInterval(id);form.submit()}},id=setInterval(tick,250);tick()}else $('#time').textContent='Practice';
  paint();
}
