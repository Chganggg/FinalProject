/* ===== Auth Module ===== */
async function login(username, password) {
  const res = await fetch('/api/auth/login', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username: username, password: password })
  });
  if (!res.ok) {
    const errData = await res.json().catch(() => ({}));
    throw new Error(errData.message || errData.error || '登录失败，用户名或密码错误');
  }
  const data = await res.json();
  const token = data.data?.token || data.token || data.accessToken || data.access_token;
  if (!token) throw new Error('服务器未返回有效令牌');
  localStorage.setItem('jwt_token', token);
  const userInfo = data.data || data.user || { username: data.username };
  localStorage.setItem('user_info', JSON.stringify(userInfo));
  return data;
}

function logout() {
  localStorage.removeItem('jwt_token');
  localStorage.removeItem('user_info');
  const isPage = window.location.pathname.indexOf('/pages/') !== -1;
  window.location.href = isPage ? '../index.html' : 'index.html';
}

function checkAuth() {
  const token = getToken();
  if (!token) {
    const isPage = window.location.pathname.indexOf('/pages/') !== -1;
    window.location.href = isPage ? '../index.html' : 'index.html';
    return false;
  }
  try {
    const payload = JSON.parse(atob(token.split('.')[1]));
    if (payload.exp && payload.exp * 1000 < Date.now()) {
      logout();
      return false;
    }
  } catch (e) {
    logout();
    return false;
  }
  return true;
}

function getToken() {
  return localStorage.getItem('jwt_token');
}
