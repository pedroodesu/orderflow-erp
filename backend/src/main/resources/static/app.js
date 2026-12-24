// Order-to-Cash stages, in the order an order goes through them
const STAGES = ['DRAFT', 'BOOKED', 'SHIPPED', 'INVOICED', 'CLOSED'];
const money = new Intl.NumberFormat('en-US', { minimumFractionDigits: 2 });
const $ = (id) => document.getElementById(id);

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
    headers: { Authorization: `Bearer ${sessionStorage.getItem('token')}` },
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
