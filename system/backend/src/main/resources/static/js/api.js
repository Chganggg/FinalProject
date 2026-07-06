/* ===== API Helper Module ===== */
const BASE_URL = '/api';

function normalizeParams(params) {
  if (!params) return null;
  var normalized = Object.assign({}, params);
  if (normalized.limit !== undefined && normalized.size === undefined) {
    normalized.size = normalized.limit;
    delete normalized.limit;
  }
  Object.keys(normalized).forEach(function(key) {
    if (normalized[key] === undefined || normalized[key] === null || normalized[key] === '') {
      delete normalized[key];
    }
  });
  return normalized;
}

function unwrapApiResult(result) {
  var data = result && result.data !== undefined ? result.data : result;
  if (data && Array.isArray(data.content)) {
    return data.content;
  }
  return data;
}

async function handleApiError(res, fallback) {
  const errData = await res.json().catch(() => ({}));
  const msg = errData.message || errData.error || fallback + ' (' + res.status + ')';
  showToast(msg, 'error');
  throw new Error(msg);
}

async function apiGet(url, params) {
  const token = getToken();
  const normalizedParams = normalizeParams(params);
  const queryStr = normalizedParams ? '?' + new URLSearchParams(normalizedParams).toString() : '';
  const res = await fetch(BASE_URL + url + queryStr, {
    headers: { 'Authorization': token ? 'Bearer ' + token : '', 'Content-Type': 'application/json' }
  });
  if (res.status === 401) { logout(); return; }
  if (!res.ok) await handleApiError(res, '请求失败');
  return unwrapApiResult(await res.json());
}

async function apiPost(url, data) {
  const token = getToken();
  const res = await fetch(BASE_URL + url, {
    method: 'POST',
    headers: { 'Authorization': token ? 'Bearer ' + token : '', 'Content-Type': 'application/json' },
    body: JSON.stringify(data)
  });
  if (res.status === 401) { logout(); return; }
  if (!res.ok) await handleApiError(res, '请求失败');
  return unwrapApiResult(await res.json());
}

async function apiPut(url, data) {
  const token = getToken();
  const res = await fetch(BASE_URL + url, {
    method: 'PUT',
    headers: { 'Authorization': token ? 'Bearer ' + token : '', 'Content-Type': 'application/json' },
    body: JSON.stringify(data)
  });
  if (res.status === 401) { logout(); return; }
  if (!res.ok) await handleApiError(res, '请求失败');
  return unwrapApiResult(await res.json());
}

async function apiDelete(url) {
  const token = getToken();
  const res = await fetch(BASE_URL + url, {
    method: 'DELETE',
    headers: { 'Authorization': token ? 'Bearer ' + token : '', 'Content-Type': 'application/json' }
  });
  if (res.status === 401) { logout(); return; }
  if (!res.ok) await handleApiError(res, '请求失败');
  return unwrapApiResult(await res.json());
}

async function apiDownload(url, params, filename) {
  const token = getToken();
  const normalizedParams = normalizeParams(params);
  const queryStr = normalizedParams ? '?' + new URLSearchParams(normalizedParams).toString() : '';
  const res = await fetch(BASE_URL + url + queryStr, {
    headers: { 'Authorization': token ? 'Bearer ' + token : '' }
  });
  if (res.status === 401) { logout(); return; }
  if (!res.ok) await handleApiError(res, '下载失败');
  const blob = await res.blob();
  const disposition = res.headers.get('Content-Disposition') || '';
  const match = disposition.match(/filename="?([^"]+)"?/);
  const finalName = filename || (match ? match[1] : 'export.csv');
  const objectUrl = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = objectUrl;
  a.download = finalName;
  document.body.appendChild(a);
  a.click();
  a.remove();
  URL.revokeObjectURL(objectUrl);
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
  var icons = { success: '✓', error: '✕', warning: '!', info: 'i' };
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
