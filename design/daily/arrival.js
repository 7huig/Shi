// 390 × 844 logical pixels. Time in seconds, shared by preview and video export.
const canvas=document.querySelector('canvas'),c=canvas.getContext('2d')
const W=390,H=844, pi=Math.PI, tau=pi*2, ink='#193f39'
const clamp=v=>Math.min(1,Math.max(0,v)),p=(t,a,b)=>clamp((t-a)/(b-a))
const ease=v=>1-(1-v)**3,smooth=v=>v*v*(3-2*v),mix=(a,b,q)=>a+(b-a)*q
function layer(x,y,s,opacity,draw,rot=0){
 if(s<=0||opacity<=0)return
 c.save(); c.translate(x,y);c.scale(s,s);c.rotate(rot);c.globalAlpha*=opacity; draw(); c.restore()
}
function stops(g,a){a.forEach((v,i)=>g.addColorStop(i/(a.length-1),v));return g}
function grad(x,y,r,b,...a){return stops(c.createLinearGradient(x,y,r,b),a)}
function fill(v){c.fillStyle=v;c.fill()}
function line(v,d=1){c.strokeStyle=v;c.lineWidth=d;c.stroke()}
function rect(x,y,w,h,r,v){c.beginPath();c.roundRect(x,y,w,h,r);fill(v)}
function dot(x,y,r,v){c.beginPath();c.arc(x,y,r,0,tau);fill(v)}
function ring(x,y,r,v,w=1){c.beginPath();c.arc(x,y,r,0,tau);line(v,w)}
function glow(x,y,r,v){dot(x,y,r,stops(c.createRadialGradient(x,y,0,x,y,r),[v,v.slice(0,7)+'00']))}
function label(s,x,y,size,v,weight=500,font='Arial, Microsoft YaHei',align='center'){
 c.font=weight+' '+size+'px '+font;c.fillStyle=v;c.textAlign=align;c.textBaseline='middle';c.fillText(s,x,y)
}
function stroke(x,y,a,b,v,w=1){c.beginPath();c.moveTo(x,y);c.lineTo(a,b);line(v,w)}
function shadow(color,blur,dy){c.shadowColor=color;c.shadowBlur=blur*canvas.width/W;c.shadowOffsetY=dy*canvas.width/W}
function star(x,y,r,v){layer(x,y,r,1,()=>{c.beginPath();c.moveTo(0,-1);for(let j=0;j<4;j++){c.quadraticCurveTo(.04,-.04,.74,0);c.rotate(pi/2)}fill(v)})}
function landscape(t,day){
 const up=smooth(p(t,0,1.25))
 rect(0,0,W,H,0,day?grad(0,0,0,844,'#657d9e','#f3c9b1','#fff0cd','#fff6e9'):grad(0,0,0,844,'#073735','#22685e','#9ec6ac','#e7eed5'))
 if(day)layer(0,0,1,1-up,()=>rect(0,0,W,H,0,grad(0,0,0,844,'#172943','#526281','#c49495')))
 glow(265,day?460-170*up:440,365,day?'#ffeda7ea':'#fff1a7a6')
 glow(85,160,300,day?'#ffe3ca72':'#93e9da52')
 for(let i=0;i<4;i++){
  c.beginPath();c.moveTo(0,H)
  for(let x=0;x<=W;x+=2){
   let u=x+8*t*(i+1)
   c.lineTo(x,615+i*58+34*Math.sin(u/107+i*5)+13*Math.cos(u/61+i*3)+4*Math.sin(u/23+i))
  }
  c.lineTo(W,H);c.closePath();fill(grad(0,586+i*55,0,819+i*45,day?'#aa708128':'#17594c40','#ffffff08'))
 }
 for(let i=0;i<47;i++){
  const x=(i*223.75)%390,y=(i*111.82+900-14*t*(1+i%3))%900,r=.3+Math.sin(i*7+t*2)**4
  if(i%8===0)star(x,y,3*r,'#fff8d9cc');else dot(x,y,r*.73,'#fffcef95')
 }
}
function brand(t,day){
 layer(195,111,1,smooth(day?p(t,0,.32):p(t,.81,1.08)),()=>{
  label('時',0,0,30,day?'#3b3741':'#fff',600,'STSong, SimSun')
  stroke(-43,0,-24,0,'#fff9');stroke(24,0,43,0,'#fff9')
  label('12 月 15 日   ·   星期二',0,40,13,day?'#3b3741':'#fffe',500)
 })
}
function face(t,angle){
 const fx=72*Math.sin(t*3.4+angle)
 const metal=grad(-86,-96,87,92,'#fffcdd','#ffc264','#fff4bd','#aa581b','#ffd276','#fff5b1','#c16a18')
 dot(0,0,101,metal)
 dot(0,0,96,grad(0,-96,0,96,'#a35317','#fff4a8'))
 dot(0,0,93,grad(-65,-92,85,90,'#ffc564','#fff0ad','#ef9e3a','#ffde87','#f39832'))
 glow(fx,-42,96,'#ffffdfac')
 ring(0,0,89,'#fff1a3',1.4)
 for(let i=0;i<72;i++){
  c.save();c.rotate(i*tau/72)
  const h=i%6===0?10:i%3===0?6:2
  stroke(.6,-83,.6,-83+h,'#fff9bc',i%6?1:3.2)
  stroke(-.4,-84,-.4,-84+h,'#ae6217',i%6?.75:2.8)
  c.restore()
 }
 ring(0,0,68,'#bc721c',1.5);ring(0,1,67,'#fff9b3',1.6)
 const glyph=(y,v)=>label('時',0,y,88,v,900,'STSong, SimSun')
 glyph(3.3,'#9c520f');glyph(-1.5,'#fffcd5')
 glyph(0,grad(-28,-42,42,42,'#ffeda2','#e89224','#ffea93','#fff8c1','#eda63a'))
 c.save();c.clip()
 c.globalCompositeOperation='screen'
 rect(-106,-106,212,212,0,grad(fx-135,-30,fx+70,40,'#ffffff00','#ffffff00','#fff5c77c','#ffffff00','#ffffff00'))
 c.restore()
}
function coin(t,x,y,size,angle){
 layer(x,y,size,1,()=>{
  let ax=Math.abs(Math.cos(angle)),side=14*Math.sin(angle)
  if(ax<.005)ax=.005
  c.beginPath()
  for(let j=-1;j<=1;j+=2){c.ellipse(j*Math.abs(side)/2,0,101*ax,101,0,j==1?-pi/2:pi/2,j==1?pi/2:pi*1.5)}
  c.closePath();fill(grad(0,-101,0,101,'#ffed99','#a24f13','#f4b545','#fffdc6','#a34f0c','#f5b348'))
  for(let i=-48;i<=48;i++){
   const h=Math.sin(i*pi/100)*101,edge=Math.cos(i*pi/100)*101*ax*Math.sign(side)
   stroke(edge-side/2,h,edge+side/2,h,'#7942107d',.7)
  }
  c.translate(-side/2,0);c.scale(ax,1);face(t,angle)
 },-.09*Math.sin(angle*.6))
}
function gold(t,exit){
 const land=.87,fall=p(t,.24,land),bounce=p(t,land,1.24)
 const y=331-280*(1-fall*fall)-4*32*bounce*(1-bounce)
 const angle=(1-p(t,.02,1.18))**1.36*3.7*pi+.14*Math.sin((t-1.18)*20)*p(t,1.18,1.22)*(1-p(t,1.22,1.55))
 const come=ease(p(t,0,.35))
 layer(195,445,1,come*(1-exit),()=>{
  c.save();c.scale(1,.14);glow(0,0,110,'#14372a84');c.restore()
  for(let i=0;i<3;i++){
   const r=p(t,land+i*.115,1.84+i*.115)
   layer(0,0,1,Math.sin(pi*r)**.6,()=>{c.scale(1,.20);ring(0,0,40+168*ease(r),'#ffffce',3-r*2)})
  }
 })
 for(let i=0;i<23;i++){
  const r=p(t,land,1.41+(i%5)*.14),a=i*2.4
  star(195+(135+i%3*22)*Math.cos(a)*ease(r),422+Math.sin(a)*90*ease(r)-105*4*r*(1-r),Math.sin(pi*r)*(i%4+2),'#fff7c5')
 }
 coin(t,195+136*exit-32*Math.sin(exit*pi),mix(y,761,exit)-82*Math.sin(pi*exit),(.7+.3*come)*(1-.75*exit),angle+pi*exit*2)
 layer(195,539+16*(1-ease(p(t,.85,1.19))),1,p(t,.85,1.12)*(1-exit),()=>{
   label('+24',-31,0,65,'#19483e',700);label('小时',66,8,24,ink,700)
   label('今天的时间，已到账',0,62,18,ink,600)
 })
 const shine=Math.sin(pi*p(t,1.24,1.89))
 star(259,257,14*shine,'#fffef2')
}
function ticket(){
 c.beginPath();c.roundRect(-147,-191,294,382,30)
 for(let i of [-1,1]){c.moveTo(i*147+10,69);c.arc(i*147,69,10,0,tau)}
}
function card(t,exit){
 const show=ease(p(t,.08,.63)),r=smooth(p(t,.34,1.39))
 layer(195,395+55*(1-show)-222*exit,.86+.14*show-.26*exit,show*(1-exit),()=>{
  c.save();shadow('#5b293432',24,13);c.beginPath();c.rect(-147,-191,294,382);c.clip()
  ticket();c.clip('evenodd');rect(-147,-191,294,382,0,grad(0,-191,0,191,'#ffffff','#fffbf4','#fff4e5'));c.restore()
  c.save();c.beginPath();c.rect(-147,-191,294,382);c.clip();ticket();c.clip('evenodd')
  glow(14,-25,143,'#ffe095a2')
  for(let j=0;j<24;j++){
   let k=ease(clamp(r*24-j)),a=j*tau/24
   c.save();c.translate(0,-60);c.rotate(a)
   rect(-2,-99,4,9+5*k,2,k===0?'#e4dfd7':grad(0,-99,0,-85,'#e48543','#f1b559'))
   c.restore()
  }
  c.save();c.beginPath();c.rect(-80,-137,160,64);c.clip()
  glow(0,-73,69,'#ffce67')
  dot(0,-71+42*(1-r),33,grad(0,-105,0,-66,'#ffb533','#ff9455'))
  c.restore()
  stroke(-56,-73,56,-73,'#ed9450',1.5)
  label('今 日 到 账',0,-46,14,'#846251',600)
  label(String(Math.floor(24*r)).padStart(2,'0')+':00:00',0,-16,30,'#3e3028',700)
  if(r===1)star(69,-111,8*Math.sin(pi*p(t,1.39,2.16)),'#ed9f36')
  c.setLineDash([5,5]);stroke(-138,69,138,69,'#b0978170');c.setLineDash([])
  label('新的一天，请自由支配',0,110,17,'#5d3929',600)
  let x=-78
  for(let n=0;n<63;n++){let w=1+(n*13)%3;rect(x,143,w*.8,17,0,'#ba997e');x+=w+.5}
  const f=mix(-290,240,p(t,1.28,2.05))
  rect(-147,-191,294,382,0,grad(f-65,0,f+62,40,'#ffffff00','#ffffff66','#ffffff00'))
  c.restore()
 },-.06*(1-show))
}
function home(t,k){
 layer(0,0,1,k,()=>{
   rect(0,0,W,H,0,grad(0,0,0,287,'#155047','#579383','#f3f5f1'))
   label('今天',24,79,35,'white',700,undefined,'left');label('12 月 15 日  ·  星期二',24,119,14,'#fff',400,undefined,'left')
   for(let x of [292,348]){dot(x,95,22,'#ffffff30');ring(x,95,22,'#ffffff77')}
   ring(290,93,7,'white',2);stroke(295,98,301,104,'white',2);label('···',348,94,23,'white',700)
   rect(0,158,390,770,31,'#f4f6f4')
   label('今日记录',25,196,14,'#70807a',500,undefined,'left')
   label('7 小时 30 分',25,235,30,ink,700,undefined,'left');label('共 3 笔',318,237,14,'#62766c')
   rect(24,270,342,9,5,'#e1e8e4');rect(24,270,99,9,5,'#94a4cd');rect(124,270,9,9,4,'#dfa364')
   ;['阅读','运动'].forEach((s,i)=>{
    let x=20+i*179;rect(x,307,170,82,20,i?'#f5e8d8':'#dceee7')
    label(s,x+16,331,14,ink,600,undefined,'left');label(i?'还差 30 分':'还差 18 分',x+16,361,19,ink,700,undefined,'left')
   })
   label('时间轴',24,433,19,ink,700,undefined,'left')
   ;['睡眠','早餐','阅读'].forEach((s,i)=>{
    let y=464+i*84,v=['#7388bd','#c27d42','#39816b'][i]
    shadow('#214a3810',8,3);rect(22,y,346,72,18,'white');shadow('transparent',0,0)
    rect(36,y+15,42,42,13,v+'20');dot(57,y+36,7,v)
    label(s,92,y+26,16,ink,600,undefined,'left');label(['00:00 – 06:30','06:30 – 06:48','06:48 – 07:30'][i],92,y+50,12,'#70847f',400,undefined,'left')
    c.setLineDash([3,3]);stroke(245,y+4,245,y+68,'#d5deda');c.setLineDash([])
    label(['6 小时 30 分','18 分钟','42 分钟'][i],305,y+36,16,ink,700)
   })
   rect(21,733,236,58,29,'white');rect(27,739,110,46,23,'#e5f2eb')
   label('時記',82,762,18,ink,700);label('時計',193,762,18,'#76837d')
   dot(331,761,30,ink);label('+',331,761,34,'white')
   rect(132,826,126,4,2,ink)
 })
}
function frame(t,mode){
 c.setTransform(canvas.width/W,0,0,canvas.height/H,0,0)
 const day=mode==='ac',exit=smooth(p(t,2.40,3.02))
 landscape(t,day);brand(t,day)
 if(day){card(t,exit);home(t,exit)}
 else {home(t,exit);if(exit<1)gold(t,exit)}
}
