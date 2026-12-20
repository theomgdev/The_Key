"""Render both authored SVG cards with the site's local typefaces."""
import os
from pathlib import Path
from playwright.sync_api import sync_playwright

root = Path(__file__).resolve().parents[1]
with sync_playwright() as p:
    browser = p.chromium.launch(channel=os.getenv('BROWSER_CHANNEL'))
    page = browser.new_page(viewport={"width": 1200, "height": 630})
    for name in ["og-image", "og-image-tr"]:
        page.goto((root / "index.html").as_uri())
        page.set_content('<link rel="stylesheet" href="assets/site.css">' +
                         (root / (name + ".svg")).read_text(encoding="utf-8"))
        page.evaluate("document.fonts.ready")
        page.screenshot(path=root / (name + ".png"))
    browser.close()
