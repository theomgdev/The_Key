#!/usr/bin/env python3
"""Draw the site's brand images: favicon, app icons and Open Graph cards (SVG + PNG).

Run from anywhere:  python3 _src/render-images.py   (needs: pip install cairosvg)
"""
from pathlib import Path
from xml.sax.saxutils import escape

import cairosvg

ROOT = Path(__file__).resolve().parent.parent
INK, BRASS, IVORY, MUTED, LINE = '#0E1116', '#E0B04A', '#ECE7DD', '#9AA3AE', '#2A313B'
SANS = "Inter, ui-sans-serif, system-ui, -apple-system, 'Segoe UI', Roboto, Arial, sans-serif"

KEY = (f'<g fill="none" stroke="{BRASS}" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round">'
       '<circle cx="7.6" cy="12" r="3.6"/><path d="M11.2 12H19.6"/><path d="M14.6 12l1.5 2.6 3.1-2.6"/></g>'
       f'<circle cx="7.6" cy="12" r="1.1" fill="{BRASS}"/>')


def icon(size=512, rx=5.5, scale=1.0):
    """App icon: brass key on an ink square. scale < 1 keeps the key inside the maskable safe zone."""
    off = 12 * (1 - scale)
    return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" width="{size}" height="{size}">'
            f'<rect width="24" height="24" rx="{rx}" fill="{INK}"/>'
            f'<g transform="translate({off:.3f} {off:.3f}) scale({scale})">{KEY}</g></svg>')


def og(lang):
    if lang == 'tr':
        l1, l2 = 'Hedeflediğin hayatın', 'anahtarı.'
        sub = 'Android için ücretsiz, açık kaynak hedef ve yapılacaklar uygulaması'
        chips = ['Ücretsiz ve açık kaynak', '300 KB altı', 'Android 4.0–16', 'Reklam ve takip yok']
    else:
        l1, l2 = 'Unlock the life', 'you’re aiming for.'
        sub = 'A free, open-source goal & to-do app for Android'
        chips = ['Free & open source', 'Under 300 KB', 'Android 4.0–16', 'No ads, no tracking']
    x, parts = 72, []
    for c in chips:
        w = int(len(c) * 10.6 + 44)
        parts.append(f'<g transform="translate({x} 520)"><rect width="{w}" height="46" rx="23" fill="#161B22" stroke="{LINE}"/>'
                     f'<text x="{w / 2}" y="29.5" text-anchor="middle" font-family="{SANS}" font-size="18" font-weight="600" fill="{IVORY}">{escape(c)}</text></g>')
        x += w + 12
    return f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1200 630" width="1200" height="630">
<defs><radialGradient id="g" cx="0.5" cy="0.5" r="0.5"><stop offset="0" stop-color="{BRASS}" stop-opacity=".22"/><stop offset="1" stop-color="{BRASS}" stop-opacity="0"/></radialGradient></defs>
<rect width="1200" height="630" fill="{INK}"/>
<circle cx="960" cy="260" r="420" fill="url(#g)"/>
<g transform="translate(1015 335) rotate(-6) scale(19) translate(-12 -12)" fill="none" stroke-linecap="round" stroke-linejoin="round">
<circle cx="7.6" cy="12" r="3.6" stroke="{LINE}" stroke-width=".5"/><path d="M11.2 12H19.6" stroke="{LINE}" stroke-width=".5"/>
<path d="M14.6 12l1.5 2.6 3.1-2.6" stroke="{BRASS}" stroke-width=".6"/></g>
<g transform="translate(72 64) scale(2.5)"><rect width="24" height="24" rx="5.5" fill="#161B22" stroke="{LINE}" stroke-width=".4"/>{KEY}</g>
<text x="150" y="107" font-family="{SANS}" font-size="30" font-weight="750" fill="{IVORY}" letter-spacing="-0.6">The Key</text>
<text x="70" y="268" font-family="{SANS}" font-size="82" font-weight="800" fill="{IVORY}" letter-spacing="-3.2">{l1}</text>
<text x="72" y="360" font-family="{SANS}" font-style="italic" font-size="84" font-weight="400" fill="{BRASS}" letter-spacing="-1.4">{l2}</text>
<text x="74" y="438" font-family="{SANS}" font-size="27" font-weight="500" fill="{MUTED}">{escape(sub)}</text>
{''.join(parts)}
</svg>
'''


def feature(lang):
    """Google Play feature graphic, 1024x500. Text stays clear of the edges, where Play may crop."""
    if lang == 'tr':
        l1, l2 = 'Hedeflediğin hayatın', 'anahtarı.'
        sub = 'Önce hedefler, sonra her gün tek bir Anahtar görev.'
    else:
        l1, l2 = 'Unlock the life', 'you’re aiming for.'
        sub = 'Goals first, then one Key task a day.'
    return f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 500" width="1024" height="500">
<defs><radialGradient id="g" cx="0.5" cy="0.5" r="0.5"><stop offset="0" stop-color="{BRASS}" stop-opacity=".24"/><stop offset="1" stop-color="{BRASS}" stop-opacity="0"/></radialGradient></defs>
<rect width="1024" height="500" fill="{INK}"/>
<circle cx="820" cy="250" r="360" fill="url(#g)"/>
<g transform="translate(850 262) rotate(-6) scale(15) translate(-12 -12)" fill="none" stroke-linecap="round" stroke-linejoin="round">
<circle cx="7.6" cy="12" r="3.6" stroke="{LINE}" stroke-width=".55"/><path d="M11.2 12H19.6" stroke="{LINE}" stroke-width=".55"/>
<path d="M14.6 12l1.5 2.6 3.1-2.6" stroke="{BRASS}" stroke-width=".65"/></g>
<g transform="translate(80 82) scale(2.4)"><rect width="24" height="24" rx="5.5" fill="#161B22" stroke="{LINE}" stroke-width=".4"/>{KEY}</g>
<text x="154" y="123" font-family="{SANS}" font-size="30" font-weight="750" fill="{IVORY}" letter-spacing="-0.6">The Key</text>
<text x="78" y="250" font-family="{SANS}" font-size="64" font-weight="800" fill="{IVORY}" letter-spacing="-2.4">{l1}</text>
<text x="80" y="325" font-family="{SANS}" font-style="italic" font-size="66" font-weight="400" fill="{BRASS}" letter-spacing="-1.1">{l2}</text>
<text x="82" y="395" font-family="{SANS}" font-size="25" font-weight="500" fill="{MUTED}">{escape(sub)}</text>
</svg>
'''


def write(name, svg):
    (ROOT / name).write_text(svg, encoding='utf-8')
    print('wrote', name)


def png(name, svg, w, h=None):
    cairosvg.svg2png(bytestring=svg.encode(), write_to=str(ROOT / name), output_width=w, output_height=h or w)
    print('wrote', name)


if __name__ == '__main__':
    write('favicon.svg', icon(rx=5.5))
    for lang, base in (('en', 'og-image'), ('tr', 'og-image-tr')):
        s = og(lang)
        write(base + '.svg', s)
        png(base + '.png', s, 1200, 630)
    png('icon-32.png', icon(rx=5.5), 32)
    png('apple-touch-icon.png', icon(rx=0), 180)
    png('icon-192.png', icon(rx=5.5), 192)
    png('icon-512.png', icon(rx=5.5), 512)
    png('icon-maskable-512.png', icon(rx=0, scale=0.72), 512)
    # Google Play: a full square icon (Play rounds the corners itself) and the feature graphic.
    png('play-icon-512.png', icon(rx=0), 512)
    for lang, base in (('en', 'feature-graphic'), ('tr', 'feature-graphic-tr')):
        s = feature(lang)
        write(base + '.svg', s)
        png(base + '.png', s, 1024, 500)
