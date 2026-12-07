const sceneButtons = [...document.querySelectorAll('[data-scene]')];
const concepts = ['family', 'paper'];
const board = document.querySelector('.board');
const dialog = document.querySelector('dialog');
const dialogBody = document.querySelector('#dialog-body');
const announce = document.querySelector('#announce');
const state = Object.fromEntries(concepts.map(id => [id, {
  scene: 'home', last: '11:45 · Left side', side: 'Left', started: null, recent: '', sleeping: false
}]));
const time = () => new Date().toLocaleTimeString('en-GB', { hour: '2-digit', minute: '2-digit' });
const icons = { diaper: '◒', sleep: '☾', note: '✎', feed: '◐' };
const terms = { diaper: 'Log diaper', sleep: 'Start sleep', note: 'Add observation', feed: 'Start feeding' };
const assets = name => 'assets/' + name + '.jpg';
const articles = [
  ['Laryngomalacia', 'Children’s Hospital of Philadelphia', 'https://www.chop.edu/conditions-diseases/laryngomalacia'],
  ['Infantile laryngomalacia', 'Cincinnati Children’s', 'https://www.cincinnatichildrens.org/health/l/laryngomalacia-infantile']
];
let modalOwner;
let trigger;

function quickAction(id, key) {
  const s = state[id];
  const label = key === 'sleep' && s.sleeping ? 'End sleep' : key === 'feed' && s.started ? 'Return to feeding' : terms[key];
  return '<button data-action="' + key + '"><span class="mark" aria-hidden="true">' + icons[key] + '</span>' + label + '</button>';
}
function home(id) {
  const family = id === 'family';
  const actions = family
    ? '<button class="action" data-action="feed">' + (state[id].started ? 'Return to feeding' : 'Start feeding') + '<span aria-hidden="true">→</span></button><div class="quick">' + ['diaper','sleep','note'].map(k => quickAction(id,k)).join('') + '</div>'
    : '<div class="garden-actions">' + ['feed','diaper','sleep','note'].map(k => quickAction(id,k)).join('') + '</div>';
  return '<div class="hero"><div class="hero-copy"><small>5 weeks old</small><h2>Mila’s<br>day</h2></div><div class="art"><img alt="" src="' + assets(family ? 'portrait' : 'garden') + '"></div></div><div class="inside">' +
    actions + '<div class="record"><strong>Last feed</strong><span>' + state[id].last + '</span></div><span class="recent"></span>' +
    '<button class="shelf" data-action="learn"><img alt="" src="' + assets('book') + '"><strong>Learn about laryngomalacia</strong><b aria-hidden="true">→</b></button></div>';
}
function night(id) {
  const s = state[id];
  return '<img class="night-art" alt="" src="' + assets(id === 'family' ? 'lamp' : 'garden') + '"><div class="inside"><span class="kicker">Mila · Night feed</span><h2>Feeding on the ' + s.side.toLowerCase() + '</h2><div class="timer" role="timer" aria-label="Elapsed time"></div><button class="side" data-action="switch">Switch to ' + (s.side === 'Left' ? 'right' : 'left') + '</button><button class="action" data-action="stop">Stop &amp; save <span aria-hidden="true">✓</span></button><button class="back" data-action="home">Back to Home</button></div>';
}
function learn() {
  return '<img class="artbook" alt="" src="' + assets('book') + '"><div class="inside"><h2>Learn about laryngomalacia</h2><p>Here you can find information and experiences from other families and organisations. Every baby’s experience is different. Talk with your paediatrician about questions concerning your baby.</p><details><summary>About these resources</summary>These links are from other families and organisations. They’re not medical advice and Little Bloom doesn’t endorse them. If you’re worried about your baby, contact your paediatrician. In an emergency call 112.</details>' +
    articles.map(([title, publisher, url]) => '<a class="linkrow" target="_blank" rel="noopener noreferrer" href="' + url + '">' + title + ' ↗<span class="publisher">' + publisher + ' · Opens in browser</span></a>').join('') + '<button class="back" data-action="home">Back to Home</button></div>';
}
function updateTimer(id) {
  const timer = document.querySelector('#' + id + ' .timer');
  if (!timer || state[id].started === null) return;
  const seconds = Math.floor((Date.now() - state[id].started) / 1000);
  timer.textContent = [Math.floor(seconds/60), seconds % 60].map(n => String(n).padStart(2,'0')).join(':');
}
function render(id, focus) {
  const screen = document.getElementById(id);
  const scene = state[id].scene;
  screen.className = 'screen ' + scene;
  screen.innerHTML = '<div class="top"><span class="name">Little Bloom</span><button class="emergency" data-action="emergency">Emergency</button></div>' +
    (scene === 'home' ? home(id) : scene === 'night' ? night(id) : learn());
  if (scene === 'home') screen.querySelector('.recent').textContent = state[id].recent;
  updateTimer(id);
  const shown = window.matchMedia('(max-width:680px)').matches ? [board.dataset.mobile] : concepts;
  sceneButtons.forEach(b => b.setAttribute('aria-pressed', shown.every(k => state[k].scene === b.dataset.scene)));
  if (focus) { const heading = screen.querySelector('h2'); heading.tabIndex = -1; heading.focus({preventScroll:true}); }
}
function openDialog(id, title, content, origin) {
  modalOwner = id; trigger = origin;
  dialogBody.innerHTML = '<h2 id="dialog-title">' + title + '</h2>' + content;
  dialog.showModal();
}
const choice = (key, label) => '<button class="choice" data-choice="' + key + '">' + label + '</button>';
function showScene(id, scene, demo = false) {
  const s = state[id];
  if (scene === 'night' && s.started === null) { s.started = Date.now() - (demo ? 754000 : 0); s.side = 'Left'; }
  s.scene = scene;
}
function action(id, key, origin) {
  const s = state[id];
  if (key === 'feed' && s.started === null) return openDialog(id,'Start feeding',choice('Left','Start left') + choice('Right','Start right'),origin);
  if (key === 'diaper') return openDialog(id,'Log diaper',choice('Wet','Wet') + choice('Dirty','Dirty') + choice('Mixed','Wet and dirty'),origin);
  if (key === 'note') return openDialog(id,'Add observation','<label for="note">What did you notice?</label><textarea id="note" rows="3"></textarea>' + choice('saveNote','Save observation'),origin);
  if (key === 'emergency') return openDialog(id,'Emergency','<p>If your baby has <strong>serious difficulty breathing</strong>, <strong>pauses in breathing</strong>, or <strong>blue or grey lips or skin</strong>, call emergency services <strong>immediately</strong>:</p><p><strong>112</strong> (Germany and the EU)</p><p>Do not use this app to decide whether to seek help.</p>',origin);
  if (key === 'sleep') { s.sleeping = !s.sleeping; s.recent = (s.sleeping ? 'Sleep started' : 'Sleep ended') + ' · ' + time(); }
  if (key === 'switch') s.side = s.side === 'Left' ? 'Right' : 'Left';
  if (key === 'stop') { s.last = time() + ' · ' + s.side + ' side'; s.recent = 'Feeding saved'; s.started = null; }
  if (['feed','learn','home','stop'].includes(key)) showScene(id, key === 'feed' ? 'night' : key === 'stop' ? 'home' : key);
  render(id,true);
  if (['stop','sleep'].includes(key)) announce.textContent = s.recent;
}
board.addEventListener('click', e => {
  const b = e.target.closest('button[data-action]');
  if (b) action(b.closest('article').id, b.dataset.action, b);
});
dialogBody.addEventListener('click', e => {
  const b = e.target.closest('[data-choice]');
  if (!b) return;
  const s = state[modalOwner], value = b.dataset.choice;
  if (['Left','Right'].includes(value)) { showScene(modalOwner,'night'); s.side = value; }
  else if (value === 'saveNote') {
    const field = document.getElementById('note');
    if (!field.value.trim()) {field.focus(); return;}
    s.recent = 'Observation · ' + field.value.trim();
  } else s.recent = 'Diaper · ' + b.textContent + ' · ' + time();
  trigger = null;
  dialog.close(); render(modalOwner,true); announce.textContent = s.recent;
});
dialog.addEventListener('close', () => { if (trigger?.isConnected) trigger.focus(); });
sceneButtons.forEach(b => b.addEventListener('click', () => {
  concepts.forEach(id => showScene(id,b.dataset.scene,true)); concepts.forEach(id => render(id,false));
}));
const styles = [...document.querySelectorAll('[data-style]')];
styles.forEach(b => b.addEventListener('click', () => {
  board.dataset.mobile = b.dataset.style; styles.forEach(t => t.setAttribute('aria-pressed', t === b)); render(b.dataset.style,false);
}));
concepts.forEach(id => render(id,false));
window.matchMedia('(max-width:680px)').addEventListener('change', () => concepts.forEach(id => render(id,false)));
setInterval(() => concepts.forEach(updateTimer),1000);
