/* ===== API Helper Module ===== */
const BASE_URL = '/api';

async function apiGet(url, params) {
  const token = getToken();
  const queryStr = params ? '?' + new URLSearchParams(params).toString() : '';
  const res = await fetch(BASE_URL + url + queryStr, {
    headers: { 'Authorization': token ? 'Bearer ' + token : '', 'Content-Type': 'application/json' }
  });
  if (res.status === 401) { logout(); return; }
  if (!res.ok) {
    const errData = await res.json().catch(() => ({}));
    const msg = errData.message || errData.error || '请求失败 (' + res.status + ')';
    showToast(msg, 'error');
    throw new Error(msg);
  }
  return res.json();
}

async function apiPost(url, data) {
  const token = getToken();
  const res = await fetch(BASE_URL + url, {
    method: 'POST',
    headers: { 'Authorization': token ? 'Bearer ' + token : '', 'Content-Type': 'application/json' },
    body: JSON.stringify(data)
  });
  if (res.status === 401) { logout(); return; }
  if (!res.ok) {
    const errData = await res.json().catch(() => ({}));
    const msg = errData.message || errData.error || '请求失败 (' + res.status + ')';
    showToast(msg, 'error');
    throw new Error(msg);
  }
  return res.json();
}

async function apiPut(url, data) {
  const token = getToken();
  const res = await fetch(BASE_URL + url, {
    method: 'PUT',
    headers: { 'Authorization': token ? 'Bearer ' + token : '', 'Content-Type': 'application/json' },
    body: JSON.stringify(data)
  });
  if (res.status === 401) { logout(); return; }
  if (!res.ok) {
    const errData = await res.json().catch(() => ({}));
    const msg = errData.message || errData.error || '请求失败 (' + res.status + ')';
    showToast(msg, 'error');
    throw new Error(msg);
  }
  return res.json();
}

async function apiDelete(url) {
  const token = getToken();
  const res = await fetch(BASE_URL + url, {
    method: 'DELETE',
    headers: { 'Authorization': token ? 'Bearer ' + token : '', 'Content-Type': 'application/json' }
  });
  if (res.status === 401) { logout(); return; }
  if (!res.ok) {
    const errData = await res.json().catch(() => ({}));
    const msg = errData.message || errData.error || '请求失败 (' + res.status + ')';
    showToast(msg, 'error');
    throw new Error(msg);
  }
  return res.json();
}

function formatMoney(amount) {
  if (amount === null || amount === undefined) return '¥0.00';
  const num = typeof amount === 'number' ? amount : parseFloat(amount);
  if (isNaN(num)) return '¥0.00';
  return '¥' + num.toFixed(2).replace(/\B(?=(\d{3})+(?!\d))/g, ',');
}

function formatDate(dateStr) {
  if (!dateStr) return '-';
  const d = new Date(dateStr);
  if (isNaN(d.getTime())) return dateStr;
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return y + '-' + m + '-' + day;
}

function formatDateTime(dateStr) {
  if (!dateStr) return '-';
  const d = new Date(dateStr);
  if (isNaN(d.getTime())) return dateStr;
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  const h = String(d.getHours()).padStart(2, '0');
  const min = String(d.getMinutes()).padStart(2, '0');
  return y + '-' + m + '-' + day + ' ' + h + ':' + min;
}

let _toastTimer = null;

function showToast(message, type) {
  type = type || 'info';
  var container = document.getElementById('toast-container');
  if (!container) {
    container = document.createElement('div');
    container.id = 'toast-container';
    container.className = 'toast-container';
    document.body.appendChild(container);
  }
  var toast = document.createElement('div');
  toast.className = 'toast toast-' + type;
  var icons = { success: '✓', error: '✗', warning: '⚠', info: 'ℹ' };
  toast.innerHTML = '<span>' + (icons[type] || '') + '</span> ' + message;
  container.appendChild(toast);
  setTimeout(function() {
    toast.style.animation = 'toastOut .3s ease';
    setTimeout(function() { toast.remove(); }, 300);
  }, 3500);
}

function getCurrentUser() {
  const token = getToken();
  if (!token) return null;
  try {
    const payload = JSON.parse(atob(token.split('.')[1]));
    return { username: payload.sub || payload.username, roles: payload.roles || [] };
  } catch (e) {
    return null;
  }
}

function getToken() {
  return localStorage.getItem('jwt_token');
}
