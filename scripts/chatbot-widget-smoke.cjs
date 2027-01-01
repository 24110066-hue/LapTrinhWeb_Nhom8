// Optional UI smoke test. Requires node + playwright + a Chromium executable.
// Uses a fixture adapted from the actual Thymeleaf widget + mocked backend,
// NOT a live Spring Boot or Ollama server.
const fs = require('node:fs');
const path = require('node:path');
const assert = require('node:assert/strict');
const { chromium } = require('playwright');
const base = path.resolve(__dirname, '../src/main/resources');
const template = fs.readFileSync(path.join(base, 'templates/fragments.html'), 'utf8');
const widget = template.match(/<details id="pc-chatbot"[\s\S]*?<\/details>/)[0]
  .replace('th:action="@{/chatbot/ask}"', 'action="/chatbot/ask"')
  .replace('th:attr="data-api-url=@{/chatbot/message},data-products-url=@{/products/}"', 'data-api-url="/chatbot/message" data-products-url="/products/"')
  .replace('<label class="visually-hidden" for="chat-input">', '<input type="hidden" name="_csrf" value="fixture-csrf"><label class="visually-hidden" for="chat-input">')
  .replace('th:href="@{/chatbot}"', 'href="/chatbot"');
const home = '<!doctype html><html lang="vi"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><link rel="stylesheet" href="/vendor/bootstrap.min.css"><link rel="stylesheet" href="/assets/app.css"><script src="/assets/chatbot.js" defer></script></head><body><main class="container py-5"><h1>PC Store</h1><p>Widget fixture — backend simulated</p></main>'+widget+'</body></html>';
(async () => {
  const browser = await chromium.launch({headless:true, executablePath:process.env.CHROMIUM_PATH || '/usr/bin/chromium', args:['--no-sandbox']});
  const page = await browser.newPage({viewport:{width:1280,height:800}});
  const errors = [];
  page.on('pageerror', e => errors.push(e.message));
  let calls = 0;
  await page.route('http://pcstore.test/**', async route => {
    const url = new URL(route.request().url());
    if (url.pathname === '/') return route.fulfill({contentType:'text/html',body:home});
    if (url.pathname === '/chatbot/message') {
      const params = new URLSearchParams(route.request().postData());
      assert.equal(params.get('_csrf'), 'fixture-csrf');
      calls++;
      if (calls === 1) {
        assert.equal(params.get('message'), 'VGA dưới 8 triệu');
        return route.fulfill({contentType:'application/json',json:{
          mode:'offline',answer:'<img src=x onerror=alert(1)> Gợi ý thử nghiệm.',
          products:[{id:12,name:'GeForce RTX 3060 12GB',shop:'PC Store',price:6990000,stock:10}]
        }});
      }
      assert.equal(params.get('previousMessage'), 'VGA dưới 8 triệu');
      return route.fulfill({status:429,contentType:'application/json',json:{error:'limit'}});
    }
    if (url.pathname.startsWith('/assets/') || url.pathname.startsWith('/vendor/')) {
      const file = path.join(base,'static',url.pathname);
      return route.fulfill({path:file,contentType:file.endsWith('.css')?'text/css':'application/javascript'});
    }
    return route.abort();
  });
  await page.goto('http://pcstore.test/');
  assert.equal(await page.locator('#chat-panel').isVisible(), false);
  await page.locator('#chat-launch').click();
  await page.locator('[data-chat-question="VGA dưới 8 triệu"]').click();
  await page.getByText('Tư vấn tự động · Không dùng AI').waitFor();
  assert.equal(await page.locator('.pc-chat-product').getAttribute('href'), '/products/12');
  assert.equal(await page.locator('#chat-messages img').count(), 0);
  assert.ok((await page.locator('#chat-messages').innerText()).includes('<img src=x onerror=alert(1)>'));
  await page.locator('#chat-input').fill('Còn rẻ hơn không?');
  await page.locator('#chat-send').click();
  await page.getByText('Bạn gửi quá nhiều câu hỏi. Hãy thử lại sau 1 phút.').waitFor();
  assert.equal(await page.locator('#chat-send').isEnabled(), true);
  await page.locator('#chat-input').press('Escape');
  assert.equal(await page.locator('#chat-panel').isVisible(), false);
  await page.setViewportSize({width:390,height:844});
  await page.locator('#chat-launch').click();
  const rect = await page.locator('#chat-panel').boundingBox();
  assert.ok(rect.x >= 0 && rect.x + rect.width <= 390 && rect.y >= 0 && rect.y + rect.height <= 844);
  assert.deepEqual(errors, []);
  const noJs = await browser.newPage({javaScriptEnabled:false,viewport:{width:390,height:844}});
  await noJs.route('http://pcstore.test/**', async route => {
    const url = new URL(route.request().url());
    if (url.pathname === '/') return route.fulfill({contentType:'text/html',body:home});
    if (url.pathname.endsWith('.css')) return route.fulfill({path:path.join(base,'static',url.pathname),contentType:'text/css'});
    return route.abort();
  });
  await noJs.goto('http://pcstore.test/');
  assert.equal(await noJs.locator('#chat-panel').isVisible(),false);
  await noJs.locator('#chat-launch').click();
  assert.equal(await noJs.locator('#chat-panel').isVisible(),true);
  assert.equal(await noJs.locator('#chat-form').getAttribute('action'),'/chatbot/ask');
  await noJs.locator('#chat-launch').click();
  assert.equal(await noJs.locator('#chat-panel').isVisible(),false);
  await noJs.close();
  if (process.env.SMOKE_SCREENSHOT) await page.screenshot({path:process.env.SMOKE_SCREENSHOT});
  console.log('PASS widget: open/close, quick prompt, CSRF form, safe text, product link, follow-up, HTTP 429, mobile bounds.');
  console.log('Fixture + mocked backend only; no Spring Boot/DB/Ollama claim.');
  await browser.close();
})().catch(error => { console.error(error); process.exit(1); });
