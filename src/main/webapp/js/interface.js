(() => {
  const root = document.documentElement;
  let theme;
  try { theme = localStorage.getItem('gmao-theme'); } catch (_) {}
  if (theme === 'light' || theme === 'dark') root.dataset.theme = theme;
  const header = document.querySelector('.barre-contenu');
  if (!header) return;
  const actions = header.querySelector('.barre-actions');
  const nav = header.querySelector('.nav');
  if (!actions || !nav) return;
  const toggle = document.createElement('button');
  toggle.type = 'button';
  toggle.className = 'outil-theme';
  function updateThemeLabel() {
    const dark = root.dataset.theme === 'dark' || (!root.dataset.theme && matchMedia('(prefers-color-scheme: dark)').matches);
    toggle.textContent = dark ? '☀' : '☾';
    toggle.setAttribute('aria-label', dark ? 'Activer le thème clair' : 'Activer le thème sombre');
    toggle.title = toggle.getAttribute('aria-label');
  }
  toggle.addEventListener('click', () => {
    const dark = root.dataset.theme === 'dark' || (!root.dataset.theme && matchMedia('(prefers-color-scheme: dark)').matches);
    root.dataset.theme = dark ? 'light' : 'dark';
    try { localStorage.setItem('gmao-theme', root.dataset.theme); } catch (_) {}
    updateThemeLabel();
  });
  updateThemeLabel();
  actions.prepend(toggle);
  const menu = document.createElement('button');
  menu.type = 'button';
  menu.className = 'menu-mobile';
  menu.textContent = 'Menu';
  menu.setAttribute('aria-controls', nav.id);
  menu.setAttribute('aria-expanded', 'false');
  function closeMenu() {
    menu.setAttribute('aria-expanded', 'false');
    header.classList.remove('menu-ouvert');
  }
  menu.addEventListener('click', () => {
    const open = menu.getAttribute('aria-expanded') !== 'true';
    menu.setAttribute('aria-expanded', String(open));
    header.classList.toggle('menu-ouvert', open);
  });
  header.addEventListener('keydown', e => { if (e.key === 'Escape') { closeMenu(); menu.focus(); } });
  nav.addEventListener('click', e => { if (e.target.closest('a')) closeMenu(); });
  actions.append(menu);
})();
