const directions = {
  daybook: ['Daybook', 'A photographic journal of the day'],
  stillwater: ['Stillwater', 'An illustrated lake from dawn to night'],
  interval: ['Interval', 'A compact console for recording care'],
};
const screenLabels = { home: 'Home', night: 'Feeding', learn: 'Learn' };
const resources = [
  ['Laryngomalacia', 'Children’s Hospital of Philadelphia', 'https://www.chop.edu/conditions-diseases/laryngomalacia'],
  ['Infantile laryngomalacia', 'Cincinnati Children’s', 'https://www.cincinnatichildrens.org/health/l/laryngomalacia-infantile'],
];
const board = document.querySelector('#board');
const dialog = document.querySelector('dialog');
const sheet = document.querySelector('#sheet');
const status = document.querySelector('#status');
const key = 'littlebloom.concept-choice.v1';
const states = {};
let modalId;
let favorite = '';
try { favorite = localStorage.getItem(key) || ''; } catch {}
const timeNow = () => new Date().toLocaleTimeString('en-GB', { hour: '2-digit', minute: '2-digit' });
const btn = (act, label, cls = '') => '<button class="'+cls+'" data-act="'+act+'">'+label+'</button>';
const next = '<span class="arrow" aria-hidden="true">→</span>';
const art = (id, scene) => '<img class="image" src="assets/'+id+'-'+scene+'.webp" alt="">';
const head = () => '<div class="apphead"><strong>little bloom</strong>'+btn('emergency','<span aria-hidden="true">+</span> Emergency','urgent')+'</div>';
const quick = s => '<div class="quick">'+btn('diaper','Log diaper')+btn('sleep',s.sleep?'End sleep':'Start sleep')+btn('note','Add note')+'</div>';
const feed = s => btn('feed',(s.start === null ? 'Start feeding' : 'Return to feeding')+next,'cta');
const recent = () => '<div class="records" aria-label="Recent activity"></div>';
const sides = s => '<div class="side" aria-label="Feeding side">'+['Left','Right'].map(side=>'<button data-side="'+side+'" aria-pressed="'+(side===s.side)+'">'+side+'</button>').join('')+'</div>';
const clock = () => '<div class="clock" role="timer" aria-label="Elapsed feeding time"></div>';
const stop = s => btn(s.start===null?'begin':'save',(s.start===null?'Start feeding':'Stop &amp; save')+next,'cta');
const sourceLinks = () => resources.map(([name, publisher, url])=>'<a class="source" href="'+url+'" target="_blank" rel="noopener noreferrer"><span><strong>'+name+'</strong><small>'+publisher+'</small></span><span aria-label="Opens in browser">↗</span></a>').join('');
const resourceNote = '<details><summary>About these resources</summary>These links are from other families and organisations. They’re not medical advice and Little Bloom doesn’t endorse them. If you’re worried about your baby, contact your paediatrician. In an emergency call 112.</details>';
const learnIntro = '<p>Here you can find information and experiences from other families and organisations. Every baby’s experience is different. Talk with your paediatrician about questions concerning your baby.</p>';

function home(id, s) {
  if (id === 'daybook') return '<div class="intro"><p class="byline">Today · 5 weeks old</p><h3>Mila’s journal</h3></div><div class="cover">'+art(id,'home')+'</div><div class="inner"><h4>Today’s entries</h4>'+recent()+feed(s)+quick(s)+'</div>';
  if (id === 'stillwater') return '<div class="vista">'+art(id,'home')+'<h3>Mila’s day</h3><p>5 weeks old</p>'+feed(s)+'</div><div class="inner"><h4>Last feed</h4><p>'+s.last+' · '+s.lastSide+' side</p>'+quick(s)+'<h4>Recent activity</h4>'+recent()+'</div>';
  const starts = s.start === null ? '<div class="actions">'+btn('start-left','Start left')+btn('start-right','Start right')+'</div>' : feed(s);
  return '<div class="inner"><h3>Mila</h3><p class="byline">Today · 5 weeks old</p><div class="instrument"><div><p class="mini">LAST FEED</p><p class="bigtime">'+s.last+'</p><p>'+s.lastSide+' side</p></div>'+art(id,'home')+'</div><h4>Feeding</h4>'+starts+quick(s)+'<h4>Recent activity</h4>'+recent()+'</div>';
}
function night(id,s) {
  const line = '<p class="mini">Mila · '+s.side+' side</p>';
  const controls = sides(s)+stop(s);
  if(id==='daybook') return '<div class="intro"><p class="byline">Mila’s journal</p><h3>Night feed</h3></div><div class="cover">'+art(id,'night')+'</div><div class="inner"><h4>'+s.side+' side</h4>'+clock()+controls+'</div>';
  if(id==='stillwater') return '<div class="vista">'+art(id,'night')+'<h3>Night feed</h3><p>Mila · '+s.side+' side</p></div><div class="inner">'+clock()+controls+'</div>';
  return '<div class="inner"><h3>Feeding timer</h3>'+line+'<div class="instrument">'+clock()+art(id,'night')+'</div><h4>Feeding side</h4>'+controls+'</div>';
}
function learn(id) {
  const intro = id==='stillwater' ? '<div class="vista">'+art(id,'learn')+'<h3>Learning library</h3></div>' : id==='daybook' ? '<div class="intro"><p class="byline">Family reading</p><h3>The reading room</h3></div><div class="cover">'+art(id,'learn')+'</div>' : '<div class="inner"><h3>Resource index</h3>'+art(id,'learn')+'</div>';
  return intro+'<div class="inner"><h4>Laryngomalacia</h4>'+learnIntro+sourceLinks()+resourceNote+'</div>';
}
function writeRecords(root,s) {
  const list = root.querySelector('.records');
  if(!list) return;
  for (const [label,time] of s.rows.slice(0,2)) {
    const row = document.createElement('div');
    row.className='record';
    const name=document.createElement('span'), when=document.createElement('time');
    name.textContent=label; when.textContent=time; row.append(name,when); list.append(row);
  }
}
function tick(id) {
  const s = states[id], node = document.getElementById(id).querySelector('.clock');
  if(!node) return;
  const n = s.start === null ? 0 : Math.floor((Date.now()-s.start)/1000);
  node.textContent=[Math.floor(n/60),n%60].map(v=>String(v).padStart(2,'0')).join(':');
}
function render(id, focus=false) {
  const s=states[id], root=document.getElementById(id);
  const tabbar='<nav class="tabs" aria-label="'+directions[id][0]+' screens">'+Object.entries(screenLabels).map(([page,name])=>'<button data-page="'+page+'" '+(page===s.page?'aria-current="page"':'')+'>'+name+'</button>').join('')+'</nav>';
  root.className='phone '+s.page;
  root.innerHTML=head()+({home,night,learn})[s.page](id,s)+tabbar;
  writeRecords(root,s);
  if(id==='daybook' && s.page==='home' && !s.rows.slice(0,2).some(([label,t]) => label.startsWith('Feeding ·') && t===s.last)) {
    const last=document.createElement('p');
    last.className='mini';
    last.textContent='Last feed · '+s.last+' · '+s.lastSide+' side';
    root.querySelector('.records').after(last);
  }
  tick(id);
  if(focus) {const title=root.querySelector('h3'); title.tabIndex=-1;title.focus({preventScroll:true});}
}
function syncScenes() {
  const ids=matchMedia('(max-width:850px)').matches ? [board.dataset.mobile] : Object.keys(directions);
  document.querySelectorAll('[data-scene]').forEach(b=>b.setAttribute('aria-pressed',ids.every(id=>states[id].page===b.dataset.scene)));
}
function favorites() {
  document.querySelectorAll('[data-fav]').forEach(b=>{
    const selected=b.dataset.fav===favorite;
    b.setAttribute('aria-pressed',selected);
    b.textContent=(selected?'✓ Favorite · ':'Choose ')+directions[b.dataset.fav][0];
  });
  status.textContent=directions[favorite] ? 'Your favorite is '+directions[favorite][0]+'.' : 'Choose a favorite below its preview.';
}
function mobile(id) {
  board.dataset.mobile=id;
  document.querySelectorAll('[data-mobile]:not(#board)').forEach(b=>b.setAttribute('aria-pressed',b.dataset.mobile===id));
  syncScenes();
}
for(const [id,[name,subtitle]] of Object.entries(directions)) {
  const section=document.createElement('section');
  section.className='study '+id;
  section.innerHTML='<div class="cap"><div><h2>'+name+'</h2><p>'+subtitle+'</p></div><span class="swatch" aria-hidden="true"></span></div><article class="phone" id="'+id+'" aria-label="'+name+' app preview"></article><button class="pick" data-fav="'+id+'"></button>';
  board.append(section);
  states[id]={page:'home',start:null,side:'Left',last:'11:45',lastSide:'Left',rows:[['Feeding · Left side','11:45'],['Wet diaper','10:30']],sleep:false};
  render(id);
}
favorites();mobile('daybook');
document.querySelectorAll('button[data-mobile]').forEach(b=>b.onclick=()=>mobile(b.dataset.mobile));
matchMedia('(max-width:850px)').addEventListener('change',syncScenes);
document.querySelectorAll('[data-scene]').forEach(b=>b.onclick=()=>{
  for(const [id,s] of Object.entries(states)){
    s.page=b.dataset.scene;
    if(s.page==='night'&&s.start===null){s.start=Date.now()-754000;s.side='Left';}
    render(id);
  }
  syncScenes();
});
function add(s,label){s.rows.unshift([label,timeNow()]);}
function begin(s,side){s.start=Date.now();s.side=side;s.page='night';}
function show(id,title,content){modalId=id;sheet.innerHTML='<h2 id="dialog-title">'+title+'</h2>'+content;dialog.showModal();}
function choices(values){return values.map(([k,v])=>'<button class="choice" data-choice="'+k+'">'+v+'</button>').join('');}
board.addEventListener('click',e=>{
  const b=e.target.closest('button');if(!b)return;
  if(b.dataset.fav){
    favorite=favorite===b.dataset.fav?'':b.dataset.fav;
    try {localStorage.setItem(key,favorite);} catch {}
    favorites();return;
  }
  const id=b.closest('article').id,s=states[id],act=b.dataset.act;
  if(b.dataset.page)s.page=b.dataset.page;
  if(b.dataset.side)s.side=b.dataset.side;
  if(act==='feed'&&s.start===null)return show(id,'Start feeding',choices([['Left','Start left'],['Right','Start right']]));
  if(act==='feed')s.page='night';
  if(act==='start-left'||act==='start-right')begin(s,act==='start-left'?'Left':'Right');
  if(act==='begin')begin(s,s.side);
  if(act==='save'){s.last=timeNow();s.lastSide=s.side;s.start=null;add(s,'Feeding · '+s.side+' side');s.page='home';}
  if(act==='sleep'){s.sleep=!s.sleep;add(s,s.sleep?'Sleep started':'Sleep ended');}
  if(act==='diaper')return show(id,'Log diaper',choices([['wet','Wet'],['dirty','Dirty'],['mixed','Wet and dirty']]));
  if(act==='note')return show(id,'Add observation','<label for="observation">What did you notice?</label><textarea id="observation" rows="3"></textarea>'+choices([['note','Save observation']]));
  if(act==='emergency')return show(id,'Emergency','<p>If your baby has <strong>serious difficulty breathing</strong>, <strong>pauses in breathing</strong>, or <strong>blue or grey lips or skin</strong>, call emergency services <strong>immediately</strong>:</p><p><strong>112</strong> (Germany and the EU)</p><p>Do not use this app to decide whether to seek help.</p>');
  render(id,true); syncScenes();
});
sheet.addEventListener('click',e=>{
  const button=e.target.closest('[data-choice]');if(!button)return;
  const s=states[modalId],v=button.dataset.choice;
  if(v==='Left'||v==='Right')begin(s,v);
  else if(v==='note'){const field=sheet.querySelector('textarea');if(!field.value.trim()){field.focus();return;}add(s,'Observation · '+field.value.trim());}
  else add(s,button.textContent+' diaper');
  dialog.close();render(modalId,true);syncScenes();
});
document.querySelector('.close').onclick=()=>dialog.close();
setInterval(()=>Object.keys(states).forEach(tick),1000);
