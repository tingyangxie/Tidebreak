const byId = id => document.getElementById(id);
const popup = byId('trial'), board = byId('board'), field = byId('playfield');
const entry = byId('quick'), bar = byId('sound'), zoom = byId('expand');
const store = new Map(), keys = new Set(), contacts = new Set();
const asset = '{{assets}}/';
const audio = makeAudio(asset);
const text = (zh, en) => document.documentElement.lang === 'en' ? en : zh;
const arrows = {ArrowLeft:[-1,0], ArrowRight:[1,0], ArrowUp:[0,-1], ArrowDown:[0,1]};
const keymap = {KeyA:1,ArrowLeft:1,KeyD:2,ArrowRight:2,KeyW:4,ArrowUp:4,KeyS:8,ArrowDown:8,Space:16,ShiftLeft:32,ShiftRight:32};
let resources, view, initialized = false, scene = '', desktop = !matchMedia('(pointer: coarse)').matches;
let active = false, started = false, returning = false, pausedByReturn = false;
let raf = 0, stamp = 0, w = 960, h = 540, turned = false, enabled = true, isEnglish = false;
function label(button, words) { button.title = words; button.setAttribute('aria-label',words); }
function header() {
  byId('desktopHelp').hidden = scene !== 'PLAY' || !desktop;
  byId('touchHelp').hidden = scene !== 'PLAY' || desktop;
  byId('menuHelp').hidden = scene === 'PLAY';
  byId('menuHelp').textContent = scene === 'PAUSED' ? text('已暂停', 'Paused') : 'TIDEBREAK';
  board.setAttribute('aria-label', text('浪间齐射 · 试玩','Tidebreak · Play'));
  popup.setAttribute('aria-label', board.getAttribute('aria-label'));
  bar.setAttribute('aria-pressed', String(enabled));
  label(bar, enabled ? text('静音', 'Mute') : text('打开声音', 'Enable sound'));
  label(zoom, document.fullscreenElement ? text('退出全屏','Exit fullscreen') : text('全屏','Fullscreen'));
  zoom.setAttribute('aria-pressed', String(!!document.fullscreenElement));
  zoom.hidden = !document.fullscreenEnabled;
}
function prepare() {
  const bundle = new Promise((ok, fail) => {
    if (typeof window.tbLaunch === 'function') {ok();return;}
    const tag = document.createElement('script');
    tag.src = '{{bundle}}';
    tag.onload = () => {
      if (typeof window.tbLaunch === 'function') ok();
      else fail(new Error('Game host unavailable'));
    };
    tag.onerror = () => { tag.remove(); fail(new Error('Missing game bundle')); };
    document.head.append(tag);
  });
  return bundle.then(async () => {
    const progress = byId('loadingBar');
    progress.max = window.tideArt.length;
    progress.value = 0;
    const pics = window.tideArt.map(name => new Promise((ok, fail) => {
      const im = new Image();
      const src = asset + name + '.png';
      let retries = 0;
      im.onload = () => { progress.value++; ok(im); };
      im.onerror = () => {
        if (location.protocol === 'https:' && retries++ === 0) im.src = src + '?retry';
        else fail(new Error('Missing ' + name));
      };
      im.src = src;
    }));
    const fonts = window.tideFonts.map(async (src,i) => {
      const font = new FontFace('TideGame', 'url(data:font/ttf;base64,' + src + ')', {weight: i ? '700' : '400'});
      document.fonts.add(await font.load());
    });
    const [images] = await Promise.all([Promise.all(pics), Promise.all(fonts)]);
    const painter = makePainter(board,images);
    return Object.assign(painter,{
      read(key, fallback) {
        return store.has(key) ? store.get(key) : key === 'v4-calm' && matchMedia('(prefers-reduced-motion: reduce)').matches ? 1 : fallback;
      },
      write(key, value) { store.set(key,value); },
      setScene(page, sound, fx, sea, title, speed, rain, night, en) {
        if (scene !== page || sound !== enabled || en !== isEnglish) {
          scene = page; enabled = sound; isEnglish = en;
          popup.dataset.scene = scene;
          if (isEnglish !== (document.documentElement.lang === 'en')) byId('lang').click();
          header();
        }
        audio.update(page,sound,fx,sea,title,speed,rain,night);
      },
      sample: audio.sample, foley: audio.foley
    });
  });
}
function resetInput() {
  if (initialized) tbInput(3,0,0,0,desktop);
  keys.clear();
  contacts.clear();
  stamp = 0;
}
function fit() {
  if (!popup.open) return;
  const rotate = (navigator.maxTouchPoints > 0 || matchMedia('(pointer: coarse)').matches) && popup.clientHeight > popup.clientWidth * 1.12;
  if (rotate !== turned) {
    resetInput();
    turned = rotate;
  }
  popup.classList.toggle('turn', turned);
  if (!initialized) return;
  const width = field.clientWidth, height = field.clientHeight;
  if (!width || !height) return;
  const ratio = Math.max(1.3,Math.min(2.38,width / height));
  const cw = Math.min(width, height * ratio), ch = cw / ratio;
  const scale = Math.min(cw/864, ch/540);
  w = Math.round(cw / scale); h = Math.round(ch / scale);
  const dpr = Math.min(devicePixelRatio || 1, 2150 / cw, 1360 / ch);
  board.style.width = cw + 'px'; board.style.height = ch + 'px';
  const pixelW = Math.max(1,Math.round(cw * dpr)), pixelH = Math.max(1,Math.round(ch * dpr));
  const changed = board.width !== pixelW || board.height !== pixelH;
  if (changed) {
    board.width = pixelW;
    board.height = pixelH;
  }
  view.reset(w,h);
  tbLayout(w,h);
  if (changed && active) { tbFrame(0); stamp = 0; }
}
function fail(e) {
  console.error(e);
  cancelAnimationFrame(raf);
  audio.visible(false);
  active = false; resources = null; initialized = false;
  byId('loading').hidden = true;
  byId('cannotPlay').hidden = false;
  byId('tryAgain').focus();
}
function frame(now) {
  if (!active || !popup.open || document.hidden) return;
  try {
    const waiting = !started && scene === 'PLAY';
    if (waiting && stamp && now - stamp < 42) {
      raf = requestAnimationFrame(frame);
      return;
    }
    const code = tbFrame(!waiting && stamp ? (now - stamp) / 1000 : 0);
    board.style.cursor = code === 2 ? 'crosshair' : code === 1 ? 'pointer' : 'default';
    stamp = now;
    raf = requestAnimationFrame(frame);
  } catch (e) { fail(e); }
}
function releaseFocus() {
  if (!active) return;
  resetInput();
  if (started && scene === 'PLAY') tbPause();
  audio.visible(false);
}
function regainFocus() {
  if (!active || document.hidden || !popup.open) return;
  stamp = 0;
  audio.visible(true);
  cancelAnimationFrame(raf);
  raf = requestAnimationFrame(frame);
}
async function playNow() {
  if (!popup.open) popup.showModal();
  harbor.resume();
  byId('cannotPlay').hidden = true;
  byId('loading').hidden = initialized;
  header();fit();
  try {
    view = await (resources ||= prepare());
    if (!popup.open || active) return;
    const english = document.documentElement.lang === 'en';
    if (!initialized) {
      tbLaunch(view,desktop,english);
      initialized = true;
    } else {
      isEnglish = english;
      tbEnglish(english);
      if (pausedByReturn && scene === 'PAUSED') tbBack();
    }
    pausedByReturn = false;
    active = true;
    fit();header();
    audio.visible(true);
    byId('loading').hidden = true;
    board.focus({preventScroll:true});
    frame(performance.now());
  } catch(e) { if (popup.open) fail(e); else resources = null; }
}
function setContinue() {
  entry.querySelector('b').textContent = returning ? text('继续试玩','Resume play') : text('直接试玩','Play now');
}
entry.onclick = playNow;
byId('lang').addEventListener('click',setContinue);
byId('tryAgain').onclick = playNow;
byId('fallback').onclick = () => { popup.close(); byId('watch').click(); };
popup.addEventListener('close',() => {
  if (document.fullscreenElement) document.exitFullscreen().catch(()=>{});
  if (active) {
    pausedByReturn = scene === 'PLAY' && started;
    if (pausedByReturn) tbPause();
    returning = started;
    setContinue();
  }
  active = false;
  cancelAnimationFrame(raf);
  resetInput();
  audio.visible(false);
  if (!document.querySelector('dialog[open]')) entry.focus({preventScroll:true});
});
popup.addEventListener('cancel',event => {
  if (active && scene !== 'HOME') {
    event.preventDefault();
    resetInput();tbBack();
  }
});
bar.onclick = () => {
  if (!active) return;
  audio.wake();tbSound(!enabled);
  board.focus({preventScroll:true});
};
zoom.onclick = async () => {
  try {
    if (document.fullscreenElement) await document.exitFullscreen();
    else await document.documentElement.requestFullscreen();
  } catch { zoom.hidden = true; }
  board.focus({preventScroll:true});
};
document.addEventListener('fullscreenchange',()=>{header();fit();});
window.addEventListener('resize',fit);
new ResizeObserver(fit).observe(field);
window.addEventListener('blur',releaseFocus);
window.addEventListener('focus',regainFocus);
document.addEventListener('visibilitychange',()=> document.hidden ? releaseFocus() : regainFocus());
board.oncontextmenu = e => e.preventDefault();
function wake(mouse) {
  if (desktop !== mouse) {desktop = mouse;header();}
  if (!started) {started = true;stamp = 0;}
  audio.wake();
}
function point(e, kind) {
  const b = board.getBoundingClientRect();
  const u = (e.clientX - b.left)/b.width, v = (e.clientY - b.top)/b.height;
  tbInput(kind, e.pointerId + 256, w*(turned ? v : u), h*(turned ? 1-u : v), e.pointerType === 'mouse');
}
board.addEventListener('pointerdown',e => {
  if (!active) return;
  e.preventDefault();
  board.focus({preventScroll:true});
  if (e.button === 2) { tbCancel(); return; }
  if (e.button !== 0) return;
  wake(e.pointerType === 'mouse');
  contacts.add(e.pointerId);
  board.setPointerCapture(e.pointerId);
  point(e,0);
});
board.addEventListener('pointermove',e => {
  if (active && (contacts.has(e.pointerId) || e.pointerType === 'mouse')) point(e,1);
});
board.addEventListener('pointerup',e => {
  if (active && contacts.delete(e.pointerId)) point(e,2);
});
for (const kind of ['pointercancel','lostpointercapture']) {
  board.addEventListener(kind,e => { if (active && contacts.has(e.pointerId)) resetInput(); });
}
window.addEventListener('keydown',e => {
  if (!active || !popup.open || e.metaKey || e.ctrlKey || e.altKey) return;
  if (e.key === 'Escape') {
    e.preventDefault();
    if (e.repeat || document.fullscreenElement) return;
    if (scene === 'HOME') { popup.close();return; }
    resetInput();tbBack();
    board.focus({preventScroll:true});
    return;
  }
  if (document.activeElement !== board) return;
  if (scene === 'PLAY' && keymap[e.code]) {
    e.preventDefault();
    if (keys.has(e.code) || e.repeat) return;
    wake(true);
    keys.add(e.code);tbKey(keymap[e.code],true);
  } else if (scene !== 'PLAY') {
    const direction = arrows[e.code], enter = e.code === 'Enter' || e.code === 'Space';
    if (!direction && !enter) return;
    e.preventDefault();
    if (!e.repeat || !enter) {
      wake(true);
      tbMenu(direction?.[0] || 0, direction?.[1] || 0, 0, enter);
    }
  }
},true);
window.addEventListener('keyup', e => {
  if (!active || !keys.delete(e.code)) return;
  if (![...keys].some(k => keymap[k] === keymap[e.code])) tbKey(keymap[e.code],false);
});
if (new URLSearchParams(location.search).get('lang') === 'en') byId('lang').click();
if (location.hash === '#play') playNow();
if (location.hash === '#watch') byId('watch').click();
if (location.hash === '#film') byId('film').click();
if (location.hash === '#clear') byId('watch').click();
