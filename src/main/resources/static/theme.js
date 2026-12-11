(() => {
    const preferenceKey = 'bhandar-theme';
    const systemTheme = window.matchMedia('(prefers-color-scheme: dark)');
    const root = document.documentElement;
    let savedTheme = null;
    let hasUserPreference = false;

    try {
        savedTheme = window.localStorage.getItem(preferenceKey);
        hasUserPreference = savedTheme === 'dark' || savedTheme === 'light';
    } catch (error) {
        console.error('Unable to read the saved theme preference.', error);
    }

    let theme = hasUserPreference ? savedTheme : systemTheme.matches ? 'dark' : 'light';

    function applyTheme(nextTheme) {
        theme = nextTheme;
        root.dataset.theme = theme;
        document.querySelectorAll('[data-theme-toggle]').forEach(button => {
            button.setAttribute('aria-pressed', String(theme === 'dark'));
            const label = root.lang === 'bn'
                ? theme === 'dark' ? 'লাইট মোডে যান' : 'ডার্ক মোডে যান'
                : theme === 'dark' ? 'Switch to light mode' : 'Switch to dark mode';
            button.textContent = theme === 'dark' ? '☀' : '☾';
            button.setAttribute('aria-label', label);
            button.title = label;
        });
    }

    applyTheme(theme);
    document.addEventListener('DOMContentLoaded', () => applyTheme(theme), { once: true });
    new MutationObserver(() => applyTheme(theme)).observe(root, {
        attributes: true,
        attributeFilter: ['lang']
    });

    document.addEventListener('click', event => {
        const button = event.target instanceof Element ? event.target.closest('[data-theme-toggle]') : null;
        if (!button) return;

        hasUserPreference = true;
        applyTheme(theme === 'dark' ? 'light' : 'dark');
        try {
            window.localStorage.setItem(preferenceKey, theme);
        } catch (error) {
            console.error('Unable to save the theme preference.', error);
        }
    });

    systemTheme.addEventListener('change', event => {
        if (!hasUserPreference) applyTheme(event.matches ? 'dark' : 'light');
    });
})();
