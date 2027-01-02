(() => {
  'use strict';
  const widget = document.getElementById('pc-chatbot');
  const panel = document.getElementById('chat-panel');
  const launch = document.getElementById('chat-launch');
  const close = document.getElementById('chat-close');
  const form = document.getElementById('chat-form');
  const input = document.getElementById('chat-input');
  const send = document.getElementById('chat-send');
  const messages = document.getElementById('chat-messages');
  if (!widget || !panel || !launch || !close || !form || !input || !send || !messages || !form.dataset.apiUrl) return;

  let previousMessage = '';
  let pending = false;
  const scroll = () => { messages.scrollTop = messages.scrollHeight; };
  // Native details/summary opens even before JavaScript loads or if it is disabled.
  widget.addEventListener('toggle', () => {
    if (widget.open) { input.focus(); scroll(); }
    else launch.focus();
  });
  const closeWidget = () => { widget.open = false; launch.focus(); };
  close.addEventListener('click', closeWidget);
  panel.addEventListener('keydown', event => {
    if (event.key === 'Escape') { event.preventDefault(); closeWidget(); }
  });

  function bubble(text, kind) {
    const element = document.createElement('p');
    element.className = 'pc-chat-bubble ' + (kind === 'user' ? 'pc-chat-user' : 'pc-chat-bot');
    element.textContent = text; // No HTML interpretation, even for AI output.
    messages.append(element);
    scroll();
    return element;
  }

  function addReply(data) {
    const status = document.createElement('span');
    status.className = 'pc-chat-mode';
    status.textContent = data.mode === 'ai' ? 'AI · Ollama'
      : data.mode === 'build' ? 'Build PC · Dữ liệu trực tiếp'
      : data.mode === 'catalog' ? 'Tra cứu trực tiếp · Database'
      : data.mode === 'faq' ? 'Hướng dẫn PCStore' : 'Tư vấn tự động · Không dùng AI';
    messages.append(status);
    bubble(typeof data.answer === 'string' ? data.answer : 'Chưa nhận được câu trả lời.', 'bot');
    if (Array.isArray(data.products) && data.products.length) {
      const list = document.createElement('div');
      list.className = 'pc-chat-products';
      for (const product of data.products.slice(0, data.mode === 'build' ? 7 : 5)) {
        if (!Number.isSafeInteger(product.id) || product.id <= 0) continue;
        const card = document.createElement('a');
        card.className = 'pc-chat-product';
        card.href = form.dataset.productsUrl + product.id;
        const name = document.createElement('strong');
        name.textContent = product.name;
        const shop = document.createElement('small');
        shop.textContent = product.shop + ' · Còn ' + product.stock;
        const price = document.createElement('span');
        price.textContent = new Intl.NumberFormat('vi-VN').format(product.price) + ' ₫';
        card.append(name, shop, price);
        list.append(card);
      }
      messages.append(list);
    }
    if (data.mode === 'build' && form.dataset.buildUrl) {
      const link = document.createElement('a');
      const url = new URL(form.dataset.buildUrl, window.location.origin);
      if (Number.isSafeInteger(data.buildBudget) && data.buildBudget > 0) {
        url.searchParams.set('budget', data.buildBudget);
        url.searchParams.set('purpose', ['office','creator','gaming'].includes(data.buildPurpose) ? data.buildPurpose : 'gaming');
        if (Array.isArray(data.products)) data.products.forEach(p => {if (Number.isSafeInteger(p.id) && p.id > 0) url.searchParams.append('ids', p.id);});
      }
      link.href = url.toString();
      link.className = 'btn btn-sm btn-outline-primary mt-2 mb-2';
      link.textContent = 'Mở cấu hình Build PC';
      messages.append(link);
    }
    scroll();
  }

  form.addEventListener('submit', async event => {
    event.preventDefault();
    const question = input.value.trim();
    if (pending || !question || question.length > 500) return;
    // Thymeleaf inserts the CSRF form parameter via th:action; serialize it, not a hard-coded token.
    const body = new URLSearchParams(new FormData(form));
    body.set('message', question);
    body.set('previousMessage', previousMessage);
    pending = true;
    input.value = '';
    send.disabled = true;
    form.setAttribute('aria-busy', 'true');
    bubble(question, 'user');
    const typing = bubble('Đang tìm thông tin…', 'bot');
    const controller = new AbortController();
    const timeout = setTimeout(() => controller.abort(), 70000);
    try {
      const response = await fetch(form.dataset.apiUrl, {
        method: 'POST',
        credentials: 'same-origin',
        body,
        headers: { 'Accept': 'application/json' },
        signal: controller.signal
      });
      if (response.status === 403) throw new Error('Phiên đã hết hạn. Tải lại trang rồi thử lại.');
      if (response.status === 429) throw new Error('Bạn gửi quá nhiều câu hỏi. Hãy thử lại sau 1 phút.');
      const data = await response.json();
      if (!response.ok) throw new Error(typeof data.error === 'string' ? data.error : 'Không thể gửi câu hỏi.');
      typing.remove();
      addReply(data);
      previousMessage = question;
    } catch (error) {
      typing.remove();
      bubble(error.name === 'AbortError' ? 'Phản hồi quá lâu. Hãy thử lại hoặc hỏi ngắn hơn.'
        : error instanceof TypeError || error instanceof SyntaxError ? 'Không kết nối được trợ lý. Vui lòng thử lại.'
        : error.message || 'Có lỗi xảy ra. Vui lòng thử lại.', 'bot');
    } finally {
      clearTimeout(timeout);
      pending = false;
      send.disabled = false;
      form.removeAttribute('aria-busy');
      if (widget.open) input.focus();
      scroll();
    }
  });

  document.querySelectorAll('[data-chat-question]').forEach(button => button.addEventListener('click', () => {
    if (pending) return;
    input.value = button.dataset.chatQuestion;
    form.requestSubmit();
  }));
})();
