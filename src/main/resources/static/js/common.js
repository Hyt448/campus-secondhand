// ==================== 公共工具 ====================
const API = '/api';

// 轻量 toast
function toast(msg, type) {
  let box = document.getElementById('toast-box');
  if (!box) {
    box = document.createElement('div');
    box.id = 'toast-box';
    box.style.cssText = 'position:fixed;top:20px;left:50%;transform:translateX(-50%);z-index:9999;display:flex;flex-direction:column;gap:8px;';
    document.body.appendChild(box);
  }
  const el = document.createElement('div');
  el.className = 'toast ' + (type === 'error' ? 'toast-error' : 'toast-ok');
  el.textContent = msg;
  box.appendChild(el);
  setTimeout(() => el.remove(), 2500);
}

// fetch 封装：自动拼 /api、JSON、统一错误提示
async function req(path, method, body) {
  const opt = { method: method || 'GET', headers: {} };
  if (body !== undefined && body !== null) {
    opt.headers['Content-Type'] = 'application/json';
    opt.body = JSON.stringify(body);
  }
  let resp;
  try {
    resp = await fetch(API + path, opt);
  } catch (e) {
    toast('网络错误，请确认后端已启动', 'error');
    throw e;
  }
  const data = await resp.json().catch(() => null);
  if (data && data.code === 400) {
    toast(data.msg || '操作失败', 'error');
  }
  return data;
}

// 登录用户存取
function getUser() {
  try { return JSON.parse(localStorage.getItem('loginUser') || 'null'); } catch (e) { return null; }
}
function setUser(u) { localStorage.setItem('loginUser', JSON.stringify(u)); }
function logout() { localStorage.removeItem('loginUser'); location.href = 'index.html'; }

// 页面守卫：要求登录 + 角色匹配
function requireRole(role) {
  const u = getUser();
  if (!u) { location.href = 'index.html'; return null; }
  if (role && u.role !== role) { toast('没有该页面权限', 'error'); setTimeout(() => location.href = 'index.html', 800); return null; }
  return u;
}

// 刷新当前用户信息（余额/积分变动后调用）
async function refreshUser() {
  const u = getUser();
  if (!u) return null;
  const res = await req('/users/list?role=' + u.role);
  if (Array.isArray(res)) {
    const fresh = res.find(x => x.id === u.id);
    if (fresh) { setUser(fresh); return fresh; }
  }
  return u;
}

// 格式化
function fmtMoney(v) { return Number(v == null ? 0 : v).toFixed(2); }
function fmtTime(t) { return t ? String(t).replace('T', ' ').substring(0, 16) : '-'; }
function firstImg(urls) { return urls && urls.split(',')[0] ? urls.split(',')[0] : '/uploads/p1.svg'; }
function stars(n) { n = n || 0; return '★'.repeat(n) + '☆'.repeat(5 - n); }

// 状态文案映射
const ORDER_STATUS = { 1: '待收货', 2: '已完成', 3: '退货申请中', 4: '已退货退款' };
const PRODUCT_STATUS = { 0: '已下架', 1: '在售', 2: '已售罄' };
const AUDIT_STATUS = { 0: '待审核', 1: '已通过', 2: '已拒绝' };
const RETURN_STATUS = { 0: '待商家审核', 1: '已同意退货', 2: '已拒绝' };
const WALLET_TYPE = { 1: '充值', 2: '消费', 3: '退款', 4: '货款收入' };
const DEGREES = ['全新', '九成新', '八成新', '七成新', '六成新及以下'];

// 状态对应的样式 class
function statusClass(map, v, extra) {
  const cls = {
    [ORDER_STATUS[2]]: 'ok', [ORDER_STATUS[4]]: 'warn',
    [AUDIT_STATUS[1]]: 'ok', [AUDIT_STATUS[2]]: 'err',
    [RETURN_STATUS[1]]: 'ok', [RETURN_STATUS[2]]: 'err'
  };
  return 'badge ' + (extra || cls[map[v]] || '');
}
