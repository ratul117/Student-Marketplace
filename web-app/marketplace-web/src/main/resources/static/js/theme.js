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

  const setupMobileNavigation = () => {
    const topbar = document.querySelector('.topbar');
    const nav = topbar?.querySelector('nav');
    if (!topbar || !nav || topbar.classList.contains('premium-topbar') || topbar.querySelector('.mobile-menu-toggle')) return;

    nav.id = nav.id || 'primary-navigation';
    const toggle = document.createElement('button');
    toggle.className = 'mobile-menu-toggle';
    toggle.type = 'button';
    toggle.textContent = '☰';
    toggle.setAttribute('aria-label', 'Open navigation menu');
    toggle.setAttribute('aria-controls', nav.id);
    toggle.setAttribute('aria-expanded', 'false');
    toggle.addEventListener('click', () => {
      const open = topbar.classList.toggle('mobile-menu-open');
      toggle.textContent = open ? '×' : '☰';
      toggle.setAttribute('aria-label', open ? 'Close navigation menu' : 'Open navigation menu');
      toggle.setAttribute('aria-expanded', String(open));
    });
    nav.addEventListener('click', (event) => {
      if (event.target.closest('a')) {
        topbar.classList.remove('mobile-menu-open');
        toggle.textContent = '☰';
        toggle.setAttribute('aria-label', 'Open navigation menu');
        toggle.setAttribute('aria-expanded', 'false');
      }
    });
    document.addEventListener('keydown', (event) => {
      if (event.key === 'Escape') {
        topbar.classList.remove('mobile-menu-open');
        toggle.textContent = '☰';
        toggle.setAttribute('aria-label', 'Open navigation menu');
        toggle.setAttribute('aria-expanded', 'false');
      }
    });
    topbar.insertBefore(toggle, nav);
  };


  const setupMobileBottomNavigation = () => {
    const triggers = document.querySelectorAll('[data-open-panel]');
    if (!triggers.length) return;
    let activePanel = null;
    const closePanel = () => {
      if (!activePanel) return;
      activePanel.hidden = true;
      document.body.classList.remove('mobile-panel-open');
      document.querySelectorAll('[data-open-panel]').forEach((button) => button.setAttribute('aria-expanded', 'false'));
      activePanel = null;
    };
    triggers.forEach((button) => button.addEventListener('click', () => {
      const panel = document.getElementById(button.dataset.openPanel);
      if (!panel) return;
      if (activePanel === panel) { closePanel(); return; }
      closePanel();
      activePanel = panel;
      panel.hidden = false;
      document.body.classList.add('mobile-panel-open');
      button.setAttribute('aria-expanded', 'true');
      if (panel.id === 'mobile-search-panel') window.setTimeout(() => panel.querySelector('input[type="search"]')?.focus(), 80);
    }));
    document.querySelectorAll('[data-close-panel]').forEach((button) => button.addEventListener('click', closePanel));
    document.addEventListener('keydown', (event) => { if (event.key === 'Escape') closePanel(); });
    document.querySelectorAll('.mobile-action-panel a').forEach((link) => link.addEventListener('click', closePanel));
  };

  const setupExclusiveDesktopMenus = () => {
    const menus = document.querySelectorAll('.premium-nav .nav-menu');
    if (!menus.length) return;
    const closeOthers = (active) => menus.forEach((menu) => { if (menu !== active) menu.open = false; });
    menus.forEach((menu) => menu.addEventListener('toggle', () => { if (menu.open) closeOthers(menu); }));
    document.addEventListener('click', (event) => {
      if (!event.target.closest('.premium-nav .nav-menu')) closeOthers(null);
    });
    document.addEventListener('keydown', (event) => {
      if (event.key === 'Escape') closeOthers(null);
    });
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
        const isQuietNow = () => {
          if (!data.quietHoursEnabled) return false;
          const now = new Date();
          const current = now.getHours() * 60 + now.getMinutes();
          const toMinutes = (value) => { const [h, m] = String(value || '00:00').split(':').map(Number); return h * 60 + m; };
          const start = toMinutes(data.quietHoursStart), end = toMinutes(data.quietHoursEnd);
          return start === end ? true : start < end ? current >= start && current < end : current >= start || current < end;
        };
        if (lastNotificationId > 0 && Array.isArray(data.items)) {
          data.items.forEach((item) => {
            if (item.type === 'NEW_MESSAGE' && data.messageNotificationsEnabled && !isQuietNow()) showToast(item.message || 'You received a new message.', 'success');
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

  const setupLoginDevice = () => {
    const getDeviceKey = () => {
      try {
        let key = localStorage.getItem('student-marketplace-device-key');
        if (!key) {
          key = window.crypto && crypto.randomUUID ? crypto.randomUUID() : `${Date.now()}-${Math.random()}-${Math.random()}`;
          localStorage.setItem('student-marketplace-device-key', key);
        }
        return key;
      } catch (error) {
        return window.crypto && crypto.randomUUID ? crypto.randomUUID() : `${Date.now()}-${Math.random()}-${Math.random()}`;
      }
    };
    const setDeviceCookie = () => {
      const secure = window.location.protocol === 'https:' ? '; Secure' : '';
      document.cookie = `student-marketplace-device-key=${encodeURIComponent(getDeviceKey())}; Path=/; Max-Age=31536000; SameSite=Lax${secure}`;
    };

    const form = document.querySelector('form[data-device-login]');
    if (form) {
      form.addEventListener('submit', () => {
        const field = form.querySelector('input[name="deviceKey"]');
        if (field) field.value = getDeviceKey();
      });
    }
    document.querySelectorAll('form[action*="/oauth2/consent/google"]').forEach(form => {
      form.addEventListener('submit', () => {
        const consent = document.querySelector('[data-policy-consent]');
        if (consent && consent.checked) setDeviceCookie();
      });
    });
  };

  const setupPolicyConsent = () => {
    const checkbox = document.querySelector('[data-policy-consent]');
    document.querySelectorAll('form[data-google-policy-form]').forEach(form => {
      form.addEventListener('submit', event => {
        if (!checkbox || !checkbox.checked) {
          event.preventDefault();
          if (checkbox) checkbox.reportValidity();
          return;
        }
        const acceptedField = form.querySelector('input[name="acceptPolicies"]');
        if (acceptedField) acceptedField.value = 'true';
      });
    });
  };

  const initialize = () => {
    applyTheme();
    setupThemeSwitch();
    setupMobileNavigation();
    setupExclusiveDesktopMenus();
    setupMobileBottomNavigation();
    setupFlashToasts();
    setupLoginDevice();
    setupPolicyConsent();
    setupNotificationPolling();
  };

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', initialize, { once: true });
  } else {
    initialize();
  }
})();