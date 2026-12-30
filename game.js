let shake=0,camX=0,camY=0,emoji=0
const song=new Audio()
song.loop=true; song.volume=.35
for(let k of ['nick','hat','suit'])if(localStorage[k])$(k).value=localStorage[k]
function joinCrew(){
 want=true
 for(let k of ['nick','hat','suit'])localStorage[k]=$(k).value
 send({cmd:'join',resume:sessionStorage.seat,name:localStorage.nick,hat:localStorage.hat,suit:localStorage.suit})
}
$('ready').onclick=()=>send({cmd:'ready'})
$('pause').onclick=()=>send({cmd:'pause'})
$('full').textContent='Full'
$('full').onclick=()=>document.fullscreenElement?document.exitFullscreen():document.documentElement.requestFullscreen?.()
$('emote').textContent='Emote'
$('emote').onclick=()=>send({cmd:'emote',emoji:['\u{1f602}','\u2764','\u{1f631}','GG'][emoji++%4]})
$('sound').textContent='Music'
$('sound').onclick=()=>song.src?(song.paused?song.play():song.pause()):$('track').click()
$('track').onchange=()=>{if($('track').files[0]){song.src=URL.createObjectURL($('track').files[0]);song.play()}}
$('act').onclick=()=>send({cmd:'action'})
addEventListener('keydown',e=>{
 if(e.repeat||state?.mode!=='play')return
 if(e.code==='KeyE')$('act').click()
 if(e.code==='KeyQ')$('emote').click()
})
function rosterUpdate(s){
 show('profile',id===null);show('ready',id!==null)
 $('ready').textContent=s.profiles[id]?.ready?'Ready! Tap to undo':'Ready up'
 for(let i=0;i<8;i++){
 let b=document.createElement('b'),p=s.profiles[i]
 b.textContent=p?(p.ready?'\u2713 ':'')+p.hat+p.name:'P'+(i+1)
 if(p){
 b.style.cssText='background:'+colors[i]+';color:#132041'
 if(host&&i!==id){
 let k=document.createElement('button');k.textContent='Kick';k.style.cssText='font-size:11px;padding:4px;background:#fff'
 k.onclick=()=>send({cmd:'kick',i});b.append(k)
 }}
 $('roster').append(b)
 }}
function extras(s){
 const L=s.L,finished=['clear','win'].includes(s.mode)
 show('tools',s.mode!=='lobby')
 show('act',L.arc||L.chain)
 $('act').textContent=L.arc?'ACT':'PULL'
 $('pause').textContent=s.paused?'Resume':'Pause'
 $('results').textContent=''
 if(s.paused)$('message').textContent='Paused by host'
 if(finished){
 if(s.arc)$('message').textContent=s.arc.winner
 let rows=s.players.map(a=>[s.profiles[a.i].name,s.stats[a.i]])
 let tumbler=[...rows].sort((a,b)=>b[1].falls-a[1].falls)[0]
 let best=rows.sort((a,b)=>b[1].jumps-a[1].jumps)[0]
 $('results').textContent=Math.floor(s.tick/60)+'s   |   Spring chicken: '+(best?.[0]||'')+(tumbler?.[1].falls?'  |  Stunt double: '+tumbler[0]:'')+'\n'+rows.map(([n,v])=>n+'   '+v.jumps+' jumps   '+v.falls+' falls   '+v.gems+' gems').join('\n')
 }
 if(host&&L.n<230&&s.mode!=='lobby'){
 let key=L.n<100?'normal':L.n<200?'tricky':'adv'
 localStorage[key]=Math.max(+localStorage[key]||0,L.n+(s.mode==='clear'?1:0))
 }
}
function feedback(m){
 if(!state||state.L.n!==m.L.n){camX=camY=0;return}
 const now=performance.now()
 if(m.got.length>state.got.length)playCue(1)
 if(m.players.some(a=>a.i===id&&a.v<0&&state.players.find(b=>b.i===id)?.v>=0))playCue(0)
 if(m.mode!==state.mode&&['win','clear'].includes(m.mode)){
 for(let j=0;j<12;j++)burst(60+j*76,150+Math.random()*240,colors[j%8])
 navigator.vibrate?.([40,40,90])
 }
 for(let a of m.players){
 let old=state.players.find(p=>p.i===a.i)
 if(!old)continue
 if(m.stats[a.i]?.falls>state.stats[a.i]?.falls){
 if(a.i===id||id===null){shake=now+170;navigator.vibrate?.(70)}
 burst(old.x-camX,old.y-camY,colors[a.i])
 }
 if(a.base>=0&&Math.abs(a.vx)>3&&m.tick%8===0)fx.push({x:a.x-camX,y:a.y-camY,color:'#d5ebff',vx:-a.vx*4,vy:-40,start:now})
 }}
function weather(s){
 let snow=s.L.n%3===0
 for(let j=0;j<52;j++){
 let x=(j*183+time*(snow?12:54))%960,y=(j*157+time*(snow?35:118))%540
 box(x,y,2,snow?3:9,1,'#ffffff32')
 }}
function nameplates(s,crew){
 const matrix=ctx.getTransform(),placed=[],plates=[]
 const width=ctx.canvas.width,top=s.L.arc?91:4
 ctx.save()
 ctx.resetTransform()
 ctx.font='800 15px system-ui'
 ctx.textAlign='center'
 ctx.textBaseline='middle'
 // Place in screen space so the lettering stays upright on ceilings.
 for(const a of [...crew].sort((a,b)=>a.screenX-b.screenX||a.i-b.i)){
  const p=s.profiles[a.i]||{}
  const point=matrix.transformPoint({x:a.screenX,y:a.y})
  if(point.x < -15 || point.x>width+15)continue
  const color=colors[a.i],mine=a.i===id
  const name=(s.L.world==='Team Battle'?(s.team[a.i]?'R | ':'M | '):'')+(p.name||'P'+(a.i+1))
  const emote=p.until>s.tick?p.emoji:''
  const w=Math.min(194,Math.ceil(ctx.measureText(name).width)+24+(emote?23:0))
  const anchor=point.y-(matrix.d<0?2:(p.hat?49:44)*matrix.d)
  const base=Math.max(top+12,Math.min(ctx.canvas.height-15,anchor-17))
  let best=Infinity,x,y
  for(let row=0;row<=crew.length;row++){
   for(let shift of [0,-1,1,-2,2,-3,3,-4,4]){
    const cx=Math.min(width-w/2-3,Math.max(w/2+3,point.x+shift*(w+5)))
    const cy=base-row*27
    if(cy<top+11||placed.some(r=>Math.abs(r.x-cx)<(w+r.w)/2+4&&Math.abs(r.y-cy)<26))continue
    let cost=Math.abs(cx-point.x)+row*38
    if(cost<best){best=cost;x=cx;y=cy}
   }
  }
  if(x===undefined){x=Math.min(width-w/2,Math.max(w/2,point.x));y=base}
  placed.push({x,y,w})
  plates.push({x,y,w,name,color,mine,emote})
  ctx.beginPath();ctx.moveTo(point.x,anchor);ctx.lineTo(x,y+9)
  ctx.strokeStyle=color;ctx.lineWidth=1.6;ctx.stroke()
 }
 for(const {x,y,w,name,color,mine,emote} of plates){
  box(x-w/2,y-11,w,22,9,'#0b122bf5')
  ctx.strokeStyle=mine?'white':color;ctx.lineWidth=mine?2:1.3;ctx.stroke()
  box(x-w/2+5,y-4,5,8,2,color)
  ctx.fillStyle='white'
  ctx.fillText(name,x+2-(emote?11:0),y,w-19-(emote?23:0))
  if(emote)ctx.fillText(emote,x+w/2-14,y,19)
 }
 ctx.restore()
}
function expedition(s){
 const L=s.L,A=s.arc,P=L.p,n=L.n,end=P.at(-1)[0],mode=L.world
 let me=s.players.find(a=>a.i===id)||s.players.find(a=>!s.out.includes(a.i))||{x:0,y:400}
 let focus=id===null?s.players.reduce((a,b)=>a+b.x,0)/Math.max(1,s.players.length):me.x
 camX+=(Math.min(Math.max(0,end-875),Math.max(0,focus-405))-camX)*.13
 camY+=(Math.min(0,me.y-300)-camY)*.09
 let bg=ctx.createLinearGradient(0,0,0,540)
 bg.addColorStop(0,'#101630');bg.addColorStop(1,['#156572','#634179','#80334a'][n%3])
 box(0,0,960,540,0,bg)
 box(700-camX*.14,108,110,110,55,'#fff0c438')
 for(let i=0;i<25;i++)box(i*72-camX*.25,240+i*73%180,89,320,40,'#10143465')
 weather(s)
 ctx.save()
 if(A.flip){ctx.translate(0,600);ctx.scale(1,-1)}
 ctx.translate(-camX,-camY)
 let [ex,ey]=P.at(-1)
 if(!['Infection','Survival'].includes(mode)){
 box(ex-31,ey-86,62,86,29,A.hp?'#ff6077':'#ffdb6b')
 box(ex-24,ey-79,48,79,24,'#212448')
 }
 P.forEach(([x,y],i)=>{
 if(A.event==='Ghost bridge'&&i===9&&!A.bridge)return
 if(A.event==='Gravity'||mode==='Chaos'){
 box(x-52,y-188,104,12,5,'#98a7ff66')
 }
 let color=mode==='Team Battle'&&[3,7,10].includes(i)?'#ffdb6b':'#65f4cc'
 box(x-52,y,104,65,12,'#141833');box(x-52,y,104,10,5,color)
 box(x-36,y+18,72,4,2,'#ffffff22')
 if(A.event==='Glove'&&[8,12].includes(i)){
 let off=s.tick%140>94?0:48
 label('\u{1f94a}',x,y+off-6,34)
 }
 if(mode==='Team Battle'&&[3,7,10].includes(i))label('KEY',x,y-35,15,color)
 })
 if(A.objects.length&&!A.objects[0].done)label('TARGET',P[6][0],P[6][1]+42,14,'#ffcc64')
 for(let o of A.objects){
 box(o.x-21,o.y-42,42,42,o.kind==='Ball'?21:7,o.done?'#65f4cc':'#ffba62')
 label(o.done?'OK':o.kind==='Anvil'?'2x':'>>',o.x,o.y-15,15,'#32192c')
 }
 if(A.fake>0){box(end-355,ey-245,350,85,18,'#392144');label('VICTORY!',end-180,ey-188,36,'#ffda61')}
 if(A.wall>0){
 if(A.event==='Boulder'){
 let y=P[Math.min(P.length-1,Math.max(0,Math.round((A.wall-57)/108)))][1]
 box(A.wall-92,y-95,96,96,48,'#a180a4');label('X',A.wall-44,y-35,35)
 }else box(A.wall-130,-300,130,900,8,'#ef4d69')
 }
 if(A.hp){
 box(ex-48,ey-137+Math.sin(time*4)*7,96,78,27,'#ff5f86')
 label('>_<',ex,ey-92,30,'#281335');label('HP '+A.hp,ex,ey-151,16)
 }
 for(let [x,y,v] of A.shots)box(x-10,y-10,20,20,10,v>0?'#fff296':'#ff547a')
 characters(s)
 ctx.restore()
 box(0,0,960,88,0,'#0d122ee0')
 let objective={
 Race:'First to the gold gate wins',Survival:'Jump the fireballs. Last one standing wins.',
 Infection:'Green tags runners  /  '+Math.ceil((3600-s.tick)/60)+'s',
 Chaos:A.rule+'  /  New rule in '+Math.ceil((900-s.tick%900)/60)+'s  /  Race to the gate',
 'Team Battle':'Land on all three keys, then race home   Mint '+A.teamKeys[0].length+'   Rose '+A.teamKeys[1].length,
 Endless:'Wave '+A.wave+'  /  Bring everyone to the exit'
 }[mode]
 if(!objective){
 let o=A.objects[0]
 objective=!o.done?'Push the '+o.kind+' right '+(o.kind==='Anvil'?'together!':'to the mark'):A.hp?'Get near the boss and tap ACT to fire':A.event==='Ghost bridge'&&!A.bridge?'Land before the gap to reveal the bridge':'Everyone to the gold gate'
 if(A.event==='Gravity')objective+='  /  Flip in '+Math.ceil((420-s.tick%420)/60)+'s'
 if(A.fake>0)objective='VICTORY! ... or is it?'
 }
 label(mode+(n<230?'  '+(n-199)+' / 30   '+A.event:''),265,29,19,'#65f4cc')
 label(objective,480,64,19)
 for(let a of s.players)box(45+850*a.x/end,84,8,6,3,colors[a.i])
 if(A.flip)label('Ceiling walk',760,64,14,'#ffd46c')
 if(s.out.includes(id))label('Spectating',480,122,22)
}
function trickster(s){
 let angry=Object.keys(s.armed).length>0
 let x=817+Math.sin(time*1.8)*19,y=162+Math.cos(time*3)*6
 ctx.save();ctx.translate(x,y);ctx.rotate(.14*Math.sin(time*4))
 for(let side of [-1,1]){
 box(side*17-5,-26,10,22,5,'#ffdc69')
 box(side*(angry?36:30)-7,-3+Math.sin(time*8)*6,14,15,6,'#fe8078')
 }
 box(-25,-18,50,40,14,'#ff786e');box(-19,-11,38,20,8,'#311b3a')
 label(angry?'> <':'^ ^',0,4,15,'white')
 label(angry?'!':'?',0,-26,17,'#ffd777')
 ctx.restore()
}
function pranks(s){
 const L=s.L
 label(L.prank+(L.prank==='Swap'?' in '+Math.ceil((600-s.tick%600)/60)+'s':''),815,225,16,'#ffcb85')
 if(L.prank==='Boulder'&&L.edge>0){
 let y=L.p[Math.max(0,Math.round((L.edge-57)/94))][1]-28
 box(L.edge-28,y-28,56,56,28,'#976b85')
 ctx.save();ctx.translate(L.edge,y);ctx.rotate(time*6);label('X',0,9,25);ctx.restore()
 }
 if(L.prank==='Crusher')box(0,150,Math.min(690,L.edge),390,0,'#fe536caa')
 if(L.lie>0){box(270,180,420,90,20,'#342048');label('VICTORY ... ?',480,238,34,'#ffdf71')}
}
const cue=new Audio()
$('sounds').onclick=()=>{if(!cue.src)$('cue').click();else cue.muted=!cue.muted}
$('cue').onchange=()=>{if($('cue').files[0])cue.src=URL.createObjectURL($('cue').files[0])}
function playCue(offset){
 if(!cue.src||cue.muted)return
 cue.dataset.short=offset===0?'yes':'no'
 cue.currentTime=offset<cue.duration?offset:0
 cue.play().catch(()=>{})
}

cue.ontimeupdate=()=>{if(cue.dataset.short==='yes'&&cue.currentTime>.85)cue.pause()}
connect()

// Draw the same articulated player in the lobby and on every map.
function avatar(g,s,a,x,y,color){
 const p=s.profiles[a.i]||{},ninja=p.suit==='Ninja',star=p.suit==='Star',bot=p.suit==='Robot'
 const ink='#101a35',white='#faffff',gold='#ffcb44'
 const air=a.base<0,run=Math.min(1,Math.abs(a.vx)/4.4),phase=time*19+a.i
 const step=Math.sin(phase)*run,breath=Math.sin(time*3.5+a.i)
 const land=Math.max(0,1-(s.tick-a.land)/10),fall=a.v>380
 const win=['clear','win'].includes(s.mode),happy=win||p.until>s.tick
 function paint(fill,line=1.15){
  g.fillStyle=fill;g.fill()
  if(line){g.strokeStyle=ink;g.lineWidth=line;g.stroke()}
 }
 function rect(x,y,w,h,r,c,l){g.beginPath();g.roundRect(x,y,w,h,r);paint(c,l)}
 function oval(x,y,w,h,c,l=0,ang=0){g.beginPath();g.ellipse(x,y,w,h,ang,0,Math.PI*2);paint(c,l)}
 function path(points,c,l){g.beginPath();for(let [x,y] of points)g.lineTo(x,y);g.closePath();paint(c,l)}
 function stroke(c,w,...points){g.beginPath();for(let q of points)g.lineTo(...q);g.lineWidth=w;g.strokeStyle=c;g.stroke()}
 function badge(x,y,r,c,l){
 let points=[]
 for(let i=0;i<10;i++){let angle=i*Math.PI/5-Math.PI/2,d=i%2?r*.56:r;points.push([x+Math.cos(angle)*d,y+Math.sin(angle)*d])}
 path(points,c,l)
 }
 function gloss(top,bottom){
 let grad=g.createLinearGradient(0,top,0,bottom)
 grad.addColorStop(0,white);grad.addColorStop(.21,color);grad.addColorStop(.68,color);grad.addColorStop(1,ink)
 return grad
 }
 g.save();g.translate(x,y);g.scale(a.face,1);g.lineJoin='round';g.lineCap='round'
 if(!air)oval(0,0,14,2.6,'#060b225e')
 if(win)g.translate(0,-Math.abs(Math.sin(time*6+a.i))*6)
 for(let d of [-1,1]){
 let dx=d*5.4+d*step*3.6,dy=air?(d===1?-4:0):-Math.max(0,d*step)*4
 g.save();g.translate(dx,dy);g.rotate(air?d*.28:d*step*.24)
 rect(-4.3,-8,9.1,8.5,3.7,ink,.7);rect(-3.7,-7.4,8.3,5.7,2.7,color,0)
 rect(-2.8,-2.5,7.4,1.6,.8,white,0);g.restore()
 }
 g.translate(0,breath*.6-Math.abs(step)*1.7)
 g.rotate(run*.105+(air?Math.max(-.12,Math.min(.12,a.v/4400)):0))
 g.scale(1+land*.14,1-land*.19+(air?.04:0))
 if(ninja){
 let wave=2*Math.sin(time*9)
 path([[-8,-16],[-18,-14],[-23-run*4,-17+wave],[-21,-12+wave],[-24,-10+wave],[-16,-9],[-7,-12]],'#e44366')
 }
 if(star)path([[-9,-15],[-14,-4],[-5,-6],[0,-3],[10,-5],[8,-15]],'#aa5bd5')
 rect(-9.2,-17,18.4,13.4,5.6,ninja?'#303452':gloss(-17,-1))
 for(let d of [-1,1]){
 g.save();g.translate(d*10,-13);g.rotate(d*(air||happy?2.25+breath*.2:.33)+step*.8)
 rect(-2.7,-2.5,5.4,8,2.6,ink,.8)
 rect(-3.6,1,7.2,7.3,bot?2:3.5,color)
 oval(-1,3,1.5,.8,'#ffffff92');g.restore()
 }
 if(star)badge(0,-8,4.1,white,.7)
 else if(bot){
 rect(-5,-11,10,5,1.2,ink,0)
 for(let j=0;j<3;j++)rect(-3.6+2.7*j,-9.8,1.8,2.6,.5,j<2?'#73ffd7':white,0)
 }else if(!ninja){
 rect(-4,-10,8,3.5,1.5,ink,0);oval(1.6,-8.3,1,1,white)
 }
 g.translate(0,breath*.45)
 if(!p.hat){
 if(bot){
 stroke(ink,1.7,[0,-30],[0,-37]);oval(0,-37,2.4,2.4,'#fd7578',1);oval(-.6,-38,.7,.7,white)
 }else if(star){
 badge(0,-23,18.5,gold,1.4)
 }else if(!ninja){
 stroke(ink,1.7,[0,-29],[0,-36])
 oval(-3,-36,4.6,2.4,color,1,-2.58)
 oval(3.4,-37.7,5,2.5,'#b6f876',1,-.58)
 }
 }
 rect(-14,-32,28,20.8,bot?5:9,ninja?'#242c4c':gloss(-32,-7),1.35)
 if(bot)for(let d of [-1,1]){
 rect(d*14-2.2,-26,4.4,10,1.6,'#6674a4')
 rect(d*14-1,-24,2,5,1,white,0)
 }
 rect(-11.7,-28,23.4,14.5,bot?3:6.8,ink,.6)
 oval(-4.6,-26,4.2,.8,'#ffffff20',0,-.13)
 if(ninja){
 rect(-13,-31,26,4,2,color,.7);path([[-3,-29],[0,-31.5],[3,-29],[0,-26.5]],white,.6)
 rect(-10,-14,20,4.6,2.3,'#ff4968',.9)
 stroke('#ff9ba0',.7,[-7,-12.7],[0,-12.1],[6,-13])
 }else if(star)badge(0,-30,3.8,white,.7)
 else stroke('#ffffffaa',1.2,[-8,-29.7],[-5,-30.5],[-2,-30.5])
 let blink=(time+a.i*.37)%3.7<.105
 for(let d of [-1,1]){
 let u=5.3*d+run*.95
 if(happy)stroke(white,1.5,[u-2,-20],[u,-22.5],[u+2,-20])
 else if(blink)stroke(white,1.3,[u-1.7,-21],[u+1.7,-21])
 else{
 rect(u-1.85,-24.2,3.7,fall?7:6.2,bot?1:1.85,white,0)
 if(ninja)stroke(color,1.3,[u-2*d,-23.7],[u+2*d,-25.2])
 }
 if(!ninja&&!bot)oval(d*8,-18,1.55,.85,'#ff98ad')
 }
 if(fall)oval(0,-17.6,1.2,1.5,white)
 else if(!ninja)stroke(white,.85,[-1.3,-17.8],[0,-17],[1.3,-17.8])
 if(p.hat){g.font='20px "Segoe UI Emoji",sans-serif';g.textAlign='center';g.fillStyle=white;g.fillText(p.hat,0,-28)}
 g.restore()
}
function portrait(){
 requestAnimationFrame(portrait)
 if($('home').hidden||$('profile').hidden)return
 time=performance.now()/1000
 let g=$('portrait').getContext('2d')
 g.clearRect(0,0,240,200);g.save();g.scale(3.9,3.9)
 let i=colors.findIndex((_,i)=>!state?.profiles[i]);if(i<0)i=0
 avatar(g,{profiles:{[i]:{suit:$('suit').value,hat:$('hat').value}},tick:100},{i,face:1,v:0,vx:0,land:0,base:0},30.7,48,colors[i]||'#66f6cc')
 g.restore()
}
portrait()
