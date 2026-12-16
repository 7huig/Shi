const byId=uid=>data.find(r=>r.uid===+uid)
function change(d,update,message){
 const old=data.slice(),draft=pending,original=d.date
 update()
 data.sort((a,b)=>a.a-b.a)
 home(d);refreshOthers(d)
 say(d,message,()=>{data.splice(0,data.length,...old);pending=draft;d.date=original;home(d)})
}
function startRecord(d,id='200',useDraft=false){
 const current=useDraft?pending:null
 const until=d.date*1440+(now%1440)
 const prev=todayItems(d.date).filter(r=>r.b<=until).at(-1)
 const a=current?current.a:Math.max(prev?.b??until-30,until-90)
 edit(d,{a:!current&&a===until?a-1:a,b:current?now:until,id:current?.id||id,note:current?.note||'',estimate:current})
}
function theme(d){
 const dark=getComputedStyle(d.el).getPropertyValue('--resolved').trim()==='dark'
 const next=dark?'light':'dark'
 devices.forEach(o=>{o.el.style.colorScheme=next;o.el.style.setProperty('--resolved',next);if(o.view==='more')menu(o)})
}
function go(d,action){
 const [a,v]=action.split(':'),field=s=>d.el.querySelector(s)
 const r=d.draft,p=d.plan,s=d.symbol
 const control=d.view==='search'?d.searchState:d
 const refresh=()=>control===d?stats(d):search(d)
 switch(a){
 case 'home':return home(d)
 case 'stats':return stats(d)
 case 'chart':d.showBars=!d.showBars;return stats(d)
 case 'slice':return selectSlice(d,v)
 case 'heat':{
  const heat=field('.heat'),cell=field('[data-go="heat:'+v+'"]')
  heat.querySelector('.marked')?.classList.remove('marked')
  cell.classList.add('marked')
  const label=heat.previousElementSibling.querySelector('small')
  label.setAttribute('aria-live','polite')
  label.textContent=cell.ariaLabel
  return
 }
 case 'dayStats':d.date=+v;d.mode='day';return stats(d)
 case 'period':movePeriod(control,+v);return refresh()
 case 'statToday':control.date=0;control.custom=[0,0];return refresh()
 case 'allTime':control.mode=null;return refresh()
 case 'mode':if(v==='custom')return customDates(d,control)
  control.mode=v;control.date=0;control.showBars=false;return refresh()
 case 'applyRange':{
  control.custom=d.pair;control.date=d.pair[1];control.mode='custom'
  d.picking=null;return refresh()
 }
 case 'detail':return details(d,v)
 case 'detailPlan':return plan(d,v,'detail:'+v)
 case 'plan':return plan(d,v||'20')
 case 'more':return menu(d)
 case 'theme':return theme(d)
 case 'arrival':if(d.view!=='home'||d.date!==0){d.date=0;home(d)}return arrival(d)
 case 'sound':d.audio=!d.audio;return menu(d)
 case 'year':case 'page':return year(d,Number(v||0))
 case 'search':d.searchState={value:'',mode:null,custom:[-6,0],date:0};return search(d)
 case 'clockDate':d.picking=v;return dates(d,dayOf(r[v]))
 case 'dates':d.picking=null;return dates(d,v===undefined?Math.max(-27,d.date):+v)
 case 'month':return dates(d,d.selectedDate,+v)
 case 'cancelDate':d.picking=null;field('.picker')?.remove();field('.month')?.focus();return
 case 'date':{
  if(field('.picker')&&d.picking==='range'){
   d.pair=d.pair.length===2?[+v]:[d.pair[0],+v].sort((a,b)=>a-b)
   return dates(d,+v)
  }
  if(field('.picker')&&d.view==='edit'){
   const k=d.picking
   r[k]=+v*1440+(r[k]%1440+1440)%1440
   d.picking=null;return edit(d,r)
  }
  if(d.view!=='home'){d.date=+v;return home(d)}
  const feed=field('.timeline')
  field('.picker')?.remove()
  feed.scrollTop=+v===0?feed.scrollHeight:field('[data-day="'+v+'"]').offsetTop
  feed.onscroll()
  field('.month').focus({preventScroll:true})
  return
 }
 case 'edit':return edit(d,{...byId(v)})
 case 'new':if(d.view==='home')d.date=0;return startRecord(d,'200',true)
 case 'separate':return startRecord(d)
 case 'cue':d.date=0;return startRecord(d,v)
 case 'gap':{
  const [a,b]=v.split(',').map(Number)
  return edit(d,{a,b,id:'200',note:'',gap:true})
 }
 case 'cat':{
  r.id=v
  const scroll=[...d.el.querySelectorAll('.opts')].map(e=>e.scrollTop)
  field('.pick').innerHTML=picker(v)
  d.el.querySelectorAll('.opts').forEach((e,i)=>{if(i<v.length)e.scrollTop=scroll[i]})
  field('.diff').textContent=diff(r);return
 }
 case 'remove':if(!byId(r.uid))return say(d,'这条记录已经移除');return change(d,()=>data.splice(data.indexOf(byId(r.uid)),1),'已删除记录')
 case 'save':{
  if(r.uid&&!byId(r.uid))return say(d,'记录已更新，请重新打开')
  if(!field('[name=a]').value||!field('[name=b]').value||r.b<=r.a)return say(d,'请检查起止时间')
  if(data.some(t=>t.uid!==r.uid&&r.a<t.b&&t.a<r.b))return say(d,'示例中已有记录占用这段时间')
  return change(d,()=>{
   if(r.uid)data.splice(data.indexOf(byId(r.uid)),1)
   insert(r.a,r.b,r.id,r.note)
   if(r.estimate&&pending===r.estimate&&r.id===pending.id)pending=null
   d.date=dayOf(r.a)
  },'已保存')
 }
 case 'estimate':return estimate(d)
 case 'resume':return edit(d,r)
 case 'minutes':field('input').value=v;return
 case 'begin':{
  const n=field('input').valueAsNumber
  if(!(Number.isInteger(n)&&n>0&&n<=1440))return say(d,'请填写 1 至 1440 分钟')
  pending={n,id:r.id,note:r.note,a:now};now+=42;d.date=dayOf(now)
  home(d);refreshOthers(d);return
 }
 case 'plans':return groups(d)
 case 'foldAll':{
  const branches=Object.keys(cats).filter(id=>childrenOf(id).length)
  d.open=new Set(branches.every(id=>d.open.has(id))?[]:branches)
  return groups(d)
 }
 case 'addGroup':d.symbol={id:String.fromCharCode(0xe000+Object.keys(cats).length),name:'新分类',parent:'',color:2,key:'book'};return iconEditor(d,d.symbol.id)
 case 'fold':if(d.open.has(v))d.open.delete(v);else d.open.add(v);return groups(d)
 case 'icon':d.symbol={...cats[v]};return iconEditor(d,v)
 case 'shape':s.key=v;if(v==='inherit')s.color=null;return iconEditor(d,s.id)
 case 'tone':s.color=+v;return iconEditor(d,s.id)
 case 'applyIcon':{
  s.name=field('[name=categoryName]').value.trim().replaceAll('<','＜').replaceAll('>','＞').replaceAll('"','＂')
  if(!s.name)return say(d,'请输入分类名称')
  cats[s.id]={...s};groups(d);refreshOthers(d);return say(d,'已保存')
 }
 case 'toggle':p[v]=!p[v];break
 case 'limit':p.limit=+v;break
 case 'fill':{
  const {avg,gap}=historyOf(p.id)
  if(v==='n')p.n=avg
  else{p.unit=gap%1440===0?1440:gap%60===0?60:1;p.step=gap/p.unit}
  break
 }
 case 'applyPlan':{
  if(p.goal&&(!Number.isInteger(p.n)||p.n<1||p.n>1440))return say(d,'每日时长请填 1 至 1440 分钟')
  const minutes=p.step*p.unit
  if(p.interval&&(!Number.isInteger(minutes)||minutes<5||minutes>10080))return say(d,'间隔应为 5 分钟至 7 天')
  plans[p.id]={goal:p.goal,n:p.n,interval:p.interval,step:minutes,unit:p.unit,limit:p.limit}
  d.date=0;home(d);refreshOthers(d);return say(d,'计划已保存')
 }
 default:return
 }
 field('.planFields').innerHTML=historyBox(p.id,p)
}
function pair(uid){
 const i=data.indexOf(byId(uid))
 const l=data[i-1],r=data[i]
 return l&&l.b===r.a?{l,r,i}:null
}
const clamp=(p,n)=>Math.max(p.l.a+1,Math.min(n,p.r.b-1))
function adjust(d,p,n){
 if(n===p.r.a||data[p.i-1]!==p.l||data[p.i]!==p.r)return
 change(d,()=>{
  data.splice(p.i-1,2,{...p.l,b:n},{...p.r,a:n});d.date=dayOf(n)
 },'已调整时间')
}
function bind(d){
 const el=d.el
 rangeEvents(d)
 el.addEventListener('pointerdown',e=>{
  if(d.view!=='edit'||!e.isPrimary||e.target.closest('.scale,input,button,.picker'))return
  const origin=e.clientX-el.getBoundingClientRect().left
  const release=m=>{
   if(m.pointerId!==e.pointerId||d.view!=='edit')return
   const dx=m.clientX-e.clientX,dy=m.clientY-e.clientY
   if((dx>0||origin>el.clientWidth-36)&&Math.abs(dx)>=Math.min(el.clientWidth/4,96)&&Math.abs(dx)>2*Math.abs(dy))home(d)
  }
  el.addEventListener('pointerup',release,{once:true})
 })
 el.addEventListener('click',e=>{
  const btn=e.target.closest('[data-go]')
  if(!btn)return
  go(d,btn.dataset.go)
 })
 el.addEventListener('input',e=>{
  const {name,value,valueAsNumber}=e.target,r=d.draft
  if(name==='categoryName')d.symbol.name=value
  else if(name==='query')search(d,value)
  else if(d.view==='edit'){
   if(name==='note')r.note=value
   if((name==='a'||name==='b')&&value){
    r[name]=dayOf(r[name])*1440+Math.floor(valueAsNumber/60000)
    el.querySelector('.length').textContent=r.b>r.a?fmt(r.b-r.a):''
    el.querySelector('.diff').textContent=diff(r)
    el.querySelector('.scale').innerHTML=ruler(r)
   }
  }else if(d.view==='plan')d.plan[name]=+value
 })
 el.addEventListener('keydown',e=>{
  if(e.key==='Escape'){if(d.stop)d.stop();else if(el.querySelector('.picker'))go(d,'cancelDate');else home(d);return}
  if(e.target.matches('.donut circle')&&['Enter',' '].includes(e.key)){
   e.preventDefault();go(d,e.target.dataset.go);return
  }
  const uid=e.target.dataset.grip
  if(!uid||!['ArrowUp','ArrowDown'].includes(e.key))return
  const p=pair(uid);if(!p)return
  e.preventDefault();adjust(d,p,clamp(p,p.r.a+(e.key==='ArrowUp'?-1:1)))
  el.querySelector('[data-grip="'+uid+'"]')?.focus()
 })
 el.addEventListener('pointerdown',e=>{
  const b=e.target.closest('.grip')
  if(!b||!e.isPrimary||e.button!==0)return
  const p=pair(b.dataset.grip)
  if(!p)return
  let tip,n=p.r.a,scrolling=false
  const container=el.querySelector('.page'),start=container.scrollTop
  function show(){
   tip.innerHTML=clock(n)+'<br>'+fmt(n-p.l.a)+'　·　'+fmt(p.r.b-n)
  }
  const timer=setTimeout(()=>{
   if(!b.isConnected)return
   tip=document.createElement('div');tip.className='floating'
   tip.style.top=Math.max(26,e.clientY-el.getBoundingClientRect().top-84)+'px'
   el.append(tip);show()
  },440)
  b.setPointerCapture(e.pointerId)
  b.onpointermove=m=>{
   const dy=m.clientY-e.clientY
   if(!tip&&Math.abs(dy)>6){clearTimeout(timer);scrolling=true}
   if(scrolling)container.scrollTop=start-dy
   if(tip){n=clamp(p,p.r.a+Math.round(dy/3));show()}
  }
  b.onlostpointercapture=b.onpointerup=b.onpointercancel=m=>{
   clearTimeout(timer);tip?.remove()
   b.onpointerup=b.onpointercancel=b.onpointermove=b.onlostpointercapture=null
   if(tip&&m.type==='pointerup')adjust(d,p,n)
  }
 })
}
root.querySelectorAll('.shitime').forEach((el,idx)=>{
 const d={idx,el,date:0,mode:idx===2?'week':'day',custom:[-6,0],open:new Set(Object.keys(cats)),audio:false}
 devices.push(d);bind(d);go(d,el.dataset.start)
})
root.parentElement.querySelectorAll('[data-demo]').forEach(b=>b.onclick=()=>{
 const d=devices[0]
 if(b.dataset.demo!=='theme'){d.stop?.();d.date=0}
 if(b.dataset.demo==='arrival')home(d)
 go(d,b.dataset.demo)
})
