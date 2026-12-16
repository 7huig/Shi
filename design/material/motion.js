function rangeEvents(d){
 const el=d.el
 function update(key,v){
  const r=d.draft,day=dayOf(r[key])*1440
  r[key]=Math.max(day,key==='b'?r.a+1:-Infinity,Math.min(day+1439,key==='a'?r.b-1:Math.max(r.b,now),Math.round(v)))
  el.querySelector('[name="'+key+'"]').value=clock(r[key])
  el.querySelector('.length').textContent=fmt(r.b-r.a)
  el.querySelector('.diff').textContent=diff(r)
 }
 el.addEventListener('keydown',e=>{
  const k=e.target.dataset.handle
  if(!k||!['ArrowLeft','ArrowDown','ArrowUp','ArrowRight'].includes(e.key))return
  e.preventDefault();update(k,d.draft[k]+(['ArrowLeft','ArrowDown'].includes(e.key)?-1:1))
  el.querySelector('.scale').innerHTML=ruler(d.draft)
  el.querySelector('[data-handle='+k+']').focus()
 })
 el.addEventListener('pointerdown',e=>{
  const knob=e.target.closest('[data-handle]'),r=d.draft
  if(!knob||!e.isPrimary||e.button!==0)return
  const k=knob.dataset.handle,start=r[k]
  const bar=knob.parentElement,range=bar.parentElement,span=+range.dataset.span
  const lo=Number(range.dataset.lo)
  knob.setPointerCapture(e.pointerId)
  range.classList.add('moving')
  knob.onpointermove=m=>{
   const v=start+Math.round((m.clientX-e.clientX)*span/range.clientWidth)
   update(k,Math.min(lo+span,Math.max(lo,v)))
   bar.style.left=100*(r.a-lo)/span+'%'
   bar.style.width=100*(r.b-r.a)/span+'%'
  }
  knob.onlostpointercapture=knob.onpointercancel=knob.onpointerup=m=>{
   knob.onpointermove=knob.onlostpointercapture=knob.onpointercancel=knob.onpointerup=null
   if(m.type==='pointercancel')update(k,start)
   if(range.isConnected)range.parentElement.innerHTML=ruler(r)
  }
 })
}
