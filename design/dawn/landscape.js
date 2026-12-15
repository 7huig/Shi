// Draw the lake once, then animate the jade, reflection and ripple layers.
function lake(ctx,height=208){
 const g=ctx,pi=Math.PI
 let seed=19
 const rand=()=>((seed=seed*16807%2147483647)/2147483647)
 const ramp=(r,...colors)=>{colors.forEach((c,i)=>r.addColorStop(i/(colors.length-1),c));return r}
 const round=(x,y,r,color)=>{g.beginPath();g.arc(x,y,r,0,pi*2);g.fillStyle=color;g.fill()}
 const rect=(x,y,w,h,color)=>{g.fillStyle=color;g.fillRect(x,y,w,h)}
 const wide=height>300,sunX=wide?270:268,sunY=height*(wide?.52:.43),shore=height*.72
 rect(0,0,380,height,ramp(g.createLinearGradient(0,0,0,height),'#0e4c4a','#49897a','#bad4b8','#e9efda'))
 round(sunX,sunY,180,ramp(g.createRadialGradient(sunX,sunY,0,sunX,sunY,180),'#ffe7ae','#fce5a64d','#fce5a600'))
 round(sunX,sunY,wide?0:18,'#fff9de')
 for(let i=0;i<75;i++)rect(136+rand()*243,rand()*sunY,rand()*1.35,.75,'#fff6ca9c')
 function ridge(a,b,n,phase,clr){
  const points=[]
  for(let x=0;x<=380;x+=2){
   const u=x/380
   const h=height*(a+(b-a)*u)+n*(Math.sin(x/58+phase)+.4*Math.sin(x/23+phase*2)+.23*Math.cos(x/10)+rand()*.12)
   points.push([x,h])
  }
  g.beginPath();g.moveTo(0,height)
  points.forEach(([x,y])=>g.lineTo(x,y));g.lineTo(380,height)
  g.fillStyle=clr;g.fill()
  return points
 }
 ridge(.44,.64,11,1.1,'#36756944')
 ridge(.70,.52,12,2.7,'#416f6444')
 ridge(.51,.83,10,-.2,'#225752a6')
 ridge(.94,.54,7,1.9,'#346a5f88')
 rect(0,shore,380,height-shore,ramp(g.createLinearGradient(0,shore,0,height),'#d8e3cb','#78ad9d','#cee2d7'))
 for(let i=0;i<310;i++){
  let x=rand()*380,y=shore+rand()*(height-shore)
  rect(x,y,1+rand()*20,.3+rand()*.6,Math.abs(x-sunX)<24+rand()*10?'#fffbdfbe':'#fffdf240')
 }
 function pine(x,y,h,col){
  rect(x,y-h,1,h,col)
  g.beginPath();g.moveTo(x,y-h*1.17)
  for(let j=1;j<=6;j++){
   const w=j*h*.039
   for(const sign of [-1,1]){
    g.moveTo(x,y-h*1.12+h*j*.12);g.lineTo(x+w*sign,y-h*.93+h*j*.125)
    g.lineTo(x,y-h+h*j*.13);g.closePath()
   }
  }
  g.fillStyle=col;g.fill()
 }
 for(let i=0;i<2;i++){
  let list=ridge(.64+i*.12,1.26,6,i*4,i?'#103f3c':'#195450')
  for(const [x,y] of list){
   if(x<198-i*39)pine(x,y+3,(6+rand()*31)*(1-x/240),i?'#103f3c':'#195450')
  }
 }
 if(wide){
  const haze=ramp(g.createRadialGradient(190,525,21,190,525,216),'#f0f7deee','#e7f6dba0','#e6f1da00')
  round(190,525,216,haze)
 }
 for(let i=0;i<22000;i++){
  rect(rand()*380,rand()*height,.9,.65,rand()<.5?'#ffffff10':'#002b290a')
 }
 if(!wide){
  g.strokeStyle='#184b46aa';g.lineWidth=1.05
  for(const [x,y,r] of [[210,77,6],[224,68,4],[204,65,3]]){
   g.beginPath();g.moveTo(x-r,y-2);g.quadraticCurveTo(x-2,y-2,x,y+1)
   g.quadraticCurveTo(x+2,y-2,x+r,y-3);g.stroke()
  }
 }
}
function landscape(height){
 const a=document.createElement('canvas')
 a.width=760;a.height=height*2
 const g=a.getContext('2d');g.scale(2,2);lake(g,height)
 return a
}
const mountains=landscape(208).toDataURL(),background=landscape(810)
function arrivalFrame(g,t,w,h){
 const pi=Math.PI,lim=x=>Math.min(1,Math.max(0,x)),phase=(a,b)=>lim((t-a)/(b-a)),ease=x=>1-(1-x)**3
 const bounce=phase(.64,.95),stop=phase(1.65,2.15),exit=stop*stop*(3-2*stop),fall=phase(.02,.64)
 const opacity=1-exit
 const scale=Math.min(w/380,h/765),dx=(w/scale-380)/2,dy=(h/scale-810)/2
 const fill=col=>{g.fillStyle=col;g.fill()}
 const round=(x,y,r,col)=>{g.beginPath();g.arc(x,y,r,0,pi*2);fill(col)}
 const ramp=(l,...colors)=>{colors.forEach((col,i)=>l.addColorStop(i/(colors.length-1),col));return l}
 const grad=(...stops)=>ramp(g.createLinearGradient(-71,-82,64,77),...stops)
 const type=(s,x,y,font,color)=>{g.font=font;g.fillStyle=color;g.textBaseline='middle';g.textAlign='center';g.fillText(s,x,y)}
 const ring=(x,y,rx,ry,color,lw)=>{g.beginPath();g.ellipse(x,y,rx,ry,0,0,pi*2);g.lineWidth=lw;g.strokeStyle=color;g.stroke()}
 g.clearRect(0,0,w,h);g.save()
 g.globalAlpha=opacity;g.drawImage(background,0,0,w,h)
 g.scale(scale,scale);g.translate(dx,dy)
 g.globalAlpha=opacity*phase(.45,.76)
 type('十 二 月 十 六 日',190,106,'14px Microsoft YaHei','#f4ffef')
 type('+24',163,507,'600 58px Arial','#123f39')
 type('小时',250,514,'bold 21px Microsoft YaHei','#123f39')
 type('新的一天，已到账。',190,562,'16px Microsoft YaHei','#123f39')
 for(let i=0;i<3;i++){
  const r=phase(.64+i*.12,1.35+i*.12)
  g.globalAlpha=Math.sin(pi*r)*opacity
  ring(190,416,37+151*ease(r),7+20*ease(r),'#fffde3',1.7-r)
 }
 g.globalAlpha=fall*opacity
 const shadow=ramp(g.createRadialGradient(190,415,0,190,415,94),'#164c4188','#104c3e00')
 g.save();g.translate(190,415);g.scale(1,.14);g.translate(-190,-415);round(190,415,94,shadow);g.restore()
 const angle=(1-phase(0,.95))**1.55*2.94*pi+exit*pi*2
 const y=309-354*(1-fall*fall)-24*4*bounce*(1-bounce)
 g.globalAlpha=1
 g.translate(190+(139+dx)*exit-49*Math.sin(pi*exit),y+(759+dy-y)*exit-57*Math.sin(pi*exit))
 const k=(.72+.28*ease(fall))*(1-.74*exit)
 g.scale(k,k);g.rotate(-.12*Math.sin(angle))
 const co=Math.abs(Math.cos(angle))+.003,thickness=Math.sin(angle)*13
 const edge=grad('#dbf5e6','#83b9a7','#fffcf0','#81baa8','#477d72')
 for(let i=0;i<=12;i++){g.beginPath();g.ellipse(thickness*(.5-i/12),0,94*co,94,0,0,2*pi);fill(edge)}
 g.translate(-thickness/2,0);g.scale(co,1)
 round(0,0,94,grad('#fafff8','#b6ded2','#fffce7','#77aa9c','#e0fff1'))
 round(0,0,89,grad('#81b9a8','#cdf1df','#efffea','#a2d0be','#528477'))
 round(0,0,86,grad('#effdf3','#abd6c7','#dcf0d8','#b0d9c8','#e6f7e4'))
 ring(0,0,85,85,'#f8fff5',1.3)
 for(let i=0;i<24;i++){
  const q=ease(phase(.46+i*.018,.72+i*.018))
  g.save();g.rotate(i*pi/12);g.translate(0,-76-30*(1-q));g.globalAlpha=q
  g.fillStyle=i%6?'#3d766a':'#194c44';g.fillRect(i%6?-1:-1.6,-3,i%6?2:3.2,i%6?8:14)
  g.restore()
 }
 ring(0,0,59,59,'#749e9280',1)
 ring(0,1,59,59,'#ffffff9c',1)
 type('時',0,3,'bold 74px SimSun,serif','#f7fff4')
 type('時',0,1,'bold 74px SimSun,serif','#32695b')
 g.beginPath();g.arc(0,0,91,0,2*pi);g.clip()
 const shine=phase(.86,1.66)*290-145
 g.fillStyle=ramp(g.createLinearGradient(shine-52,-25,shine+52,25),'#ffffff00','#ffffff61','#ffffff00')
 g.fillRect(-94,-94,188,188);g.restore()
}
let soundEnabled=true,audioContext,cancelAnimation
function chime(){
 if(!soundEnabled||!window.AudioContext)return ()=>{}
 const a=audioContext??=new AudioContext()
 a.resume()
 const master=a.createGain();master.gain.value=.46;master.connect(a.destination)
 const hit=(start,freq,len,peak)=>{
  const osc=a.createOscillator(),amp=a.createGain(),t=a.currentTime+start
  osc.frequency.value=freq;osc.connect(amp);amp.connect(master)
  amp.gain.setValueAtTime(.00001,t);amp.gain.exponentialRampToValueAtTime(peak,t+.004)
  amp.gain.exponentialRampToValueAtTime(.00001,t+len)
  osc.start(t);osc.stop(t+len+.01)
 }
 for(let j=0;j<4;j++)hit(.1+.122*j,1550+j*82,.062,.025)
 for(const [offset,freq,strength] of [[.64,880,.23],[.81,1320,.13],[1.12,1760,.055]]){
  hit(offset,freq,.95,strength);hit(offset,freq*2.32,.47,strength*.31);hit(offset,freq*.5,.4,strength*.38)
 }
 return ()=>{master.gain.setTargetAtTime(0,a.currentTime,.014)}
}
function playArrival(el){
 cancelAnimation?.()
 const cv=document.createElement('canvas');cv.className='arrival';el.appendChild(cv)
 const ctx=cv.getContext('2d'),begin=performance.now(),muting=chime()
 const w=cv.width=el.clientWidth*2,h=cv.height=el.clientHeight*2
 const reduced=matchMedia('(prefers-reduced-motion: reduce)').matches
 let id
 cancelAnimation=()=>{cancelAnimationFrame(id);muting();cv.remove();cancelAnimation=null}
 cv.onclick=cancelAnimation
 function draw(now){
  let t=(now-begin)/1000
  if(t>=2.15)return cancelAnimation()
  if(!cv.isConnected)return cancelAnimation()
  arrivalFrame(ctx,reduced?1.52:t,w,h)
  id=requestAnimationFrame(draw)
 }
 draw(begin)
}
