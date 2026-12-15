// Состояние приложения
let currentUser = null;
let products = [];
let users = {};

const TYPE_NAMES = { INCOME: 'Приход', EXPENSE: 'Расход', ADJUSTMENT: 'Корректировка' };

// ---------- Запросы к API ----------

async function api(path, options) {
  const res = await fetch('/api' + path, options);
  const data = await res.json().catch(() => ({}));
  if (!res.ok) throw new Error(data.error || 'Ошибка сервера');
  return data;
}

function postJson(path, body) {
  return api(path, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body)
  });
}

// ---------- Авторизация ----------

async function login() {
  const loginValue = document.getElementById('login').value.trim();
  const password = document.getElementById('password').value;
  const errorBox = document.getElementById('loginError');
  errorBox.textContent = '';
  try {
    currentUser = await postJson('/login', { login: loginValue, password: password });
    localStorage.setItem('user', JSON.stringify(currentUser));
    showMainScreen();
  } catch (e) {
    errorBox.textContent = e.message;
  }
}

function logout() {
  currentUser = null;
  localStorage.removeItem('user');
  document.getElementById('mainScreen').hidden = true;
  document.getElementById('loginScreen').hidden = false;
}

function showMainScreen() {
  document.getElementById('loginScreen').hidden = true;
  document.getElementById('mainScreen').hidden = false;
  document.getElementById('userInfo').textContent =
    currentUser.fullName + ' (' + currentUser.roleName + ')';
  applyRoleVisibility();
  loadAll();
}

// Показ разделов в зависимости от роли:
// 1 - администратор (всё), 2 - кладовщик (приход/расход), 3 - менеджер (заказ/статистика)
function applyRoleVisibility() {
  const role = currentUser.roleId;
  const canAdjust = role === 1;
  const canMove = role === 1 || role === 2;
  const canOrder = role === 1 || role === 3;
  document.querySelector('[data-section="adjust"]').hidden = !canAdjust;
  document.querySelector('[data-section="income"]').hidden = !canMove;
  document.querySelector('[data-section="expense"]').hidden = !canMove;
  document.querySelector('[data-section="lowstock"]').hidden = !canOrder;
}

// ---------- Навигация ----------

document.querySelectorAll('.nav-btn').forEach(btn => {
  btn.addEventListener('click', () => {
    document.querySelectorAll('.nav-btn').forEach(b => b.classList.remove('active'));
    btn.classList.add('active');
    document.querySelectorAll('main section').forEach(s => s.hidden = true);
    document.getElementById(btn.dataset.section).hidden = false;
    if (btn.dataset.section === 'orders') loadOrders();
    if (btn.dataset.section === 'ops') loadOperations();
    if (btn.dataset.section === 'stats') initChartDates();
  });
});

// ---------- Загрузка данных ----------

async function loadAll() {
  products = await api('/products');
  users = {};
  renderProducts();
  fillProductSelects();
  loadLowStock();
}

function productName(id) {
  const p = products.find(p => p.id === id);
  return p ? p.name : 'Товар #' + id;
}

function renderProducts() {
  const body = document.getElementById('productsBody');
  body.innerHTML = products.map(p => {
    const low = p.quantity <= p.minQuantity;
    return '<tr>' +
      '<td>' + p.sku + '</td>' +
      '<td>' + p.name + '</td>' +
      '<td>' + p.unit + '</td>' +
      '<td>' + p.quantity + '</td>' +
      '<td>' + p.minQuantity + '</td>' +
      '<td>' + p.price + '</td>' +
      '<td class="' + (low ? 'low' : 'ok') + '">' + (low ? 'Мало! Заказать' : 'В норме') + '</td>' +
      '</tr>';
  }).join('');
}

function fillProductSelects() {
  const options = products.map(p =>
    '<option value="' + p.id + '">' + p.name + ' (остаток: ' + p.quantity + ' ' + p.unit + ')</option>'
  ).join('');
  ['incomeProduct', 'expenseProduct', 'adjustProduct', 'chartProduct'].forEach(id => {
    document.getElementById(id).innerHTML = options;
  });
}

// ---------- Приход / расход / корректировка ----------

async function registerOperation(type) {
  const prefix = type === 'INCOME' ? 'income' : type === 'EXPENSE' ? 'expense' : 'adjust';
  const productId = parseInt(document.getElementById(prefix + 'Product').value);
  const quantity = parseInt(document.getElementById(prefix + 'Qty').value);
  const msg = document.getElementById(prefix + 'Msg');
  msg.className = 'msg';
  msg.textContent = '';
  try {
    await postJson('/operations', { userId: currentUser.id, productId, quantity, type });
    msg.classList.add('ok');
    msg.textContent = 'Готово!';
    await loadAll();
  } catch (e) {
    msg.classList.add('error');
    msg.textContent = e.message;
  }
}

// ---------- Заказ со склада ----------

async function loadLowStock() {
  const lowStock = await api('/reports/low-stock');
  const body = document.getElementById('lowStockBody');
  if (lowStock.length === 0) {
    body.innerHTML = '<tr><td colspan="5">Все товары в достаточном количестве</td></tr>';
    return;
  }
  body.innerHTML = lowStock.map(p =>
    '<tr>' +
    '<td>' + p.sku + '</td>' +
    '<td>' + p.name + '</td>' +
    '<td class="low">' + p.quantity + '</td>' +
    '<td>' + p.minQuantity + '</td>' +
    '<td><input class="order-qty" data-id="' + p.id + '" type="number" min="1" value="' + (p.minQuantity - p.quantity + 1) + '"></td>' +
    '</tr>'
  ).join('');
}

async function createOrder() {
  const items = [...document.querySelectorAll('.order-qty')]
    .map(input => ({ productId: parseInt(input.dataset.id), quantity: parseInt(input.value) }))
    .filter(item => item.quantity > 0);
  const msg = document.getElementById('orderMsg');
  msg.className = 'msg';
  msg.textContent = '';
  try {
    await postJson('/orders', { managerId: currentUser.id, items });
    msg.classList.add('ok');
    msg.textContent = 'Заказ сформирован!';
    loadOrders();
  } catch (e) {
    msg.classList.add('error');
    msg.textContent = e.message;
  }
}

// ---------- Список заказов ----------

async function loadOrders() {
  const orders = await api('/orders');
  const box = document.getElementById('ordersList');
  if (orders.length === 0) {
    box.innerHTML = '<p>Заказов пока нет</p>';
    return;
  }
  box.innerHTML = orders.map(o => {
    const items = o.items.map(i => productName(i.productId) + ' — ' + i.quantity).join('; ');
    return '<div class="order-block"><b>Заказ №' + o.id + '</b> от ' +
      String(o.createdAt).replace('T', ' ').slice(0, 16) + '<br>Позиции: ' + items + '</div>';
  }).join('');
}

// ---------- Журнал операций ----------

async function loadOperations() {
  const ops = await api('/operations');
  const body = document.getElementById('opsBody');
  body.innerHTML = ops.map(op =>
    '<tr>' +
    '<td>' + String(op.date).replace('T', ' ').slice(0, 16) + '</td>' +
    '<td>' + (TYPE_NAMES[op.type] || op.type) + '</td>' +
    '<td>' + productName(op.productId) + '</td>' +
    '<td>' + op.quantity + '</td>' +
    '<td>' + (op.userId === currentUser.id ? currentUser.fullName : 'id ' + op.userId) + '</td>' +
    '</tr>'
  ).join('');
}

// ---------- Статистика (график) ----------

function initChartDates() {
  const to = new Date();
  const from = new Date();
  from.setDate(from.getDate() - 30);
  document.getElementById('chartTo').value = to.toISOString().slice(0, 10);
  document.getElementById('chartFrom').value = from.toISOString().slice(0, 10);
}

async function loadChart() {
  const productId = document.getElementById('chartProduct').value;
  const from = document.getElementById('chartFrom').value;
  const to = document.getElementById('chartTo').value;
  const data = await api('/reports/chart?productId=' + productId + '&from=' + from + '&to=' + to);
  const chart = document.getElementById('chart');
  if (data.length === 0) {
    chart.innerHTML = '<p>Нет операций за выбранный период</p>';
    return;
  }
  const max = Math.max(...data.map(d => Math.abs(d.value)), 1);
  chart.innerHTML = data.map(d => {
    const height = Math.max(Math.round(Math.abs(d.value) / max * 160), 4);
    return '<div class="bar-wrap">' +
      '<div class="bar-value">' + d.value + '</div>' +
      '<div class="bar' + (d.value < 0 ? ' negative' : '') + '" style="height:' + height + 'px"></div>' +
      '<div class="bar-label">' + d.label + '</div>' +
      '</div>';
  }).join('');
}

// ---------- Старт ----------

const saved = localStorage.getItem('user');
if (saved) {
  currentUser = JSON.parse(saved);
  showMainScreen();
}