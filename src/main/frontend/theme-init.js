const THEME_STORAGE_KEY = 'catalog-theme';

function applyTheme(darkMode) {
  if (darkMode) {
    document.documentElement.setAttribute('theme', 'dark');
  } else {
    document.documentElement.removeAttribute('theme');
  }
}

function isDarkMode() {
  return localStorage.getItem(THEME_STORAGE_KEY) === 'dark';
}

window.CatalogTheme = {
  apply: applyTheme,
  isDark: isDarkMode,
  set(darkMode) {
    localStorage.setItem(THEME_STORAGE_KEY, darkMode ? 'dark' : 'light');
    applyTheme(darkMode);
  }
};

applyTheme(isDarkMode());
