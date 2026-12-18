# The Key — website

This `web` branch holds the source of the public website for **The Key**, a free, open-source goal & to-do app for Android.
GitHub Pages serves it from the branch root at **https://theomgdev.github.io/The_Key/**.

> Looking for the app? The Android source lives on the [`master` branch](https://github.com/theomgdev/The_Key/tree/master), and builds are on the [Releases page](https://github.com/theomgdev/The_Key/releases/latest).

## How it is built

Plain HTML, CSS and vanilla JavaScript. No framework, no CDN, no web fonts, no cookies, no analytics.
The published HTML files are committed, so nothing has to run for Pages to serve the site.

| Path | What it is |
| --- | --- |
| `index.html`, `tr/index.html` | Home page in English and Turkish |
| `goal-builder/`, `tr/hedef-olusturucu/` | The S.M.A.R.T. goal builder, EN and TR |
| `assets/site.css`, `assets/site.js` | All styles and scripts (shared) |
| `favicon.svg`, `og-image*.svg/png`, `icon-*.png` | Brand images |
| `sitemap.xml`, `robots.txt`, `manifest.webmanifest`, `404.html` | SEO and housekeeping |
| `_src/` | Page generator: content and templates |

### Editing text

Page text lives in `_src/content-en.mjs` and `_src/content-tr.mjs`; markup lives in `_src/build.mjs`.
After a change, regenerate the HTML (Node 18+, no dependencies):

```sh
node _src/build.mjs
```

The build also refreshes the Content-Security-Policy hash of the small inline theme script.
To redraw the PNG icons and social images from their SVGs (needs `pip install cairosvg`):

```sh
python3 _src/render-images.py
```

### Previewing

```sh
python3 -m http.server 8000   # then open http://localhost:8000/
```

## Contributing

Ideas, fixes and translations are welcome. Open an issue or a discussion in the
[main repository](https://github.com/theomgdev/The_Key). Please keep the site free of third-party requests.
