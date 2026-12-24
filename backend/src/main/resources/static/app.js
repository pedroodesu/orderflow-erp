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

const can = (...roles) => roles.some((role) => userRoles().includes(role));

// Open invoices by order number, loaded only for users who can register payments
let openInvoices = new Map();

// Calls the API; returns the parsed body and whether it worked, or null if the session ended
async function api(path, data, method = data ? 'POST' : 'GET') {
  const response = await fetch(path, {
    method,
    headers: { ...authHeader(), ...(data && { 'Content-Type': 'application/json' }) },
    body: data && JSON.stringify(data),
  });
  if (response.status === 401) {
    showLogin('Your session ended. Sign in again.');
    return null;
  }
  return { ok: response.ok, body: await response.json().catch(() => ({})) };
}

const errorText = (body, fallback) => body.detail || body.message || fallback;

function paymentForm(order) {
  const invoice = openInvoices.get(order.orderNumber);
  if (!invoice) return '';
  const form = document.createElement('form');
  form.className = 'inline';
  const amount = document.createElement('input');
  Object.assign(amount, { type: 'number', step: '0.01', min: '0.01', max: invoice.balance, value: invoice.balance, required: true });
  amount.setAttribute('aria-label', `Payment amount for ${order.orderNumber}`);
  const button = document.createElement('button');
  button.textContent = 'Pay';
  form.append(amount, button);
  form.addEventListener('submit', (event) => {
    event.preventDefault();
    pay(invoice.invoiceNumber, Number(amount.value), button).catch(fail);
  });
  return form;
}

async function pay(invoiceNumber, amount, button) {
  button.disabled = true;
  try {
    const result = await api(`/api/invoices/${encodeURIComponent(invoiceNumber)}/payments`, { amount });
    if (!result) return;
    await loadOrders();
    $('message').textContent = result.ok
      ? `Payment registered for ${invoiceNumber}.`
      : errorText(result.body, `Could not pay ${invoiceNumber}.`);
  } finally {
    button.disabled = false;
  }
}

function actionButton(order) {
  if (order.status === 'INVOICED') return paymentForm(order);
  const action = ACTIONS[order.status];
  if (!action || !action.roles.some((role) => userRoles().includes(role))) return '';
  const button = document.createElement('button');
  button.textContent = action.label;
  button.setAttribute('aria-label', `${action.label} ${order.orderNumber}`);
  button.addEventListener('click', () => runAction(order.orderNumber, action.path, button).catch(fail));
  return button;
}

function actionMessage(orderNumber, status) {
  if (status === 'ON_HOLD') {
    return `${orderNumber} is on hold: the customer's credit limit or the available stock is not enough.`;
  }
  return `${orderNumber} is now ${status.replaceAll('_', ' ').toLowerCase()}.`;
}

// Sales can cancel an order until it ships; cancelling cannot be undone, so it asks first
function cancelButton(order) {
  if (!['DRAFT', 'ON_HOLD', 'BOOKED'].includes(order.status) || !can('SALES', 'ADMIN')) return '';
  const button = document.createElement('button');
  button.className = 'danger';
  button.textContent = 'Cancel order';
  button.setAttribute('aria-label', `Cancel order ${order.orderNumber}`);
  button.addEventListener('click', () => {
    // Closing the box returns null and keeps the order
    const reason = prompt(`Why cancel ${order.orderNumber}? This cannot be undone.`);
    if (reason === null) return;
    if (!reason.trim()) {
      $('message').textContent = 'Type a reason to cancel the order.';
      return;
    }
    runAction(order.orderNumber, 'cancel', button, { reason: reason.trim().slice(0, 180) }).catch(fail);
  });
  return button;
}

async function runAction(orderNumber, path, button, data) {
  button.disabled = true;
  try {
    const response = await fetch(`/api/orders/${encodeURIComponent(orderNumber)}/${path}`, {
      method: 'POST',
      headers: { ...authHeader(), ...(data && { 'Content-Type': 'application/json' }) },
      body: data && JSON.stringify(data),
    });
    if (response.status === 401) return showLogin('Your session ended. Sign in again.');
    const body = await response.json().catch(() => ({}));
    // Reload even after an error: someone else may have changed the order
    products = [];
    $('lines').replaceChildren();
    await loadOrders();
    $('message').textContent = response.ok
      ? actionMessage(orderNumber, body.status)
      : errorText(body, `Could not ${path} ${orderNumber}.`);
  } finally {
    button.disabled = false;
  }
}

function showLogin(message = '') {
  sessionStorage.removeItem('token');
  $('lines').replaceChildren();
  products = [];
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
  // A cancelled order shows an empty track
  const reached = status === 'CANCELLED' ? -1 : Math.max(STAGES.indexOf(status), 0);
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
  openInvoices = new Map();
  if (can('FINANCE', 'ADMIN')) {
    const invoices = await api('/api/invoices');
    if (!invoices) return;
    if (!invoices.ok) throw new Error('Could not load the invoices.');
    for (const invoice of invoices.body) {
      if (invoice.balance > 0) openInvoices.set(invoice.orderNumber, invoice);
    }
  }
  $('new-order').hidden = !can('SALES', 'ADMIN');
  if (!$('new-order').hidden && !$('lines').children.length) await addLine();

  $('rows').replaceChildren();
  for (const order of orders) {
    const row = $('rows').insertRow();
    cell(row, order.orderNumber);
    cell(row, order.customerName);
    cell(row, order.orderDate);
    cell(row, progress(order.status));
    cell(row, money.format(order.totalAmount), 'amount');
    cell(row, actionButton(order));
    row.lastElementChild.append(' ', cancelButton(order));
  }
  $('login').hidden = true;
  $('orders').hidden = false;
  $('logout').hidden = false;
  $('message').textContent = orders.length ? '' : 'No orders yet.';
}

// One product and quantity row of the new order form
let products = [];

async function addLine() {
  if (!products.length) {
    const result = await api('/api/products');
    if (!result?.ok) return;
    products = result.body;
  }
  const line = document.createElement('div');
  line.className = 'inline';
  const sku = document.createElement('select');
  sku.setAttribute('aria-label', 'Product');
  for (const product of products) {
    sku.add(new Option(`${product.sku} - ${product.name} (${product.availableQuantity} available)`, product.sku));
  }
  const quantity = document.createElement('input');
  Object.assign(quantity, { type: 'number', min: 1, step: 1, value: 1, required: true });
  quantity.setAttribute('aria-label', 'Quantity');
  const remove = document.createElement('button');
  remove.type = 'button';
  remove.textContent = 'Remove';
  remove.addEventListener('click', () => {
    // An order needs at least one product
    if ($('lines').children.length > 1) line.remove();
    else $('message').textContent = 'An order needs at least one product.';
  });
  line.append(sku, quantity, remove);
  $('lines').append(line);
}

$('add-line').addEventListener('click', () => addLine().catch(fail));

// Empties the new order form, leaving one product row
$('clear-order').addEventListener('click', () => {
  $('order-form').reset();
  $('lines').replaceChildren();
  $('message').textContent = '';
  addLine().catch(fail);
});

$('order-form').addEventListener('submit', async (event) => {
  event.preventDefault();
  const button = event.submitter;
  button.disabled = true;
  try {
    const result = await api('/api/orders', {
      customerCode: event.target.customerCode.value.trim(),
      lines: [...$('lines').children].map((line) => ({
        sku: line.querySelector('select').value,
        quantity: Number(line.querySelector('input').value),
      })),
    });
    if (!result) return;
    if (result.ok) {
      event.target.reset();
      $('lines').replaceChildren();
      await loadOrders();
    }
    $('message').textContent = result.ok
      ? `${result.body.orderNumber} created as draft.`
      : errorText(result.body, 'Could not create the order. Check the customer code.');
  } catch (error) {
    fail(error);
  } finally {
    button.disabled = false;
  }
});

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
