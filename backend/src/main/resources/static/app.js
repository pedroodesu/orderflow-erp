// Order-to-Cash stages, in the order an order goes through them
const STAGES = ['DRAFT', 'BOOKED', 'SHIPPED', 'INVOICED', 'CLOSED'];
const money = new Intl.NumberFormat('en-US', { minimumFractionDigits: 2 });
const $ = (id) => document.getElementById(id);

// The next step for each status and the roles allowed to do it (the API enforces them too)
const ACTIONS = {
  DRAFT: { path: 'book', label: 'Book', roles: ['SALES', 'ADMIN'] },
  ON_HOLD: { path: 'book', label: 'Book again', roles: ['SALES', 'ADMIN'] },
  BOOKED: { path: 'ship', label: 'Ship', roles: ['WAREHOUSE', 'ADMIN'] },
  SHIPPED: { path: 'invoice', label: 'Invoice', roles: ['FINANCE', 'ADMIN'] },
};

const authHeader = () => ({ Authorization: `Bearer ${sessionStorage.getItem('token')}` });

// Roles stored in the token, only used to decide which buttons to show
function userRoles() {
  const payload = sessionStorage.getItem('token').split('.')[1];
  return JSON.parse(atob(payload.replaceAll('-', '+').replaceAll('_', '/'))).roles ?? [];
}

function actionButton(order) {
  const action = ACTIONS[order.status];
  if (!action || !action.roles.some((role) => userRoles().includes(role))) return '';
  const button = document.createElement('button');
  button.textContent = action.label;
  button.setAttribute('aria-label', `${action.label} ${order.orderNumber}`);
  button.addEventListener('click', () => runAction(order.orderNumber, action.path, button).catch(fail));
  return button;
}

async function runAction(orderNumber, path, button) {
  button.disabled = true;
  try {
    const response = await fetch(`/api/orders/${encodeURIComponent(orderNumber)}/${path}`, {
      method: 'POST',
      headers: authHeader(),
    });
    if (response.status === 401) return showLogin('Your session ended. Sign in again.');
    const body = await response.json().catch(() => ({}));
    // Reload even after an error: someone else may have changed the order
    await loadOrders();
    $('message').textContent = response.ok
      ? `${orderNumber} is now ${body.status.replaceAll('_', ' ').toLowerCase()}.`
      : body.detail || body.message || `Could not ${path} ${orderNumber}.`;
  } finally {
    button.disabled = false;
  }
}

function showLogin(message = '') {
  sessionStorage.removeItem('token');
  $('login').hidden = false;
  $('orders').hidden = true;
  $('logout').hidden = true;
  $('message').textContent = message;
}

function cell(row, content, className) {
  const td = row.insertCell();
  td.append(content);
  if (className) td.className = className;
}

// Segments filled up to the current stage, with the status name below
function progress(status) {
  const box = document.createElement('div');
  const track = document.createElement('div');
  track.className = 'track';
  // An order on hold has not passed the draft stage yet
  const reached = Math.max(STAGES.indexOf(status), 0);
  STAGES.forEach((_, index) => {
    const segment = document.createElement('i');
    if (index <= reached) segment.className = 'done';
    track.append(segment);
  });
  const label = document.createElement('span');
  label.className = 'status';
  label.textContent = status.replaceAll('_', ' ').toLowerCase();
  box.append(track, label);
  return box;
}

async function loadOrders() {
  const response = await fetch('/api/orders', {
    headers: authHeader(),
  });
  if (response.status === 401) return showLogin('Your session ended. Sign in again.');
  if (!response.ok) throw new Error('Could not load the orders.');

  const orders = await response.json();
  $('rows').replaceChildren();
  for (const order of orders) {
    const row = $('rows').insertRow();
    cell(row, order.orderNumber);
    cell(row, order.customerName);
    cell(row, order.orderDate);
    cell(row, progress(order.status));
    cell(row, money.format(order.totalAmount), 'amount');
    cell(row, actionButton(order));
  }
  $('login').hidden = true;
  $('orders').hidden = false;
  $('logout').hidden = false;
  $('message').textContent = orders.length ? '' : 'No orders yet. Create one through the API.';
}

const fail = (error) => { $('message').textContent = error.message; };

$('login').addEventListener('submit', async (event) => {
  event.preventDefault();
  try {
    const response = await fetch('/api/auth/login', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(Object.fromEntries(new FormData(event.target))),
    });
    if (!response.ok) return showLogin('Invalid username or password.');
    sessionStorage.setItem('token', (await response.json()).token);
    event.target.reset();
    await loadOrders();
  } catch (error) {
    fail(error);
  }
});

$('logout').addEventListener('click', () => showLogin());

if (sessionStorage.getItem('token')) loadOrders().catch(fail);
else showLogin();
