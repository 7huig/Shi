const $=(q,r=document)=>r.querySelector(q)
const btn=(a,t,cl='',label='')=>`<button class="${cl}" data-action="${a}" ${label?'aria-label="'+label+'"':''}>${t}</button>`
const tool=(a,i,label)=>btn(a,icon(i),'circle',label)
const line=(a,b,c='')=>`<div class="line ${c}">${a}${b}</div>`
const pad=s=>'<div class="pad">'+s+'</div>'
const esc=v=>String(v).replaceAll('&','&amp;').replaceAll('<','&lt;').replaceAll('"','&quot;')
const fmt=n=>n>=60?Math.floor(n/60)+' 小时'+(n%60?' '+n%60+' 分':''):n+' 分钟'
const clock=n=>{n=(n%1440+1440)%1440;return [Math.floor(n/60),n%60].map(v=>('0'+v).slice(-2)).join(':')}
const day=n=>Math.floor(n/1440),date=d=>'12 月 '+(16+d)+' 日',week=d=>'星期'+'一二三四五六日'[(2+d+7)%7]
const template=[
 ['休息','moon',1,[['睡眠'],['午休','sun'],['小憩','flower']]],
 ['生活','home',2,[['早餐','cup'],['家务'],['出行','train'],['购物','bag'],['烹饪','bowl']]],
 ['学习','book',0,[['阅读','book',0,[['文学'],['历史'],['自然科学','leaf'],['随笔','pen']]],['课程','screen'],['笔记','pen'],['练习','list']]],
 ['工作','brief',6,[['创作','pen'],['会议','chat'],['整理','list']]],
 ['运动','walk',3,[['散步'],['跑步'],['拉伸','flower']]],
 ['兴趣','note',4,[['音乐'],['摄影','camera'],['园艺','leaf'],['电影','film']]]
]
let cats,rows,devices,pending,plans,chrono=100
function sample(){
 cats={};plans={};pending=null
 function add(group,parent=''){
  group.forEach(([title,key,tone,sub],i)=>{
   const id=parent+i
   cats[id]={id,title,parent,key:key||'inherit',tone:tone??null}
   if(sub)add(sub,id)
  })
 }
 add(template)
 rows=[[-200,-40,'30','画一张小地图'],[-40,-10,'201',''],[-10,394,'00',''],[394,418,'10',''],[418,460,'200','窗边读书'],[460,490,'40','沿河走了一圈'],[526,575,'30','写作']].map(([a,b,id,note],uid)=>({a,b,id,note,uid}))
}
const children=k=>Object.values(cats).filter(c=>c.parent===k).sort((a,b)=>a.id.localeCompare(b.id))
function resolve(id,p){
 for(;id;id=cats[id].parent)if(cats[id][p]!==null&&cats[id][p]!=='inherit')return cats[id][p]
 return p==='key'?'none':0
}
const tone=id=>palette[resolve(id,'tone')]
const path=id=>[...id].map((_,i)=>cats[id.slice(0,i+1)].title).join(' / ')
function badge(id,key=resolve(id,'key'),color=tone(id)){
 return key==='none'?'':`<span class=badge style="--tone:${color}">${icon(key)}</span>`
}
document.documentElement.style.setProperty('--lake','url('+mountains+')')
function hero(d,stats=false){
 return `<div class=hero>${line('<div><h1>'+btn('calendar',(stats?'用时统计':d.date===0?'今天':d.date===-1?'昨天':date(d.date))+icon('down'))+'</h1><p>'+date(d.date)+'　·　'+week(d.date)+'</p></div>','<div class=tools>'+tool('search','search','搜索备注')+tool('more','more','更多')+'</div>')}</div>`
}
function calendar(d){
 return '<div class=calendar>'+Array.from({length:7},(_,i)=>btn('date:'+(i-2),'<small>'+'一二三四五六日'[i]+'</small>'+(14+i),'day '+(i-2===d.date?'today':''))).join('')+'</div>'
}
const nav=d=>'<div class=bar><div class=tabs>'+btn('log',icon('log')+'時記',d.view==='log'?'sel':'')+btn('stats',icon('stats')+'時計',d.view==='stats'?'sel':'')+'</div>'+btn('record',icon('add'),'plus','新建记录')+'</div>'
function timeline(d){
 const start=d.date*1440,end=start+1440
 let html=hero(d)+calendar(d)
 const cue=pending?'<div class=row>'+btn('finish',cats[pending.id].title+' · 预计 '+pending.n+' 分','pill')+btn('cancelEstimate','取消','sub')+'</div>':btn('groups','分类管理'+icon('next'))
 html+=line('<h2>时间轴</h2>',cue,'section')+'<div class=timeline>'
 let last=start
 const gap=(a,b)=>`<div class=block><span class=time>${clock(a)}</span>${btn('gap:'+a+','+b,'','row gap','记录这段时间')}</div>`
 for(let i=0;i<rows.length;i++){
  const {uid,id,a,b,note}=rows[i]
  if(a>=end||b<=start)continue
  if(a>last)html+=gap(last,a)
  const prev=rows[i-1],can=prev&&prev.b===a&&a>=start&&b-prev.a>2
  const time=can?`<button class="time handle" data-grip="${i}" aria-label="长按拖动或用方向键调整 ${clock(a)}">${clock(a)}</button>`:'<span class=time>'+clock(Math.max(a,start))+'</span>'
  const mins=Math.min(end,b)-Math.max(start,a)
  const sub=a<start?'从昨天 '+clock(a)+' 开始':b>end?'到次日 '+clock(b):note
  html+='<div class=block>'+time+btn('row:'+uid,badge(id)+'<div class=grow><b>'+cats[id].title+'</b>'+(sub?'<small>'+esc(sub)+'</small>':'')+'</div><span class=cost>'+fmt(mins)+'</span>','row '+(mins>120?'tall':''))+'</div>'
  last=Math.min(end,b)
 }
 if(last===start)html+='<p class=empty>这天还没有记录</p>'
 else if(last<end)html+='<span class=footTime>'+clock(last)+'</span>'
 return html+'</div>'
}
function stats(d){
 const start=d.date*1440,sums={}
 for(const {a,b,id} of rows){
  const t=Math.min(start+1440,b)-Math.max(a,start)
  if(t>0)sums[id[0]]=(sums[id[0]]||0)+t
 }
 const all=Object.entries(sums).sort((a,b)=>b[1]-a[1]),total=all.reduce((v,[,t])=>v+t,0)
 if(!total)return hero(d,true)+'<div class="paper first">这天还没有记录</div>'
 let last=0
 const gradient=all.map(([id,t])=>tone(id)+' '+last+'% '+(last+=100*t/total)+'%').join(',')
 const pie=`<div class=pie style="background:conic-gradient(${gradient})"><div class=hole><small>用时合计</small><b>${fmt(total)}</b></div></div>`
 const legend=all.map(([id,t])=>line('<i class=dot style="--tone:'+tone(id)+'"></i>'+'<span class=grow>'+cats[id].title+'</span>','<b>'+(t/total*100).toFixed(1)+'%</b>')).join('')
 const list=all.map(([id,t])=>btn('detail:'+id,badge(id)+'<div class=grow><b>'+cats[id].title+'</b><div class=meter><div style="--tone:'+tone(id)+';width:'+t/all[0][1]*100+'%"></div></div></div><span class=cost>'+fmt(t)+'</span>'+icon('next'),'row')).join('')
 const heat=Array.from({length:182},(_,i)=>'<i style="opacity:'+ [.08,.21,.49,.68,.9][Math.floor(Math.abs(Math.sin((i+9)*391.47)*1823))%5]+'"></i>').join('')
 return hero(d,true)+'<div class="line paper first">'+pie+'<div class=legend>'+legend+'</div></div>'+line('<h2>分类用时</h2>','','section')+'<div class="paper rows">'+list+'</div>'+line('<b>阅读热力图</b>',btn('plan:20','分类计划'+icon('next')),'section')+'<div class=paper><div class=heat>'+heat+'</div></div>'
}
function groups(d){
 let html=line(tool('log','back','返回')+'<h2>分类管理</h2>',btn('plan:20','分类计划','pill'),'title')
 function branch(id){
  const c=cats[id],child=children(id)
  return '<div class="row '+['','child','deep'][id.length-1]+'">'+btn('icons:'+id,badge(id)+c.title,'line grow')+btn('plan:'+id,icon('plan'),'circle','设置'+c.title+'计划')+(child.length?btn('fold:'+id,icon(d.open.has(id)?'down':'next'),'circle','展开或收起'+c.title):'<span style="width:38px"></span>')+'</div>'+(d.open.has(id)?child.map(k=>branch(k.id)).join(''):'')
 }
 return html+line('<small>点按分类名或图标进行编辑</small>','','section')+children('').map(c=>'<div class="paper groups">'+branch(c.id)+'</div>').join('')
}
function render(d,view=d.view){
 d.view=view
 d.el.innerHTML='<section class="view '+view+'">'+(view==='groups'?groups(d):view==='stats'?stats(d):timeline(d))+'</section>'+(view==='groups'?'':nav(d))
}
function update(d,view){
 render(d,view)
 for(const other of devices)if(other!==d&&!$('.shade',other.el)&&!$('.arrival',other.el))render(other)
}
function sheet(d,title,content,buttons=''){
 $('.shade',d.el)?.remove()
 d.el.insertAdjacentHTML('beforeend',`<div class=shade><section class=sheet role=dialog aria-label="${title}">${line('<h2>'+title+'</h2>',tool('close','close','关闭'))}<div class=scroll>${content}</div>${buttons?'<div class=line>'+buttons+'</div>':''}</section></div>`)
}
function toast(d,text,undo){
 $('.snack',d.el)?.remove()
 const box=document.createElement('div');box.className='snack';box.textContent=text;box.role='status'
 if(undo){const b=document.createElement('button');b.textContent='撤销';b.onclick=()=>{undo();box.remove()};box.append(b)}
 d.el.append(box);setTimeout(()=>box.remove(),4300)
}
function cascade(id){
 return line('<b>分类</b>','<span class=crumb>'+path(id)+'</span>')+
 '<div class=cascade>'+[0,1,2].map(i=>{
  const list=i>id.length?[]:children(id.slice(0,i))
  return '<div class=col><small>'+['一级','二级','三级'][i]+'</small><div class="options scroll">'+(list.map(c=>{
   const key=resolve(c.id,'key')
   return btn('cat:'+c.id,'<span>'+(key==='none'?'':icon(key))+'</span>'+c.title,'choice '+(id.startsWith(c.id)?'sel':'')).replace('<button','<button style="--tone:'+tone(c.id)+'"')
  }).join('')||'<div class=empty>—</div>')+'</div></div>'
 }).join('')+'</div>'
}
function readTimes(d){
 const input=[...d.el.querySelectorAll('input[type=time]')]
 const [a,b]=input.map((v,i)=>day(i?d.rec.b:d.rec.a)*1440+v.valueAsNumber/60000)
 const n=b-a
 $('.duration',d.el).textContent=n>0?'共 '+fmt(n):'请检查时间'
 const estimate=d.rec.estimate
 const diff=n-(estimate?.n||0)
 $('.diff',d.el).innerText=d.rec.finish&&estimate&&estimate.id===d.rec.id&&n>0?'预估 '+fmt(estimate.n)+' · '+(!diff?'和预想的一样':'比预想'+(diff>0?'多':'少')+'用了 '+fmt(Math.abs(diff))):''
 return {a,b}
}
function record(d,row=null,finish=false){
 const from=rows.at(-1).b
 d.rec=row?{...row}:{a:from,b:from+42,id:finish?pending.id:'200',note:finish?pending.note:'',finish,estimate:finish?pending:null}
 const {a,b,id,note,uid}=d.rec
 const time=(label,t)=>line('<b>'+label+'</b>','<small>'+date(day(t))+'</small><input type=time aria-label="'+label+'" value="'+clock(t)+'">')
 const left=uid!=null?btn('close','取消','quiet'):finish?btn('separate','新建记录','quiet'):pending?btn('finish','返回预估','quiet'):row?'':btn('estimate','预估用时','quiet')
 sheet(d,uid!=null?'编辑记录':'记录这段时间','<div class="pad picker">'+cascade(id)+'</div>'+pad(time('开始',a)+'<hr class=rule>'+time('结束',b)+'<div class=duration></div><div class="hint diff"></div>')+'<div class=entry><input type=text placeholder="添加备注" value="'+esc(note)+'"></div>',left+btn('save','保存','primary'))
 readTimes(d)
}
function icons(d,id){
 d.edit={...cats[id]}
 sheet(d,'分类图标','<div class=iconbox></div>',btn('recommend','推荐图标','quiet')+btn('applyIcon','保存','primary'))
 iconGrid(d)
}
function iconGrid(d){
 const {id,key,title,tone:pick,parent}=d.edit
 const color=palette[pick??resolve(parent,'tone')]
 const shape=key==='inherit'?resolve(parent,'key'):key
 const top=line('<div class=row>'+badge(id,shape,color)+'<b>'+title+'</b></div>','<small style="white-space:nowrap">'+(key==='inherit'?'跟随上级':key==='none'?'已隐藏':'自定义')+'</small>')
 const grid=Object.keys(paths).slice(0,names.length).map((k,i)=>btn('shape:'+k,icon(k),key===k?'sel':'',names[i])).join('')
 const colors=palette.map((c,i)=>btn('color:'+i,'<span style="background:'+c+';width:100%;height:100%;border-radius:50%;display:grid;place-items:center">'+(color===c?icon('check'):'')+'</span>','','颜色 '+(i+1))).join('')
 $('.iconbox',d.el).innerHTML=pad(top+'<div class=chips>'+(parent?btn('shape:inherit','继承上级',key==='inherit'?'sel':''):'')+btn('shape:none','隐藏图标',key==='none'?'sel':'')+'</div>')+pad('<b>图标</b><div class=grid style="--tone:'+color+'">'+grid+'</div>')+pad('<b>颜色</b><div class=colors>'+colors+'</div>')
}
function plan(d,id){
 d.plan={id,goal:false,fixed:false,elapsed:false,interval:false,n:30,step:1,unit:1440,at:'09:00',limit:false,label:'',...plans[id]}
 sheet(d,'分类计划','<div class="pad fields"></div>',btn('close','取消','quiet')+btn('applyPlan','保存','primary'))
 planFields(d)
}
function planFields(d){
 const v=d.plan
 const section=(key,title,inner)=>'<div class=planItem>'+btn('toggle:'+key,'<b>'+title+'</b><i class="switch '+(v[key]?'on':'')+'"></i>','line',title+(v[key]?'已开启':'已关闭'))+(v[key]?inner:'')+'</div>'
 const hint=(k,t)=>btn('fill:'+k,'<span>'+t+'</span><b>填入</b>','hint line')
 const chips=(a,items,n)=>'<div class=chips>'+items.map(([v,label])=>btn(a+':'+v,label,n===v?'sel':'')).join('')+'</div>'
 const history={'20':[9,42,9,3],'2':[12,56,12,2],'00':[26,450,26,1],'0':[27,465,27,1],'40':[8,30,8,3],'4':[8,30,8,3],'1':[1,24,1,0]}[v.id]
 if(history)d.history=history
 const daily=(history?hint('goal','近四周记录了 '+history[0]+' 天<br>平均每天 '+fmt(history[1])):'')+chips('limit',[[0,'至少'],[1,'至多']],+v.limit)+line('每日时长','<input type=number name=n min=1 max=1440 value="'+v.n+'">分钟')
 const interval=(history?.[2]>=2?hint('interval','近四周记录了 '+history[2]+' 次<br>平均间隔 '+history[3]+' 天'):'')+chips('unit',[[1,'分钟'],[60,'小时'],[1440,'天']],v.unit)+line('每隔','<input type=number step=any name=step value="'+v.step+'">'+({1:'分钟',60:'小时',1440:'天'})[v.unit])+'<input name=label type=text value="'+esc(v.label)+'" placeholder="提醒名称（默认分类名）">'
 $('.fields',d.el).innerHTML='<div class=row>'+badge(v.id)+'<b>'+path(v.id)+'</b></div>'+section('goal','每日时长',daily)+section('fixed','定时提醒','<p class=hint>每天　<input name=at type=time value="'+v.at+'"></p>')+section('interval','间隔提醒',interval)+section('elapsed','显示间隔','<p class=hint>显示距上次结束的时间，不发送提醒。</p>')
}
function detail(d,id){
 const items=rows.filter(r=>r.id.startsWith(id)&&r.b>d.date*1440&&r.a<(d.date+1)*1440)
 sheet(d,cats[id].title,pad('<div class=menu>'+items.map(r=>btn('row:'+r.uid,badge(r.id)+'<b class=grow>'+cats[r.id].title+'</b>'+clock(r.a)+' – '+clock(r.b),'row')).join('')+'</div>'),btn('icons:'+id,'分类图标','quiet')+btn('plan:'+id,'分类计划','primary'))
}
