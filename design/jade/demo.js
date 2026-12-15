(() => {
const $=(selector,root=document)=>root.querySelector(selector)
const paths={
 book:"M12 6Q7 3 2 5V20Q7 18 12 21Q17 18 22 20V5Q17 3 12 6V21",
 run:"M3 12h4l3-8 4 16 3-8h4",
 night:"M21 14a9 9 0 0 1-11-11A9.5 9.5 0 1 0 21 14Z",
 cup:"M3 8H18V14Q18 19 13 19H8Q3 19 3 14ZM18 9H20A3 3 0 1 1 18 15M7 3v2M12 3v2",
 add:"M5 12H19M12 5V19",close:"M6 6L18 18M18 6L6 18",
 log:"M6 4H20V21H6ZM3 8H8M3 13H8M3 17H8M11 9H16",
 stats:"M10 3A9 9 0 1 0 21 14H10ZM14 2V10H22A9 9 0 0 0 14 2Z",
 cal:"M3 5H21V21H3ZM7 3V7M17 3V7M3 10H21M8 15H10",
 more:"M5 12h1m5 0h1m5 0h1",
 time:"M21 12A9 9 0 1 0 3 12A9 9 0 1 0 21 12M12 7V12L16 14",
}
const icon=n=>`<svg class=i viewBox="0 0 24 24"><path d="${paths[n]}" /></svg>`
const btn=(a,label,cls='')=>`<button data-act="${a}" class="${cls}">${label}</button>`
const sky=`<svg class=sky viewBox="0 0 374 289" preserveAspectRatio="none">
<g fill="#ffefd0" opacity=".67"><path d="M246 98q6-1 6-9 0 8 6 9-6 1-6 9 0-8-6-9M338 161q5 0 5-7 0 7 5 7-5 1-5 7 0-6-5-7"/><circle cx="325" cy="81" r="1.7"/><circle cx="232" cy="134" r="1.1"/></g>
<g fill="none" stroke="#fffad4"><ellipse cx="301" cy="192" rx="46" ry="6" opacity=".45"/><ellipse cx="301" cy="192" rx="69" ry="10" opacity=".25"/><ellipse cx="301" cy="192" rx="85" ry="15" opacity=".12"/></g>
<path fill="#ebf6ca" opacity=".2" d="M0 199Q82 212 133 198T245 195T374 159V300H0Z"/>
<path fill="#154e47" opacity=".24" d="M0 175Q62 205 111 207T254 216T374 184V300H0Z"/>
<path fill="#f2f7f4" d="M0 247 Q74 230 139 252T374 238V300H0Z"/></svg>`
const stamp=document.createElement('canvas')
stamp.width=stamp.height=340
c.setTransform(1,0,0,1,0,0)
coin(1.4,170,170,1.6,.36)
stamp.getContext('2d').drawImage(canvas,0,0)
const goldSrc=stamp.toDataURL()
const cats=[
 ['睡眠','night','#7387c7','#e8edfc'],['早餐','cup','#df9444','#fff0d9'],
 ['阅读','book','#239476','#def5ec'],['运动','run','#db755a','#fce9e2']]
const badge=i=>`<span class=badge style="--shade:${cats[i][2]};--tint:${cats[i][3]}">${icon(cats[i][1])}</span>`
const fmt=n=>n>=60?Math.floor(n/60)+' 小时'+(n%60?' '+n%60+' 分':''):n+' 分钟'
const clock=n=>[Math.floor(n/60)%24,n%60].map(v=>('0'+v).slice(-2)).join(':')
const phones=[0,1,2].map(i=>{
 const el=document.createElement('article')
 el.className='phone'
 $('main').appendChild(el)
 return {el,tab:i===2?'stats':'log',cat:2,estimate:i===1?30:0,rows:[[0,0,390],[1,390,408],[2,408,450],[3,450,465]],goal:60}
})
const heading=(stat)=>`<div class="hero">${sky}
 <div class=line><div><h1>${stat?'今日用时':'今天'}</h1></div><div>${btn('date',icon('cal'),'circle')}${btn('more',icon('more'),'circle')}</div></div>
 <small>12 月 15 日　·　星期二</small>
 ${stat?'':`<div class=balance>今日到账</div><div class=amount>24<em>小时</em>00<em>分</em></div><button class=coin data-act=play><img width="100%" src="${goldSrc}" alt="重播金币动画"></button>`}</div>`
function render(d){
 const stats=d.tab==='stats', minutes=cats.map((_,i)=>d.rows.reduce((n,[j,a,b])=>n+(i===j?b-a:0),0))
 const total=minutes.reduce((a,b)=>a+b,0)
 const widths=minutes.map(n=>n/total*100)
 let running=0
 const pie=widths.map((v,i)=>cats[i][2]+' '+running+'% '+(running+=v)+'%').join(',')
 const log=`<div class=ledger>
 <div class=line><b>已记录　${fmt(total)}</b><small>${(total/1440*100).toFixed(1)}% / 全天</small></div>
 <div class=track>${minutes.map((m,i)=>`<i style="width:${m/14.4}%;--shade:${cats[i][2]}"></i>`).join('')}</div>
 <div class=rule></div>
 <div class=pair>${[2,3].map(i=>{
  const target=i===2?d.goal:45
  return btn(i===2?'plan':'add3',badge(i)+`<div><small>${cats[i][0]} · ${target} 分</small><b>${minutes[i]>=target?'已完成':'还差 '+(target-minutes[i])+' 分'}</b></div>`)
 }).join('')}</div></div>
 <div class="line section"><h2>时间轴</h2>${d.estimate?btn('finish',cats[d.cat][0]+' · 预计 '+d.estimate+' 分　›','pill'):'<small>'+d.rows.length+' 笔记录</small>'}</div>
 <div class=paper>${d.rows.map(([i,a,b],j)=>btn('row'+j,badge(i)+`<div class=grow><b>${cats[i][0]}</b><small>${clock(a)} – ${clock(b)}</small></div><span class=cost>${fmt(b-a)}</span>`,'row')).join('')}
 ${btn('gap','＋　补记空白时间','gap')}</div>`
 const chart=`<div class=ledger><div class=donut style="background:conic-gradient(${pie})"><div class=hole><small>已记录</small><b>${fmt(total)}</b></div></div>
 <div class=rule></div><h2>分类用时</h2>
 ${[0,1,2,3].sort((a,b)=>minutes[b]-minutes[a]).map(i=>btn('add'+i,badge(i)+`<div class=grow><div class=line><b>${cats[i][0]}</b><small>${widths[i].toFixed(1)}%</small></div><div class=meter><i style="--shade:${cats[i][2]};width:${widths[i]}%"></i></div></div><span class=cost>${fmt(minutes[i])}</span>`,'row')).join('')}</div>
 <div class="line section"><h2>阅读热力图</h2>${btn('plan','分类计划　›','sub')}</div>
 <div class=paper style="padding:5px 16px 19px"><div class=heat>${Array.from({length:182},(_,i)=>'<i style="opacity:'+ [.09,.22,.45,.62,.95][Math.floor(Math.abs(Math.sin((i+9)*391.47)*1823))%5]+'"></i>').join('')}</div></div>`
 d.el.innerHTML=`<section class="view ${d.tab}">${heading(stats)}${stats?chart:log}</section>
 <nav><div class=tabs>${btn('log',icon('log')+'時記',stats?'':'active')}${btn('stats',icon('stats')+'時計',stats?'active':'')}</div>${btn(d.estimate?'finish':'add',icon('add'),'plus')}</nav>`
}
function sheet(d,title,content){
 $('.wash',d.el)?.remove()
 d.el.insertAdjacentHTML('beforeend',`<div class=wash><div class=sheet>
 <div class=line><h2>${title}</h2>${btn('close',icon('close'),'circle')}</div>${content}</div></div>`)
}
function compare(d){
 const output=$('.diff',d.el)
 const [start,end]=Array.from(d.el.querySelectorAll('input[type=time]'),node=>node.value.split(':').reduce((n,u)=>60*n+Number(u),0))
 const v=end-start
 const diff=v-d.estimate
 const bound=d.finish&&d.chosen===d.cat
 output.innerHTML=v>0?'共 '+fmt(v):'结束时间需要晚于开始时间'
 if(bound&&v>0)output.innerHTML+='<div class=green>预估 '+fmt(d.estimate)+' · '+(diff===0?'和预估一样':(diff>0?'多用了 ':'少用了 ')+fmt(Math.abs(diff)))+'</div>'
 return [start,end]
}
function record(d,i=2,j=-1,finish=false){
 d.chosen=i; d.finish=finish; d.index=j
 const last=d.rows.at(-1)[2],a=d.rows[j]?.[1]??last,b=d.rows[j]?.[2]??last+42
 sheet(d,j<0?'记录的这段时间':'编辑记录',`
 <div class=pad><div class=line><div>${badge(i)} <b>${cats[i][0]}</b></div><small>分类</small></div>
 <div class=chips>${cats.map(([name],n)=>btn('cat'+n,name,n===i?'active':'')).join('')}</div></div>
 <div class=pad><div class=line><b>开始</b><small>12 月 15 日</small><input type=time value="${clock(a)}"></div>
 <div class=rule></div><div class=line><b>结束</b><small>12 月 15 日</small><input type=time value="${clock(b)}"></div>
 <div class=diff></div></div>
 <div class=pad><input style="background:none;text-align:left;width:100%;font-size:14px" placeholder="备注，做了什么？" value="${finish?'读完了书的最后一章':''}"></div>
 <div class=line>${btn(j>=0?'close':finish?'separate':d.estimate?'finish':'estimate',j>=0?'取消':finish?'另记一段':d.estimate?'返回预估':'先预估','txt')}${btn('save','保存','full')}</div>`)
 compare(d)
}
function numberBox(d,plan){
 sheet(d,plan?'阅读 · 分类计划':'预计要用多久？',`<div class=pad>
 <div class=line><b>${plan?'每日时长':'预估时长'}</b><input type=number min=1 max=1440 value="${plan?d.goal:30}">分钟</div>
 <div class=chips>${[15,30,45,60].map(n=>btn('num'+n,n+' 分')).join('')}</div>
 <p class=green>${plan?'近四周有记录的 18 天，平均每天 42 分钟':'从现在开始，完成后点预估查看实际用时。'}</p></div>
 ${plan?'<div class=pad><div class=line><b>间隔待办</b><span class=time>1.5 天</span></div><p class=green>近四周共 20 次，平均每 1 天 9 小时一次</p></div>':''}
 <div class=line>${btn(plan?'close':'add','取消','txt')}${btn(plan?'goal':'begin',plan?'保存':'现在开始','full')}</div>`)
}
let playing=null
function play(d){
 playing?.()
 d.tab='log'
 render(d)
 const screen=canvas.cloneNode()
 screen.hidden=false
 screen.className='movie'
 d.el.appendChild(screen)
 const audio=new Audio('../daily/b.wav')
 audio.play().catch(()=>{})
 const ctx=screen.getContext('2d'),start=performance.now()
 let handle
 playing=()=>{cancelAnimationFrame(handle);audio.pause();screen.remove();playing=null}
 screen.onclick=playing
 function tick(now){
  const t=(now-start)/1000
  if(t>=3.02)return playing()
  const q=smooth(p(t,2.4,3.02))
  c.setTransform(2,0,0,2,0,0)
  c.clearRect(0,0,W,H)
  c.globalAlpha=1-q
  landscape(t,false);brand(t,false)
  c.globalAlpha=1
  gold(t,q)
  ctx.clearRect(0,0,780,1688);ctx.drawImage(canvas,0,0)
  handle=requestAnimationFrame(tick)
 }
 handle=requestAnimationFrame(tick)
}
$('#replay').onclick=()=>play(phones[0])
phones.forEach(d=>{
 render(d)
 d.el.oninput=()=>{if($('.diff',d.el))compare(d)}
 d.el.onclick=e=>{
  const act=e.target.closest('button')?.dataset.act
  if(act==='close'||e.target.classList.contains('wash'))return $('.wash',d.el)?.remove()
  if(!act)return
  if(act==='stats'||act==='log'){d.tab=act;return render(d)}
  if(act==='play')return play(d)
  if(act==='date'||act==='more')return sheet(d,act==='date'?'12 月 15 日 · 星期二':'更多',`<div class=pad>${btn('play','重播每日到账','row')}${btn('plan','阅读 · 分类计划','row')}${btn('stats','查看今日统计','row')}</div>`)
  const n=+act.slice(3)
  if(act.startsWith('row'))return record(d,d.rows[n][0],n)
  if(act==='gap'||act==='separate'||act==='add')return record(d)
  if(act.startsWith('add'))return record(d,n)
  if(act.startsWith('cat')){
   d.chosen=n
   $('.pad .line>div',d.el).innerHTML=badge(n)+'<b>'+cats[n][0]+'</b>'
   $('.chips',d.el).querySelectorAll('button').forEach((b,i)=>b.classList.toggle('active',i===n))
   return compare(d)
  }
  if(act==='estimate'||act==='plan')return numberBox(d,act==='plan')
  if(act.startsWith('num'))return $('input',d.el).value=n
  if(act==='finish')return record(d,d.cat,-1,true)
  if(act==='begin'||act==='goal'){
   const field=$('input',d.el)
   field.required=true
   if(!field.reportValidity())return
   if(act==='goal')d.goal=+field.value
   else {d.estimate=+field.value;d.cat=d.chosen;d.tab='log'}
  }
  if(act==='save'){
   const [a,b]=compare(d)
   if(b<=a)return
   d.rows[d.index<0?d.rows.length:d.index]=[d.chosen,a,b]
   if(d.finish&&d.chosen===d.cat)d.estimate=0
  }
  render(d)
 }
})
record(phones[1],2,-1,true)
})()
