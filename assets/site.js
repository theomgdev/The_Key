/* The Key website: theme toggle, reveal-on-scroll, S.M.A.R.T. goal builder. No dependencies, nothing leaves the browser. */
(function () {
  'use strict';
  var d = document, root = d.documentElement;

  /* Theme: dark by default; the choice is the only thing stored (localStorage). */
  function setTheme(t, save) {
    root.setAttribute('data-theme', t);
    var meta = d.querySelector('meta[name="theme-color"]');
    if (meta) meta.setAttribute('content', t === 'light' ? '#F6F1E7' : '#0E1116');
    d.querySelectorAll('[data-theme-toggle]').forEach(function (b) { b.setAttribute('aria-pressed', String(t === 'light')); });
    if (save) try { localStorage.setItem('tk-theme', t); } catch (e) {}
  }
  setTheme(root.getAttribute('data-theme') === 'light' ? 'light' : 'dark');
  d.addEventListener('click', function (e) {
    var b = e.target.closest && e.target.closest('[data-theme-toggle]');
    if (b) setTheme(root.getAttribute('data-theme') === 'light' ? 'dark' : 'light', true);
  });

  /* Reveal on scroll (CSS turns it off for reduced motion). */
  var items = d.querySelectorAll('.reveal');
  if ('IntersectionObserver' in window) {
    var io = new IntersectionObserver(function (es) {
      es.forEach(function (en) { if (en.isIntersecting) { en.target.classList.add('in'); io.unobserve(en.target); } });
    }, { rootMargin: '0px 0px -8% 0px', threshold: 0.12 });
    items.forEach(function (el) { io.observe(el); });
  } else items.forEach(function (el) { el.classList.add('in'); });

  /* Goal builder */
  var gb = d.querySelector('[data-gb]');
  if (!gb) return;
  var form = gb.querySelector('form'), lang = root.lang || 'en';
  var T = function (k) { return gb.getAttribute('data-t-' + k) || ''; };
  var out = {};
  gb.querySelectorAll('[data-o]').forEach(function (el) { out[el.getAttribute('data-o')] = el; });
  var KEYS = ['s', 'm', 'a', 'r', 't'];
  var val = function (n) { var el = form.elements[n]; return el ? String(el.value || '').trim() : ''; };
  var label = function (k) { var dt = gb.querySelector('[data-k="' + k + '"] dt'); return dt ? dt.textContent.slice(1).trim() : k; };

  function horizon() {
    var r = form.querySelector('input[name="horizon"]:checked');
    return r ? r.nextElementSibling.textContent : '';
  }
  function dateInfo() {
    var v = val('t'); if (!/^\d{4}-\d{2}-\d{2}$/.test(v)) return null;
    var p = v.split('-'), dt = new Date(+p[0], p[1] - 1, +p[2]), now = new Date();
    now.setHours(0, 0, 0, 0);
    var days = Math.round((dt - now) / 864e5), txt;
    try { txt = dt.toLocaleDateString(lang, { day: 'numeric', month: 'short', year: 'numeric' }); } catch (e) { txt = v; }
    var left = days < 0 ? T('past') : days === 0 ? T('today') : days === 1 ? T('day') : T('days').replace('{n}', days);
    return { txt: txt, left: left, past: days < 0 };
  }
  function update() {
    var goal = val('goal'), filled = 0, di = dateInfo();
    out.goal.textContent = goal || T('empty');
    out.goal.classList.toggle('is-empty', !goal);
    if (goal) filled++;
    out.hz.textContent = horizon();
    out.due.textContent = di ? di.txt + ' · ' + di.left : '';
    out.due.classList.toggle('is-past', !!(di && di.past));
    KEYS.forEach(function (k) {
      var v = k === 't' ? (di ? di.txt : '') : val(k);
      out[k].textContent = v || '…';
      out[k].parentNode.classList.toggle('on', !!v);
      if (v) filled++;
    });
    var why = val('why'), be = val('become');
    out.why.hidden = !why; out.why.textContent = why;
    out.become.hidden = !be; out.become.textContent = '';
    if (be) { var b = d.createElement('b'); b.textContent = T('tbecome') + ': '; out.become.appendChild(b); out.become.appendChild(d.createTextNode(be)); }
    if (why) filled++; if (be) filled++;
    out.meter.style.width = (filled / 8 * 100) + '%';
    out.score.textContent = T('score').replace('{n}', filled);
  }
  function asText() {
    var di = dateInfo(), lines = [val('goal') || T('empty')];
    lines.push(horizon() + (di ? ' · ' + T('tby') + ' ' + di.txt : ''));
    lines.push('');
    KEYS.forEach(function (k) {
      var v = k === 't' ? (di ? di.txt : '') : val(k);
      if (v) lines.push(k.toUpperCase() + ' · ' + label(k) + ': ' + v);
    });
    if (val('why')) lines.push('', T('twhy') + ': ' + val('why'));
    if (val('become')) lines.push(T('tbecome') + ': ' + val('become'));
    var c = d.querySelector('link[rel="canonical"]');
    lines.push('', '— ' + T('tmade') + (c ? ' · ' + c.href : ''));
    return lines.join('\n');
  }
  function say(msg) { out.status.textContent = ''; setTimeout(function () { out.status.textContent = msg; }, 30); }
  function fallbackCopy(text) {
    var ta = d.createElement('textarea'); ta.value = text; ta.setAttribute('readonly', '');
    ta.className = 'sr'; d.body.appendChild(ta); ta.select();
    var ok = false; try { ok = d.execCommand('copy'); } catch (e) {}
    d.body.removeChild(ta); return ok;
  }
  gb.addEventListener('click', function (e) {
    var a = e.target.closest('[data-act]'); if (!a) return;
    if (a.getAttribute('data-act') === 'reset') { form.reset(); update(); say(''); form.elements.goal.focus(); return; }
    var text = asText();
    if (navigator.clipboard && window.isSecureContext) {
      navigator.clipboard.writeText(text).then(function () { say(T('copied')); }, function () { say(fallbackCopy(text) ? T('copied') : T('copyfail')); });
    } else say(fallbackCopy(text) ? T('copied') : T('copyfail'));
  });
  form.addEventListener('input', update);
  form.addEventListener('change', update);
  form.addEventListener('submit', function (e) { e.preventDefault(); });
  update();
})();
