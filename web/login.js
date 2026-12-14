(function () {
  'use strict';

  const form = document.getElementById('login-form');
  const emailInput = document.getElementById('login-email');
  const passwordInput = document.getElementById('login-password');
  const roleInput = document.getElementById('login-role');
  const error = document.getElementById('login-error');

  document.getElementById('toggle-password').addEventListener('click', event => {
    const showing = passwordInput.type === 'text';
    passwordInput.type = showing ? 'password' : 'text';
    event.currentTarget.textContent = showing ? 'Show' : 'Hide';
    event.currentTarget.setAttribute('aria-label', showing ? 'Show password' : 'Hide password');
  });

  form.addEventListener('submit', async event => {
    event.preventDefault();
    error.textContent = '';
    if (!emailInput.validity.valid || !emailInput.value.trim()) {
      error.textContent = 'Enter a valid email address.';
      emailInput.focus();
      return;
    }
    if (passwordInput.value.length < 6) {
      error.textContent = 'Enter a password with at least 6 characters.';
      passwordInput.focus();
      return;
    }

    const submitBtn = form.querySelector('.sign-in-btn');
    if (submitBtn) submitBtn.disabled = true;

    try {
      const apiBase = (window.location.protocol.startsWith('http') && window.location.port === '8080')
        ? ''
        : 'http://localhost:8080';
      const response = await fetch(`${apiBase}/api/login`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          email: emailInput.value.trim(),
          password: passwordInput.value
        })
      });

      const data = await response.json();
      if (!response.ok || !data.authenticated) {
        error.textContent = data.error || 'Invalid email or password.';
        return;
      }

      sessionStorage.setItem('offtrackDemoSession', JSON.stringify({
        email: data.email,
        fullName: data.fullName || '',
        role: data.role || roleInput.value
      }));
      window.location.replace('dashboard.html');
    } catch (networkError) {
      error.textContent = 'Cannot reach OffTrack server. Start the Java server (java -cp "out:lib/*" offtrack.Main --web) and try again.';
    } finally {
      if (submitBtn) submitBtn.disabled = false;
    }
  });
})();
