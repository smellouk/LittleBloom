const collection = document.getElementById('collection');
const stylePicker = document.getElementById('style-picker');
const narrow = matchMedia('(max-width:850px)');
const storageKey = 'littleBloom.studioCollection.favorite';
const pickers = [...collection.querySelectorAll('[data-pick]')];
const scenePickers = [...document.querySelectorAll('[data-scene]')];
let favorite = '';
try { favorite = localStorage.getItem(storageKey) || ''; } catch {}

function showFavorite() {
  let selectedName = '';
  for (const button of pickers) {
    const selected = button.dataset.pick === favorite;
    const name = button.closest('section').querySelector('h2').textContent;
    button.setAttribute('aria-pressed', selected);
    button.setAttribute('aria-label', (selected ? 'Remove favorite ' : 'Choose as favorite: ') + name);
    button.title = button.getAttribute('aria-label');
    button.textContent = selected ? '★' : '☆';
    if (selected) selectedName = name;
  }
  document.getElementById('selection').textContent = selectedName ? 'Your favorite is ' + selectedName + '.' : 'Star your favorite direction.';
}
for (const button of pickers) {
  button.addEventListener('click', () => {
    favorite = favorite === button.dataset.pick ? '' : button.dataset.pick;
    try { localStorage.setItem(storageKey, favorite); } catch {}
    showFavorite();
  });
}
function syncScenePicker() {
  const visiblePhones = phones.filter(phone => !phone.closest('section').hidden);
  for (const button of scenePickers) {
    button.setAttribute('aria-pressed', visiblePhones.every(phone => data[phone.id].scene === button.dataset.scene));
  }
}
function applyViewport() {
  for (const sample of document.querySelectorAll('[data-material]')) {
    sample.hidden = narrow.matches && sample.dataset.material !== stylePicker.value;
  }
  syncScenePicker();
}
stylePicker.addEventListener('change', applyViewport);
narrow.addEventListener('change', applyViewport);
for (const button of scenePickers) {
  button.addEventListener('click', () => {
    for (const phone of phones) {
      const state = data[phone.id];
      state.scene = button.dataset.scene;
      if (state.scene === 'night' && state.start === null) {
        state.start = Date.now() - 754000;
        state.side = 'Left';
      }
      render(phone);
    }
    syncScenePicker();
  });
}
collection.addEventListener('click', syncScenePicker);
sheet.addEventListener('click', syncScenePicker);
showFavorite();
applyViewport();
