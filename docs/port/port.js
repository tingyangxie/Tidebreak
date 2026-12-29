(() => {
  const $ = q => document.querySelector(q);
  const all = q => Array.from(document.querySelectorAll(q));
  const dialog = $('#theater'), movie = $('#video'), subtitles = $('#sub');
  let english = false;
  const online = document.documentElement.dataset.edition === 'online';
  const text = (cn, en) => english ? en : cn;
  const clock = seconds => [Math.floor(seconds/60), Math.floor(seconds%60)]
    .map(n => String(n).padStart(2,'0')).join(':');

  $('[data-duration]').textContent = clock(voyage.duration);
  for (const [key, at, cn, en] of voyage.chapters) {
    const link = document.createElement('button');
    link.dataset.time = at;
    link.dataset.chapter = key;
    const moment = document.createElement('time'), label = document.createElement('span');
    moment.textContent = clock(at);
    moment.dateTime = 'PT' + at + 'S';
    label.textContent = cn;
    label.dataset.en = en;
    link.append(moment, label);
    link.onclick = () => play(at);
    $('.chapters').append(link);
  }
  const words = all('[data-en]').map(node => [node,node.textContent,node.dataset.en]);
  function localize() {
    document.documentElement.lang = text('zh-CN','en');
    document.title = text('浪间齐射 · 移動應用程序開發 · 个人项目作业','Tidebreak · Mobile Application Development · Individual Project');
    $('.course span').lang = text('zh-Hant','en');
    words.forEach(([node,cn,en]) => { node.textContent = text(cn,en); });
    $('#lang span').textContent = text('EN','中文');
    $('#lang').setAttribute('aria-label',text('English','中文'));
    $('.menu').setAttribute('aria-label',text('主菜单','Main menu'));
    $('.chapters').setAttribute('aria-label',text('录像章节','Video chapters'));
    $('.callsign span').setAttribute('aria-label',text('浪间齐射','Tidebreak'));
    all('.close').forEach(b => { b.title = text('返回港口','Back to port'); b.setAttribute('aria-label',b.title); });
    all('[data-jump]').forEach(b => {
      const label = text('观看本关','Watch this mission');
      b.title = label;
      b.setAttribute('aria-label',label + ' · ' + b.querySelector('strong').textContent);
    });
    subtitles.value = english ? 'en' : '';
    harbor.label();
    if (document.body.classList.contains('incomplete')) explain();
  }
  function explain() {
    let message = $('#extract');
    if (!message) {
      message = document.createElement('p');
      message.id = 'extract';
      message.setAttribute('role','alert');
      document.body.append(message);
    }
    if (online) {
      message.textContent = text('资源加载失败，请刷新页面或下载完整提交包。', 'Refresh this page or download the offline ZIP.');
      return;
    }
    message.textContent = text('请完整解压，保留 {{game}}、{{videos}} 和 {{source}} 文件夹，再打开 {{entry}}。',
      'Extract the full ZIP. Keep {{game}}, {{videos}} and {{source}} beside {{entry}}.');
  }
  new MutationObserver(() => {
    if (document.body.classList.contains('incomplete')) explain();
  }).observe(document.body,{attributes:true,attributeFilter:['class']});
  $('#lang').onclick = () => { english = !english; localize(); };
  localize();

  function open(panel) {
    panel.showModal();
    panel.scrollTop = 0;
    harbor.resume();
  }
  all('dialog').forEach(panel => {
    panel.querySelector('.close').onclick = () => panel.close();
    panel.addEventListener('click', e => {
      if (e.target !== panel) return;
      const r = panel.getBoundingClientRect();
      if (e.clientX < r.left || e.clientX > r.right || e.clientY < r.top || e.clientY > r.bottom) panel.close();
    });
    panel.addEventListener('close', () => {
      if (panel === dialog) movie.pause();
      harbor.resume();
    });
  });
  $('#launch').onclick = () => open($('#launchPanel'));
  $('#guide').onclick = () => { open($('#guidePanel')); harbor.chart(); };
  all('[data-input]').forEach(tab => tab.onclick = () => {
    $('.controls').classList.toggle('keyboard', tab.dataset.input === 'keyboard');
    all('[data-input]').forEach(t => t.setAttribute('aria-pressed',String(t === tab)));
  });
  if (matchMedia('(pointer: fine)').matches) $('[data-input="keyboard"]').click();
  let copyTimer;
  $('#copy').onclick = async () => {
    const cmd = $('.terminal code');
    try {
      await navigator.clipboard.writeText(cmd.textContent);
      $('#copy').textContent = text('已复制','Copied');
    } catch {
      const range = document.createRange();
      range.selectNodeContents(cmd);
      window.getSelection().removeAllRanges();
      window.getSelection().addRange(range);
      $('#copy').textContent = text('已选中','Selected');
    }
    clearTimeout(copyTimer);
    copyTimer = setTimeout(() => { $('#copy').textContent = text('复制','Copy'); }, 1700);
  };

  // Local file pages cannot fetch WebVTT in every browser. Reuse the same timed text as the MP4.
  const tracks = new Map();
  const caption = $('#caption');
  const smallVideo = matchMedia('(max-width: 760px), (max-height: 540px)');
  let nativePlayer = false;
  function showCue() {
    if (caption.hidden) return;
    const track = tracks.get(subtitles.value);
    const active = track && track.activeCues && track.activeCues[0];
    caption.textContent = active ? active.text : '';
  }
  function updateTracks() {
    const value = $('#walkControls').hidden ? '' : subtitles.value;
    if (value && !tracks.has(value) && window.VTTCue) {
      const track = movie.addTextTrack('subtitles',value === 'en' ? 'English' : '繁體中文',value);
      for (const cue of voyage.cues) track.addCue(new VTTCue(cue[0],cue[1],cue[value === 'en' ? 3 : 2]));
      track.addEventListener('cuechange',showCue);
      tracks.set(value,track);
    }
    // Keep the helm, hull counter and result panel visible on small screens.
    const below = smallVideo.matches && !nativePlayer && !document.fullscreenElement && !document.pictureInPictureElement;
    caption.hidden = !value || !below || !tracks.has(value);
    for (const track of Array.from(movie.textTracks)) {
      if (track.kind === 'subtitles' || track.kind === 'captions')
        track.mode = track === tracks.get(value) ? (below ? 'hidden' : 'showing') : 'disabled';
    }
    showCue();
  }
  smallVideo.addEventListener('change',updateTracks);
  document.addEventListener('fullscreenchange',updateTracks);
  movie.addEventListener('webkitbeginfullscreen',() => { nativePlayer = true; updateTracks(); });
  movie.addEventListener('webkitendfullscreen',() => { nativePlayer = false; updateTracks(); });
  movie.addEventListener('enterpictureinpicture',updateTracks);
  movie.addEventListener('leavepictureinpicture',updateTracks);
  function mark() {
    const list = all('.chapters button');
    let current = list[0];
    for (const btn of list) if (+btn.dataset.time <= movie.currentTime + .02) current = btn;
    for (const btn of list) {
      if (btn === current) btn.setAttribute('aria-current','time');
      else btn.removeAttribute('aria-current');
    }
  }
  function play(at) {
    movie.currentTime = at;
    mark();
    // A README link may open in a new tab without a media gesture.
    movie.play().catch(error => {
      if (!dialog.open || error.name === 'AbortError') return;
      if (error.name === 'NotAllowedError' && !movie.muted) {
        movie.muted = true;
        movie.play().catch(() => movie.focus({preventScroll:true}));
      } else movie.focus({preventScroll:true});
    });
  }
  function showFilm(isIntro, at = 0) {
    const src = isIntro ? $('#film').href : $('#watch').href;
    const name = $(isIntro ? '#film b' : '#watch b').textContent;
    dialog.classList.toggle('trailer-mode', isIntro);
    $('#walkControls').hidden = isIntro;
    $('#movieTitle span').textContent = name;
    movie.setAttribute('aria-label', name);
    $('#direct').href = src;
    $('#direct').title = isIntro ? '{{trailer_name}}' : '{{walkthrough_name}}';
    open(dialog);
    if (movie.src !== src) movie.src = src;
    updateTracks();
    play(at);
  }
  // WebKit may select an in-band MP4 track after loadedmetadata, even when the
  // reader chose subtitles off. Reconcile the choice on the first decoded frame.
  movie.addEventListener('loadedmetadata',updateTracks);
  movie.addEventListener('loadeddata',updateTracks);
  movie.addEventListener('timeupdate',mark);
  movie.addEventListener('seeked',mark);
  movie.addEventListener('error',explain);
  subtitles.onchange = updateTracks;
  let resultLink = location.hash === '#clear';
  for (const id of ['watch','film']) {
    $('#' + id).onclick = event => {
      if (event.metaKey || event.shiftKey || event.ctrlKey || event.altKey) return;
      event.preventDefault();
      showFilm(id === 'film', resultLink ? voyage.chapters.find(row => row[0] === 'clear')[1] : 0);
      resultLink = false;
    };
  }
  all('[data-jump]').forEach(button => button.onclick = () => {
    $('#guidePanel').close();
    showFilm(false, voyage.chapters.find(row => row[0] === button.dataset.jump)[1]);
  });
})();
