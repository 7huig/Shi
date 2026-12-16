const offsetDay=(year,month,day)=>Math.round((Date.UTC(year,month,day)-Date.UTC(2026,11,16))/86400000)
function period(d){
 const date=dateObj(d.date),y=date.getFullYear(),m=date.getMonth()
 const monday=d.date-(date.getDay()+6)%7
 const range={
  day:[d.date,d.date+1],week:[monday,monday+7],
  month:[offsetDay(y,m,1),offsetDay(y,m+1,1)],
  year:[offsetDay(y,0,1),offsetDay(y+1,0,1)],
  custom:[d.custom[0],d.custom[1]+1]
 }
 return range[d.mode].map(j=>j*1440)
}
function movePeriod(d,step){
 const [a,b]=period(d).map(n=>n/1440)
 const next=step>0?b:a-1
 if(next>0)return
 if(d.mode==='custom'){
  d.custom=d.custom.map(n=>n+step*(b-a))
  d.date=Math.min(0,d.custom[1])
 }else d.date=next
}
function customDates(d,control){
 d.picking='range'
 d.pair=control.custom.map(n=>Math.max(-27,Math.min(0,n)))
 dates(d,d.pair[1])
}
function periodUI(d){
 const [lo,hi]=d.mode?period(d):[-Infinity,Infinity],from=lo/1440,to=hi/1440-1,date=dateObj(from)
 const stamp=i=>(dateObj(i).getFullYear()!==2026?dateObj(i).getFullYear()+'年':'')+dateLabel(i)
 const label=d.mode&&(({day:from===0||from===-1?dayName(from)+' · '+stamp(from):stamp(from)+'　周'+weekday(from),month:date.getFullYear()+' 年 '+(date.getMonth()+1)+' 月',year:date.getFullYear()+' 年'})[d.mode]||stamp(from)+' – '+stamp(to))
 const modes=Object.entries({day:'日',week:'周',month:'月',year:'年',custom:'自定义'}).map(([key,name])=>btn('mode:'+key,name,d.mode===key?'on':'')).join('')
 const title=d.mode?row(tool('period:-1','left','上一期')+(d.mode==='custom'?btn('mode:custom',label+icon('down')):'<span>'+label+'</span>')+(to<0?tool('period:1','next','下一期'):'<span class="tool"></span>'),'range'):''
 return {lo,hi,title,modes:'<div class="duo modes">'+modes+'</div>'}
}
function rings(list,total,lo,hi){
 const parts=[]
 function visit(items,start,depth){
  const radius=[73,92,107][depth],width=[19,14,11][depth]
  for(const {id,n} of items){
   const fraction=n/total,gap=fraction===1?0:Math.min(.009,fraction*.16)
   const rotation=360*(start+gap/2)-90
   parts.push(`<circle cx="120" cy="120" r="${radius}" pathLength="1"
    style="--arc:${hue(id)}" stroke-width="${width}" opacity="${[1,.79,.6][depth]}"
    transform="rotate(${rotation} 120 120)" stroke-dasharray="${fraction-gap} 1"
    data-go="slice:${id}" data-amount="${n}" tabindex="0" role="button"
    aria-label="${categoryPath(id)} ${fmt(n)}" aria-pressed="false"/>`)
   if(depth<2){
    const sub=childrenOf(id).map(c=>({id:c.id,n:summarize(c.id,lo,hi).total})).filter(c=>c.n)
    visit(sub,start,depth+1)
   }
   start+=fraction
  }
 }
 visit(list,0,0)
 return '<div class="donut" data-total="'+total+'"><svg viewBox="0 0 240 240" fill="none" aria-label="三级分类用时">'+parts.join('')+'</svg>'+
  btn('slice',caption(total),'total')+'</div>'
}
function caption(n,id){
 return tiny(id?cats[id].name:'用时合计')+'<b>'+Math.floor(n/60)+'<span>时</span>'+pad(n%60)+'<span>分</span></b>'
}
function selectSlice(d,id){
 const donut=d.el.querySelector('.donut')
 const selected=donut.dataset.selected===id?'':id||''
 donut.dataset.selected=selected
 const slice=donut.querySelector('[data-go="slice:'+selected+'"]')
 donut.querySelector('.total').innerHTML=caption(+(slice?.dataset.amount||donut.dataset.total),selected)
 for(const arc of donut.querySelectorAll('circle')){
  const key=arc.dataset.go.split(':')[1]
  arc.setAttribute('aria-pressed',arc===slice)
  arc.classList.toggle('faded',!!selected&&!key.startsWith(selected)&&!selected.startsWith(key))
 }
}
function bars(d,list){
 const days=Array.from({length:7},(_,i)=>{
  const j=period(d)[0]/1440+i,lo=j*1440
  const slices=list.map(({id})=>({id,n:summarize(id,lo,lo+1440).total})).filter(t=>t.n)
  return {slices,j,n:sum(slices,t=>t.n)}
 })
 const max=Math.max(...days.map(s=>s.n),1)
 return '<div class="bars">'+days.map(({slices,j,n},index)=>{
  const stack=slices.map(({id,n})=>'<i style="background:'+hue(id)+';flex:'+n+'"></i>').join('')
  return btn('dayStats:'+j,'<span class="column"><span style="height:'+100*n/max+'%;animation-delay:'+index*32+'ms">'+stack+'</span></span>'+tiny(weekday(j)),'',dateLabel(j)+' '+fmt(n))
 }).join('')+'</div>'
}
function stats(d){
 const {lo,hi,title,modes}=periodUI(d)
 const list=childrenOf('').map(({id})=>({id,n:summarize(id,lo,hi).total})).filter(c=>c.n).sort((a,b)=>b.n-a.n)
 const total=sum(list,c=>c.n)
 const top=row('<h2>用时统计</h2>'+btn('statToday','今天','plain','回到今天'),'top statsTop')+modes
 const items=list.map(({id,n})=>btn('detail:'+id,badge(id)+'<b>'+cats[id].name+'</b>'+tiny((n*100/total).toFixed(1)+'%')+'<strong>'+fmt(n)+'</strong>'+icon('next'),'stat')).join('')
 const showBars=d.mode==='week'&&d.showBars
 const mode=d.mode==='week'?tool('chart',showBars?'pie':'stats',showBars?'查看环形图':'查看每日柱形图'):''
 const plot=showBars?'<div class="sum">'+fmt(total)+'</div>'+bars(d,list):rings(list,total,lo,hi)
 const chart='<section class="plot">'+title+(total?mode+plot:'')+'</section>'
 screen(d,top+'<div class="scroll inset stats">'+chart+(total?'<h3>分类用时</h3><div class="rows">'+items+'</div>'+row('<h3>阅读热力图</h3>'+tiny('近四周'),'heatTitle')+heat('20'):'<div class="blank">这段时间还没有记录</div>')+'</div>'+bottom('stats'),'stats')
}
function heat(id){
 return '<div class="heat">'+Array.from({length:28},(_,k)=>{
  const j=k-27,n=summarize(id,j*1440,(j+1)*1440).total
  return btn('heat:'+j,'<span style="background:'+hue(id)+';opacity:'+(n?Math.min(1,.24+n/68):0)+'"></span>','',dateLabel(j)+' · '+fmt(n))
 }).join('')+'</div>'
}
function details(d,id){
 const [lo,hi]=period(d),{total,records}=summarize(id,lo,hi)
 const children=childrenOf(id).map(c=>{
  const t=summarize(c.id,lo,hi).total
  return t?btn('detail:'+c.id,badge(c.id)+'<b>'+c.name+'</b>'+tiny(fmt(t))+icon('next'),'item'):''
 }).join('')
 const list=records.map(r=>btn('edit:'+r.uid,badge(r.id)+'<span class="desc"><b>'+cats[r.id].name+'</b>'+tiny(dateLabel(dayOf(r.a))+'　'+clock(r.a)+' – '+clock(r.b))+'</span>'+fmt(segment(r,lo,hi)),'item')).join('')
 screen(d,heading(cats[id].name,cats[id].parent?'detail:'+cats[id].parent:'stats')+inset(
  '<h2>'+fmt(total)+'</h2>'+children+
  row('<h3>近四周</h3>'+tiny('每天用时'),'heatTitle')+heat(id)+'<div class="heatTitle"><h3>相关记录</h3></div>'+list)+actions('detailPlan:'+id,'分类计划'),'detail')
}

function year(d,k=0){
 const reads=data.filter(r=>r.id.startsWith('20')),minutes=sum(reads,r=>r.b-r.a)
 const last=reads.filter(r=>r.note).at(-1)
 const pages=[
  ['2026','这一年，翻过的书页','从你留给阅读的时间说起。'],
  [String(reads.length)+' 次','有时读一会儿，有时读很久','这一年，你读了 '+fmt(minutes)+'。'],
  [last?dateLabel(dayOf(last.a)):'明年',last?'那天，记下了这一句':'留给明年的自己',last?esc(last.note):'还有哪本书想读？']
 ]
 const [title,sub,line]=pages[k]
 const art=Array.from({length:13},(_,i)=>'<i style="--turn:'+((i-6)*(k===0?10:k===1?15:6))+'deg;--ix:'+i+'"></i>').join('')
 screen(d,heading('年度报告',k?'page:'+(k-1):'more',tool('home','close','关闭'))+
 '<div class="annual scroll"><div class="progress">'+pages.map((_,i)=>btn('page:'+i,'',k===i?'on':'','第'+(i+1)+'页')).join('')+'</div>'+
 '<div class="bookArt" aria-hidden="true">'+art+'</div><h1>'+title+'</h1><h2>'+sub+'</h2><p>'+line+'</p></div>'+
 actions(k<2?'page:'+(k+1):'home',k<2?'下一页':'回到记录'),'year')
}
