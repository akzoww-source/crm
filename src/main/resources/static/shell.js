(function () {
  var NAV = [
    { href: '/inbox.html', label: 'Диалоги',
      icon: '<path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/>' },
    { href: '/board.html', label: 'Сделки',
      icon: '<path d="M12 3h7a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-7m0-18H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h7m0-18v18"/>' },
    { href: '/analytics.html', label: 'Аналитика',
      icon: '<line x1="18" y1="20" x2="18" y2="10"/><line x1="12" y1="20" x2="12" y2="4"/><line x1="6" y1="20" x2="6" y2="14"/>' },
    { href: '/settings.html', label: 'Настройки',
      icon: '<line x1="4" y1="21" x2="4" y2="14"/><line x1="4" y1="10" x2="4" y2="3"/><line x1="12" y1="21" x2="12" y2="12"/><line x1="12" y1="8" x2="12" y2="3"/><line x1="20" y1="21" x2="20" y2="16"/><line x1="20" y1="12" x2="20" y2="3"/><line x1="1" y1="14" x2="7" y2="14"/><line x1="9" y1="8" x2="15" y2="8"/><line x1="17" y1="16" x2="23" y2="16"/>' }
  ];
  var MOON = '<path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z"/>';
  var EXIT = '<path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><polyline points="16 17 21 12 16 7"/><line x1="21" y1="12" x2="9" y2="12"/>';
  var MENU = '<line x1="3" y1="12" x2="21" y2="12"/><line x1="3" y1="6" x2="21" y2="6"/><line x1="3" y1="18" x2="21" y2="18"/>';

  function $(id) { return document.getElementById(id); }

  function el(tag, className, text) {
    var node = document.createElement(tag);
    if (className) node.className = className;
    if (text !== undefined && text !== null) node.textContent = text;
    return node;
  }

  function svg(inner) {
    return '<svg class="icon" viewBox="0 0 24 24" aria-hidden="true">' + inner + '</svg>';
  }

  function csrfHeaders() {
    var match = document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]*)/);
    return match ? { 'X-XSRF-TOKEN': decodeURIComponent(match[1]) } : {};
  }

  async function getJson(url) {
    var response = await fetch(url);
    if (response.redirected) {
      location.href = '/login';
      return null;
    }
    if (!response.ok) return null;
    return response.json();
  }

  function call(url, method, body) {
    return fetch(url, {
      method: method,
      headers: Object.assign({ 'Content-Type': 'application/json' }, csrfHeaders()),
      body: body === undefined ? undefined : JSON.stringify(body)
    });
  }

  async function explain(response) {
    var data = await response.json().catch(function () { return {}; });
    return (data.detail || 'Не получилось.') + (data.requestId ? ' Код для поддержки: ' + data.requestId : '');
  }

  function fmt(iso) {
    return new Date(iso).toLocaleString('ru-RU',
      { day: '2-digit', month: '2-digit', hour: '2-digit', minute: '2-digit' });
  }

  function fmtTime(iso) {
    return new Date(iso).toLocaleTimeString('ru-RU', { hour: '2-digit', minute: '2-digit' });
  }

  async function logout() {
    await fetch('/logout', { method: 'POST', headers: csrfHeaders() });
    location.href = '/login';
  }

  var mePromise = getJson('/api/me');

  function build() {
    var side = $('sidebar');
    var content = document.querySelector('.content');
    if (!side || !content) return;
    var scrim = el('div', 'scrim');

    function closeMenu() {
      side.classList.remove('open');
      scrim.classList.remove('show');
    }

    side.appendChild(el('div', 'brand', 'Ortak'));
    var company = el('div', 'company', '');
    side.appendChild(company);

    var nav = el('nav', 'nav');
    NAV.forEach(function (item) {
      var a = document.createElement('a');
      a.href = item.href;
      a.innerHTML = svg(item.icon);
      a.appendChild(el('span', null, item.label));
      if (location.pathname === item.href) a.className = 'current';
      a.addEventListener('click', closeMenu);
      nav.appendChild(a);
    });
    side.appendChild(nav);

    var bottom = el('div', 'bottom');
    var user = el('div', 'user', '');
    bottom.appendChild(user);

    var themeBtn = el('button', 'navbtn');
    themeBtn.type = 'button';
    themeBtn.innerHTML = svg(MOON);
    themeBtn.appendChild(el('span', null, 'Тема'));
    themeBtn.addEventListener('click', function () {
      if (window.toggleTheme) window.toggleTheme();
    });
    bottom.appendChild(themeBtn);

    var exitBtn = el('button', 'navbtn');
    exitBtn.type = 'button';
    exitBtn.innerHTML = svg(EXIT);
    exitBtn.appendChild(el('span', null, 'Выйти'));
    exitBtn.addEventListener('click', logout);
    bottom.appendChild(exitBtn);
    side.appendChild(bottom);

    var bar = el('header', 'mobilebar');
    var menuBtn = document.createElement('button');
    menuBtn.type = 'button';
    menuBtn.setAttribute('aria-label', 'Меню');
    menuBtn.innerHTML = svg(MENU);
    menuBtn.addEventListener('click', function () {
      side.classList.add('open');
      scrim.classList.add('show');
    });
    bar.appendChild(menuBtn);
    bar.appendChild(el('span', 'brand', 'Ortak'));
    content.insertBefore(bar, content.firstChild);

    scrim.addEventListener('click', closeMenu);
    document.body.appendChild(scrim);

    mePromise.then(function (u) {
      if (!u) return;
      company.textContent = u.companyName;
      user.textContent = u.fullName + ' · ' + (u.role === 'OWNER' ? 'Владелец' : 'Менеджер');
    });
  }

  build();

  window.Ortak = {
    $: $, el: el, csrfHeaders: csrfHeaders, getJson: getJson, call: call,
    explain: explain, fmt: fmt, fmtTime: fmtTime, logout: logout, me: mePromise
  };
})();