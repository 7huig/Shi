function move(d,i,value){
 const prev=rows[i-1],next=rows[i],original=next.a
 if(value===original)return
 const oldDay=d.date
 prev.b=next.a=value;d.date=day(value);update(d)
 toast(d,'已调整时间',()=>{prev.b=next.a=original;d.date=oldDay;update(d)})
}
const clampGrip=(i,v)=>Math.max(rows[i-1].a+1,Math.min(rows[i].b-1,v))
function gripEvents(d){
 let start
 d.el.addEventListener('touchstart',e=>{
  start=e.target.closest('.shade,.handle,button')?null:e.touches[0]
 },{passive:true})
 d.el.addEventListener('touchend',e=>{
  if(!start||d.view==='groups')return
  const dx=e.changedTouches[0].clientX-start.clientX
  if(Math.abs(dx)>68&&Math.abs(dx)>1.6*Math.abs(e.changedTouches[0].clientY-start.clientY))render(d,dx<0?'stats':'log')
  start=null
 })
 d.el.addEventListener('keydown',e=>{
  const i=Number(e.target.dataset.grip)
  if(!i||!['ArrowUp','ArrowDown'].includes(e.key))return
  e.preventDefault();move(d,i,clampGrip(i,rows[i].a+(e.key==='ArrowDown'?1:-1)))
 })
 d.el.addEventListener('pointerdown',e=>{
  const target=e.target.closest('.handle')
  if(!target||!e.isPrimary)return
  const i=+target.dataset.grip,from=e.clientY,initial=rows[i].a,scroller=$('.view',d.el),scroll=scroller.scrollTop
  let value=initial,tip,scrolling=false
  const show=()=>{
   const delta=day(value)-day(initial)
   tip.innerHTML=(delta>0?'次日 ':delta<0?'前一日 ':'')+clock(value)+'<br>'+fmt(value-rows[i-1].a)+'　·　'+fmt(rows[i].b-value)
  }
  const timer=setTimeout(()=>{
   tip=document.createElement('div');tip.className='floating'
   tip.style.top=Math.max(60,Math.min(d.el.clientHeight-150,from-d.el.getBoundingClientRect().top-77))+'px'
   d.el.appendChild(tip);show()
  },460)
  target.setPointerCapture(e.pointerId)
  target.onpointermove=m=>{
   const dy=m.clientY-from
   if(!tip&&Math.abs(dy)>6){scrolling=true;clearTimeout(timer)}
   if(scrolling)scroller.scrollTop=scroll-dy
   if(!tip)return
   value=clampGrip(i,initial+Math.round(dy/4));show()
  }
  target.onlostpointercapture=target.onpointerup=target.onpointercancel=m=>{
   clearTimeout(timer);tip?.remove()
   target.onpointermove=target.onpointerup=target.onlostpointercapture=target.onpointercancel=null
   if(tip&&m.type==='pointerup')move(d,i,value)
  }
 })
}
function command(d,act){
 const [a,v]=act.split(':')
 const field=q=>$(q,d.el)
 switch(a){
 case 'cancelEstimate':pending=null;return update(d)
 case 'close':return render(d)
 case 'calendar':return sheet(d,'选择日期',calendar(d).replace('class=calendar','class=calendar style="margin:0"'))
 case 'date':d.date=+v;return render(d,d.view==='stats'?'stats':'log')
 case 'more':return sheet(d,'更多',pad('<div class=menu>'+[['groups','tree','分类管理'],['plan:20','plan','分类计划'],['arrival','sun','每日到账'],['night','moon','跨天拖动示例']].map(([k,i,t])=>btn(k,icon(i)+'<b class=grow>'+t+'</b>'+icon('next'),'row')).join('')+'</div>'))
 case 'arrival':render(d,'log');return playArrival(d.el)
 case 'night':d.date=-1;render(d,'log');return toast(d,'长按 23:50 向下拖动，试试跨过零点')
 case 'log':case 'groups':case 'stats':return render(d,a)
 case 'icons':return icons(d,v||'20')
 case 'plan':return plan(d,v||'20')
 case 'detail':return detail(d,v)
 case 'fold':if(d.open.has(v))d.open.delete(v);else d.open.add(v);return render(d)
 case 'shape':d.edit.key=v;if(v==='inherit')d.edit.tone=null;return iconGrid(d)
 case 'color':d.edit.tone=+v;return iconGrid(d)
 case 'recommend':d.edit.key=({'睡眠':'moon','午休':'sun','小憩':'flower','文学':'book','自然科学':'leaf','历史':'book','随笔':'pen','写作':'pen','会议':'chat','家务':'home','课业':'pen','散步':'walk','阅读':'book'})[d.edit.title]||resolve(d.edit.parent,'key')||'book'
  if(d.edit.key==='none')d.edit.key='leaf'
  return iconGrid(d)
 case 'applyIcon':cats[d.edit.id]={...d.edit};update(d,'groups');return toast(d,'已保存')
 case 'toggle':d.plan[v]=!d.plan[v];return planFields(d)
 case 'limit':d.plan.limit=!!+v;return planFields(d)
 case 'unit':d.plan.unit=+v;return planFields(d)
 case 'fill':if(v==='goal')d.plan.n=d.history[1];else Object.assign(d.plan,{step:d.history[3],unit:1440});return planFields(d)
 case 'applyPlan':{
  const {goal,n,interval,step,unit,id}=d.plan
  if(goal&&(!Number.isInteger(+n)||n<1||n>1440))return toast(d,'每日时长请填 1–1440 分钟')
  if(interval&&(!Number.isInteger(step*unit)||step*unit<5||step*unit>10080))return toast(d,'间隔应为 5 分钟至 7 天')
  plans[id]={...d.plan};render(d);return toast(d,'已保存')
 }
 case 'search':sheet(d,'搜索备注','<input type=text placeholder="输入关键词" style="width:100%;background:white"><div class="menu pad results"></div>')
  field('input').focus();return results(d,'')
 case 'finish':case 'record':return record(d,null,!!pending)
 case 'separate':return record(d)
 case 'row':return record(d,rows.find(r=>r.uid===+v))
 case 'gap':{const [start,end]=v.split(',').map(Number);return record(d,{id:'1',a:start,b:end,note:''})}
 case 'cat':{
  d.rec.id=v
  const old=[...field('.picker').querySelectorAll('.options')].map(c=>c.scrollTop)
  field('.picker').innerHTML=cascade(v)
  field('.picker').querySelectorAll('.options').forEach((item,i)=>{if(i<v.length)item.scrollTop=old[i]})
  readTimes(d);return
 }
 case 'estimate':
  if(pending)return record(d,null,true)
  d.rec.note=field('.entry input').value
  return sheet(d,'预计用时',pad('<div class=row>'+badge(d.rec.id)+path(d.rec.id)+'</div><div class=chips>'+[15,30,60].map(n=>btn('minutes:'+n,n+' 分钟')).join('')+'</div>'+line('预计用时','<input type=number min=1 max=1440 value=30> 分钟')+'<p class=hint>预览会模拟经过 42 分钟。点时间轴上的预估，查看实际差值。</p>'),btn('close','取消','quiet')+btn('begin','开始','primary'))
 case 'minutes':field('input').value=v;return
 case 'begin':{
  const n=+field('input').value
  if(!Number.isInteger(n)||n<1||n>1440)return toast(d,'请输入 1 到 1440 分钟')
  pending={id:d.rec.id,n,note:d.rec.note};d.date=0;return update(d,'log')
 }
 case 'save':{
  const {a,b}=readTimes(d)
  if(!(b>a))return toast(d,'结束时间需要晚于开始时间')
  const {id,uid,finish}=d.rec
  if(rows.some(r=>r.uid!==uid&&r.b>a&&r.a<b))return toast(d,'示例中时间重叠，请调整后保存')
  const saved=rows.slice(),old=pending
  rows=rows.filter(r=>r.uid!==uid)
  rows.push({uid:uid??chrono++,id,a,b,note:field('.entry input').value});rows.sort((a,b)=>a.a-b.a)
  if(finish&&pending===d.rec.estimate&&pending?.id===id)pending=null
  d.date=day(a);update(d,'log');field('.view').scrollTop=field('.view').scrollHeight
  return toast(d,'已保存',()=>{rows=saved;pending=old;update(d)})
 }
 }
}
function results(d,text){
 $('.results',d.el).innerHTML=rows.filter(r=>r.note.includes(text)&&r.note).map(r=>btn('row:'+r.uid,badge(r.id)+esc(r.note),'row')).join('')||'没有匹配的备注'
}
function setup(d){
 gripEvents(d)
 d.el.addEventListener('click',e=>{
  if(e.target.matches('.shade'))return render(d)
  const action=e.target.closest('[data-action]')?.dataset.action
  if(action)command(d,action)
 })
 d.el.addEventListener('input',e=>{
  if($('.fields',d.el)&&e.target.name)d.plan[e.target.name]=e.target.value
  else if($('.duration',d.el))readTimes(d)
  else if($('.results',d.el))results(d,e.target.value)
 })
}
function init(){
 for(const b of $('#modes').children)b.classList.toggle('chosen',b=== $('#modes').firstChild)
 cancelAnimation?.();sample();$('main').innerHTML=''
 devices=['log','log','stats'].map(view=>{
  const el=document.createElement('article');el.className='phone';$('main').append(el)
  const d={el,view,date:0,open:new Set(['2'])};render(d);setup(d);return d
 })
 pending={id:'200',note:'读到第二章',n:30};record(devices[1],null,true)
 // The middle panel opens on an example in progress. The first starts with an empty draft.
 pending=null

}
function audioLabel(){
 $('#audio').innerHTML=icon(soundEnabled?'volume':'mute')
 $('#audio').ariaLabel=soundEnabled?'关闭音效':'开启音效'
}
$('#audio').onclick=()=>{soundEnabled=!soundEnabled;if(!soundEnabled)cancelAnimation?.();audioLabel()}
$('#play').innerHTML=icon('play')+'播放每日到账'
$('#play').onclick=()=>command(devices[0],'arrival')
$('#reset').onclick=init
const modes=[['log','时间轴'],['record','三级记录'],['groups','分类管理'],['icons:20','分类图标'],['plan:20','分类计划'],['stats','统计'],['night','跨天拖动']]
$('#modes').innerHTML=modes.map(([k,t])=>btn(k,t)).join('')
$('#modes').onclick=e=>{
 const b=e.target.closest('button')
 if(!b)return
 cancelAnimation?.()
 for(const t of $('#modes').children)t.classList.toggle('chosen',b===t)
 const d=devices[0];d.date=0;render(d,'log');command(d,b.dataset.action)
}
window.addEventListener('keydown',e=>{
 if(e.key==='Escape'){if(cancelAnimation)cancelAnimation();else devices.forEach(d=>{if($('.shade',d.el))render(d)})}
})
audioLabel();init()
