"""Local regression checks. Requires Playwright with Chromium or BROWSER_CHANNEL."""
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from threading import Thread
import os
from playwright.sync_api import sync_playwright

root = Path(__file__).resolve().parents[1]
class Handler(SimpleHTTPRequestHandler):
    def translate_path(self, path):
        return super().translate_path(path.removeprefix('/The_Key'))

    def log_message(self, *args):
        pass

os.chdir(root)
server = ThreadingHTTPServer(('127.0.0.1', 0), Handler)
Thread(target=server.serve_forever, daemon=True).start()
base = f'http://127.0.0.1:{server.server_port}/The_Key/'
errors = []
with sync_playwright() as p:
    browser = p.chromium.launch(channel=os.getenv("BROWSER_CHANNEL"))
    page = browser.new_page()
    page.set_default_timeout(4000)
    page.on('pageerror', lambda error: errors.append(str(error)))
    page.on('console', lambda m: errors.append(m.text) if m.type == 'error' else None)
    page.on('response', lambda r: errors.append(r.url) if r.status >= 400 else None)
    # Isolate the clipboard so a test never replaces the user's own clipboard.
    page.add_init_script("Object.defineProperty(navigator,'clipboard',{value:{writeText:async t=>window.copied=t}})")
    for route in ['', 'tr/', 'goal-builder/', 'tr/hedef-olusturucu/', 'privacy/', 'tr/gizlilik/', '404.html']:
        page.goto(base + route)
        page.evaluate("document.fonts.ready")
        assert page.locator('h1').count() == 1
        assert 'undefined' not in page.content()
        assert not page.evaluate("""Array.from(document.links).filter(a => a.hash && a.pathname===location.pathname && a.origin===location.origin && !document.getElementById(a.hash.slice(1))).map(a=>a.href)""")
        for width in [320, 375, 768, 850, 1080, 1440]:
            page.set_viewport_size({"width":width,"height":800})
            assert page.evaluate("document.documentElement.scrollWidth<=innerWidth"), (route,width)
        if page.locator('[data-theme-toggle]').count():
            current = page.locator('html').get_attribute('data-theme')
            page.locator('[data-theme-toggle]').click()
            assert page.locator('html').get_attribute('data-theme') != current
        if page.locator('[data-gb]').count():
            for width in [375, 1280]:
                page.set_viewport_size({"width":width,"height":820})
                page.locator('[data-act=example]').click()
                assert '8' in page.locator('[data-o=score]').text_content()
                page.locator('[data-act=copy]').click()
                assert page.locator('#gb-goal').input_value() in page.evaluate('window.copied')
                page.locator('[data-act=reset]').click()
                assert page.locator('[data-act=copy]').is_disabled()
                sample = '<img src=x> ' + 'ş' * 95
                page.locator('#gb-goal').fill(sample)
                assert page.locator('[data-act=example]').is_disabled()
                assert page.locator('[data-o=goal]').text_content() == sample
                page.locator('#gb-t').fill('2000-01-01')
                assert page.locator('.gb-due.is-past').count() == 1
                assert page.evaluate("document.documentElement.scrollWidth<=innerWidth")
                page.locator('[data-act=reset]').click()
        print('OK',route or '/')
    browser.close()
server.shutdown()
assert not errors, errors
