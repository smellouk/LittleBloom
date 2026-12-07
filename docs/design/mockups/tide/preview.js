const drawings = {
  home:'M3 11l9-7 9 7v8a2 2 0 0 1-2 2h-4v-7H9v7H5a2 2 0 0 1-2-2z',
  night:'M20.5 14A8.5 8.5 0 0 1 10 3.5a9 9 0 1 0 10.5 10.5z',
  learn:'M3 5q5-2 9 1 4-3 9-1v14q-5-2-9 1-4-3-9-1z M12 6v14',
  next:'M5 12h14m-6-6 6 6-6 6', stop:'M7 7h10v10H7z', outside:'M8 16l9-9m-8 0h8v8'
};
const icon = key => '<svg class="icon" aria-hidden="true" viewBox="0 0 24 24"><path d="' + drawings[key] + '"/></svg>';
const phones = [...document.querySelectorAll('.phone')];
const names = { home:'Home', night:'Feeding', learn:'Learn' };
const dialog = document.querySelector('dialog');
const sheet = document.getElementById('sheet');
const notice = document.getElementById('notice');
const clockTime = () => new Date().toLocaleTimeString('en-GB',{hour:'2-digit',minute:'2-digit'});
const init = scene => ({ scene, side:'Left', start:scene === 'night' ? Date.now()-754000 : null, last:'11:45', lastSide:'Left', sleeping:false, rows:[['Feeding · Left side','11:45'],['Wet diaper','10:30']] });
let data, owner;
const resources = [
  ['Laryngomalacia','Children’s Hospital of Philadelphia','https://www.chop.edu/conditions-diseases/laryngomalacia'],
  ['Infantile laryngomalacia','Cincinnati Children’s','https://www.cincinnatichildrens.org/health/l/laryngomalacia-infantile']
];
function reset() {
  data = Object.fromEntries(phones.map(phone => [phone.id, init(phone.dataset.initialScene || 'home')]));
  phones.forEach(phone => render(phone));
}
function mast(){return '<div class="panelhead"><span class="appbrand"><span class="symbol" aria-hidden="true">✿</span>little bloom</span><button class="urgent" data-do="emergency">Emergency</button></div>';}
function footer(scene){return '<footer aria-label="Preview screens">'+Object.keys(names).map(k=>'<button class="tab '+(k===scene?'active':'')+'" '+(k===scene?'aria-current="page"':'')+' data-nav="'+k+'">'+icon(k)+names[k]+'</button>').join('')+'</footer>';}
function home(s, assets){return '<div class="mast">'+mast()+'<div class="intro"><h1>Mila’s<br>day</h1><p>5 weeks old</p></div></div><div class="body"><div class="feedrow"><div><span class="muted">Last feed</span><strong>Today, '+s.last+'</strong></div><span class="sidebadge">'+s.lastSide+' side</span></div><button class="primary" data-do="feed">'+(s.start===null?'Start feeding':'Return to feeding')+icon('next')+'</button><h2>Quick log</h2><div class="tiles">'+[['diaper','Log diaper'],['sleep',s.sleeping?'End sleep':'Start sleep'],['note','Observation']].map(([key,label])=>'<button class="tile" data-do="'+key+'"><img src="'+assets+'/'+key+'.webp" alt="">'+label+'</button>').join('')+'</div><h2>Recent activity</h2><ul class="rows"></ul></div>';}
function night(s){return '<div class="mast">'+mast()+'<div class="night-hero" aria-hidden="true"></div></div><div class="body"><h1>Night feed</h1><span class="night-label"><i class="live"></i>Mila · '+(s.start===null?'Choose a side':s.side+' side')+'</span><div class="clock" role="timer" aria-label="Feeding time"></div><div class="side-switch" aria-label="Feeding side">'+['Left','Right'].map(side=>'<button data-side="'+side+'" aria-pressed="'+(side===s.side)+'">'+side+'</button>').join('')+'</div><button class="primary" data-do="'+(s.start===null?'begin':'save')+'">'+(s.start===null?'Start feeding':'Stop &amp; save')+icon(s.start===null?'next':'stop')+'</button></div>';}
function learn(){return '<div class="mast">'+mast()+'<div class="learn-copy"><h1>Learning<br>library</h1><p>For your family</p></div></div><div class="body"><h2>Laryngomalacia</h2><p>Here you can find information and experiences from other families and organisations. Every baby’s experience is different. Talk with your paediatrician about questions concerning your baby.</p><div class="resources">'+resources.map(([title,publisher,url])=>'<a class="resource" target="_blank" rel="noopener noreferrer" href="'+url+'">'+icon('learn')+'<span><strong>'+title+'</strong><small>'+publisher+'</small></span><span class="arrow" aria-label="Opens in browser">'+icon('outside')+'</span></a>').join('')+'</div><details><summary>About these resources</summary><p>These links are from other families and organisations. They’re not medical advice and Little Bloom doesn’t endorse them. If you’re worried about your baby, contact your paediatrician. In an emergency call 112.</p></details></div>';}
function updateClock(phone){const node=phone.querySelector('.clock');if(!node)return;const start=data[phone.id].start;const sec=start===null?0:Math.floor((Date.now()-start)/1000);node.textContent=[Math.floor(sec/60),sec%60].map(v=>String(v).padStart(2,'0')).join(':');}
function render(phone,focus=false){
  const s=data[phone.id];phone.className='phone '+s.scene;phone.innerHTML=({home,night,learn})[s.scene](s,phone.dataset.assets || 'assets')+footer(s.scene);
  const list=phone.querySelector('.rows');if(list)for(const [name,time] of s.rows.slice(0,2)){const li=document.createElement('li');li.innerHTML='<i class="dot"></i><strong></strong><small></small>';li.children[1].textContent=name;li.children[2].textContent=time;list.append(li);}
  updateClock(phone);if(focus===true){const h=phone.querySelector('h1');h.tabIndex=-1;h.focus({preventScroll:true});}
}
function add(s,label){s.rows.unshift([label,clockTime()]);notice.textContent=label;}
function show(phone,title,html){owner=phone;sheet.innerHTML='<h2 id="sheet-title">'+title+'</h2>'+html;dialog.showModal();}
const choice=(key,label)=>'<button class="choice" data-choice="'+key+'">'+label+'</button>';
document.querySelector('main').addEventListener('click',e=>{
  const b=e.target.closest('button');if(!b)return;const phone=b.closest('.phone');if(!phone)return;const s=data[phone.id],key=b.dataset.do;
  if(b.dataset.nav)s.scene=b.dataset.nav;
  if(b.dataset.side)s.side=b.dataset.side;
  if(key==='feed' && s.start===null)return show(phone,'Start feeding',choice('Left','Start left')+choice('Right','Start right'));
  if(key==='feed')s.scene='night';
  if(key==='begin')s.start=Date.now();
  if(key==='save'){s.last=clockTime();s.lastSide=s.side;s.start=null;s.scene='home';add(s,'Feeding · '+s.side+' side');}
  if(key==='sleep'){s.sleeping=!s.sleeping;add(s,s.sleeping?'Sleep started':'Sleep ended');}
  if(key==='diaper')return show(phone,'Log diaper',choice('wet','Wet')+choice('dirty','Dirty')+choice('mixed','Wet and dirty'));
  if(key==='note')return show(phone,'Add observation','<label for="entry">What did you notice?</label><textarea id="entry" rows="3"></textarea>'+choice('note','Save observation'));
  if(key==='emergency')return show(phone,'Emergency','<p>If your baby has <strong>serious difficulty breathing</strong>, <strong>pauses in breathing</strong>, or <strong>blue or grey lips or skin</strong>, call emergency services <strong>immediately</strong>:</p><p><strong>112</strong> (Germany and the EU)</p><p>Do not use this app to decide whether to seek help.</p>');
  render(phone,true);
});
sheet.addEventListener('click',e=>{const b=e.target.closest('[data-choice]');if(!b)return;const value=b.dataset.choice,s=data[owner.id];
  if(value==='Left'||value==='Right'){s.side=value;s.start=Date.now();s.scene='night';}
  else if(value==='note'){const field=sheet.querySelector('textarea');if(!field.value.trim()){field.focus();return;}add(s,'Observation · '+field.value.trim());}
  else add(s,b.textContent+' diaper');
  dialog.close();render(owner,true);
});
document.querySelector('.close').onclick=()=>dialog.close();
document.getElementById('reset')?.addEventListener('click',reset);
reset();setInterval(()=>phones.forEach(updateClock),1000);
