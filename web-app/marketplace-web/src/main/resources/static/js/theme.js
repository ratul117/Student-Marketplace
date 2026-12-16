(() => {
  const themeKey = 'student-marketplace-theme';
  let currentTheme = 'light';

  try {
    currentTheme = localStorage.getItem(themeKey) || 'light';
  } catch (error) {
    // The app still works when browser storage is unavailable.
  }

  const applyTheme = () => {
    document.body.classList.toggle('dark-theme', currentTheme === 'dark');
  };

  const setupThemeSwitch = () => {
    if (document.getElementById('theme-switch')) return;
    const button = document.createElement('button');
    button.id = 'theme-switch';
    button.className = 'theme-switch';
    button.type = 'button';
    button.setAttribute('aria-label', 'Toggle dark mode');
    button.title = 'Toggle dark mode';
    button.textContent = currentTheme === 'dark' ? '☀' : '☾';
    button.setAttribute('aria-pressed', String(currentTheme === 'dark'));
    button.addEventListener('click', () => {
      currentTheme = currentTheme === 'dark' ? 'light' : 'dark';
      try {
        localStorage.setItem(themeKey, currentTheme);
      } catch (error) {
        // Keep the selected theme for this page even without browser storage.
      }
      applyTheme();
      button.textContent = currentTheme === 'dark' ? '☀' : '☾';
      button.setAttribute('aria-pressed', String(currentTheme === 'dark'));
    });
    document.body.append(button);
  };

  const getToastStack = () => {
    let stack = document.querySelector('.toast-stack');
    if (!stack) {
      stack = document.createElement('div');
      stack.className = 'toast-stack';
      stack.setAttribute('aria-live', 'polite');
      stack.setAttribute('aria-relevant', 'additions');
      document.body.append(stack);
    }
    return stack;
  };

  const dismissToast = (toast) => {
    if (!toast || toast.classList.contains('is-leaving')) return;
    toast.classList.add('is-leaving');
    toast.addEventListener('animationend', () => toast.remove(), { once: true });
  };

  const showToast = (message, type = 'success') => {
    const cleanMessage = String(message || '').trim();
    if (!cleanMessage) return;

    const toast = document.createElement('div');
    const isError = type === 'error';
    toast.className = `app-toast ${isError ? 'toast-error' : 'toast-success'}`;
    toast.setAttribute('role', isError ? 'alert' : 'status');

    const icon = document.createElement('span');
    icon.className = 'toast-icon';
    icon.setAttribute('aria-hidden', 'true');
    icon.textContent = isError ? '!' : '✓';

    const text = document.createElement('span');
    text.className = 'toast-message';
    text.textContent = cleanMessage;

    const close = document.createElement('button');
    close.className = 'toast-close';
    close.type = 'button';
    close.setAttribute('aria-label', 'Dismiss notification');
    close.textContent = '×';
    close.addEventListener('click', () => dismissToast(toast));

    const progress = document.createElement('span');
    progress.className = 'toast-progress';
    progress.setAttribute('aria-hidden', 'true');
    toast.append(icon, text, close, progress);
    getToastStack().append(toast);

    window.setTimeout(() => dismissToast(toast), 6500);
  };

  window.marketplaceToast = showToast;

  const setupFlashToasts = () => {
    document.querySelectorAll('.alert').forEach((alert) => {
      if (alert.classList.contains('app-toast')) return;
      const message = alert.textContent.trim();
      const type = alert.classList.contains('alert-error') ? 'error' : 'success';
      alert.remove();
      showToast(message, type);
    });
  };

  const setupNotificationPolling = () => {
    let lastNotificationId = 0;
    let requestInFlight = false;

    const setBadge = (selector, count) => {
      document.querySelectorAll(selector).forEach((link) => {
        let badge = link.querySelector('.live-notification-count');
        if (!badge) {
          badge = document.createElement('span');
          badge.className = 'live-notification-count';
          link.append(badge);
        }
        badge.textContent = count > 99 ? '99+' : String(count);
        badge.hidden = count < 1;
        link.title = count > 0 ? `${count} unread` : '';
      });
    };

    const poll = async () => {
      if (requestInFlight) return;
      requestInFlight = true;
      try {
        const response = await fetch(`/notifications/poll?afterId=${lastNotificationId}`, {
          headers: { Accept: 'application/json' },
          cache: 'no-store'
        });
        if (!response.ok) return;
        const data = await response.json();
        setBadge('a[href="/messages"]', Number(data.unreadMessages || 0));
        setBadge('a[href="/notifications"]', Number(data.unreadNotifications || 0));

        const latestId = Number(data.latestId || 0);
        if (lastNotificationId > 0 && Array.isArray(data.items)) {
          data.items.forEach((item) => {
            if (item.type === 'NEW_MESSAGE') showToast(item.message || 'You received a new message.', 'success');
          });
        }
        lastNotificationId = Math.max(lastNotificationId, latestId);
      } catch (error) {
        // Notifications are optional; keep the rest of the page working offline.
      } finally {
        requestInFlight = false;
      }
    };

    poll();
    window.setInterval(poll, 8000);
  };

  const initialize = () => {
    applyTheme();
    setupThemeSwitch();
    setupFlashToasts();
    setupNotificationPolling();
  };

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', initialize, { once: true });
  } else {
    initialize();
  }
})();
