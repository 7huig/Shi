const palette=['#526ebb','#b46c3c','#34856f','#8668ad','#b65370','#2f7f9c','#525f7a','#916629']


const cats={}
function branch(parent,entries){
 entries.forEach(([name,key,color,children],i)=>{
  const id=parent+i
  cats[id]={id,name,parent,key:key||'inherit',color}
  if(children)branch(id,children)
 })
}
branch('',[
 ['工作','brief',0,[['设计','pen',null,[['界面设计'],['原型制作'],['动效设计']]],['会议','chat'],['开发','screen'],['整理','list']]],
 ['日常','home',1,[['早餐','cup'],['午餐','bowl'],['晚餐','bowl'],['家务'],['购物','bag']]],
 ['学习','book',2,[['阅读',null,null,[['文学'],['传记'],['设计理论']]],['课程','screen'],['笔记','pen']]],
 ['出行','train',3,[['通勤'],['旅行','map']]],
 ['运动','walk',4,[['散步'],['跑步'],['拉伸','flower']]],
 ['休闲','note',5,[['音乐'],['摄影','camera'],['电影','film']]],
 ['休息','moon',6,[['睡眠'],['午休','sun']]]
])
const childrenOf=id=>Object.values(cats).filter(c=>c.parent===id).sort((a,b)=>a.id.localeCompare(b.id))
const categoryPath=id=>Array.from(id,(_,i)=>cats[id.slice(0,i+1)].name).join(' / ')
function findIcon(id,prop='key'){
 for(;id;id=cats[id].parent){
  const v=cats[id][prop]
  if(v!=null&&v!=='inherit')return v
 }
 return prop==='key'?'none':0
}
const hue=id=>palette[findIcon(id,'color')]
const badge=(id,key=findIcon(id),c=hue(id))=>key==='none'?'':`<span class="badge" style="--tone:${c}">${icon(key)}</span>`
const pad=n=>String(n).padStart(2,'0')
const clock=n=>pad(Math.floor(((n%1440)+1440)%1440/60))+':'+pad(((n%60)+60)%60)
const dayOf=t=>Math.floor(t/1440)
const dateObj=i=>new Date(2026,11,16+i)
const weekday=i=>'日一二三四五六'[dateObj(i).getDay()]
const dateLabel=i=>(dateObj(i).getMonth()+1)+'月'+dateObj(i).getDate()+'日'
const dayName=i=>i===0?'今天':i===-1?'昨天':dateLabel(i)
const fmt=n=>n>=60?Math.floor(n/60)+' 小时'+(n%60?' '+n%60+' 分':''):n+' 分钟'
const sum=(items,fn)=>items.reduce((s,r)=>s+fn(r),0)
const intervalText=n=>n>=1440?(n/1440).toFixed(1).replace(/\.0$/,'')+' 天':fmt(n)
// Opted-in examples so the reminder placement is visible on first open.
const data=[],plans={'20':{goal:true,n:60,interval:false},'40':{goal:false,interval:true,step:90,unit:1}}
let serial=1,pending=null,now=12*60+40
function insert(a,b,id,note=''){data.push({a,b,id,note,uid:serial++})}
for(let i=-27;i<0;i++){
 const off=1440*i,work=![0,6].includes(dateObj(i).getDay())
 insert(off+440,off+465,'10')
 if(work){
  insert(off+465,off+495,'30')
  insert(off+495,off+580+(i%5)*10,'000')
  insert(off+600,off+650,'01')
 }else insert(off+540,off+610,'51')
 if(i%3)insert(off+660,off+700+(i%4)*5,'200')
 insert(off+720,off+760,'11')
 if(work)insert(off+820,off+940+(i%3)*20,'02')
 if(i%2)insert(off+1080,off+1110,'40')
 insert(off+1150,off+1200,'50')
}
insert(435,465,'10','咖啡和一片吐司')
insert(465,500,'30')
insert(500,605,'000','音乐播放器 · 交互稿')
insert(625,670,'200','《看不见的城市》')
insert(670,700,'40')
insert(700,740,'11')
const todayItems=i=>data.filter(r=>r.a<(i+1)*1440&&r.b>i*1440)
function segment(r,lo,hi){return Math.max(0,Math.min(r.b,hi)-Math.max(r.a,lo))}
function summarize(id,lo,hi){
 const records=data.filter(r=>r.id.startsWith(id)&&segment(r,lo,hi)>0)
 return {records,total:sum(records,r=>segment(r,lo,hi))}
}
function historyOf(id){
 const days=Array.from({length:28},(_,i)=>summarize(id,(i-27)*1440,(i-26)*1440).total).filter(Boolean)
 const items=data.filter(r=>r.a>=-27*1440&&r.id.startsWith(id))
 return {days:days.length,count:items.length,avg:days.length?Math.round(sum(days,n=>n)/days.length):0,
  gap:items.length>1?Math.round((items.at(-1).a-items[0].a)/(items.length-1)):0}
}
const root=document.getElementById('shi-material')
const devices=[]
const screen=(d,html,view)=>{
 d.disconnect?.();d.disconnect=null
 d.stop?.()
 d.el.innerHTML=html;d.el.dataset.view=view
 d.view=view
 for(const b of d.el.querySelectorAll('button[data-go]'))if(!b.ariaLabel&&!b.textContent)b.ariaLabel='打开'
}
function refreshOthers(d){
 for(const o of devices){
  if(o===d||o.stop)continue
  if(o.view==='home')home(o)
  if(o.view==='stats')stats(o)
 }
}
function say(d,text,undo){
 const n=document.createElement('div')
 d.el.querySelector('.message')?.remove()
 n.className='message light';n.role='status';n.textContent=text
 if(undo){
  const u=document.createElement('button')
  u.textContent='撤销';u.onclick=()=>{undo();refreshOthers(d);n.remove()};n.append(u)
 }
 d.el.append(n);setTimeout(()=>n.remove(),4400)
}
const menuRow=(act,key,title,right='')=>btn(act,icon(key)+'<b>'+title+'</b>'+tiny(right)+icon('next'),'item')
function heading(title,action='home',right=''){
 return row(tool(action,'back','返回')+'<h2>'+title+'</h2>'+(right||'<span class="tool"></span>'),'heading')
}
function bottom(active){
 const tabs=[['home','log','记录'],['stats','stats','统计'],['plans','plan','计划']]
 return '<nav>'+tabs.map(([a,k,l])=>btn(a,icon(k)+l,active===a?'current':'')).join('')+btn('new',icon('add'),'new','记录这段时间')+'</nav>'
}
function reminder(){
 const estimate=pending?btn('new',icon('time')+'<b>'+cats[pending.id].name+'</b>预估 '+fmt(pending.n)+icon('next'),'hint'):''
 const goals=[],tasks=[]
 for(const [id,p] of Object.entries(plans)){
  const card=text=>btn('cue:'+id,icon('bell')+'<b>'+cats[id].name+'</b><span>'+text+'</span>','hint')
  if(p.goal){
   const left=p.n-summarize(id,0,1440).total
   goals.push(card(p.limit?(left>=0?'还可用 '+fmt(left):'超出 '+fmt(-left)):(left>0?'还差 '+fmt(left):'已达计划')))
  }
  if(p.interval){
   const last=data.filter(r=>r.id.startsWith(id)).at(-1)
   const left=last?last.b+p.step-now:0
   if(left>0)tasks.push(card(fmt(left)+'后提醒'))
   else tasks.unshift(card('已到提醒时间'))
  }
 }
 const strip=items=>items.length?'<div class="cueStrip">'+items.join('')+'</div>':''
 return estimate+strip(goals)+strip(tasks)
}
function dayFlow(j){
 const base=j*1440
 let html='',last=base
 const items=todayItems(j)
 for(const r of items){
  const {a,b,id,note,uid}=r
  if(a>last&&last>base){
   html+='<div class="block gap"><time>'+clock(last)+'</time><i></i>'+btn('gap:'+last+','+a,'','emptyline','记录空档 '+clock(last)+' 至 '+clock(a))+'</div>'
  }
  const prev=data[data.indexOf(r)-1],grip=prev&&prev.b===a&&a>=base
  const label=clock(Math.max(a,base))
  const time=grip?`<button class="grip" data-grip="${uid}" aria-label="长按或按上下键调整 ${label}">${label}</button>`:'<time>'+label+'</time>'
  const n=segment(r,base,base+1440)
  const info=a<base?'从昨天 '+clock(a)+' 开始':b>base+1440?'至次日 '+clock(b):note
  html+=`<div class="block${grip?' joined':''}" style="--length:${Math.min(54,n*.47)}px;--swatch:var(--c${findIcon(id,'color')});--text:var(--t${findIcon(id,'color')})">${time}<i></i>${btn('edit:'+uid,badge(id)+'<span class="desc"><b>'+cats[id].name+'</b>'+(info?tiny(esc(info)):'')+'</span><span class="cost">'+fmt(n)+'</span>','entry')}</div>`
  last=Math.min(b,base+1440)
 }
 if(items.length&&(j!==0||last!==now))html+='<div class="block end"><time>'+clock(last)+'</time><i></i></div>'
 else if(!items.length)html='<div class="blank">'+icon('log')+'这一天还没有记录'+btn('new','记录这段时间','plain')+'</div>'
 if(j===0){
  if(last<now&&items.length)html+='<div class="block gap tail">'+btn('gap:'+last+','+now,'','emptyline','记录空档 '+clock(last)+' 至 '+clock(now))+'</div>'
  if(last<=now)html+='<div class="block now"><time>'+clock(now)+'</time><i></i><span>现在</span></div>'
 }
 return '<section data-day="'+j+'">'+btn('dates:'+j,headerDay(j)+'　'+dateLabel(j)+icon('down'),'seam')+'<div class="flow">'+html+'</div></section>'
}
const headerDay=j=>j>=-1?dayName(j):'周'+weekday(j)
const dateTitle=j=>'<b>'+headerDay(j)+'</b>'+tiny(dateLabel(j))+icon('down')
function home(d){
 d.date=Math.min(0,Math.max(-27,d.date))
 const top=row(brand+btn('dates',dateTitle(d.date),'month','选择日期')+
 '<div>'+tool('search','search','搜索记录')+tool('more','more','更多')+'</div>','top logTop')
 const days=Array.from({length:28},(_,i)=>i-27)
 const feed=days.map(dayFlow).join('')
 const hints=reminder()
 const strip=hints?'<div class="cues">'+hints+'</div>':''
 screen(d,top+strip+'<div class="scroll page timeline">'+feed+'</div>'+btn('date:0',icon('down')+'回到今天','returnToday')+bottom('home'),'home')
 const scroll=d.el.querySelector('.timeline'),sections=[...scroll.children]
 const back=d.el.querySelector('.returnToday'),month=d.el.querySelector('.month')
 const sync=()=>{
  if(!scroll.clientHeight)return
  const atEnd=scroll.scrollHeight-scroll.clientHeight-scroll.scrollTop<2
  const current=atEnd?0:+sections.findLast(s=>s.offsetTop<=Math.max(0,scroll.scrollTop)+2).dataset.day
  if(current!==d.date){
   d.date=current
   month.innerHTML=dateTitle(current)
  }
  back.hidden=atEnd
 }
 const position=()=>{
  scroll.scrollTop=d.date===0?scroll.scrollHeight:scroll.querySelector('[data-day="'+d.date+'"]').offsetTop
  sync()
 }
 position()
 scroll.onscroll=sync
 let height=scroll.clientHeight
 const resize=new ResizeObserver(()=>{
  if(height===scroll.clientHeight)return
  height=scroll.clientHeight
  if(height)position()
 })
 resize.observe(scroll)
 d.disconnect=()=>resize.disconnect()
}
function menu(d){
 screen(d,heading('更多')+'<div class="scroll inset">'+
  menuRow('year','archive','年度报告','2026')+menuRow('arrival','dial','每日到账','重播')+
  menuRow('sound',d.audio?'volume':'mute','到账音效',d.audio?'开':'关')+
  menuRow('theme','moon','外观',getComputedStyle(d.el).getPropertyValue('--resolved').trim()==='dark'?'深色':'浅色')+'</div>','more')
}
