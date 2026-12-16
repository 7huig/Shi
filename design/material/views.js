const inset=html=>'<div class="scroll inset">'+html+'</div>'
const actions=(a,t,l='')=>row(l+btn(a,t,'solid'),'actions')
const intro=(id,b=badge(id))=>row(b+'<h3>'+categoryPath(id)+'</h3>','left')
function picker(id){
 const cols=[0,1,2].map(i=>{
  const list=i>id.length?[]:childrenOf(id.slice(0,i))
  const opts=list.map(c=>btn('cat:'+c.id,(i===0?badge(c.id):'')+c.name,id.startsWith(c.id)?'active':'')).join('')
  return '<div>'+tiny(['一级','二级','三级'][i])+'<div class="opts">'+(opts||tiny('—'))+'</div></div>'
 }).join('')
 return row('<h3>分类</h3>'+tiny(categoryPath(id)),'subtitle')+'<div class="cols">'+cols+'</div>'
}
function ruler(r){
 if(r.b<=r.a)return ''
 const lo=Math.floor((r.a-35)/30)*30,hi=r.uid||r.gap?Math.max(r.b,Math.min(now,Math.ceil((r.b+35)/30)*30)):Math.max(now,r.b)
 const x=t=>100*(t-lo)/(hi-lo)
 const step=Math.max(5,5*Math.ceil((hi-lo)/240)),per=hi-lo<=120?30:60*Math.ceil((hi-lo)/300)
 let lines=''
 for(let i=lo;i<=hi;i+=step){
  const label=(i-lo)%per===0&&x(i)>7&&x(i)<(hi===now?82:93)
  lines+=`<i style="left:${x(i)}%;height:${(i-lo)%(step*3)?10:17}px"></i>${label?'<small style="left:'+x(i)+'%">'+clock(i)+'</small>':''}`
 }
 if(hi===now)lines+='<small style="right:-7px;transform:none">现在</small>'
 return `<div class="ruler" data-lo="${lo}" data-span="${hi-lo}">${lines}<div style="left:${x(r.a)}%;width:${x(r.b)-x(r.a)}%"><button class="knob" data-handle="a" aria-label="调整开始时间，可用上下键微调"></button><button class="knob" data-handle="b" aria-label="调整结束时间，可用上下键微调"></button></div></div>`
}
function diff(r){
 if(r.a>=r.b)return '结束时间需要晚于开始时间'
 if(!r.estimate||r.estimate.id!==r.id)return ''
 const x=r.b-r.a-r.estimate.n
 return '预估 '+fmt(r.estimate.n)+'　'+(!x?'与预估一致':(x>0?'多用 ':'少用 ')+fmt(Math.abs(x)))
}
function edit(d,r){
 d.draft=r
 const {id,a,b,note,uid}=r
 const left=uid?tool('remove','trash','删除记录'):r.estimate?btn('separate','另记一段','plain'):pending?'':btn('estimate',icon('time')+'预估用时','plain')
 const fields=['a','b'].map((k,i)=>{
  const word=i?'结束':'开始'
  return `<label>${btn('clockDate:'+k,word+'　'+dayName(dayOf(r[k]))+icon('down'),'dateField')}<input type="time" value="${clock(r[k])}" aria-label="${word}" name="${k}" required></label>`
 }).join(icon('arrow'))
 screen(d,heading(uid?'编辑记录':'记录这段时间','home')+
  inset('<div class="timePanel">'+row(fields,'timeFields')+row('<div class="length">'+(b>a?fmt(b-a):'')+'</div>','timeMeta')+'<div class="scale">'+ruler(r)+'</div><div class="diff">'+diff(r)+'</div></div>'+
  '<section class="pick">'+picker(id)+'</section><label class="memo">'+icon('pen')+'<input name="note" maxlength="120" value="'+esc(note)+'" placeholder="添加备注" aria-label="备注"></label>')+
  actions('save','保存',left),'edit')
}
function estimate(d){
 screen(d,heading('预估用时','resume')+inset('<div class="estimateCategory">'+intro(d.draft.id)+'</div>'+
  '<div class="number"><input name="estimate" type="number" aria-label="预估分钟数" min="1" max="1440" value="30"><small>分钟</small></div>'+
  '<div class="chips">'+[15,30,45,60].map(n=>btn('minutes:'+n,n+' 分')).join('')+'</div><p class="footnote">从现在开始。下次点加号时，可以核对实际用时。<br>预览会模拟经过 42 分钟。</p>')+actions('begin','开始'),'estimate')
}
function historyBox(id,p){
 const h=historyOf(id)
 const section=(key,label,body)=>'<section class="plan">'+btn('toggle:'+key,'<b>'+label+'</b><i class="switch '+(p[key]?'yes':'')+'"></i>','row',label+(p[key]?'已开启':'已关闭'))+(p[key]?body:'')+'</section>'
 const hint=(field,desc,v)=>'<div class="insight">'+tiny(desc)+'<div>'+v+'</div>'+(field?btn('fill:'+field,'填入'):'')+'</div>'
 const input=(k,v,max)=>'<input type="number" min="1" max="'+max+'" aria-label="'+(k==='n'?'每日时长':'间隔')+'" name="'+k+'" value="'+v+'">'
 const daily=(h.days?hint('n','近四周有 '+h.days+' 天记录','平均每天 '+fmt(h.avg)):tiny('近四周还没有相关记录'))+
  row('<div class="duo">'+btn('limit:0','至少',p.limit?'':'on')+btn('limit:1','至多',p.limit?'on':'')+'</div>'+input('n',p.n,1440)+'分钟','numbers')
 const interval=(h.gap?hint(h.gap>=5&&h.gap<=10080?'step':'','近四周记录了 '+h.count+' 次','平均每 '+intervalText(h.gap)+' 一次'):tiny('近四周记录两次后可查看平均间隔'))+
  row('每隔'+input('step',p.step,10080)+'<select name="unit" aria-label="间隔单位">'+[[1,'分钟'],[60,'小时'],[1440,'天']].map(([k,t])=>'<option value="'+k+'" '+(p.unit===k?'selected':'')+'>'+t+'⌄</option>').join('')+'</select>','numbers')
 return section('goal','每日时长',daily)+section('interval','间隔提醒',interval)
}
function plan(d,id,back='plans'){
 const saved=plans[id]||{}
 d.plan={id,back,goal:false,interval:false,n:30,limit:false,...saved,step:saved.step?saved.step/(saved.unit||1):1,unit:saved.unit||1440}
 screen(d,heading('分类计划',back)+inset(intro(id)+'<div class="planFields">'+historyBox(id,d.plan)+'</div>')+actions('applyPlan','保存计划'),'plan')
}
function groups(d){
 const list=parent=>childrenOf(parent).map(c=>{
  const sub=childrenOf(c.id),open=d.open.has(c.id),p=plans[c.id]
  const label=p?.goal?(p.limit?'至多 ':'至少 ')+fmt(p.n):p?.interval?'间隔提醒':'设置'
  return '<div class="tree" style="padding-left:'+((c.id.length-1)*14)+'px">'+
   btn('plan:'+c.id,badge(c.id)+'<b>'+c.name+'</b>'+tiny(label),'item')+
   (sub.length?tool('fold:'+c.id,open?'down':'next',open?'收起':'展开'):'')+
   tool('icon:'+c.id,'more','编辑'+c.name+'的图标')+'</div>'+(open?list(c.id):'')
 }).join('')
 const offset=d.el.querySelector('.treeList')?.scrollTop||0
 const all=Object.keys(cats).filter(id=>childrenOf(id).length).every(id=>d.open.has(id))
 screen(d,row('<h2>分类计划</h2>'+tool('search','search','搜索记录'),'top')+
  row(btn('foldAll',all?'全部收起':'全部展开')+btn('addGroup',icon('add')+'新建分类'),'manage')+
  '<div class="inset scroll treeList">'+list('')+'</div>'+bottom('plans'),'plans')
 d.el.querySelector('.treeList').scrollTop=offset
}
function iconEditor(d,id){
 const c=d.symbol
 const key=c.key==='inherit'?findIcon(c.parent):c.key,color=c.color??findIcon(c.parent,'color')
 screen(d,heading(cats[id]?'编辑分类与图标':'新建分类','plans')+inset(
  '<label class="memo">'+badge(id,key,palette[color])+'<input name="categoryName" aria-label="分类名称" maxlength="24" value="'+esc(c.name)+'"></label><br>'+
 '<div class="grid">'+Object.keys(paths).slice(0,names.length).map((k,i)=>btn('shape:'+k,icon(k),c.key===k?'on':'',names[i])).join('')+'</div>'+
 '<div class="colors">'+palette.map((t,i)=>btn('tone:'+i,'<span style="background:'+t+'">'+(color===i?icon('check'):'')+'</span>','','颜色 '+(i+1))).join('')+'</div>'+
 (c.parent?menuRow('shape:inherit','tree','继承上级',c.key==='inherit'?'已选':''):'')+menuRow('shape:none','none','隐藏图标',key==='none'?'已选':''))+
 actions('applyIcon','保存'),'icon')
}
function dates(d,selected=d.date,month=dateObj(selected).getMonth()){
 const picker=document.createElement('div')
 picker.className='picker'
 const range=d.picking==='range'?d.pair:null
 const first=new Date(2026,month,1)
 const start=Math.round((Date.UTC(2026,month,1)-Date.UTC(2026,11,16))/86400000)
 const offset=(first.getDay()+6)%7
 const count=new Date(2026,month+1,0).getDate()
 const arrow=(step,key,label)=>month+step<10||month+step>11?'<span class="tool"></span>':tool('month:'+(month+step),key,label)
 const head=row(arrow(-1,'left','上个月')+'<b>2026 年 '+(month+1)+' 月</b>'+arrow(1,'next','下个月'))
 const names=Array.from('一二三四五六日',tiny).join('')
 const cells=Array.from({length:count},(_,i)=>{
  const j=start+i
  return j< -27||j>0?'<span>'+(i+1)+'</span>':btn('date:'+j,i+1,range?(range.includes(j)?'on':j>range[0]&&j<range[1]?'between':''):j===selected?'on':'',dateLabel(j))
 }).join('')
 picker.innerHTML=btn('cancelDate','','scrim','关闭日历')+'<section role="dialog" aria-label="选择日期">'+head+
  (range?'<center>'+dateLabel(range[0])+' – '+(range.length===2?dateLabel(range[1]):'选择结束日期')+'</center>':'')+
  '<div class="cal">'+names+'<i></i>'.repeat(offset)+cells+'</div>'+row(btn('date:0','回到今天','plain')+btn('cancelDate','取消','plain')+(range?.length===2?btn('applyRange','确定','plain confirm'):''))+'</section>'
 d.el.querySelector('.picker')?.remove()
 d.el.append(picker)
 d.selectedDate=selected
 picker.querySelector('.cal .on,.cal button')?.focus({preventScroll:true})
}
function search(d,value){
 const q=d.searchState
 if(value!==undefined)q.value=value
 const {lo,hi,title,modes}=periodUI(q)
 const hits=data.filter(r=>r.a<hi&&r.b>lo&&(categoryPath(r.id)+r.note).includes(q.value)).reverse()
 const list=hits.map(r=>btn('edit:'+r.uid,badge(r.id)+'<span class="desc"><b>'+cats[r.id].name+'</b>'+tiny(esc(r.note))+'</span>'+tiny(dateLabel(dayOf(r.a))+'　'+clock(r.a)),'item')).join('')||'<p class="footnote">没有匹配的记录</p>'
 if(value!==undefined){
  const results=d.el.querySelector('.results')
  results.innerHTML=list
  results.scrollTop=0
  return
 }
 const input='<label class="memo">'+icon('search')+'<input name="query" aria-label="分类或备注" placeholder="搜索分类或备注"></label>'
 const top=heading('搜索记录','home',btn('allTime','全部时间'))+row(input+(q.mode?btn('statToday','今天'):' '),'searchTools')
 screen(d,top+modes+title+'<div class="scroll inset results">'+list+'</div>','search')
 d.el.querySelector('input').value=q.value
}
