// Native media elements can read the original WAV files offline under file://.
// No network, new audio bank, daemon or extension is needed.
function makeAudio(asset) {
  const variants = [4,4,3,3,2,2,2,3,4,3,6,2,2,4,3,2,3,2];
  const weights = [.62,.36,.46,.28,.25,.37,.33,.16,.38,.22,.73,.28,.4,.255,.097,.065,.43,.31];
  const gap = [130,110,220,500,300,500,500,65,500,360,450,320,1000,360,2700,15000,320,350];
  const after = [], picks = [], loop = new Map(), recent = new Set();
  let enabled = true, visible = false, unlocked = false;
  let effects = 1, sea = 1, title = -1, scene = '', speed = 0, rain = 0, night = false;
  const allowed = () => visible && enabled && unlocked && !document.hidden;
  function start(name) {
    const player = new Audio(asset + name + '.wav');
    player.preload = 'auto';
    return player;
  }
  function stop() {
    for (const player of recent) player.pause();
    recent.clear();
    for (const player of loop.values()) player.pause();
  }
  function ambient(name, level, repeat) {
    if (!loop.has(name) && level < .003) return;
    if (!loop.has(name)) {
      const player = start(name);
      player.loop = repeat;
      loop.set(name, player);
    }
    const player = loop.get(name);
    if (level < .003) {
      if (!player.paused) player.pause();
      return;
    }
    const value = Math.min(1, level);
    if (Math.abs(player.volume - value) > .005) player.volume = value;
    if (player.paused && !player.pending && !player.ended && !player.error) {
      player.pending = true;
      player.play().catch(() => { unlocked = false; }).finally(() => { player.pending = false; });
    }
  }
  function refresh() {
    if (!allowed()) return;
    const weight = scene === 'PLAY' ? 1 : scene === 'PAUSED' ? 0 : .38;
    ambient('fx18', (night ? .135 : .17) * sea * weight, true);
    ambient('fx19', Math.min(speed / 105, 1) * .13 * sea * weight, true);
    ambient('fx20', .05 * sea * weight, true);
    ambient('fx21', rain * .19 * sea * weight, true);
    if (title >= 0) ambient('score' + title, .6 * effects, false);
  }
  function one(name, level) {
    if (!allowed() || level <= 0) return;
    if (recent.size >= 14) {
      const prev = recent.values().next().value;
      prev.pause(); recent.delete(prev);
    }
    const player = start(name);
    recent.add(player);
    player.volume = Math.min(1, level);
    const forget = () => recent.delete(player);
    player.onerror = player.onended = forget;
    player.play().catch(forget);
  }
  return {
    wake() { unlocked = true; refresh(); },
    visible(value) { visible = value; if (!value) stop(); else refresh(); },
    update(s, on, fx, env, music, v, wet, moon) {
      if (enabled && !on || scene !== s && s === 'PAUSED') stop();
      if (music !== title && title !== -1) {
        const key = 'score' + title;
        loop.get(key)?.pause();
        loop.delete(key);
      }
      scene = s; enabled = on; effects = fx / 5; sea = env / 5;
      title = music; speed = v; rain = wet; night = moon;
      refresh();
    },
    sample(id, dx, dy) {
      if (!allowed() || effects === 0) return;
      const now = performance.now();
      if (now < after[id]) return;
      after[id] = now + gap[id];
      const pick = picks[id] = ((picks[id] ?? -1) + 1) % variants[id];
      const level = weights[id] * effects / (1 + Math.pow(Math.hypot(dx,dy) / 438,1.65));
      one('fx' + id + (pick ? String.fromCharCode(97 + pick) : ''), level);
    },
    foley(id) {
      one(id < 3 ? 'desk' + id : id < 7 ? 'passage' + (id - 3) : 'guns' + (id - 7), effects * .49);
    }
  };
}
