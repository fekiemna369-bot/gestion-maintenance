(() => {
  const storageKey = 'gmao-theme';
  const root = document.documentElement;
  let storedTheme = null;
  try { storedTheme = localStorage.getItem(storageKey); } catch (_) {}
  const preferredTheme = window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches
    ? 'dark'
    : 'light';

  function applyTheme(theme, persist) {
    root.dataset.theme = theme;
    root.style.colorScheme = theme;
    if (persist) {
      try { localStorage.setItem(storageKey, theme); } catch (_) {}
    }
    document.querySelectorAll('[data-theme-toggle]').forEach((button) => {
      const nextMode = theme === 'dark' ? 'clair' : 'sombre';
      button.textContent = `Mode ${nextMode}`;
      button.setAttribute('aria-label', `Activer le mode ${nextMode}`);
      button.setAttribute('aria-pressed', String(theme === 'dark'));
    });
  }

  applyTheme(storedTheme === 'dark' || storedTheme === 'light' ? storedTheme : preferredTheme, false);
  document.addEventListener('DOMContentLoaded', () => {
    applyTheme(root.dataset.theme, false);
    document.querySelectorAll('[data-theme-toggle]').forEach((button) => {
      button.addEventListener('click', () => {
        applyTheme(root.dataset.theme === 'dark' ? 'light' : 'dark', true);
      });
    });
  });
})();
