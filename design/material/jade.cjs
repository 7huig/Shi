// Offline asset for both renderers. Run from the project root with Node and ffmpeg.
const {mkdirSync}=require('node:fs')
const {execFileSync}=require('node:child_process')
const dir='app/src/main/res/drawable-nodpi'
mkdirSync(dir,{recursive:true})
const n=768,pixels=Buffer.alloc(n*n*4)
const {hypot,exp,sin,cos,atan2,max,min,abs,floor,PI,sqrt}=Math
const sat=x=>min(1,max(0,x))
const lerp=(x,y,t)=>x+(y-x)*t
const smooth=t=>t*t*(3-2*t)
const gauss=(x,w)=>exp(-(x*x)/(w*w))
let seed=81923
const noise=Float32Array.from({length:65536},()=>((seed=Math.imul(1664525,seed)+1013904223>>>0)/4294967296-.5))
const sample=(x,y)=>noise[(x&255)+((y&255)<<8)]
function field(x,y){
 const a=floor(x),b=floor(y),s=smooth(x-a),t=smooth(y-b)
 return lerp(lerp(sample(a,b),sample(a+1,b),s),lerp(sample(a,b+1),sample(a+1,b+1),s),t)
}
function mist(x,y){
 let value=0,gain=1
 for(let i=0;i<7;i++){
  value+=field(x,y)*gain
  const u=x*1.73+y*1.1
  y=y*1.73-x*1.1
  x=u;gain*=.55
 }
 return value
}
function segment(x,y,a,b,c,d){
 const u=c-a,v=d-b,t=sat(((x-a)*u+(y-b)*v)/(u*u+v*v))
 return hypot(x-a-t*u,y-b-t*v)
}
// Rounded, cut in relief. Coordinates correspond to the face of a 200-unit coin.
function glyph(x,y){
 const u=abs(x+29)-10,v=abs(y+1)-24
 const box=abs(min(max(u,v),0)+hypot(max(u,0),max(v,0))-6)
 const hook=y>34&&x>23?abs(hypot(x-23,y-34)-8):100
 return min(box,segment(x,y,-45,-1,-13,-1),
  segment(x,y,1,-18,48,-18),segment(x,y,31,-42,31,34),
  segment(x,y,23,42,15,42),hook,segment(x,y,5,0,12,11))-5.35
}
function relief(x,y){
 const r=hypot(x,y),a=atan2(y,x),d=glyph(x,y)
 const angle=a-Math.round(a*12/PI)*PI/12
 const major=Math.round(a*12/PI)%6===0
 const tick=hypot(r*sin(angle),max(abs(r*cos(angle)-82)-(major?3.4:1.75),0))-(major?1.75:1.08)
 const rim=2.8*gauss(r-94,4.4)+.86*gauss(r-89,1)-.9*gauss(r-88,1.3)+.52*gauss(r-74,.9)-.65*gauss(r-73,.85)
 return rim+2.2*smooth(sat((.55-d)/2.7))+.82*smooth(sat((.5-tick)/1.25))
}
const dark=[1,69,61],mid=[38,159,128],light=[195,247,210]
for(let i=0;i<n;i++)for(let j=0;j<n;j++){
 const x=((j+.5)/n-.5)*200,y=((i+.5)/n-.5)*200
 const r=hypot(x,y),a=atan2(y,x),k=(i*n+j)*4
 if(r>=100)continue
 const u=x/42,v=y/42,b=mist(u+1,v-9)
 const cloud=mist(u+3+b*.77,v-2+b*.36)
 const silk=mist(.32*u-.27*v+b*.25,1.08*u+1.8*v+cloud*.49)
 const depth=.50-.0025*(x+y)+.16*cloud+.14*b+.11*silk
 const haze=gauss(silk+.18,.047)*.038+gauss(cloud-.25,.13)*.028
 const bounce=gauss(r-66,21)*(.135+.11*cos(a-.5))
 const t=sat(depth+haze+bounce+.15*gauss(r-93,3.2)-.23*gauss(r-99.6,2.2))
 const d=glyph(x,y),cut=smooth(sat(-d/1.6))
 const dx=(relief(x+.28,y)-relief(x-.28,y))/.56,dy=(relief(x,y+.28)-relief(x,y-.28))/.56
 const norm=sqrt(dx*dx+dy*dy+1),l=(.57*dx+.72*dy+.4)/norm
 const spec=Math.pow(max(0,(.35*dx+.43*dy+.832)/norm),23)
 const shine=.26*gauss(hypot(x+41,y+62),36)+.35*gauss(r-95,1.5)*gauss(a+2.2,.65)
 const contact=.32*gauss(glyph(x-1.1,y-1.6),2.1)*(1-cut)
 const edge=gauss(r-99,.65)*.30
 for(let c=0;c<3;c++){
  const jade=t<.5?lerp(dark[c],mid[c],t*2):lerp(mid[c],light[c],2*t-1)
  const base=lerp(jade,[225,255,224][c],.82*cut)
  const a=base*(1-contact+.43*(l-.4))+(l-.4)*54+spec*129+shine*(255-base)-edge*125
  pixels[k+c]=Math.round(max(0,min(255,a)))
 }
 pixels[k+3]=Math.round(sat((100-r)*n/200)*255)
}
execFileSync('ffmpeg',['-loglevel','error','-y','-f','rawvideo','-pix_fmt','rgba','-s',n+'x'+n,'-i','pipe:0','-frames:v','1','-c:v','libwebp','-quality','94',dir+'/shi_jade.webp'],{input:pixels})
