# The Key — website

This `web` branch holds the source of the public website for **The Key**, a free, open-source goal & to-do app for Android.
GitHub Pages serves it from the branch root at **https://theomgdev.github.io/The_Key/**.

> Looking for the app? The Android source lives on the [`master` branch](https://github.com/theomgdev/The_Key/tree/master), and builds are on the [Releases page](https://github.com/theomgdev/The_Key/releases/latest).

## How it is built

Plain HTML, CSS and vanilla JavaScript. No framework, no CDN, self-hosted fonts under the SIL Open Font License, no cookies, no analytics.
The published HTML files are committed, so nothing has to run for Pages to serve the site.

| Path | What it is |
| --- | --- |
| `index.html`, `tr/index.html` | Home page in English and Turkish |
| `goal-builder/`, `tr/hedef-olusturucu/` | The S.M.A.R.T. goal builder, EN and TR |
| `privacy/`, `tr/gizlilik/` | Privacy policy, EN and TR (the URL given to Google Play); the text mirrors [`PRIVACY.md`](https://github.com/theomgdev/The_Key/blob/master/PRIVACY.md) on `master`, so change both together |
| `assets/site.css`, `assets/site.js` | All styles and scripts (shared) |
| `favicon.svg`, `og-image*.svg/png`, `icon-*.png` | Brand images |
| `play-icon-512.png`, `feature-graphic*.svg/png` | Google Play store icon (full square) and feature graphic (1024×500, EN and TR), fetched into the fastlane layout by `.github/scripts/fetch-store-assets.sh` on `master` |
| `sitemap.xml`, `robots.txt`, `manifest.webmanifest`, `404.html` | SEO and housekeeping |
| `_src/` | Page generator: content and templates |

### Editing text

Homepage sections live in `_src/build.mjs`. Shared text lives in `_src/content-en.mjs` and `_src/content-tr.mjs` (the privacy policy is `privacyPage` there); markup lives in `_src/build.mjs`.
After a change, regenerate the HTML (Node 18+, no dependencies):

```sh
node _src/build.mjs
```

The build also refreshes the Content-Security-Policy hash of the small inline theme script.
Screenshots in `assets/screens` are unmodified Android emulator captures from the [screenshots branch](https://github.com/theomgdev/The_Key/tree/705e5fbf9f52a8e6646690367c47f4a32b7b3a70/docs/screenshots). After building the HTML and SVGs, run `python _src/social.py` to refresh both Open Graph PNGs (install Playwright and Chromium or set BROWSER_CHANNEL to msedge or chrome).

To redraw the app icons and Play assets (needs `pip install cairosvg`):

```sh
python3 _src/render-images.py
```

### Checking the site

Run `python _src/check.py` with the same Playwright setup to check all seven pages at six viewport widths, including both languages, the goal builder and theme controls. The copy test uses a mock clipboard.

### Previewing

```sh
python3 -m http.server 8000   # then open http://localhost:8000/
```

## Contributing

Ideas, fixes and translations are welcome. Open an issue or a discussion in the
[main repository](https://github.com/theomgdev/The_Key). Please keep the site free of third-party requests.
