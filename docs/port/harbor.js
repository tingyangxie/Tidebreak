// Draw the same sky, eight sail poses and wake as Port.java at the reader's aspect ratio.
// The canvas is decorative. Navigation stays in the DOM, including at high zoom.
const harbor = (() => {
  const surface = document.querySelector('#harbor');
  const ctx = surface.getContext('2d', {alpha: false});
  const sea = document.createElement('canvas');
  const reduced = matchMedia('(prefers-reduced-motion: reduce)');
  const narrow = matchMedia('(max-aspect-ratio: 1/1), (max-width: 620px) and (min-height: 510px)');
  const art = {};
  const load = name => new Promise(resolve => {
    const img = new Image();
    img.onload = () => { art[name] = img; resolve(); };
    img.onerror = () => { document.body.classList.add('incomplete'); resolve(); };
    img.src = '{{source}}/app/src/main/assets/' + name + '.png';
  });
  const {sin, cos, min, max, round, floor, exp, abs, PI} = Math;
  let width, height, zoom, tx, ty, px, py, size;
  let frame, previous = 0, time = 0, running = !reduced.matches, loaded = false;
  const X = n => round(tx + n * zoom);
  const Y = n => round(ty + n * zoom);

  function compose() {
    if (!loaded) return;
    const box = surface.getBoundingClientRect();
    const resolution = min(window.devicePixelRatio || 1, 1900 / box.width, 1560 / box.height);
    width = sea.width = surface.width = round(box.width * resolution);
    height = sea.height = surface.height = round(box.height * resolution);
    const portrait = narrow.matches;
    const g = sea.getContext('2d', {alpha: false});
    g.imageSmoothingEnabled = ctx.imageSmoothingEnabled = false;
    zoom = portrait ? min(width / 372, height / 282) : max(width / 880, min(height / 291, max(width / 624, height / 435)));
    // Preserve the lighthouse on the right, letting the sun sit between the title and sails.
    tx = portrait ? width * .315 - 522 * zoom : width * .538 - 522 * zoom;
    tx = Math.min(0, Math.max(width - zoom * 880, tx));
    ty = height * (portrait ? .39 : .418) - 151 * zoom;
    const skyTop = Y(0), seaEnd = Y(360);
    g.drawImage(art.horizon, X(0), skyTop, X(880)-X(0), seaEnd-skyTop);
    // Extend the sky and water with their own edge colors on tall phones.
    if (skyTop > 0) {
      g.drawImage(art.horizon, 0, 0, 880, 1, X(0), 0, X(880)-X(0), skyTop+1);
      const sky = g.createLinearGradient(0,0,0,skyTop + 20*zoom);
      sky.addColorStop(0, '#113565'); sky.addColorStop(1, '#11356500');
      g.fillStyle = sky; g.fillRect(0,0,width,skyTop + 20*zoom);
    }
    if (seaEnd < height) {
      let turn = 0;
      for (let y = seaEnd; y < height;) {
        const block = round(74 * zoom);
        g.save(); g.translate(0, y + (turn % 2 ? 0 : block)); g.scale(1, turn % 2 ? 1 : -1);
        g.drawImage(art.horizon, 0, 286, 880, 74, X(0), 0, X(880)-X(0), block);
        g.restore(); y += block; turn++;
      }
      const water = g.createLinearGradient(0, seaEnd, 0, height);
      water.addColorStop(0, '#06495800'); water.addColorStop(1, '#074456ed');
      g.fillStyle = water; g.fillRect(0, seaEnd, width, height-seaEnd);
    }
    const band = g.createLinearGradient(0, Y(220), 0, height);
    band.addColorStop(0, '#3ceadb00'); band.addColorStop(1, '#07455933');
    g.fillStyle = band; g.fillRect(0, Y(220), width, height);
    if (portrait) {
      const menu = document.querySelector('.menu').getBoundingClientRect();
      const title = document.querySelector('.brand').getBoundingClientRect();
      const top = title.bottom * resolution, bottom = menu.top * resolution;
      size = min(width / 357, (bottom - top - 18) / 187, height / 486);
      size = max(size, .4);
      px = width * .52;
      py = min(bottom - size * 14, max(Y(238), height * .614));
      size = min(size, max(.3, (py - top - 16 * resolution)/173));
    } else {
      size = min(width / 581, height / 333);
      px = width * .727;
      py = max(height * .842, Y(237));
    }
    paint();
  }

  function sky() {
    const lamp = X(718), top = Y(86), glow = (.5 + .5 * sin(time * 1.35));
    if (glow > .45) {
      ctx.fillStyle = 'rgba(255,226,153,' + ((glow - .45) * .25) + ')';
      ctx.beginPath();
      ctx.moveTo(lamp,top);
      ctx.lineTo(lamp - zoom * 198, top + zoom * (4 + 18 * cos(time * .66)));
      ctx.lineTo(lamp - zoom * 198, top + zoom * (-14 + 18 * cos(time * .66)));
      ctx.fill();
    }
    ctx.globalAlpha = .23 + glow * .45;
    const radius = zoom * (20 + 6 * glow);
    ctx.drawImage(art.glow, lamp-radius, top-radius, 2*radius, 2*radius);
    ctx.globalAlpha = 1;
    ctx.lineWidth = max(1.2, zoom);
    ctx.strokeStyle = '#223648';
    for (let k = 0; k < 7; k++) {
      const u = (k * 52 + 11 * time) % 210;
      const x = X(546 + u * .54 + 13 * sin(k * 5 + time * .17));
      const y = Y(89 - sin(u * PI / 210) * 27 + 23 * cos(k * 4.7 + time * .23));
      const span = zoom * (3 + k % 3), wing = zoom * (1.3 + sin(time*4.9+k));
      ctx.globalAlpha = min(1, min(u,210-u) / 24) * .73;
      ctx.beginPath();
      for (const j of [-1, 1]) {
        ctx.moveTo(x,y); ctx.lineTo(x+j*span*.7,y-wing); ctx.lineTo(x+j*span,y-wing*.71);
      }
      ctx.stroke();
    }
    for (let k = 0; k < 108; k++) {
      const u = (k * 43.37 + time * (3 + k % 4)) % 400;
      const blink = .5 + .5 * sin(k * 1.95 + time * 2);
      ctx.fillStyle = abs(130-u) < 86 ? '#fff7b5' : '#9beddb';
      ctx.globalAlpha = blink * .66 * min(1, min(u,400-u)/31);
      ctx.fillRect(X(314 + u), Y(220 + (k * 31 % 136)), round(zoom*(1 + blink*(3+k%15))), max(1,round(zoom)));
    }
    ctx.globalAlpha = 1;
  }

  function clipper() {
    const pose = floor(time * 7) & 7;
    const ox = (pose % 4) * 248, oy = floor(pose / 4) * 192;
    const x = round(px + 2 * size * sin(time*.87));
    const y = round(py + size * 2.7 * sin(time*1.63));
    const roll = .013 * sin(time*1.63 - .88);
    ctx.save();
    ctx.translate(x,y);
    ctx.scale(size,size);
    // Short reflected bands, occluded by the moving foam at the waterline.
    for (let k = 0; k < 13; k++) {
      const dx = 16 + sin(time * 1.34 + k * .76) * (3 + k * 1.1);
      ctx.fillStyle = '#032432'; ctx.globalAlpha = .62 - .046*k;
      ctx.fillRect(dx-79+2*k,4*k-1,158-4*k,4.1);
      ctx.globalAlpha = .34-.025*k;
      ctx.drawImage(art.clipper, ox+33,oy+171-6*k,190,5,dx-95,4*k+1,190,3);
    }
    ctx.save(); ctx.globalAlpha = 1; ctx.rotate(roll);
    ctx.drawImage(art.clipper,ox,oy,248,192,-124,-177,248,192);
    ctx.restore();
    for (let i = 0; i < 136; i++) {
      const q = (i * .6180339 + time * .21) % 1, dx = q*292-84;
      const bow = exp(-(((dx+62)/15)**2)), wake = exp(-(((dx-81)/52)**2));
      const lift = (.5 + .5 * sin(7*time + i*1.531)) * (2 + 15*bow + 7*wake);
      const dy = sin(q * 22 + time)*2 + i%6 - lift + roll*dx;
      ctx.globalAlpha = min(1, min(q,1-q)*6)*(.39 + bow*.56 + wake*.47);
      ctx.fillStyle = i % 4 ? '#fffbd8' : '#74ffe7';
      ctx.fillRect(round(dx),round(dy),2+i%9,1+i%2);
    }
    ctx.restore();
  }
  function paint() {
    if (!loaded) return;
    ctx.drawImage(sea, 0, 0);
    sky();
    clipper();
  }
  function animate(t) {
    if (!previous || t - previous >= 1000/30 - 1) {
      time += previous ? min(.1,(t-previous)/1000) : 0;
      paint(); previous = t;
    }
    frame = requestAnimationFrame(animate);
  }
  function resume() {
    cancelAnimationFrame(frame); previous = 0;
    if (loaded && running && !document.hidden && !document.querySelector('dialog[open]'))
      frame = requestAnimationFrame(animate);
  }
  const motion = document.querySelector('#motion');
  function label() {
    const en = document.documentElement.lang === 'en';
    motion.firstElementChild.className = 'glyph ' + (running ? 'pause' : 'play');
    motion.title = en ? (running ? 'Pause harbor' : 'Animate harbor') : (running ? '暂停海面动画' : '播放海面动画');
    motion.setAttribute('aria-label', motion.title);
  }
  motion.onclick = () => { running = !running; label(); resume(); };
  reduced.addEventListener('change', () => { running = !reduced.matches; label(); resume(); });
  document.addEventListener('visibilitychange', resume);
  new ResizeObserver(compose).observe(surface);
  Promise.all(['horizon','glow','clipper'].map(load)).then(() => {
    loaded = !!(art.horizon && art.clipper && art.glow);
    compose(); resume();
  });
  // Mission vignettes share the game map textures and ship headings from Menus.vista.
  let charts;
  async function chart() {
    if (!charts) charts = Promise.all(['ocean0','ocean1','ocean2','rescue','fleet','pennants'].map(load));
    await charts;
    document.querySelectorAll('.vista canvas').forEach((c,i) => {
      if (!art['ocean'+i] || !art.rescue || !art.fleet || !art.pennants) return;
      const a = c.getContext('2d');
      a.imageSmoothingEnabled = false;
      a.drawImage(art['ocean'+i],45,27,403,210,0,0,224,98);
      if (i === 1) {
        a.drawImage(art.rescue,0,0,96,96,89,-3,104,104);
        a.drawImage(art.rescue,96,0,48,48,42,23,60,60);
      } else {
        const k = 28 + (i === 2 ? 128 : 64), flag = k * 8 + 2;
        a.translate(112,64); a.scale(1.52,1.52);
        a.drawImage(art.fleet,k%8*96,floor(k/8)*96,96,96,-48,-55,96,96);
        a.drawImage(art.pennants,flag%32*52,floor(flag/32)*36,52,36,-26,-49,52,36);
        a.resetTransform();
      }
    });
  }
  return {resume, label, chart};
})();
