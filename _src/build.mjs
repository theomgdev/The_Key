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
const CSP = `default-src 'none'; script-src 'self' 'sha256-${BOOT_HASH}'; style-src 'self'; font-src 'self'; img-src 'self' data:; manifest-src 'self'; base-uri 'none'; form-action 'none'`;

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

// A cut key and its registration marks, drawn around the real Today screen.
function illustration() {
  return `<svg class="cut" viewBox="0 0 600 600" aria-hidden="true">
<defs>
<pattern id="hatch" width="5" height="5" patternUnits="userSpaceOnUse" patternTransform="rotate(41)"><path d="M0 0V5" stroke="currentColor" stroke-width="2"/></pattern>
<path id="key" fill-rule="evenodd" d="M-210 -128a128 128 0 1 0 120 172H76l26 27h31V38h24v51h31V64h40V45h35l48-48-49-49H-93a128 128 0 0 0-117-76ZM-232-61a61 61 0 1 1 0 122 61 61 0 1 1 0-122Z"/>
</defs>
<circle cx="300" cy="300" r="266" fill="none" stroke="currentColor" stroke-dasharray="1 6" stroke-width="1.5"/>
<g transform="translate(313 293) rotate(-32) scale(.92)">
<use href="#key" fill="url(#hatch)" transform="translate(-9 14)"/>
<use href="#key" fill="#ff4a12" stroke="#191916" stroke-width="2"/>
<g fill="none" stroke="#191916" stroke-width="1.4">
<path d="M-72-29H257l13 13H-72M-88 24H99l6 6h23M-85-72a145 145 0 0 0-270 72M-350 36a145 145 0 0 0 142 109"/>
<circle cx="-232" r="70"/><circle cx="-232" r="80" stroke-dasharray="2 4"/></g>
</g>
<path d="M82 98h24m-12-12v24M484 497h24m-12-12v24M274 26h52M274 574h52" stroke="currentColor" stroke-width="1.4"/></svg>`;
}

function head(c, { title, description, path, alt, root, ogImage, jsonld }) {
  const url = SITE + path;
  return `<!doctype html>
<html lang="${c.lang}" data-theme="light">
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
<meta name="theme-color" content="#f8f7f2">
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
<link rel="stylesheet" href="${root}assets/site.css?v=ck1">
<script>${BOOT}</script>
<script src="${root}assets/site.js?v=ck1" defer></script>
${jsonld.map((j) => `<script type="application/ld+json">${JSON.stringify(j)}</script>`).join('\n')}
</head>`;
}

const CK = '<svg viewBox="0 0 76 42" width="49" height="28" aria-hidden="true"><path fill="currentColor" d="M32 10A18 18 0 1 0 32 32l-7-5a9.5 9.5 0 1 1 0-12zM31 3h9v13L52 3h11L47 20l16 19H51L40 25v14h-9z"/><circle cx="69" cy="34.5" r="4.8" fill="#ff4a12"/></svg>';
function header(c, { homeHref, otherHref, onHome }) {
  const tr = c.lang === 'tr';
  const nav = [['#features', tr ? 'Ekranlar' : 'Screens'], ['#builder', tr ? 'Hedef oluştur' : 'Goal builder'], ['#faq', tr ? 'Sorular' : 'FAQ']];
  return `<a class="skip" href="#main">${c.ui.skip}</a>
${SPRITE}
<header class="top"><div class="wrap top-in">
<a class="brand" href="https://theomgdev.github.io/${tr ? 'tr/' : ''}" aria-label="Cahit Karahan">${CK}<span>Cahit Karahan</span></a>
<a class="wordmark" href="${homeHref}">The Key</a>
<nav class="nav" aria-label="${esc(c.ui.navLabel)}">${nav.map(([h,t]) => `<a href="${onHome ? h : homeHref + h}">${t}</a>`).join('')}</nav>
<a class="lang" href="${otherHref}" hreflang="${c.other.lang}" lang="${c.other.lang}" title="${esc(c.ui.langSwitch)}" aria-label="${c.other.name}">${c.other.label}</a>
<button class="theme" type="button" aria-label="${tr ? 'Koyu tema' : 'Dark theme'}" aria-pressed="false" data-theme-toggle>${icon('sun','ic ic-sun')}${icon('moon','ic ic-moon')}</button>
</div></header>`;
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
<form id="edit" class="gb-form" novalidate autocomplete="off">
<div class="gb-tools"><button type="button" data-act="example">${c.lang === 'tr' ? 'Kitap örneğini doldur' : 'Load the book example'}</button>
<a href="#plan">${c.lang === 'tr' ? 'Planı gör' : 'View plan'} ↓</a></div>
<noscript>${c.lang === 'tr' ? 'Canlı önizleme ve kopyalama için JavaScript gerekli.' : 'Enable JavaScript for live preview and copying.'}</noscript>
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
<div class="gb-side" id="plan" tabindex="-1">
<article class="gb-card" aria-label="${esc(g.cardLabel)}">
<div class="gb-top"><span class="gb-hz" data-o="hz">${g.horizons[0][1]}</span><span class="gb-due" data-o="due"></span></div>
<h3 class="gb-title is-empty" data-o="goal">${g.empty}</h3>
<dl class="gb-smart">${['s', 'm', 'a', 'r', 't'].map((k) => `<div data-k="${k}"><dt><b>${k.toUpperCase()}</b>${g[k]}</dt><dd data-o="${k}">…</dd></div>`).join('')}</dl>
<blockquote class="gb-why" data-o="why" hidden></blockquote>
<p class="gb-become" data-o="become" hidden></p>
<div class="gb-meter" aria-hidden="true"><i data-o="meter"></i></div>
<p class="gb-score" data-o="score"></p>
</article>
<div class="gb-actions"><button class="btn" type="button" data-act="copy">${icon('check')}<span>${g.copy}</span></button><button class="btn btn-ghost" type="button" data-act="reset">${g.reset}</button><a href="#edit">${c.lang==='tr'?'Düzenle':'Edit'} ↑</a></div>
<p class="gb-status" role="status" aria-live="polite" data-o="status"></p>
</div>
</div>`;
}

const appLd = (c, path) => ({
  '@context': 'https://schema.org',
  '@type': 'SoftwareApplication',
  name: 'The Key',
  alternateName: c.lang === 'tr' ? 'The Key hedef uygulaması' : 'The Key goal app',
  description: c.home.description,
  url: SITE + path,
  image: SITE + 'icon-512.png',
  screenshot: SITE + 'assets/screens/today-light-' + c.lang + '.png',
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
  author: { '@type': 'Person', name: 'Cahit Karahan', url: 'https://theomgdev.github.io/' },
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
  const tr = c.lang === 'tr';
  const root = tr ? '../' : '';
  const otherHref = tr ? '../' : 'tr/';
  const builderHref = tr ? 'hedef-olusturucu/' : 'goal-builder/';
  const privacyHref = tr ? 'gizlilik/' : 'privacy/';
  const t = (english,turkish) => tr ? turkish : english;
  const screens = [
    ['goals', t('Goals','Hedefler'), t('Pick a goal. Keep the reason you care about it next to your progress.','Hedefini seç. Nedenini de yaz ki ne kadar yol aldığını görürken ne için başladığını hatırla.')],
    ['matrix', t('Priorities','Öncelikler'), t('Sort the list by urgency and importance. Schedule what can wait.','İşlerini aciliyetine ve önemine göre ayır. Bekleyebilecek olanları takvime koy.')],
    ['review', t('Weekly review','Haftalık değerlendirme'), t('Look back at the last seven days before choosing what to work on next.','Gelecek haftayı planlamadan önce son yedi günde neler yaptığına bak.')]
  ];
  const image = 'today-light-' + c.lang;
  const details = (q,a,id='') => `<details${id ? ` id="${id}"` : ''}><summary>${q}</summary><div>${a}</div></details>`;
  return `${head(c, { title: c.home.title, description: c.home.description, path: p.home, alt: { en: PATHS.en.home, tr: PATHS.tr.home }, root, ogImage: tr ? 'og-image-tr.png' : 'og-image.png', jsonld: [siteLd(c), appLd(c, p.home), faqLd(c)] })}
<body>
${header(c, { homeHref: './', otherHref, onHome: true })}
<main id="main">
<section class="hero wrap" aria-labelledby="hero-h">
<div class="intro">
<p class="eb">${t('Goals & tasks for Android','Android için hedef ve görev takibi')}</p>
<h1 id="hero-h">The Key<span>.</span></h1>
<p class="hook">${t('What matters today?', 'Bugün en önemli işin ne?')}</p>
<p class="lead">${t('“Write my first book” is a goal. “Draft the opening scene of chapter four” is something I can do today. I built The Key to keep the two together.', '“İlk kitabımı yazmak” bir hedef. “Dördüncü bölümün açılış sahnesini yazmak” ise bugün yapabileceğim bir iş. The Key’i ikisini bir arada tutmak için geliştirdim.')}</p>
<div class="ctas"><a class="btn" href="${DL}">${icon('dl')}${t('Get the APK','APK’yı indir')}</a><a class="line" href="#builder">${t('Try it here','Burada dene')} ${icon('arrow')}</a></div>
<p class="fine">${t('Free and open source. On GitHub, pick the .apk under Assets.', 'Ücretsiz ve açık kaynaklı. GitHub’da Assets altındaki .apk dosyasını seç.')}</p>
</div>
<div class="art">
${illustration()}
<a class="phone" href="${root}assets/screens/${image}.png" aria-label="${t('Enlarge the Today screen','Bugün ekranını büyüt')}">
<img fetchpriority="high" src="${root}assets/screens/${image}.png" data-day="${root}assets/screens/${image}.png" data-night="${root}assets/screens/today-dark-${c.lang}.png" alt="${t('Today’s Key task is to draft the opening scene of chapter four.', 'Bugünün anahtar görevi, dördüncü bölümün açılış sahnesini yazmak.')}"></a>
</div></section>
<div id="tiny" class="facts wrap">${[t('No account','Hesap gerektirmez'),t('Works offline','Çevrimdışı çalışır'),t('No ads or tracking','Reklam ve takip yok'),'Android 4.0+','EN / TR'].map(a=>`<span>${a}</span>`).join('')}</div>
<section id="features" class="wrap sec">
<div class="section-head"><div><p class="eb">${t('Inside The Key','The Key’in içinde')}</p>
<h2>${t('From a goal to a week of work.', 'Bir hedeften bir haftalık plana.')}</h2></div>
<p>${t('Tap a screen to see it full size.', 'Büyütmek için ekrana dokun. Bu üç görüntü İngilizce sürümden.')}</p></div>
<div class="screens">${screens.map(([id,title,copy],i) => `<article><h3><small>0${i+1}</small> ${title}</h3><p>${copy}</p>
<a href="${root}assets/screens/${id}-light-en.png"><img loading="lazy" alt="${title} · ${t('Full screenshot','Tam ekran görüntüsü')}" src="${root}assets/screens/${id}-light-en.png">${icon('arrow')}</a></article>`).join('')}</div>
${details(c.features.listTitle, `<ul class="list">${c.features.list.map(v=>`<li>${v}</li>`).join('')}</ul>`)}
</section>
<section class="sheet" id="builder"><div class="wrap sec">
<p class="eb">${t('Try the goal builder','Hedef oluşturucuyu dene')}</p>
<h2>${t('What do you want to finish?', 'Neyi bitirmek istiyorsun?')}</h2>
<p class="lead">${t('Start with one sentence. Copy the plan before you leave. This page never saves or sends your answers.', 'Tek cümleyle başla. Çıkmadan önce planını kopyala. Bu sayfa yanıtlarını kaydetmez ve hiçbir yere göndermez.')}</p>
${builderForm(c)}
<a class="line" href="${builderHref}">${t('Open the standalone builder and writing tips','Hedef oluşturucuyu ve yazım ipuçlarını ayrı sayfada aç')} ${icon('arrow')}</a>
</div></section>
<section id="faq" class="wrap sec split"><div><p class="eb">${t('Before you install','Kurulumdan önce')}</p><h2>${t('Good to know.', 'Merak edilenler.')}</h2>
<p><a class="line" href="${privacyHref}">${t('Privacy policy','Gizlilik politikası')} ${icon('arrow')}</a></p></div>
<div>${c.faq.items.map(([q,a],i)=>details(q,`<p>${a}</p>`,({3:'privacy',4:'ai',8:'community'})[i])).join('')}
${details(t('How does the goal method work?', 'Hedef belirleme yöntemi nasıl işliyor?'), `<p>${t('I adapted Jim Rohn’s exercise. Pick a time horizon, write down why the goal matters and describe the person you want to become. Then choose one step you can schedule.', 'Jim Rohn’un bir alıştırmasını uyarladım. Bir zaman aralığı seç, hedefin senin için neden önemli olduğunu ve nasıl biri olmak istediğini yaz. Sonra takvime koyabileceğin bir adım seç.')}</p>`, 'method')}
${details(t('What informed the design?', 'Tasarımda hangi çalışmalardan yararlandın?'), `<ul>${c.science.cards.slice(0,6).map(([name,source,,example])=>`<li><b>${name}</b> (${source})<br>${example}</li>`).join('')}</ul>`, 'science')}
</div></section>
</main>
${footer(c, { builderHref, privacyHref, otherHref })}
</body>
</html>`;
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
<nav class="crumbs" aria-label="${c.lang==='tr'?'Sayfa yolu':'Breadcrumb'}"><ol><li><a href="${homeHref}">The Key</a></li><li aria-current="page">${c.builderPage.crumb}</li></ol></nav>
<header class="sec-h"><p class="eb">${c.builder.eyebrow}</p><h1 id="gbp-h">${x.h1}</h1><p class="lead">${x.lead}</p></header>
${builderForm(c)}
</div></section>
<section class="sec" aria-labelledby="tips-h"><div class="wrap">
<header class="sec-h"><h2 id="tips-h">${x.tipsTitle}</h2></header>
<ol class="tips">${x.tips.map(([h, d]) => `<li class="tip"><h3>${h}</h3><p>${d}</p></li>`).join('')}</ol>
</div></section>
<section class="final" aria-labelledby="final-h"><div class="wrap final-in">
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
  const body = x.sections.map(([h, html], i) => `<section class="doc-s" aria-labelledby="p${i + 1}"><h2 id="p${i + 1}">${h}</h2>${html.replace('<table>', `<table tabindex="0" aria-label="${esc(h)}">`)}</section>`).join('\n');
  return `${head(c, { title: x.title, description: x.description, path: p.privacy, alt: { en: PATHS.en.privacy, tr: PATHS.tr.privacy }, root, ogImage: c.lang === 'tr' ? 'og-image-tr.png' : 'og-image.png', jsonld: [crumbs, page] })}
<body>
${header(c, { root, homeHref, otherHref, onHome: false })}
<main id="main">
<section class="sec sec-first" aria-labelledby="pp-h"><div class="wrap doc">
<nav class="crumbs" aria-label="${c.lang==='tr'?'Sayfa yolu':'Breadcrumb'}"><ol><li><a href="${homeHref}">The Key</a></li><li aria-current="page">${x.crumb}</li></ol></nav>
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
<html lang="en" data-theme="light">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<meta http-equiv="Content-Security-Policy" content="${CSP}">
<title>${en.notFound.title}</title>
<meta name="robots" content="noindex">
<link rel="icon" href="${base}favicon.svg" type="image/svg+xml">
<link rel="stylesheet" href="${base}assets/site.css?v=ck1">
<script>${BOOT}</script>
<script src="${base}assets/site.js?v=ck1" defer></script>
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
function social(tr) {
  const key = illustration().replace('<svg ', '<svg x="603" y="18" width="590" height="590" ');
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1200 630" width="1200" height="630" color="#191916" fill="#191916">
<rect width="1200" height="630" fill="#f8f7f2"/>
<g transform="translate(74 64)">${CK}</g>
<text x="137" y="86" font-family="Mona,Arial,sans-serif" font-size="23" font-weight="700" letter-spacing="-1">Cahit Karahan</text>
<text x="70" y="334" font-family="Mona,Arial,sans-serif" font-size="142" font-weight="800" letter-spacing="-9">The Key<tspan fill="#ff4a12">.</tspan></text>
<text x="76" y="408" font-family="Lit,Georgia,serif" font-style="italic" font-size="41" letter-spacing="-1.5">${tr ? 'Bugün en önemli işin ne?' : 'What matters today?'}</text>
<text x="76" y="550" fill="#a93108" font-family="JB,monospace" font-size="20" letter-spacing="1">${tr ? 'ANDROID İÇİN HEDEF VE GÖREV TAKİBİ' : 'GOALS &amp; TASKS FOR ANDROID'}</text>
${key}</svg>`;
}
out('og-image.svg', social(false));
out('og-image-tr.svg', social(true));
