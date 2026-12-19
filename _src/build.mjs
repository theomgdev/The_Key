// Static page generator for the The Key website. Run: node _src/build.mjs
// No dependencies. Writes HTML, sitemap.xml into the repository root.
import { writeFileSync, mkdirSync } from 'node:fs';
import { createHash } from 'node:crypto';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import en from './content-en.mjs';
import tr from './content-tr.mjs';

const ROOT = join(dirname(fileURLToPath(import.meta.url)), '..');
const SITE = 'https://theomgdev.github.io/The_Key/';
const REPO = 'https://github.com/theomgdev/The_Key';
const DL = REPO + '/releases/latest';
const VERSION = '2.0';
const UPDATED = new Date().toISOString().slice(0, 10);

const PATHS = {
  en: { home: '', builder: 'goal-builder/', privacy: 'privacy/' },
  tr: { home: 'tr/', builder: 'tr/hedef-olusturucu/', privacy: 'tr/gizlilik/' },
};

const esc = (s) => String(s).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
const strip = (s) => String(s).replace(/<[^>]+>/g, '');

// Inline boot script: applies saved theme before paint, flags JS for progressive enhancement.
const BOOT = "(function(d){d.classList.add('js');try{var t=localStorage.getItem('tk-theme');if(t==='light'||t==='dark')d.setAttribute('data-theme',t)}catch(e){}})(document.documentElement)";
const BOOT_HASH = createHash('sha256').update(BOOT).digest('base64');
const CSP = `default-src 'none'; script-src 'self' 'sha256-${BOOT_HASH}'; style-src 'self'; img-src 'self' data:; manifest-src 'self'; base-uri 'none'; form-action 'none'`;

const LOGO = (cls = 'logo') => `<svg class="${cls}" viewBox="0 0 24 24" aria-hidden="true" focusable="false"><rect width="24" height="24" rx="5.5" class="logo-bg"/><g class="logo-k"><circle cx="7.6" cy="12" r="3.6"/><path d="M11.2 12H19.6"/><path d="M14.6 12l1.5 2.6 3.1-2.6"/></g><circle cx="7.6" cy="12" r="1.1" class="logo-dot"/></svg>`;

const SPRITE = `<svg class="sprite" aria-hidden="true" focusable="false"><defs>
<symbol id="i-dl" viewBox="0 0 24 24"><path d="M12 4v11m0 0-4.5-4.5M12 15l4.5-4.5M5 19.5h14"/></symbol>
<symbol id="i-arrow" viewBox="0 0 24 24"><path d="M5 12h14m0 0-5.5-5.5M19 12l-5.5 5.5"/></symbol>
<symbol id="i-check" viewBox="0 0 24 24"><path d="m5 12.5 4.2 4.2L19 7"/></symbol>
<symbol id="i-sun" viewBox="0 0 24 24"><circle cx="12" cy="12" r="4"/><path d="M12 2.5v2.2M12 19.3v2.2M4.6 4.6l1.6 1.6M17.8 17.8l1.6 1.6M2.5 12h2.2M19.3 12h2.2M4.6 19.4l1.6-1.6M17.8 6.2l1.6-1.6"/></symbol>
<symbol id="i-moon" viewBox="0 0 24 24"><path d="M20 14.5A8 8 0 0 1 9.5 4a8 8 0 1 0 10.5 10.5Z"/></symbol>
<symbol id="i-gh" viewBox="0 0 24 24"><path class="fill" d="M12 1.8a10.2 10.2 0 0 0-3.2 19.9c.5.1.7-.2.7-.5v-1.8c-2.8.6-3.4-1.2-3.4-1.2-.5-1.2-1.1-1.5-1.1-1.5-.9-.6.1-.6.1-.6 1 .1 1.6 1 1.6 1 .9 1.6 2.4 1.1 3 .9.1-.7.4-1.1.6-1.4-2.3-.3-4.6-1.1-4.6-5 0-1.1.4-2 1-2.7-.1-.3-.4-1.3.1-2.7 0 0 .9-.3 2.8 1a9.6 9.6 0 0 1 5.1 0c1.9-1.3 2.8-1 2.8-1 .6 1.4.2 2.4.1 2.7.6.7 1 1.6 1 2.7 0 3.9-2.4 4.7-4.6 5 .4.3.7.9.7 1.9v2.8c0 .3.2.6.7.5A10.2 10.2 0 0 0 12 1.8Z"/></symbol>
<symbol id="i-lock" viewBox="0 0 24 24"><rect x="5" y="10.5" width="14" height="10" rx="2.5"/><path d="M8.5 10.5V7.8a3.5 3.5 0 0 1 7 0v2.7"/></symbol>
<symbol id="i-eye" viewBox="0 0 24 24"><path d="M2.5 12S6 5.5 12 5.5 21.5 12 21.5 12 18 18.5 12 18.5 2.5 12 2.5 12Z"/><circle cx="12" cy="12" r="2.8"/><path d="M4 20 20 4"/></symbol>
<symbol id="i-code" viewBox="0 0 24 24"><path d="m8.5 7-5 5 5 5m7-10 5 5-5 5"/></symbol>
<symbol id="i-globe" viewBox="0 0 24 24"><circle cx="12" cy="12" r="9"/><path d="M3 12h18M12 3c2.6 2.6 3.8 5.6 3.8 9s-1.2 6.4-3.8 9c-2.6-2.6-3.8-5.6-3.8-9S9.4 5.6 12 3Z"/></symbol>
<symbol id="i-chat" viewBox="0 0 24 24"><path d="M4 5.5h16v10H10l-4.5 4v-4H4z"/></symbol>
<symbol id="i-bug" viewBox="0 0 24 24"><rect x="7" y="7.5" width="10" height="12" rx="5"/><path d="M12 11v8.5M7 13H3.5M20.5 13H17M7.5 9 5 6.5M16.5 9 19 6.5M7.3 17 4.5 19.5M16.7 17l2.8 2.5M9.5 7.5a2.5 2.5 0 0 1 5 0"/></symbol>
<symbol id="i-book" viewBox="0 0 24 24"><path d="M4 5.5A2.5 2.5 0 0 1 6.5 3H20v15H6.5A2.5 2.5 0 0 0 4 20.5zm0 15A2.5 2.5 0 0 0 6.5 23H20v-5"/></symbol>
</defs></svg>`;

const icon = (id, cls = 'ic') => `<svg class="${cls}" aria-hidden="true" focusable="false"><use href="#i-${id}"/></svg>`;

// ---------- Phone illustrations (decorative; summarised by aria-label) ----------
const phone = (inner, label, cls = '') =>
  `<div class="ph${cls ? ' ' + cls : ''}" role="img" aria-label="${esc(label)}"><div class="ph-scr"><div class="ph-bar"><span>9:41</span><i></i></div>${inner}</div></div>`;

const phToday = (p) => `<div class="ph-h"><small>${p.day}</small><b>${p.title}</b></div>
<div class="ph-key"><small>◆ ${p.keyLabel}</small><b>${p.key}</b><span class="ph-tag">${p.keyTag}</span></div>
<div class="ph-sub">${p.focus}</div>
<ul class="ph-list">${p.items.map(([t, d]) => `<li${d ? ' class="done"' : ''}><i></i>${t}</li>`).join('')}</ul>
<div class="ph-habit"><span>${p.habit}</span><span class="ph-streak"><i></i><i></i><i></i><i class="miss"></i><i></i><i></i><i></i> ${p.streak}</span></div>
<div class="ph-mini"><span>${p.goalLabel}</span><b>62%</b><div class="ph-prog"><i></i></div></div>
<div class="ph-add"><span>${p.add}</span><span class="ph-chips">${p.chips.map((c) => `<em>${c}</em>`).join('')}</span></div>`;

const phGoals = (p) => `<div class="ph-h"><b>${p.title}</b></div>
<div class="ph-tabs">${p.tabs.map((t, i) => `<span${i === 0 ? ' class="on"' : ''}>${t}</span>`).join('')}</div>
<div class="ph-goal"><b>${p.goal}</b>
<div class="ph-smart"><span>S</span><span>M</span><span>A</span><span>R</span><span>T</span></div>
<p><small>${p.why}</small>${p.whyText}</p><p><small>${p.become}</small>${p.becomeText}</p>
<div class="ph-prog"><i></i></div><small class="ph-pl">${p.progress} · 62%</small></div>
<ul class="ph-list">${p.steps.map(([t, d]) => `<li${d ? ' class="done"' : ''}><i></i>${t}</li>`).join('')}</ul>`;

const phMatrix = (p) => `<div class="ph-h"><b>${p.title}</b></div>
<div class="ph-mx">${p.q.map(([h, ...t], i) => `<div class="q${i + 1}"><small>${h}</small>${t.map((x) => `<span>${x}</span>`).join('')}</div>`).join('')}</div>`;

const phChat = (p) => `<div class="ph-h"><b>${p.title}</b><small class="ph-via">${p.via}</small></div>
<div class="ph-chat"><p class="me">${p.user}</p><div class="ai"><p>${p.ai}</p><ol>${p.order.map((o) => `<li>${o}</li>`).join('')}</ol>
<div class="ph-btns"><span class="ok">${p.apply}</span><span>${p.keep}</span></div></div>
<p class="me">${p.user2}</p><div class="ai short"><p>${p.ai2}</p></div></div>
<div class="ph-foot">${icon('lock', 'ic ic-xs')} ${p.foot}</div>`;

// ---------- Shared chrome ----------
function head(c, { title, description, path, alt, root, ogImage, jsonld }) {
  const url = SITE + path;
  return `<!doctype html>
<html lang="${c.lang}" data-theme="dark">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">
<meta http-equiv="Content-Security-Policy" content="${CSP}">
<meta name="referrer" content="strict-origin-when-cross-origin">
<title>${esc(title)}</title>
<meta name="description" content="${esc(description)}">
<link rel="canonical" href="${url}">
${alt ? `<link rel="alternate" hreflang="en" href="${SITE + alt.en}">
<link rel="alternate" hreflang="tr" href="${SITE + alt.tr}">
<link rel="alternate" hreflang="x-default" href="${SITE + alt.en}">` : ''}
<meta name="theme-color" content="#0E1116">
<meta name="color-scheme" content="dark light">
<link rel="icon" href="${root}favicon.svg" type="image/svg+xml">
<link rel="icon" href="${root}icon-32.png" type="image/png" sizes="32x32">
<link rel="apple-touch-icon" href="${root}apple-touch-icon.png">
<link rel="manifest" href="${root}manifest.webmanifest">
<meta property="og:type" content="website">
<meta property="og:site_name" content="The Key">
<meta property="og:title" content="${esc(title)}">
<meta property="og:description" content="${esc(description)}">
<meta property="og:url" content="${url}">
<meta property="og:locale" content="${c.locale}">
<meta property="og:locale:alternate" content="${c.lang === 'en' ? 'tr_TR' : 'en_US'}">
<meta property="og:image" content="${SITE + ogImage}">
<meta property="og:image:width" content="1200">
<meta property="og:image:height" content="630">
<meta property="og:image:alt" content="${esc(c.footer.tagline)}">
<meta name="twitter:card" content="summary_large_image">
<link rel="stylesheet" href="${root}assets/site.css">
<script>${BOOT}</script>
<script src="${root}assets/site.js" defer></script>
${jsonld.map((j) => `<script type="application/ld+json">${JSON.stringify(j)}</script>`).join('\n')}
</head>`;
}

function header(c, { root, homeHref, otherHref, onHome }) {
  const nav = c.ui.nav.map(([h, t]) => `<li><a href="${onHome ? h : homeHref + h}">${t}</a></li>`).join('');
  return `<a class="skip" href="#main">${c.ui.skip}</a>
${SPRITE}
<header class="top"><div class="wrap top-in">
<a class="brand" href="${homeHref || './'}" aria-label="The Key · ${esc(c.ui.home)}">${LOGO()}<span>The Key</span></a>
<nav class="nav" aria-label="${esc(c.ui.navLabel)}"><ul>${nav}</ul></nav>
<div class="top-act">
<a class="lang" href="${otherHref}" hreflang="${c.other.lang}" lang="${c.other.lang}" title="${esc(c.ui.langSwitch)}"><span class="sr">${c.other.name}</span><span aria-hidden="true">${c.other.label}</span></a>
<button class="theme" type="button" aria-label="${esc(c.ui.theme)}" aria-pressed="false" data-theme-toggle>${icon('sun', 'ic ic-sun')}${icon('moon', 'ic ic-moon')}</button>
<a class="btn btn-sm" href="${DL}">${icon('dl')}<span>${c.ui.download}</span></a>
</div></div></header>`;
}

function footer(c, { builderHref, privacyHref, otherHref }) {
  const local = { '@builder': builderHref, '@privacy': privacyHref };
  const cols = c.footer.cols.map(([h, links]) => `<div><h2>${h}</h2><ul>${links.map(([u, t]) => `<li><a href="${local[u] || u}">${t}</a></li>`).join('')}</ul></div>`).join('');
  return `<footer class="foot"><div class="wrap foot-in">
<div class="foot-brand">${LOGO()}<p><b>The Key</b><br>${c.footer.tagline}</p></div>
${cols}
<div><h2 lang="${c.other.lang}">${c.other.name}</h2><ul><li><a href="${otherHref}" hreflang="${c.other.lang}" lang="${c.other.lang}">${c.other.lang === 'tr' ? 'Türkçe sürüm' : 'English version'}</a></li></ul></div>
</div><div class="wrap foot-small"><p>${c.footer.small}</p><p>${c.footer.made}</p></div></footer>`;
}

// ---------- Goal builder ----------
function builderForm(c) {
  const g = c.gb;
  const field = (k, type = 'text') => `<div class="fld fld-${k}"><label for="gb-${k}"><b class="lt">${k.toUpperCase()}</b>${g[k]} <span class="hint">${g[k + 'Hint']}</span></label>
<input id="gb-${k}" name="${k}" type="${type}"${g[k + 'Ph'] ? ` placeholder="${esc(g[k + 'Ph'])}"` : ''} autocomplete="off"${type === 'text' ? ' maxlength="160"' : ''}></div>`;
  const data = ['copied', 'copyFail', 'score', 'days', 'day', 'today', 'past', 'tWhy', 'tBecome', 'tBy', 'tMade', 'empty']
    .map((k) => ` data-t-${k.toLowerCase()}="${esc(g[k])}"`).join('');
  return `<div class="gb"${data} data-gb>
<form class="gb-form" novalidate>
<fieldset><legend><span>1</span>${g.legend1}</legend>
<div class="fld"><label for="gb-goal">${g.goal}</label><input id="gb-goal" name="goal" type="text" placeholder="${esc(g.goalPh)}" autocomplete="off" maxlength="120"></div>
<fieldset class="seg"><legend>${g.horizon}</legend>${g.horizons.map(([v, t], i) => `<label><input type="radio" name="horizon" value="${v}"${i === 0 ? ' checked' : ''}><span>${t}</span></label>`).join('')}</fieldset>
</fieldset>
<fieldset><legend><span>2</span>${g.legend2}</legend>
${field('s')}${field('m')}${field('a')}${field('r')}${field('t', 'date')}
</fieldset>
<fieldset><legend><span>3</span>${g.legend3}</legend>
<div class="fld"><label for="gb-why">${g.why}</label><textarea id="gb-why" name="why" rows="2" placeholder="${esc(g.whyPh)}" maxlength="280"></textarea></div>
<div class="fld"><label for="gb-become">${g.become}</label><input id="gb-become" name="become" type="text" placeholder="${esc(g.becomePh)}" autocomplete="off" maxlength="160"></div>
</fieldset>
</form>
<div class="gb-side">
<article class="gb-card" aria-label="${esc(g.cardLabel)}">
<div class="gb-top"><span class="gb-hz" data-o="hz">${g.horizons[0][1]}</span><span class="gb-due" data-o="due"></span></div>
<h3 class="gb-title is-empty" data-o="goal">${g.empty}</h3>
<dl class="gb-smart">${['s', 'm', 'a', 'r', 't'].map((k) => `<div data-k="${k}"><dt><b>${k.toUpperCase()}</b>${g[k]}</dt><dd data-o="${k}">…</dd></div>`).join('')}</dl>
<blockquote class="gb-why" data-o="why" hidden></blockquote>
<p class="gb-become" data-o="become" hidden></p>
<div class="gb-meter" aria-hidden="true"><i data-o="meter"></i></div>
<p class="gb-score" data-o="score"></p>
</article>
<div class="gb-actions"><button class="btn" type="button" data-act="copy">${icon('check')}<span>${g.copy}</span></button><button class="btn btn-ghost" type="button" data-act="reset">${g.reset}</button></div>
<p class="gb-status" role="status" aria-live="polite" data-o="status"></p>
</div>
</div>`;
}

const sec = (id, eyebrow, h2, lead, body, cls = '') => `<section id="${id}" class="sec${cls ? ' ' + cls : ''}" aria-labelledby="${id}-h"><div class="wrap">
<header class="sec-h reveal"><p class="eb">${eyebrow}</p><h2 id="${id}-h">${h2}</h2>${lead ? `<p class="lead">${lead}</p>` : ''}</header>
${body}</div></section>`;

// ---------- JSON-LD ----------
const appLd = (c, path) => ({
  '@context': 'https://schema.org',
  '@type': 'SoftwareApplication',
  name: 'The Key',
  alternateName: c.lang === 'tr' ? 'The Key hedef uygulaması' : 'The Key goal app',
  description: c.home.description,
  url: SITE + path,
  image: SITE + 'icon-512.png',
  screenshot: SITE + (c.lang === 'tr' ? 'og-image-tr.png' : 'og-image.png'),
  applicationCategory: 'ProductivityApplication',
  applicationSubCategory: 'Goal setting & to-do list',
  operatingSystem: 'Android 4.0 or later',
  softwareVersion: VERSION,
  inLanguage: ['en', 'tr'],
  isAccessibleForFree: true,
  downloadUrl: DL,
  installUrl: DL,
  codeRepository: REPO,
  offers: { '@type': 'Offer', price: '0', priceCurrency: 'USD', availability: 'https://schema.org/InStock' },
  author: { '@type': 'Person', name: 'theomgdev', url: 'https://theomgdev.github.io/' },
  featureList: c.features.list.join(', '),
});
const faqLd = (c) => ({
  '@context': 'https://schema.org',
  '@type': 'FAQPage',
  inLanguage: c.lang,
  mainEntity: c.faq.items.map(([q, a]) => ({ '@type': 'Question', name: q, acceptedAnswer: { '@type': 'Answer', text: strip(a) } })),
});
const siteLd = (c) => ({ '@context': 'https://schema.org', '@type': 'WebSite', name: 'The Key', url: SITE, inLanguage: c.lang });

// ---------- Pages ----------
function home(c) {
  const p = PATHS[c.lang];
  const root = c.lang === 'en' ? '' : '../';
  const otherHref = c.lang === 'en' ? 'tr/' : '../';
  const builderHref = c.lang === 'en' ? 'goal-builder/' : 'hedef-olusturucu/';
  const m = c.method, s = c.science, f = c.features, ai = c.ai, t = c.tiny, pr = c.privacy, b = c.builder, q = c.faq, cm = c.community;
  const ph = c.phones;
  const shotPhones = {
    today: phone(phToday(ph.today), f.shots[0][1] + ': ' + f.shots[0][2]),
    goals: phone(phGoals(ph.goals), f.shots[1][1] + ': ' + f.shots[1][2], 'ph-light'),
    matrix: phone(phMatrix(ph.matrix), f.shots[2][1] + ': ' + f.shots[2][2]),
    chat: phone(phChat(ph.chat), f.shots[3][1] + ': ' + f.shots[3][2]),
  };
  const ticks = [4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16];
  const privIcons = ['lock', 'eye', 'code', 'globe'];
  const comIcons = ['gh', 'chat', 'bug', 'book'];

  return `${head(c, { title: c.home.title, description: c.home.description, path: p.home, alt: { en: PATHS.en.home, tr: PATHS.tr.home }, root, ogImage: c.lang === 'tr' ? 'og-image-tr.png' : 'og-image.png', jsonld: [siteLd(c), appLd(c, p.home), faqLd(c)] })}
<body>
${header(c, { root, homeHref: './', otherHref, onHome: true })}
<main id="main">
<section class="hero" aria-labelledby="hero-h"><div class="wrap hero-in">
<div class="hero-copy">
<p class="eb">${c.hero.eyebrow}</p>
<h1 id="hero-h">${c.hero.h1}</h1>
<p class="lead">${c.hero.lead}</p>
<div class="ctas"><a class="btn btn-lg" href="${DL}">${icon('dl')}<span>${c.hero.cta}</span></a><a class="btn btn-ghost btn-lg" href="${REPO}">${icon('gh')}<span>${c.hero.cta2}</span></a></div>
<p class="hero-note"><span class="pip"></span>${c.hero.note}</p>
<p class="hero-tip">${c.hero.obtainium}</p>
</div>
<div class="hero-art">
<svg class="bigkey" viewBox="0 0 24 24" aria-hidden="true" focusable="false"><circle cx="7.6" cy="12" r="3.6" pathLength="1"/><path d="M11.2 12H19.6" pathLength="1"/><path class="bit" d="M14.6 12l1.5 2.6 3.1-2.6" pathLength="1"/></svg>
${phone(phToday(ph.today), c.hero.phoneLabel, 'ph-hero')}
</div>
</div>
<ul class="strip wrap" aria-label="${esc(c.hero.note)}">${c.strip.map((x) => `<li>${icon('check')}${x}</li>`).join('')}</ul>
</section>

${sec('method', m.eyebrow, m.h2, m.lead, `<ol class="flow">${m.steps.map(([h, d], i) => `<li class="step reveal"><span class="n">${String(i + 1).padStart(2, '0')}</span><div><h3>${h}</h3><p>${d}</p></div></li>`).join('')}</ol>
<p class="fine">${m.disclaimer}</p>`, 'sec-method')}

${sec('science', s.eyebrow, s.h2, s.lead, `<div class="cards">${s.cards.map(([h, cite, idea, app]) => `<article class="card reveal"><h3>${h}</h3><p class="cite">${cite}</p><p>${idea}</p><p class="in-app"><span>${s.label}</span>${app}</p></article>`).join('')}</div>`)}

${sec('features', f.eyebrow, f.h2, f.lead, `<div class="shots">${f.shots.map(([k, h, d]) => `<figure class="shot reveal">${shotPhones[k]}<figcaption><h3>${h}</h3><p>${d}</p></figcaption></figure>`).join('')}</div>
<div class="box reveal"><h3>${f.listTitle}</h3><ul class="ticks">${f.list.map((x) => `<li>${icon('check')}${x}</li>`).join('')}</ul></div>`, 'sec-features')}

${sec('ai', ai.eyebrow, ai.h2, ai.lead, `<div class="ai-grid">
<div class="reveal"><ul class="ticks ticks-1">${ai.can.map((x) => `<li>${icon('check')}${x}</li>`).join('')}</ul></div>
<div class="reveal">
<div class="route" role="group" aria-label="${esc(ai.flow.phone + ' → ' + ai.flow.provider)}">
<div class="node"><b>${ai.flow.phone}</b><small>${icon('lock', 'ic ic-xs')} ${ai.flow.phoneSub}</small></div>
<div class="wire" aria-hidden="true"><i></i></div>
<div class="node"><b>${ai.flow.provider}</b><small>${ai.flow.providerSub}</small></div>
<div class="node node-x"><b><s>${ai.flow.us}</s></b><small>${ai.flow.usSub}</small></div>
</div>
<h3 class="mini-h">${ai.providersTitle}</h3>
<ul class="chips">${ai.providers.map((x) => `<li>${x}</li>`).join('')}</ul>
<p class="note">${ai.note}</p>
</div></div>`, 'sec-ai')}

${sec('tiny', t.eyebrow, t.h2, t.lead, `<div class="tiny-grid">
<figure class="bars reveal"><figcaption class="sr">${t.barsLabel}</figcaption>
<div class="bar-row"><span class="bl">${t.old}</span><div class="bar"><i class="b-old"></i></div><span class="bv">${t.oldSize}</span></div>
<div class="bar-row is-now"><span class="bl">${t.now}</span><div class="bar"><i class="b-new"></i></div><span class="bv">${t.nowSize}</span></div>
</figure>
<div class="range reveal"><h3>${t.rangeTitle}</h3><p>${t.rangeSub}</p>
<ol class="ruler" aria-hidden="true">${ticks.map((v) => `<li><span>${v === 4 ? '4.0' : v}</span></li>`).join('')}</ol></div>
<ul class="stats reveal">${t.stats.map(([n, l]) => `<li><b>${n}</b><span>${l}</span></li>`).join('')}</ul>
</div>`)}

${sec('privacy', pr.eyebrow, pr.h2, '', `<ul class="priv">${pr.items.map(([h, d], i) => `<li class="reveal">${icon(privIcons[i], 'ic ic-lg')}<h3>${h}</h3><p>${d}</p></li>`).join('')}</ul>`, 'sec-privacy')}

${sec('builder', b.eyebrow, b.h2, b.lead, `${builderForm(c)}
<p class="more"><a href="${builderHref}">${b.more} ${icon('arrow')}</a></p>`, 'sec-builder')}

${sec('faq', q.eyebrow, q.h2, '', `<div class="faq">${q.items.map(([qq, a]) => `<details class="reveal"><summary>${qq}</summary><p>${a}</p></details>`).join('')}</div>`)}

${sec('community', cm.eyebrow, cm.h2, cm.lead, `<ul class="links">${cm.cards.map(([u, h, d], i) => `<li class="reveal"><a href="${u}">${icon(comIcons[i], 'ic ic-lg')}<b>${h}</b><span>${d}</span>${icon('arrow', 'ic go')}</a></li>`).join('')}</ul>`)}

<section class="final" aria-labelledby="final-h"><div class="wrap final-in reveal">
${LOGO('logo logo-xl')}
<h2 id="final-h">${c.final.h2}</h2><p class="lead">${c.final.lead}</p>
<div class="ctas"><a class="btn btn-lg" href="${DL}">${icon('dl')}<span>${c.hero.cta}</span></a><a class="btn btn-ghost btn-lg" href="${REPO}">${icon('gh')}<span>${c.hero.cta2}</span></a></div>
<p class="hero-note"><span class="pip"></span>${c.hero.note}</p>
</div></section>
</main>
${footer(c, { builderHref, privacyHref: c.lang === 'en' ? 'privacy/' : 'gizlilik/', otherHref })}
</body>
</html>
`;
}

function builderPage(c) {
  const p = PATHS[c.lang];
  const root = c.lang === 'en' ? '../' : '../../';
  const homeHref = c.lang === 'en' ? '../' : '../';
  const otherHref = c.lang === 'en' ? '../tr/hedef-olusturucu/' : '../../goal-builder/';
  const x = c.builderExtra;
  const crumbs = {
    '@context': 'https://schema.org', '@type': 'BreadcrumbList',
    itemListElement: [
      { '@type': 'ListItem', position: 1, name: 'The Key', item: SITE + PATHS[c.lang].home },
      { '@type': 'ListItem', position: 2, name: c.builderPage.crumb, item: SITE + p.builder },
    ],
  };
  const webapp = {
    '@context': 'https://schema.org', '@type': 'WebApplication', name: x.h1, url: SITE + p.builder,
    description: c.builderPage.description, applicationCategory: 'ProductivityApplication', operatingSystem: 'Any (web browser)',
    isAccessibleForFree: true, inLanguage: c.lang, offers: { '@type': 'Offer', price: '0', priceCurrency: 'USD' },
  };
  return `${head(c, { title: c.builderPage.title, description: c.builderPage.description, path: p.builder, alt: { en: PATHS.en.builder, tr: PATHS.tr.builder }, root, ogImage: c.lang === 'tr' ? 'og-image-tr.png' : 'og-image.png', jsonld: [crumbs, webapp] })}
<body>
${header(c, { root, homeHref, otherHref, onHome: false })}
<main id="main">
<section class="sec sec-builder sec-first" aria-labelledby="gbp-h"><div class="wrap">
<nav class="crumbs" aria-label="Breadcrumb"><ol><li><a href="${homeHref}">The Key</a></li><li aria-current="page">${c.builderPage.crumb}</li></ol></nav>
<header class="sec-h"><p class="eb">${c.builder.eyebrow}</p><h1 id="gbp-h">${x.h1}</h1><p class="lead">${x.lead}</p></header>
${builderForm(c)}
</div></section>
<section class="sec" aria-labelledby="tips-h"><div class="wrap">
<header class="sec-h"><h2 id="tips-h">${x.tipsTitle}</h2></header>
<ol class="tips">${x.tips.map(([h, d]) => `<li class="reveal"><h3>${h}</h3><p>${d}</p></li>`).join('')}</ol>
</div></section>
<section class="final" aria-labelledby="final-h"><div class="wrap final-in reveal">
${LOGO('logo logo-xl')}
<h2 id="final-h">${x.cta}</h2><p class="lead">${x.ctaLead}</p>
<div class="ctas"><a class="btn btn-lg" href="${DL}">${icon('dl')}<span>${c.hero.cta}</span></a><a class="btn btn-ghost btn-lg" href="${homeHref}">${c.ui.home} ${icon('arrow')}</a></div>
<p class="hero-note"><span class="pip"></span>${c.hero.note}</p>
</div></section>
</main>
${footer(c, { builderHref: './', privacyHref: c.lang === 'en' ? '../privacy/' : '../gizlilik/', otherHref })}
</body>
</html>
`;
}

// Privacy policy: the same text as PRIVACY.md on master, as a page Google Play can link to.
function privacyPage(c) {
  const p = PATHS[c.lang];
  const x = c.privacyPage;
  const root = c.lang === 'en' ? '../' : '../../';
  const homeHref = '../';
  const otherHref = c.lang === 'en' ? '../tr/gizlilik/' : '../../privacy/';
  const builderHref = c.lang === 'en' ? '../goal-builder/' : '../hedef-olusturucu/';
  const crumbs = {
    '@context': 'https://schema.org', '@type': 'BreadcrumbList',
    itemListElement: [
      { '@type': 'ListItem', position: 1, name: 'The Key', item: SITE + p.home },
      { '@type': 'ListItem', position: 2, name: x.crumb, item: SITE + p.privacy },
    ],
  };
  const page = { '@context': 'https://schema.org', '@type': 'WebPage', name: x.title, url: SITE + p.privacy, inLanguage: c.lang, description: x.description };
  const toc = x.sections.map(([h], i) => `<li><a href="#p${i + 1}">${h}</a></li>`).join('');
  const body = x.sections.map(([h, html], i) => `<section class="doc-s" aria-labelledby="p${i + 1}"><h2 id="p${i + 1}">${h}</h2>${html}</section>`).join('\n');
  return `${head(c, { title: x.title, description: x.description, path: p.privacy, alt: { en: PATHS.en.privacy, tr: PATHS.tr.privacy }, root, ogImage: c.lang === 'tr' ? 'og-image-tr.png' : 'og-image.png', jsonld: [crumbs, page] })}
<body>
${header(c, { root, homeHref, otherHref, onHome: false })}
<main id="main">
<section class="sec sec-first" aria-labelledby="pp-h"><div class="wrap doc">
<nav class="crumbs" aria-label="Breadcrumb"><ol><li><a href="${homeHref}">The Key</a></li><li aria-current="page">${x.crumb}</li></ol></nav>
<header class="sec-h"><p class="eb">${x.eyebrow}</p><h1 id="pp-h">${x.h1}</h1><p class="lead">${x.lead}</p><p class="fine">${x.updated}</p></header>
<nav class="doc-toc" aria-label="${esc(x.eyebrow)}"><ol>${toc}</ol></nav>
${body}
</div></section>
</main>
${footer(c, { builderHref, privacyHref: './', otherHref })}
</body>
</html>
`;
}

// 404 can be served at any depth, so it uses absolute paths under the project path.
function notFound() {
  const base = '/The_Key/';
  return `<!doctype html>
<html lang="en" data-theme="dark">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<meta http-equiv="Content-Security-Policy" content="${CSP}">
<title>${en.notFound.title}</title>
<meta name="robots" content="noindex">
<link rel="icon" href="${base}favicon.svg" type="image/svg+xml">
<link rel="stylesheet" href="${base}assets/site.css">
<script>${BOOT}</script>
<script src="${base}assets/site.js" defer></script>
</head>
<body>
${SPRITE}
<main id="main" class="nf"><div class="wrap nf-in">
${LOGO('logo logo-xl')}
<p class="eb">404</p>
<h1>${en.notFound.h1}</h1>
<p class="lead">${en.notFound.lead}</p>
<p class="lead" lang="tr">${tr.notFound.h1} ${tr.notFound.lead}</p>
<div class="ctas"><a class="btn btn-lg" href="${base}">${en.notFound.back}</a><a class="btn btn-ghost btn-lg" href="${base}tr/" hreflang="tr" lang="tr">${tr.notFound.back}</a></div>
</div></main>
</body>
</html>
`;
}

function sitemap() {
  const groups = [['home', 1.0], ['builder', 0.7], ['privacy', 0.3]];
  const urls = [];
  for (const [k, pr] of groups) for (const l of ['en', 'tr']) {
    urls.push(`<url><loc>${SITE + PATHS[l][k]}</loc><lastmod>${UPDATED}</lastmod><changefreq>monthly</changefreq><priority>${pr.toFixed(1)}</priority>
<xhtml:link rel="alternate" hreflang="en" href="${SITE + PATHS.en[k]}"/><xhtml:link rel="alternate" hreflang="tr" href="${SITE + PATHS.tr[k]}"/><xhtml:link rel="alternate" hreflang="x-default" href="${SITE + PATHS.en[k]}"/></url>`);
  }
  return `<?xml version="1.0" encoding="UTF-8"?>
<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9" xmlns:xhtml="http://www.w3.org/1999/xhtml">
${urls.join('\n')}
</urlset>
`;
}

const tidy = (s) => (s.startsWith('<?xml') ? s : s.replace(/>\n+</g, '><').replace(/<\/head><body>/, '</head>\n<body>'));
const out = (rel, s) => { s = tidy(s); const f = join(ROOT, rel); mkdirSync(dirname(f), { recursive: true }); writeFileSync(f, s); console.log('wrote', rel, (Buffer.byteLength(s) / 1024).toFixed(1) + ' KB'); };
out('index.html', home(en));
out('tr/index.html', home(tr));
out('goal-builder/index.html', builderPage(en));
out('tr/hedef-olusturucu/index.html', builderPage(tr));
out('privacy/index.html', privacyPage(en));
out('tr/gizlilik/index.html', privacyPage(tr));
out('404.html', notFound());
out('sitemap.xml', sitemap());
