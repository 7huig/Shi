const brand=`<svg class="brand" role="img" aria-label="时" viewBox="0 0 100 100">
 <path d="M20 25H66C85 25 85 50 66 50H34C15 50 15 75 34 75H48" stroke-linecap="round" stroke="currentColor" stroke-width="14" fill="none"/>
 <circle cx="75" cy="75" r="10.5" fill="#f49c4f"/>
</svg>`
function sound(){
 try{
  const ctx=new AudioContext()
  function tone(time,f,v){
   const osc=ctx.createOscillator(),gain=ctx.createGain(),t=ctx.currentTime+time
   osc.frequency.value=f;osc.connect(gain);gain.connect(ctx.destination)
   gain.gain.setValueAtTime(.0001,t);gain.gain.exponentialRampToValueAtTime(v,t+.013)
   gain.gain.exponentialRampToValueAtTime(.0001,t+.74);osc.start(t);osc.stop(t+.75)
  }
  for(const [i,n] of [293.66,440,587.33,880].entries())tone(.19+i*.169,n,.085-i*.012)
  return ()=>ctx.close()
 }catch{return ()=>{}}
}
function arrival(d){
 d.stop?.()
 const layer=document.createElement('button')
 layer.className='welcome';layer.ariaLabel='跳过每日到账'
 layer.innerHTML='<span class="wdate">'+dateLabel(0)+'　星期'+weekday(0)+'</span><span class="sunburst"><img src="../../app/src/main/res/drawable-nodpi/shi_jade.webp" alt="时"></span><b>今天的 24 小时已到账</b><small>轻触跳过</small>'
 d.el.append(layer)
 const stop=d.audio?sound():null
 const reduced=matchMedia('(prefers-reduced-motion: reduce)').matches
 const face=layer.querySelector('.sunburst'),target=d.el.querySelector('nav .new')
 const rect=face.getBoundingClientRect(),to=target.getBoundingClientRect()
 const dx=to.x+to.width/2-rect.x-rect.width/2,dy=to.y+to.height/2-rect.y-rect.height/2
 const fade=(el,at,ms)=>el.animate([{opacity:1},{opacity:0}],{duration:ms,delay:at,fill:'forwards'})
 if(!reduced){
  face.animate([{transform:'perspective(560px) rotateY(-62deg) rotate(-17deg) scale(.7)',opacity:0},{transform:'scale(1.035) rotate(2deg)',opacity:1,offset:.74},{transform:'none'}],{duration:650,easing:'cubic-bezier(.2,0,.35,1)'})
  const config={duration:600,delay:3260,easing:'cubic-bezier(.42,0,.18,1)',fill:'forwards'}
  face.animate([{transform:'none'},{transform:'translate('+dx+'px,'+dy+'px) scale('+(to.width/rect.width)+')'}],config)
  layer.animate([{backgroundColor:'var(--base)'},{backgroundColor:'transparent'}],{...config,duration:525})
  layer.querySelectorAll('b,small,.wdate').forEach(el=>fade(el,3160,250))
  fade(face,3830,170)
 }else fade(layer,3600,300)
 const timer=setTimeout(()=>d.stop?.(),4000)
 d.stop=()=>{clearTimeout(timer);stop?.();layer.remove();d.stop=null}
 layer.onclick=d.stop
}
