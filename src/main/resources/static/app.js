'use strict';

/* ==========================================================================
   RedStack Bazaar — native front-end
   All data comes from the real Spring Boot endpoints. No mock data.
   ========================================================================== */

const $ = (id) => document.getElementById(id);
const $$ = (selector, root = document) => Array.from(root.querySelectorAll(selector));

const CATEGORY_LABELS = {
  CLOTHES: 'Clothing',
  ELECTRONICS: 'Electronics',
  FURNITURE: 'Furniture',
  TOYS: 'Toys'
};
const ROLE_LABELS = {
  ADMIN: 'Administrator',
  STAFF: 'Warehouse staff',
  VENDOR: 'Vendor',
  CUSTOMER: 'Customer'
};
const SIZES = ['XS', 'S', 'M', 'L', 'XL', 'XXL'];
const PAGE_SIZE = 12;

let auth = null;
let user = null;
let page = 0;
let totalPages = 0;
let lastPage = true;
let totalElements = 0;
let loadingCount = 0;
let activeNav = null;
const cart = new Map();

const ICONS = {
  grid: '<svg viewBox="0 0 24 24" aria-hidden="true"><rect x="3" y="3" width="7" height="7"/><rect x="14" y="3" width="7" height="7"/><rect x="3" y="14" width="7" height="7"/><rect x="14" y="14" width="7" height="7"/></svg>',
  users: '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M22 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/></svg>',
  shop: '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M3 9l1.5-5h15L21 9"/><path d="M3 9h18v11H3z"/><path d="M9 20v-6h6v6"/></svg>',
  box: '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M21 8l-9-5-9 5 9 5 9-5z"/><path d="M3 8v8l9 5 9-5V8"/><path d="M12 13v8"/></svg>',
  orders: '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M6 2h12l2 4v16H4V6z"/><path d="M4 6h16"/><path d="M9 11h6M9 15h6M9 19h4"/></svg>',
  invoice: '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M6 2h12v20l-3-2-3 2-3-2-3 2z"/><path d="M9 7h6M9 11h6M9 15h4"/></svg>',
  scan: '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 7V4h3M17 4h3v3M20 17v3h-3M7 20H4v-3"/><path d="M4 12h16"/></svg>',
  history: '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M3 12a9 9 0 1 0 3-6.7L3 8"/><path d="M3 3v5h5"/><path d="M12 7v5l3 2"/></svg>',
  chart: '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 20V10M10 20V4M16 20v-7M22 20H2"/></svg>',
  search: '<svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="11" cy="11" r="7"/><path d="M21 21l-4.3-4.3"/></svg>',
  bag: '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M6 7h12l1 14H5z"/><path d="M9 7a3 3 0 0 1 6 0"/></svg>',
  code: '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M8 9l-3 3 3 3M16 9l3 3-3 3"/><path d="M13 6l-2 12"/></svg>',
  key: '<svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="8" cy="15" r="4"/><path d="M11 12l8-8M16 4l4 4M14 6l4 4"/></svg>',
  'user-plus': '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M19 8v6M16 11h6"/></svg>',
  check: '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M20 6L9 17l-5-5"/></svg>',
  warning: '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 3l10 18H2z"/><path d="M12 9v5M12 18h.01"/></svg>',
  download: '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 3v12M7 10l5 5 5-5"/><path d="M4 21h16"/></svg>',
  arrow: '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M5 12h14M13 6l6 6-6 6"/></svg>'
};

/* ---------- DOM helpers ---------- */

function node(tag, text, className) {
  const element = document.createElement(tag);
  if (text !== undefined && text !== null) element.textContent = String(text);
  if (className) element.className = className;
  return element;
}

function iconEl(name, className = 'nav-icon') {
  const span = document.createElement('span');
  span.className = className;
  span.innerHTML = ICONS[name] || ICONS.grid;
  span.setAttribute('aria-hidden', 'true');
  return span;
}

function badge(text, type = '') {
  return node('span', text, type ? `badge ${type}` : 'badge');
}

function append(parent, ...children) {
  for (const child of children) if (child) parent.append(child);
  return parent;
}

function clear(element) {
  if (element) element.replaceChildren();
}

function setText(element, value) {
  if (element) element.textContent = value ?? '';
}

/* ---------- formatting ---------- */

function money(value, currency = 'OMR') {
  const number = Number(value);
  if (!Number.isFinite(number)) return '—';
  return `${number.toFixed(3)} ${String(currency || 'OMR').toUpperCase()}`;
}

function dateText(value) {
  if (!value) return '—';
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return String(value);
  return date.toLocaleString(undefined, {
    year: 'numeric', month: 'short', day: '2-digit', hour: '2-digit', minute: '2-digit'
  });
}

function shortId(value) {
  return value ? String(value).slice(0, 8) : '—';
}

function categoryLabel(category) {
  return CATEGORY_LABELS[category] || category || 'Uncategorised';
}

function stockBadge(stock) {
  const value = Number(stock) || 0;
  if (value <= 0) return badge('Out of stock', 'danger');
  if (value <= 3) return badge(`Low stock · ${value}`, 'warn');
  return badge(`${value} in stock`, 'success');
}

function statusBadge(status) {
  const value = String(status || 'UNKNOWN');
  const type = value === 'DELIVERED' ? 'success'
    : value === 'CANCELLED' ? 'danger'
      : value === 'SHIPPED' || value === 'PAID' ? 'warn'
        : value === 'APPROVED' ? 'success'
          : value === 'BLOCKED' ? 'danger'
            : value === 'PENDING' ? 'warn' : 'neutral';
  return badge(value, type);
}

/* ---------- loading + notifications ---------- */

function setLoading(active) {
  loadingCount += active ? 1 : -1;
  if (loadingCount < 0) loadingCount = 0;
  const progress = $('progress');
  if (progress) progress.hidden = loadingCount === 0;
}

function toast(title, message = '', type = 'success') {
  const host = $('toasts');
  if (!host) return;
  while (host.children.length >= 4) host.firstElementChild.remove();
  const box = node('div', '', `toast ${type}`);
  const marker = node('span', '', 'toast-marker');
  marker.setAttribute('aria-hidden', 'true');
  const copy = node('div');
  copy.append(node('strong', title));
  if (message) copy.append(node('p', message));
  const close = node('button', '×', 'toast-close');
  close.type = 'button';
  close.setAttribute('aria-label', 'Dismiss notification');
  close.onclick = () => box.remove();
  box.append(marker, copy, close);
  host.append(box);
  window.setTimeout(() => box.remove(), 5600);
}

function setNotice(message, type = 'success') {
  const notice = $('message');
  if (!notice) return;
  setText($('messageText'), message);
  notice.className = `notice ${type === 'success' ? '' : type}`.trim();
  notice.hidden = !message;
}

function clearNotice() {
  const notice = $('message');
  if (notice) notice.hidden = true;
}

function errorMessage(error) {
  if (!(error instanceof Error)) return String(error || 'Something went wrong.');
  if (error.status === 401) return 'Authentication required. Please sign in with a valid account.';
  if (error.status === 403) {
    return /access denied/i.test(error.message)
      ? 'You do not have permission to perform this action.'
      : error.message;
  }
  if (error.status === 404) return error.message || 'The requested record was not found.';
  if (error.status === 409) return error.message || 'The request conflicts with the current data.';
  if (error.status === 400) return error.message || 'Please check the form and try again.';
  if (error.status >= 500) return 'The server could not complete the request. Please try again.';
  return error.message || 'Something went wrong. Please try again.';
}

function notifyError(error) {
  const message = errorMessage(error);
  setNotice(message, 'error');
  toast('Request failed', message, 'error');
}

function handleError(error) {
  if (error && error.name === 'AbortError') return;
  notifyError(error);
}

/* ---------- API ---------- */

async function api(path, { method = 'GET', body, credentials = auth } = {}) {
  const headers = { Accept: 'application/json' };
  if (credentials) headers.Authorization = credentials;
  if (body !== undefined) headers['Content-Type'] = 'application/json';

  setLoading(true);
  try {
    const response = await fetch(path, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
      credentials: 'omit',
      cache: 'no-store'
    });

    const text = await response.text();
    let data = null;
    if (text) {
      try {
        data = JSON.parse(text);
      } catch {
        data = text;
      }
    }

    if (!response.ok) {
      const serverMessage = data && typeof data === 'object'
        ? data.message || data.error
        : typeof data === 'string' ? data : null;
      const error = new Error(serverMessage || response.statusText || 'Request failed');
      error.status = response.status;
      error.data = data;
      error.path = path;
      throw error;
    }

    return data;
  } finally {
    setLoading(false);
  }
}

/* ---------- action wrappers ---------- */

function setFormBusy(form, busy, label = 'Working…') {
  if (!form) return;
  const buttons = $$('button[type="submit"]', form);
  for (const button of buttons) {
    if (busy) {
      if (!button.dataset.wasDisabled) button.dataset.wasDisabled = String(button.disabled);
      if (!button.dataset.originalLabel) button.dataset.originalLabel = button.textContent;
      button.disabled = true;
      button.textContent = label;
    } else {
      button.disabled = button.dataset.wasDisabled === 'true';
      button.textContent = button.dataset.originalLabel || button.textContent;
      delete button.dataset.wasDisabled;
      delete button.dataset.originalLabel;
    }
  }
  form.classList.toggle('is-busy', busy);
}

function run(fn, options = {}) {
  return async (event) => {
    if (event && typeof event.preventDefault === 'function') event.preventDefault();
    clearNotice();
    const explicitForm = options.form || null;
    const submitForm = event && event.type === 'submit'
      ? (event.target && event.target.tagName === 'FORM' ? event.target : null)
      : null;
    const form = explicitForm || submitForm;
    if (form) setFormBusy(form, true);
    try {
      await fn(event);
    } catch (error) {
      handleError(error);
    } finally {
      if (form) setFormBusy(form, false);
    }
  };
}

async function withButtonBusy(button, label, fn) {
  if (!button) return fn();
  const original = button.textContent;
  const wasDisabled = button.disabled;
  button.disabled = true;
  button.textContent = label;
  try {
    return await fn();
  } finally {
    button.disabled = wasDisabled;
    button.textContent = original;
  }
}

function setFormError(form, message) {
  if (!form) return;
  let error = form.querySelector('.form-error');
  if (!error) {
    error = node('p', '', 'form-error');
    form.append(error);
  }
  error.textContent = message || '';
  error.hidden = !message;
}

function clearFormError(form) {
  setFormError(form, '');
}

function focusFirst(form, names) {
  for (const name of names) {
    if (form.elements[name]) {
      form.elements[name].focus();
      return;
    }
  }
}

/* ---------- navigation + identity ---------- */

function setIdentity() {
  const accountButton = $('account');
  const logoutButton = $('logout');
  const dashboardButton = $('dashboard');
  const bagButton = $('bagLink');
  const bagPanel = $('bag');

  setText($('identityName'), user ? user.fullName : 'Guest');
  setText($('identityRole'), user ? ROLE_LABELS[user.role] || user.role : 'Public access');
  if (accountButton) accountButton.textContent = user ? 'My account' : 'Sign in';
  if (logoutButton) logoutButton.hidden = !user;
  if (dashboardButton) dashboardButton.hidden = !user;
  if (bagButton) bagButton.hidden = Boolean(user && user.role !== 'CUSTOMER');
  if (bagPanel) bagPanel.hidden = Boolean(user && user.role !== 'CUSTOMER');
  renderNav();
  renderCart();
}

function closeMenu() {
  document.body.classList.remove('sidebar-open');
  const toggle = $('menuToggle');
  const overlay = $('sidebarOverlay');
  if (toggle) {
    toggle.setAttribute('aria-expanded', 'false');
    toggle.setAttribute('aria-label', 'Open menu');
  }
  if (overlay) overlay.hidden = true;
}

function openMenu() {
  document.body.classList.add('sidebar-open');
  const toggle = $('menuToggle');
  const overlay = $('sidebarOverlay');
  if (toggle) {
    toggle.setAttribute('aria-expanded', 'true');
    toggle.setAttribute('aria-label', 'Close menu');
  }
  if (overlay) overlay.hidden = false;
}

function toggleMenu() {
  if (document.body.classList.contains('sidebar-open')) closeMenu();
  else openMenu();
}

function activateNav(key) {
  activeNav = key;
  $$('#roleNav .nav-item').forEach((button) => {
    button.classList.toggle('is-active', button.dataset.nav === key);
  });
  $('dashboard')?.classList.toggle('is-active', key === 'dashboard');
}

function view(name) {
  const views = ['auth', 'catalog', 'results', 'workspace', 'decoder'];
  for (const id of views) {
    const section = $(id);
    if (section) section.hidden = id !== name;
  }
  const hero = $('hero');
  if (hero) hero.hidden = name !== 'catalog' || Boolean(user);
  closeMenu();
  if (name === 'auth') {
    window.setTimeout(() => $('login')?.elements.email.focus(), 60);
  }
  window.scrollTo({ top: 0, behavior: 'smooth' });
}

function openCatalog() {
  activateNav('catalog');
  view('catalog');
  return loadCatalog();
}

function openDecoder() {
  activateNav('decoder');
  view('decoder');
}

function roleEntries() {
  const catalog = {
    id: 'catalog', label: 'Browse products', icon: 'search',
    description: 'Search, filter and explore the marketplace',
    action: openCatalog
  };
  const decoder = {
    id: 'decoder', label: 'Barcode decoder', icon: 'code',
    description: 'Decode a sequence without changing stock',
    action: openDecoder
  };

  if (!user) return [catalog, decoder];

  if (user.role === 'ADMIN') {
    return [
      { id: 'users', label: 'Manage users', icon: 'users', description: 'Change account roles', action: usersPanel },
      { id: 'vendors', label: 'Manage vendors', icon: 'shop', description: 'Approve or block shops', action: vendorsPanel },
      { id: 'products', label: 'Manage products', icon: 'box', description: 'Create, edit and delete products', action: productsPanel },
      { id: 'orders', label: 'All orders', icon: 'orders', description: 'Review orders and update status', action: openOrders },
      { id: 'invoices', label: 'All invoices', icon: 'invoice', description: 'View and download invoices', action: openInvoices },
      { id: 'inventory', label: 'Receive stock', icon: 'scan', description: 'Scan a delivery and add units', action: receivePanel },
      { id: 'history', label: 'Scan history', icon: 'history', description: 'Review, correct or clear scans', action: historyPanel },
      { id: 'reports', label: 'Sales reports', icon: 'chart', description: 'Top products, revenue and low stock', action: reportsPanel },
      catalog, decoder
    ];
  }

  if (user.role === 'STAFF') {
    return [
      { id: 'orders', label: 'All orders', icon: 'orders', description: 'Mark paid, shipped, delivered or cancelled', action: openOrders },
      { id: 'inventory', label: 'Receive stock', icon: 'scan', description: 'Scan a delivery and add units', action: receivePanel },
      { id: 'history', label: 'Scan history', icon: 'history', description: 'Review previous inventory scans', action: historyPanel },
      catalog, decoder
    ];
  }

  if (user.role === 'VENDOR') {
    return [
      { id: 'products', label: 'My products', icon: 'box', description: 'Manage products belonging to your shop', action: productsPanel },
      { id: 'orders', label: 'Related orders', icon: 'orders', description: 'View orders containing your products', action: openOrders },
      catalog, decoder
    ];
  }

  return [
    { id: 'bag', label: 'Shopping bag', icon: 'bag', description: 'Review items and place an order', action: openBag },
    { id: 'orders', label: 'My orders', icon: 'orders', description: 'Track your purchases', action: openOrders },
    { id: 'invoices', label: 'My invoices', icon: 'invoice', description: 'View or download your invoices', action: openInvoices },
    catalog, decoder
  ];
}

function renderNav() {
  const nav = $('roleNav');
  if (!nav) return;
  nav.replaceChildren();
  for (const entry of roleEntries()) {
    const button = node('button', '', 'nav-item');
    button.type = 'button';
    button.dataset.nav = entry.id;
    button.title = entry.description;
    button.append(iconEl(entry.icon), node('span', entry.label));
    if (activeNav === entry.id) button.classList.add('is-active');
    button.onclick = run(entry.action);
    nav.append(button);
  }
}

/* ---------- authentication ---------- */

function basicToken(email, password) {
  const bytes = new TextEncoder().encode(`${email}:${password}`);
  let binary = '';
  for (const byte of bytes) binary += String.fromCharCode(byte);
  return `Basic ${btoa(binary)}`;
}

function validateEmail(value) {
  return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(String(value || '').trim());
}

async function signIn() {
  const form = $('login');
  clearFormError(form);
  const data = Object.fromEntries(new FormData(form));
  const email = String(data.email || '').trim();
  const password = String(data.password || '');

  if (!email || !validateEmail(email)) {
    setFormError(form, 'Enter a valid email address.');
    focusFirst(form, ['email']);
    return;
  }
  if (!password) {
    setFormError(form, 'Enter your password.');
    focusFirst(form, ['password']);
    return;
  }

  const token = basicToken(email, password);
  let me;
  try {
    me = await api('/api/me', { credentials: token });
  } catch (error) {
    if (error.status === 401) {
      setFormError(form, 'Incorrect email or password.');
      focusFirst(form, ['password']);
      return;
    }
    throw error;
  }

  auth = token;
  user = me;
  form.reset();
  setIdentity();
  clearNotice();
  toast('Welcome back', `Signed in as ${me.fullName}`, 'success');
  await dashboard();
}

async function signUp() {
  const form = $('signup');
  clearFormError(form);
  const raw = Object.fromEntries(new FormData(form));
  const payload = {
    fullName: String(raw.fullName || '').trim(),
    email: String(raw.email || '').trim().toLowerCase(),
    password: String(raw.password || ''),
    role: String(raw.role || 'CUSTOMER'),
    shopName: String(raw.shopName || '').trim()
  };

  if (!payload.fullName) {
    setFormError(form, 'Enter your full name.');
    focusFirst(form, ['fullName']);
    return;
  }
  if (!validateEmail(payload.email)) {
    setFormError(form, 'Enter a valid email address.');
    focusFirst(form, ['email']);
    return;
  }
  if (payload.password.length < 8 || payload.password.length > 72) {
    setFormError(form, 'Password must be between 8 and 72 characters.');
    focusFirst(form, ['password']);
    return;
  }
  if (payload.role === 'VENDOR' && !payload.shopName) {
    setFormError(form, 'Enter a shop name for your vendor account.');
    focusFirst(form, ['shopName']);
    return;
  }
  if (payload.role !== 'VENDOR') delete payload.shopName;

  try {
    await api('/api/auth/signup', { method: 'POST', body: payload, credentials: null });
  } catch (error) {
    if (error.status === 409) {
      setFormError(form, 'That email is already registered. Try signing in instead.');
      focusFirst(form, ['email']);
      return;
    }
    if (error.status === 400) {
      setFormError(form, errorMessage(error));
      return;
    }
    throw error;
  }

  form.reset();
  toggleShopName();
  $('login').elements.email.value = payload.email;
  setNotice(
    payload.role === 'VENDOR'
      ? 'Vendor account created. An administrator must approve your shop before you can add products.'
      : 'Account created. Sign in to continue.',
    'success'
  );
  toast('Account created', payload.role === 'VENDOR' ? 'Awaiting administrator approval.' : 'You can sign in now.', 'success');
  $('login').elements.password.focus();
}

function toggleShopName() {
  const form = $('signup');
  if (!form) return;
  const role = form.elements.role.value;
  const wrapper = $('shopNameField');
  const input = form.elements.shopName;
  const vendor = role === 'VENDOR';
  if (wrapper) wrapper.hidden = !vendor;
  if (input) {
    input.required = vendor;
    if (!vendor) input.value = '';
  }
}

function logout() {
  auth = null;
  user = null;
  cart.clear();
  setIdentity();
  view('catalog');
  activateNav('catalog');
  clearNotice();
  toast('Signed out', 'Your local session has been cleared.', 'info');
  loadCatalog();
}

/* ---------- catalog ---------- */

function skeletonGrid() {
  const grid = $('products');
  if (!grid) return;
  grid.replaceChildren();
  for (let index = 0; index < 6; index += 1) {
    const card = node('article', '', 'product skeleton');
    card.append(
      node('div', '', 'sk-block'),
      node('div', '', 'sk-line short'),
      node('div', '', 'sk-line'),
      node('div', '', 'sk-line short'),
      node('div', '', 'sk-line')
    );
    grid.append(card);
  }
}

function emptyState(title, message, actionLabel, action) {
  const box = node('div', '', 'empty-state');
  box.append(node('h3', title), node('p', message));
  if (actionLabel && action) {
    const button = node('button', actionLabel, 'primary');
    button.type = 'button';
    button.onclick = run(action);
    box.append(button);
  }
  return box;
}

function errorState(title, message, retry) {
  const box = node('div', '', 'error-state');
  box.append(node('h3', title), node('p', message));
  if (retry) {
    const button = node('button', 'Try again', 'primary');
    button.type = 'button';
    button.onclick = run(retry);
    box.append(button);
  }
  return box;
}

function validateFilters() {
  const form = $('filters');
  const min = form.elements.minPrice.value.trim();
  const max = form.elements.maxPrice.value.trim();
  if (min !== '' && Number(min) < 0) {
    toast('Invalid filter', 'Minimum price cannot be negative.', 'error');
    form.elements.minPrice.focus();
    return false;
  }
  if (max !== '' && Number(max) < 0) {
    toast('Invalid filter', 'Maximum price cannot be negative.', 'error');
    form.elements.maxPrice.focus();
    return false;
  }
  if (min !== '' && max !== '' && Number(min) > Number(max)) {
    toast('Invalid price range', 'Minimum price must be less than or equal to maximum price.', 'error');
    form.elements.minPrice.focus();
    return false;
  }
  return true;
}

async function loadCatalog() {
  if (!validateFilters()) return;
  page = Number.isInteger(page) && page >= 0 ? page : 0;
  skeletonGrid();
  setText($('catalogSummary'), 'Loading…');

  const form = $('filters');
  const params = new URLSearchParams();
  for (const [key, value] of new FormData(form).entries()) {
    if (String(value).trim() !== '') params.set(key, String(value).trim());
  }
  params.set('page', String(page));
  params.set('size', String(PAGE_SIZE));
  if (!params.has('sort')) params.set('sort', 'price');

  try {
    const data = await api(`/api/products?${params.toString()}`, { credentials: null });
    if (!data || !Array.isArray(data.content)) throw new Error('Unexpected product page response.');
    totalPages = Number(data.totalPages) || 0;
    totalElements = Number(data.totalElements) || data.content.length;
    lastPage = data.last ?? (page + 1 >= totalPages);
    renderProducts(data.content);

    const from = data.content.length ? page * PAGE_SIZE + 1 : 0;
    const to = data.content.length ? page * PAGE_SIZE + data.content.length : 0;
    setText($('catalogSummary'), totalElements ? `${from}–${to} of ${totalElements} products` : 'No products found');
    setText($('page'), `Page ${page + 1} of ${Math.max(totalPages, 1)}`);
    $('prev').disabled = page <= 0;
    $('next').disabled = Boolean(lastPage);
  } catch (error) {
    const grid = $('products');
    grid.replaceChildren(errorState('We could not load the catalog', errorMessage(error), loadCatalog));
    setText($('catalogSummary'), 'Unavailable');
    notifyError(error);
  }
}

function categoryDetail(product) {
  if (product.category === 'CLOTHES') return `Size ${product.size || '—'}`;
  if (product.category === 'ELECTRONICS') return `${product.warrantyMonths || 0} month warranty`;
  if (product.category === 'FURNITURE') return `Material: ${product.material || '—'}`;
  if (product.category === 'TOYS') return `Ages ${product.minAge ?? '—'}+`;
  return '';
}

function canBuy() {
  return !user || user.role === 'CUSTOMER';
}

function renderProducts(products) {
  const grid = $('products');
  grid.replaceChildren();
  if (!products.length) {
    grid.append(emptyState('No products found', 'Try a different search, category or price range.', 'Clear filters', () => {
      $('filters').reset();
      page = 0;
      return loadCatalog();
    }));
    return;
  }

  for (const product of products) {
    const card = node('article', '', 'product');
    const top = node('div', '', 'product-top');
    const symbol = node('div', product.category ? product.category[0] : 'R', 'symbol');
    top.append(symbol);
    const meta = node('div', '', 'product-meta');
    meta.append(badge(categoryLabel(product.category), 'cat'), stockBadge(product.stock));
    card.append(top, meta, node('h3', product.name), node('p', product.description || 'No description provided.', 'product-desc'));
    if (categoryDetail(product)) card.append(node('p', categoryDetail(product), 'muted'));
    card.append(node('strong', money(product.price), 'price'));
    card.append(node('p', `${product.stock} available · ${shortId(product.vendorId)} shop`, 'stock-line'));

    const actions = node('div', '', 'product-actions');
    const details = node('button', 'Details');
    details.type = 'button';
    details.onclick = run(() => openProduct(product));
    actions.append(details);

    if (canBuy()) {
      const add = node('button', product.stock > 0 ? 'Add to bag' : 'Out of stock', 'primary');
      add.type = 'button';
      add.disabled = product.stock <= 0;
      add.onclick = () => addToCart(product);
      actions.append(add);
    }
    card.append(actions);
    grid.append(card);
  }
}

function addToCart(product) {
  if (!canBuy()) {
    toast('Not available', 'Only customers can place orders.', 'error');
    return;
  }
  const existing = cart.get(product.productId);
  const quantity = existing ? existing.quantity : 0;
  if (quantity >= product.stock) {
    toast('Stock limit reached', `Only ${product.stock} unit(s) of ${product.name} are available.`, 'error');
    return;
  }
  cart.set(product.productId, { product, quantity: quantity + 1 });
  renderCart();
  toast('Added to bag', `${product.name} · ${quantity + 1} in bag`, 'success');
}

function renderCart() {
  const host = $('cart');
  if (!host) return;
  host.replaceChildren();
  let total = 0;
  let count = 0;

  for (const [id, item] of cart) {
    const quantity = item.quantity;
    total += Number(item.product.price) * quantity;
    count += quantity;

    const row = node('div', '', 'cart-row');
    const name = node('div', '', 'cart-name');
    name.append(node('span', item.product.name), node('small', `${money(item.product.price)} each`));

    const quantityControl = node('div', '', 'qty-control');
    const minus = node('button', '−');
    minus.type = 'button';
    minus.setAttribute('aria-label', `Decrease ${item.product.name} quantity`);
    minus.disabled = quantity <= 1;
    minus.onclick = () => {
      if (quantity <= 1) return;
      item.quantity -= 1;
      renderCart();
    };
    const value = node('span', String(quantity));
    const plus = node('button', '+');
    plus.type = 'button';
    plus.setAttribute('aria-label', `Increase ${item.product.name} quantity`);
    plus.disabled = quantity >= item.product.stock;
    plus.onclick = () => {
      if (item.quantity >= item.product.stock) {
        toast('Stock limit reached', `Only ${item.product.stock} unit(s) available.`, 'error');
        return;
      }
      item.quantity += 1;
      renderCart();
    };
    quantityControl.append(minus, value, plus);

    const line = node('strong', money(Number(item.product.price) * quantity), 'cart-line');
    const remove = node('button', 'Remove', 'ghost cart-remove');
    remove.type = 'button';
    remove.onclick = () => {
      cart.delete(id);
      renderCart();
    };
    row.append(name, quantityControl, line, remove);
    host.append(row);
  }

  if (!cart.size) host.append(node('p', 'Your bag is empty. Add a product from the catalog to get started.', 'cart-empty'));

  setText($('bagTotal'), money(total));
  setText($('bagCount'), `${count} item${count === 1 ? '' : 's'}`);
  const checkout = $('checkout');
  if (checkout) checkout.disabled = !cart.size;

  const bagLink = $('bagLink');
  if (bagLink) {
    bagLink.textContent = `Bag (${count})`;
    bagLink.classList.toggle('has-items', count > 0);
  }
}

function openBag() {
  activateNav('bag');
  view('catalog');
  loadCatalog();
  window.setTimeout(() => {
    $('bag')?.scrollIntoView({ behavior: 'smooth', block: 'start' });
  }, 80);
}

async function placeOrder() {
  if (!cart.size) {
    toast('Your bag is empty', 'Add at least one product before placing an order.', 'info');
    return;
  }
  if (!user) {
    view('auth');
    setNotice('Sign in as a customer to place your order. Your bag is kept for this session.', 'info');
    toast('Sign in required', 'Use a customer account to complete checkout.', 'info');
    return;
  }
  if (user.role !== 'CUSTOMER') {
    toast('Order not allowed', 'Only customer accounts can place orders.', 'error');
    return;
  }

  const body = {
    items: Array.from(cart.entries()).map(([productId, item]) => ({
      productId,
      quantity: item.quantity
    }))
  };

  await withButtonBusy($('checkout'), 'Placing order…', async () => {
    const order = await api('/api/orders', { method: 'POST', body });
    cart.clear();
    renderCart();
    toast('Order placed', `Order ${shortId(order.orderId)} · ${statusText(order.status)}`, 'success');

    let invoice = null;
    try {
      invoice = await api(`/api/invoices/order/${encodeURIComponent(order.orderId)}`);
    } catch (error) {
      // The order succeeded even if the invoice is briefly unavailable.
      if (!(error instanceof Error) || error.status !== 404) {
        toast('Invoice lookup', errorMessage(error), 'info');
      }
    }
    showOrderConfirmation(order, invoice);
  });
}

function statusText(status) {
  return String(status || '').toLowerCase().replace(/_/g, ' ').replace(/\b\w/g, (letter) => letter.toUpperCase());
}

function showOrderConfirmation(order, invoice) {
  activateNav('orders');
  view('results');
  setText($('resultTitle'), 'Order confirmed');
  const host = $('resultList');
  host.replaceChildren();

  const card = node('article', '', 'order-card');
  const header = node('header');
  header.append(node('h3', `Order ${shortId(order.orderId)}`), statusBadge(order.status));
  card.append(header);
  const meta = node('div', '', 'order-meta');
  meta.append(
    node('span', `Placed ${dateText(order.placedAt)}`),
    node('span', order.total != null ? `Total ${money(order.total)}` : 'Total calculated')
  );
  card.append(meta);

  if (invoice) {
    const invoiceBox = node('div', '', 'panel');
    invoiceBox.style.margin = '12px 0 0';
    invoiceBox.append(
      node('h3', invoice.invoiceNumber),
      node('p', `Subtotal: ${money(invoice.subtotal)} · Fees: ${money(invoice.fees)} · VAT: ${money(invoice.vat)}`),
      node('strong', `Total: ${money(invoice.total)}`)
    );
    const download = node('button', 'Download invoice');
    download.type = 'button';
    download.onclick = run(() => downloadInvoice(invoice, download));
    invoiceBox.append(download);
    card.append(invoiceBox);
  }

  const actions = node('div', '', 'order-actions');
  const viewOrders = node('button', 'View my orders', 'primary');
  viewOrders.type = 'button';
  viewOrders.onclick = run(openOrders);
  const browse = node('button', 'Browse more products');
  browse.type = 'button';
  browse.onclick = run(openCatalog);
  actions.append(viewOrders, browse);
  card.append(actions);
  host.append(card);
}

/* ---------- product details + currency (F7) ---------- */

function detailItem(label, value) {
  const box = node('div', '', 'detail-item');
  box.append(node('span', label), node('strong', value || '—'));
  return box;
}

function openProduct(product) {
  const dialog = $('productDialog');
  const body = $('dialogBody');
  if (!dialog || !body) return;

  setText($('dialogTitle'), product.name);
  body.replaceChildren();

  const meta = node('div', '', 'product-meta');
  meta.append(badge(categoryLabel(product.category), 'cat'), stockBadge(product.stock));
  body.append(meta, node('h3', product.name), node('p', product.description || 'No description provided.', 'muted'));
  body.append(node('strong', money(product.price), 'price'));

  const grid = node('div', '', 'detail-grid');
  grid.append(
    detailItem('Category', categoryLabel(product.category)),
    detailItem('Product ID', product.productId),
    detailItem('Shop ID', product.vendorId),
    detailItem('Stock', `${product.stock} unit(s)`)
  );
  if (product.category === 'CLOTHES') grid.append(detailItem('Size', product.size));
  if (product.category === 'ELECTRONICS') grid.append(detailItem('Warranty', `${product.warrantyMonths || 0} months`));
  if (product.category === 'FURNITURE') grid.append(detailItem('Material', product.material));
  if (product.category === 'TOYS') grid.append(detailItem('Minimum age', `${product.minAge ?? '—'} years`));
  body.append(grid);

  const currencyForm = node('form', '', 'inline-form');
  currencyForm.noValidate = true;
  const currencyLabel = node('label', 'Show price in');
  const currencyInput = document.createElement('input');
  currencyInput.name = 'currency';
  currencyInput.value = 'OMR';
  currencyInput.maxLength = 3;
  currencyInput.pattern = '[A-Za-z]{3}';
  currencyInput.placeholder = 'OMR';
  currencyInput.setAttribute('list', 'currencyCodes');
  currencyInput.autocomplete = 'off';
  currencyLabel.append(currencyInput);
  const datalist = document.createElement('datalist');
  datalist.id = 'currencyCodes';
  for (const code of ['OMR', 'USD', 'EUR', 'GBP', 'AED', 'SAR']) {
    const option = document.createElement('option');
    option.value = code;
    datalist.append(option);
  }
  const convert = node('button', 'Convert price', 'primary');
  convert.type = 'submit';
  currencyForm.append(currencyLabel, convert, datalist);

  const result = node('div', '', 'currency-result');
  result.append(node('strong', 'Live currency conversion'), node('p', 'Enter a three-letter ISO currency code and convert using the public F7 endpoint.'));
  const error = node('p', '', 'form-error');
  error.hidden = true;

  currencyForm.onsubmit = run(async (event) => {
    event.preventDefault();
    error.hidden = true;
    const code = String(currencyInput.value || '').trim().toUpperCase();
    if (!/^[A-Z]{3}$/.test(code)) {
      error.textContent = 'Enter a three-letter currency code, such as USD.';
      error.hidden = false;
      currencyInput.focus();
      return;
    }
    result.replaceChildren(node('strong', 'Converting…'), node('p', `${product.name} → ${code}`));
    result.classList.remove('error');
    try {
      const converted = await api(`/api/products/${encodeURIComponent(product.productId)}?currency=${encodeURIComponent(code)}`, { credentials: null });
      const returned = converted.currency || 'OMR';
      result.replaceChildren(
        node('strong', money(converted.convertedPrice, returned)),
        node('p', `${product.name} in ${returned}`)
      );
      if (code !== 'OMR' && returned === 'OMR') {
        result.append(node('p', 'The live exchange-rate service is unavailable right now, so OMR is shown.'));
      }
    } catch (conversionError) {
      result.classList.add('error');
      result.replaceChildren(node('strong', errorMessage(conversionError)), node('p', `Requested currency: ${code}`));
    }
  }, { form: currencyForm });

  body.append(currencyForm, error, result);

  if (canBuy()) {
    const add = node('button', product.stock > 0 ? 'Add to bag' : 'Out of stock', 'primary');
    add.type = 'button';
    add.disabled = product.stock <= 0;
    add.onclick = () => {
      addToCart(product);
      dialog.close();
    };
    body.append(node('div', '', 'product-actions'), add);
  }

  if (typeof dialog.showModal === 'function') dialog.showModal();
  else dialog.setAttribute('open', '');
}

/* ---------- orders ---------- */

const TRANSITIONS = {
  PLACED: ['PAID', 'CANCELLED'],
  PAID: ['SHIPPED', 'CANCELLED'],
  SHIPPED: ['DELIVERED']
};
const TRANSITION_LABELS = {
  PAID: 'Mark paid',
  SHIPPED: 'Mark shipped',
  DELIVERED: 'Mark delivered',
  CANCELLED: 'Cancel order'
};

async function changeOrderStatus(order, status, button) {
  await withButtonBusy(button, 'Updating…', async () => {
    await api(`/api/orders/${encodeURIComponent(order.orderId)}/status`, {
      method: 'PATCH',
      body: { status }
    });
    toast('Order updated', `${shortId(order.orderId)} is now ${statusText(status)}.`, 'success');
    await openOrders();
  });
}

function orderCard(order) {
  const card = node('article', '', 'order-card');
  const header = node('header');
  header.append(node('h3', `Order ${shortId(order.orderId)}`), statusBadge(order.status));
  card.append(header);

  const meta = node('div', '', 'order-meta');
  meta.append(
    node('span', `Placed ${dateText(order.placedAt)}`),
    node('span', order.total != null ? `Total ${money(order.total)}` : 'Total calculated')
  );
  if (order.customerId) meta.append(node('span', `Customer ${shortId(order.customerId)}`));
  card.append(meta);

  if (Array.isArray(order.items) && order.items.length) {
    const list = node('ul', '', 'order-items');
    for (const item of order.items) {
      const row = node('li');
      row.append(
        node('span', `${item.productName} × ${item.quantity}`),
        node('strong', money(item.lineTotal ?? (Number(item.unitPrice) * item.quantity)))
      );
      list.append(row);
    }
    card.append(list);
  }

  if (user && ['ADMIN', 'STAFF'].includes(user.role)) {
    const transitions = TRANSITIONS[order.status] || [];
    if (transitions.length) {
      const actions = node('div', '', 'order-actions');
      for (const status of transitions) {
        const button = node('button', TRANSITION_LABELS[status] || status, status === 'CANCELLED' ? 'danger' : '');
        button.type = 'button';
        button.onclick = () => changeOrderStatus(order, status, button);
        actions.append(button);
      }
      card.append(actions);
    }
  }

  return card;
}

async function openOrders() {
  if (!user) {
    view('auth');
    setNotice('Sign in to view your orders.', 'info');
    return;
  }
  activateNav('orders');
  view('results');
  const title = user.role === 'ADMIN' || user.role === 'STAFF'
    ? 'All orders'
    : user.role === 'VENDOR' ? 'Related orders' : 'My orders';
  setText($('resultTitle'), title);
  const host = $('resultList');
  host.replaceChildren(node('p', 'Loading orders…', 'muted'));

  try {
    const orders = await api('/api/orders');
    host.replaceChildren();
    if (!Array.isArray(orders) || !orders.length) {
      host.append(emptyState('No orders yet', 'Orders will appear here once customers check out.', 'Browse products', openCatalog));
      return;
    }
    for (const order of orders) host.append(orderCard(order));
  } catch (error) {
    host.replaceChildren(errorState('Could not load orders', errorMessage(error), openOrders));
    notifyError(error);
  }
}

/* ---------- invoices ---------- */

function invoiceFileName(invoice) {
  const base = String(invoice?.invoiceNumber || invoice?.id || 'invoice')
    .trim()
    .replace(/\.txt$/i, '')
    .replace(/[^A-Za-z0-9._-]+/g, '_')
    .replace(/^[._-]+|[._-]+$/g, '');
  return `${base || 'invoice'}.txt`;
}

async function downloadInvoice(invoice, button) {
  await withButtonBusy(button, 'Preparing…', async () => {
    const fresh = await api(`/api/invoices/${encodeURIComponent(invoice.id)}`);
    const fileName = invoiceFileName(fresh.invoiceNumber ? fresh : invoice);
    const lines = [
      'REDSTACK BAZAAR — INVOICE',
      '=========================',
      `Invoice Number: ${fresh.invoiceNumber}`,
      `Issued At: ${dateText(fresh.issuedAt)}`,
      `Order ID: ${fresh.orderId}`,
      '',
      `Subtotal: ${money(fresh.subtotal)}`,
      `Category Fees: ${money(fresh.fees)}`,
      `VAT: ${money(fresh.vat)}`,
      `Total: ${money(fresh.total)}`,
      '',
      'Thank you for shopping with RedStack Bazaar.'
    ];
    // UTF-8 BOM + Windows CRLF so the file always opens cleanly in Notepad.
    const content = `\uFEFF${lines.join('\r\n')}\r\n`;
    const blob = new Blob([content], { type: 'text/plain;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const anchor = document.createElement('a');
    anchor.setAttribute('href', url);
    anchor.setAttribute('download', fileName);
    anchor.setAttribute('rel', 'noopener');
    anchor.style.display = 'none';
    document.body.append(anchor);
    anchor.click();
    // Keep the link and blob alive briefly so every browser commits the
    // download (and its suggested filename) before they are released.
    window.setTimeout(() => {
      anchor.remove();
      URL.revokeObjectURL(url);
    }, 4000);
    toast('Invoice downloaded', fileName, 'success');
  });
}

function invoiceCard(invoice) {
  const card = node('article', '', 'invoice-card');
  const header = node('header');
  header.append(node('h3', invoice.invoiceNumber), badge('Issued', 'success'));
  card.append(header);
  const meta = node('div', '', 'order-meta');
  meta.append(
    node('span', `Order ${shortId(invoice.orderId)}`),
    node('span', dateText(invoice.issuedAt))
  );
  card.append(meta);
  card.append(
    node('p', `Subtotal: ${money(invoice.subtotal)} · Fees: ${money(invoice.fees)} · VAT: ${money(invoice.vat)}`),
    node('strong', `Total: ${money(invoice.total)}`)
  );
  const button = node('button', 'Download invoice');
  button.type = 'button';
  button.onclick = run(() => downloadInvoice(invoice, button));
  card.append(node('div', '', 'order-actions'), button);
  return card;
}

async function openInvoices() {
  if (!user) {
    view('auth');
    setNotice('Sign in to view your invoices.', 'info');
    return;
  }
  if (!['ADMIN', 'CUSTOMER'].includes(user.role)) {
    toast('Invoices unavailable', 'Invoices are available to customers and administrators.', 'error');
    return;
  }
  activateNav('invoices');
  view('results');
  setText($('resultTitle'), user.role === 'ADMIN' ? 'All invoices' : 'My invoices');
  const host = $('resultList');
  host.replaceChildren(node('p', 'Loading invoices…', 'muted'));

  try {
    const invoices = await api('/api/invoices');
    host.replaceChildren();
    if (!Array.isArray(invoices) || !invoices.length) {
      host.append(emptyState('No invoices yet', 'An invoice is created automatically when an order is placed.', 'Browse products', openCatalog));
      return;
    }
    for (const invoice of invoices) host.append(invoiceCard(invoice));
  } catch (error) {
    host.replaceChildren(errorState('Could not load invoices', errorMessage(error), openInvoices));
    notifyError(error);
  }
}

/* ---------- account ---------- */

function accountPanel() {
  if (!user) {
    view('auth');
    return;
  }
  activateNav(null);
  view('workspace');
  setText($('workspaceTitle'), 'My account');
  const body = $('workspaceBody');
  body.replaceChildren();

  const welcome = node('div', '', 'welcome-card');
  const copy = node('div');
  copy.append(
    node('h2', `Hello, ${user.fullName}`),
    node('p', `${ROLE_LABELS[user.role] || user.role} · ${user.email}`)
  );
  welcome.append(copy);
  if (user.vendorStatus) welcome.append(statusBadge(user.vendorStatus));
  body.append(welcome);

  const grid = node('div', '', 'detail-grid');
  grid.append(
    detailItem('Full name', user.fullName),
    detailItem('Email', user.email),
    detailItem('Role', ROLE_LABELS[user.role] || user.role),
    detailItem('Account status', user.enabled ? 'Enabled' : 'Disabled'),
    detailItem('User ID', user.userId)
  );
  if (user.vendorId) grid.append(detailItem('Vendor ID', user.vendorId));
  body.append(node('div', '', 'panel'), grid);

  const actions = node('div', '', 'order-actions');
  const browse = node('button', 'Browse products', 'primary');
  browse.type = 'button';
  browse.onclick = run(openCatalog);
  const dashboard = node('button', 'Back to overview');
  dashboard.type = 'button';
  dashboard.onclick = run(dashboardPanel);
  const signOut = node('button', 'Sign out', 'danger');
  signOut.type = 'button';
  signOut.onclick = logout;
  actions.append(browse, dashboard, signOut);
  body.append(actions);
}

/* ---------- dashboard ---------- */

function welcomeCard() {
  const box = node('div', '', 'welcome-card');
  const copy = node('div');
  const firstName = String(user.fullName || 'there').split(' ')[0];
  copy.append(
    node('h2', `Welcome back, ${firstName}`),
    node('p', `${ROLE_LABELS[user.role] || user.role} workspace · ${user.email}`)
  );
  box.append(copy);
  if (user.vendorStatus) box.append(statusBadge(user.vendorStatus));
  return box;
}

function statCard(label, value, hint) {
  const card = node('div', '', 'stat');
  card.append(node('span', label), node('strong', value));
  if (hint) card.append(node('small', hint));
  return card;
}

function dashboardTaskGrid() {
  const grid = node('div', '', 'task-grid');
  for (const entry of roleEntries()) {
    const tile = node('button', '', 'task');
    tile.type = 'button';
    tile.append(node('strong', entry.label), node('span', entry.description), node('span', 'Open →', 'task-link'));
    tile.onclick = run(entry.action);
    grid.append(tile);
  }
  return grid;
}

async function dashboardPanel() {
  if (!user) {
    view('auth');
    return;
  }
  activateNav('dashboard');
  view('workspace');
  setText($('workspaceTitle'), `${ROLE_LABELS[user.role] || 'Your'} dashboard`);
  const body = $('workspaceBody');
  body.replaceChildren(welcomeCard());

  if (user.role === 'VENDOR' && user.vendorStatus !== 'APPROVED') {
    const alert = node('div', '', 'alert warn');
    alert.append(
      node('strong', 'Shop approval required'),
      node('p', user.vendorStatus === 'BLOCKED'
        ? 'Your shop is currently blocked. Contact an administrator before managing products.'
        : 'Your shop is pending administrator approval. You can browse the catalog, but product management unlocks after approval.')
    );
    body.append(alert);
  }

  const stats = node('div', '', 'stat-grid');
  for (let index = 0; index < 4; index += 1) {
    const skeleton = node('div', '', 'stat skeleton');
    skeleton.append(node('span', 'Loading'), node('strong', '—'), node('small', 'Fetching live data'));
    stats.append(skeleton);
  }
  body.append(stats);

  const tasksHead = node('h3', 'Quick actions');
  tasksHead.style.marginTop = '4px';
  body.append(tasksHead, dashboardTaskGrid());

  try {
    const requests = roleStatRequests();
    const results = await Promise.allSettled(requests.map((request) => request.load()));
    stats.replaceChildren();
    let ordersResult = null;
    let lowStockResult = null;
    let pendingVendorsResult = null;

    results.forEach((result, index) => {
      const definition = requests[index];
      let value = '—';
      let hint = definition.hint || '';
      if (result.status === 'fulfilled') {
        value = definition.format ? definition.format(result.value) : String(result.value ?? '—');
        if (definition.id === 'orders') ordersResult = result.value;
        if (definition.id === 'lowStock') lowStockResult = result.value;
        if (definition.id === 'pendingVendors') pendingVendorsResult = result.value;
      } else {
        hint = errorMessage(result.reason);
      }
      stats.append(statCard(definition.label, value, hint));
    });

    if (ordersResult && Array.isArray(ordersResult) && ordersResult.length) {
      const panel = node('div', '', 'panel');
      const head = node('div', '', 'panel-head');
      head.append(node('h3', 'Recent orders'));
      const viewAll = node('button', 'View all orders', 'ghost');
      viewAll.type = 'button';
      viewAll.onclick = run(openOrders);
      head.append(viewAll);
      panel.append(head);
      const list = node('ul', '', 'report-list');
      for (const order of ordersResult.slice(0, 4)) {
        const row = node('li');
        const left = node('span');
        left.append(node('strong', `Order ${shortId(order.orderId)}`), node('span', ` · ${statusText(order.status)}`));
        row.append(left, node('strong', order.total != null ? money(order.total) : '—'));
        list.append(row);
      }
      panel.append(list);
      body.append(panel);
    }

    if (user.role === 'ADMIN' && pendingVendorsResult && Array.isArray(pendingVendorsResult)) {
      const pending = pendingVendorsResult.filter((vendor) => vendor.status === 'PENDING');
      if (pending.length) {
        const panel = node('div', '', 'panel');
        panel.append(node('h3', `Vendors awaiting approval (${pending.length})`));
        const list = node('ul', '', 'report-list');
        for (const vendor of pending.slice(0, 5)) {
          const row = node('li');
          row.append(node('span', vendor.shopName), statusBadge(vendor.status));
          list.append(row);
        }
        panel.append(list);
        const manage = node('button', 'Review vendors', 'primary');
        manage.type = 'button';
        manage.onclick = run(vendorsPanel);
        panel.append(manage);
        body.append(panel);
      }
    }

    if (user.role === 'ADMIN' && lowStockResult && Array.isArray(lowStockResult) && lowStockResult.length) {
      const panel = node('div', '', 'panel');
      panel.append(node('h3', 'Low stock attention'));
      const list = node('ul', '', 'report-list');
      for (const item of lowStockResult.slice(0, 5)) {
        const row = node('li');
        row.append(node('span', item.productName), node('strong', `${item.stock} left`));
        list.append(row);
      }
      panel.append(list);
      body.append(panel);
    }
  } catch (error) {
    stats.replaceChildren(errorState('Could not load dashboard data', errorMessage(error), dashboardPanel));
  }
}

function roleStatRequests() {
  if (user.role === 'ADMIN') {
    return [
      { id: 'users', label: 'Users', load: () => api('/api/admin/users'), format: (value) => String(value.length) },
      { id: 'vendors', label: 'Vendors', load: () => api('/api/admin/vendors'), format: (value) => String(value.length) },
      { id: 'orders', label: 'Orders', load: () => api('/api/orders'), format: (value) => String(value.length) },
      { id: 'lowStock', label: 'Low stock', load: () => api('/api/admin/reports/low-stock'), format: (value) => String(value.length) },
      { id: 'invoices', label: 'Invoices', load: () => api('/api/invoices'), format: (value) => String(value.length) },
      { id: 'pendingVendors', label: 'Pending vendors', load: () => api('/api/admin/vendors'), format: (value) => String(value.filter((vendor) => vendor.status === 'PENDING').length) }
    ];
  }
  if (user.role === 'STAFF') {
    return [
      { id: 'orders', label: 'Orders', load: () => api('/api/orders'), format: (value) => String(value.length) },
      { id: 'scans', label: 'Scans recorded', load: () => api('/api/inventory/scans'), format: (value) => String(value.length) },
      { id: 'products', label: 'Catalog products', load: allProducts, format: (value) => String(value.length) }
    ];
  }
  if (user.role === 'VENDOR') {
    return [
      { id: 'products', label: 'My products', load: async () => (await allProducts()).filter((product) => product.vendorId === user.vendorId), format: (value) => String(value.length) },
      { id: 'orders', label: 'Related orders', load: () => api('/api/orders'), format: (value) => String(value.length) },
      { id: 'status', label: 'Shop status', load: async () => user.vendorStatus || '—', format: (value) => String(value) }
    ];
  }
  return [
    { id: 'orders', label: 'My orders', load: () => api('/api/orders'), format: (value) => String(value.length) },
    { id: 'invoices', label: 'My invoices', load: () => api('/api/invoices'), format: (value) => String(value.length) },
    { id: 'bag', label: 'Items in bag', load: async () => Array.from(cart.values()).reduce((total, item) => total + item.quantity, 0), format: (value) => String(value) }
  ];
}

/* keep the public name used by nav wiring */
async function dashboard() {
  return dashboardPanel();
}

/* ---------- admin: users ---------- */

function tableWrap(table) {
  const wrap = node('div', '', 'table-wrap');
  wrap.append(table);
  return wrap;
}

function headerCell(text) {
  const cell = document.createElement('th');
  cell.scope = 'col';
  cell.textContent = text;
  return cell;
}

function bodyCell(content, label) {
  const cell = document.createElement('td');
  if (label) cell.dataset.label = label;
  if (content instanceof Node) cell.append(content);
  else cell.textContent = content ?? '';
  return cell;
}

function filterTable(table, term) {
  const needle = String(term || '').trim().toLowerCase();
  for (const row of $$('tbody tr', table)) {
    row.hidden = needle !== '' && !row.textContent.toLowerCase().includes(needle);
  }
}

async function usersPanel() {
  if (!user || user.role !== 'ADMIN') {
    toast('Access denied', 'Administrator access is required.', 'error');
    return;
  }
  activateNav('users');
  view('workspace');
  setText($('workspaceTitle'), 'Manage users');
  const body = $('workspaceBody');
  body.replaceChildren(node('p', 'Loading users…', 'muted'));

  try {
    const users = await api('/api/admin/users');
    body.replaceChildren();

    const head = node('div', '', 'panel-head');
    const copy = node('div');
    copy.append(node('h3', 'Accounts'), node('p', `${users.length} registered account(s). Roles are enforced by the server.`, 'muted'));
    const search = document.createElement('input');
    search.type = 'search';
    search.placeholder = 'Filter users…';
    search.className = '';
    search.style.maxWidth = '240px';
    head.append(copy, search);
    body.append(head);

    const table = node('table', '', 'data-table');
    const thead = document.createElement('thead');
    const headRow = document.createElement('tr');
    for (const label of ['User', 'Role', 'Status', 'Shop / vendor', 'Actions']) headRow.append(headerCell(label));
    thead.append(headRow);
    const tbody = document.createElement('tbody');

    for (const account of users) {
      const row = document.createElement('tr');

      const userCell = node('div');
      userCell.append(node('span', account.fullName, 'cell-main'), node('span', account.email, 'cell-sub'));
      row.append(bodyCell(userCell, 'User'));

      row.append(bodyCell(ROLE_LABELS[account.role] || account.role, 'Role'));
      row.append(bodyCell(badge(account.enabled ? 'Enabled' : 'Disabled', account.enabled ? 'success' : 'danger'), 'Status'));

      const shopCell = node('div');
      shopCell.append(
        node('span', account.vendorId ? shortId(account.vendorId) : '—', 'cell-main'),
        node('span', account.vendorStatus || 'No vendor profile', 'cell-sub')
      );
      row.append(bodyCell(shopCell, 'Shop'));

      const form = node('form', '', 'inline-row-form');
      const roleSelect = document.createElement('select');
      roleSelect.name = 'role';
      for (const role of ['ADMIN', 'STAFF', 'VENDOR', 'CUSTOMER']) {
        const option = document.createElement('option');
        option.value = role;
        option.textContent = ROLE_LABELS[role];
        if (account.role === role) option.selected = true;
        roleSelect.append(option);
      }
      const shopInput = document.createElement('input');
      shopInput.name = 'shopName';
      shopInput.placeholder = 'Shop name';
      shopInput.value = account.role === 'VENDOR' ? '' : '';
      shopInput.hidden = account.role !== 'VENDOR';

      const submit = node('button', 'Update', 'primary');
      submit.type = 'submit';
      submit.disabled = account.userId === user.userId;

      roleSelect.onchange = () => {
        shopInput.hidden = roleSelect.value !== 'VENDOR';
        shopInput.required = roleSelect.value === 'VENDOR';
      };
      shopInput.required = account.role === 'VENDOR';

      form.append(roleSelect, shopInput, submit);
      form.onsubmit = run(async (event) => {
        event.preventDefault();
        clearFormError(form);
        const role = roleSelect.value;
        const shopName = shopInput.value.trim();
        if (role === 'VENDOR' && !shopName && account.role !== 'VENDOR') {
          setFormError(form, 'Shop name is required.');
          shopInput.focus();
          return;
        }
        const payload = { role };
        if (role === 'VENDOR' && shopName) payload.shopName = shopName;
        try {
          await api(`/api/admin/users/${encodeURIComponent(account.userId)}/role`, { method: 'PATCH', body: payload });
          toast('Role updated', `${account.fullName} is now ${ROLE_LABELS[role] || role}.`, 'success');
          await usersPanel();
        } catch (error) {
          setFormError(form, errorMessage(error));
          throw error;
        }
      }, { form });

      const actions = node('div', '', 'cell-actions');
      if (account.userId === user.userId) actions.append(node('span', 'Current account', 'muted small'));
      actions.append(form);
      row.append(bodyCell(actions, 'Actions'));
      tbody.append(row);
    }

    table.append(thead, tbody);
    body.append(tableWrap(table));
    search.oninput = () => filterTable(table, search.value);
  } catch (error) {
    body.replaceChildren(errorState('Could not load users', errorMessage(error), usersPanel));
    notifyError(error);
  }
}

/* ---------- admin: vendors ---------- */

async function updateVendorStatus(vendor, status, button) {
  await withButtonBusy(button, 'Updating…', async () => {
    await api(`/api/admin/vendors/${encodeURIComponent(vendor.vendorId)}/status`, {
      method: 'PATCH',
      body: { status }
    });
    toast('Vendor updated', `${vendor.shopName} is now ${status}.`, 'success');
    await vendorsPanel();
  });
}

async function vendorsPanel() {
  if (!user || user.role !== 'ADMIN') {
    toast('Access denied', 'Administrator access is required.', 'error');
    return;
  }
  activateNav('vendors');
  view('workspace');
  setText($('workspaceTitle'), 'Manage vendors');
  const body = $('workspaceBody');
  body.replaceChildren(node('p', 'Loading vendors…', 'muted'));

  try {
    const vendors = await api('/api/admin/vendors');
    body.replaceChildren();
    const pending = vendors.filter((vendor) => vendor.status === 'PENDING').length;
    const approved = vendors.filter((vendor) => vendor.status === 'APPROVED').length;
    const head = node('div', '', 'panel-head');
    const copy = node('div');
    copy.append(node('h3', 'Shops'), node('p', `${vendors.length} shop(s) · ${approved} approved · ${pending} pending`, 'muted'));
    head.append(copy);
    body.append(head);

    if (!vendors.length) {
      body.append(emptyState('No vendors yet', 'Vendor accounts will appear here after signup.'));
      return;
    }

    const table = node('table', '', 'data-table');
    const thead = document.createElement('thead');
    const headRow = document.createElement('tr');
    for (const label of ['Shop', 'Vendor ID', 'Status', 'Actions']) headRow.append(headerCell(label));
    thead.append(headRow);
    const tbody = document.createElement('tbody');

    for (const vendor of vendors) {
      const row = document.createElement('tr');
      const shop = node('div');
      shop.append(node('span', vendor.shopName, 'cell-main'), node('span', shortId(vendor.vendorId), 'cell-sub'));
      row.append(bodyCell(shop, 'Shop'));
      row.append(bodyCell(shortId(vendor.vendorId), 'Vendor ID'));
      row.append(bodyCell(statusBadge(vendor.status), 'Status'));

      const actions = node('div', '', 'cell-actions');
      if (vendor.status !== 'APPROVED') {
        const approve = node('button', 'Approve', 'primary');
        approve.type = 'button';
        approve.onclick = () => updateVendorStatus(vendor, 'APPROVED', approve);
        actions.append(approve);
      }
      if (vendor.status !== 'BLOCKED') {
        const block = node('button', 'Block', 'danger');
        block.type = 'button';
        block.onclick = () => updateVendorStatus(vendor, 'BLOCKED', block);
        actions.append(block);
      }
      row.append(bodyCell(actions, 'Actions'));
      tbody.append(row);
    }

    table.append(thead, tbody);
    body.append(tableWrap(table));
  } catch (error) {
    body.replaceChildren(errorState('Could not load vendors', errorMessage(error), vendorsPanel));
    notifyError(error);
  }
}

/* ---------- products: vendor + admin ---------- */

async function allProducts() {
  const products = [];
  let currentPage = 0;
  let data;
  do {
    data = await api(`/api/products?size=100&page=${currentPage}`, { credentials: null });
    if (!data || !Array.isArray(data.content)) throw new Error('Unexpected product page response.');
    products.push(...data.content);
    currentPage += 1;
  } while (currentPage < (Number(data.totalPages) || 1) && currentPage < 20);
  return products;
}

function categoryFields(editor, product, activeCategory) {
  const fieldFor = {
    CLOTHES: editor.querySelector('[data-category="CLOTHES"]'),
    ELECTRONICS: editor.querySelector('[data-category="ELECTRONICS"]'),
    FURNITURE: editor.querySelector('[data-category="FURNITURE"]'),
    TOYS: editor.querySelector('[data-category="TOYS"]')
  };
  for (const [category, wrapper] of Object.entries(fieldFor)) {
    if (!wrapper) continue;
    const active = category === activeCategory;
    wrapper.hidden = !active;
    $$('input, select', wrapper).forEach((input) => {
      input.disabled = !active;
      input.required = active;
    });
  }
}

function productEditor(product, approvedVendors) {
  const editing = Boolean(product && product.productId);
  const form = node('form', '', 'product-editor');
  form.noValidate = true;

  const id = `product-editor-${Math.random().toString(36).slice(2)}`;
  form.id = id;

  const basic = document.createElement('fieldset');
  const legend = document.createElement('legend');
  legend.textContent = editing ? 'Edit product' : 'New product';
  basic.append(legend);

  const row = node('div', '', 'field-row');

  function textField(name, label, value = '', type = 'text', attributes = {}) {
    const wrapper = node('label', label);
    const input = document.createElement('input');
    input.name = name;
    input.type = type;
    input.value = value ?? '';
    for (const [key, attributeValue] of Object.entries(attributes)) input.setAttribute(key, attributeValue);
    wrapper.append(input);
    return wrapper;
  }

  row.append(
    textField('name', 'Name', product?.name || '', 'text', { required: 'required', placeholder: 'Product name' }),
    textField('price', 'Price (OMR)', product?.price ?? '', 'number', { min: '0.001', step: '0.001', required: 'required' }),
    textField('stock', 'Stock', product?.stock ?? '', 'number', { min: '0', step: '1', required: 'required' })
  );

  const categoryWrapper = node('label', 'Category');
  const categorySelect = document.createElement('select');
  categorySelect.name = 'category';
  for (const category of Object.keys(CATEGORY_LABELS)) {
    const option = document.createElement('option');
    option.value = category;
    option.textContent = CATEGORY_LABELS[category];
    if ((product?.category || 'CLOTHES') === category) option.selected = true;
    categorySelect.append(option);
  }
  categoryWrapper.append(categorySelect);
  row.append(categoryWrapper);
  basic.append(row);

  const descriptionWrapper = node('label', 'Description');
  const description = document.createElement('textarea');
  description.name = 'description';
  description.placeholder = 'Describe the product';
  description.value = product?.description || '';
  descriptionWrapper.append(description);
  basic.append(descriptionWrapper);

  if (user.role === 'ADMIN') {
    const vendorWrapper = node('label', 'Shop');
    const vendorSelect = document.createElement('select');
    vendorSelect.name = 'vendorId';
    vendorSelect.required = true;
    for (const vendor of approvedVendors) {
      const option = document.createElement('option');
      option.value = vendor.vendorId;
      option.textContent = `${vendor.shopName} (${shortId(vendor.vendorId)})`;
      if (product?.vendorId === vendor.vendorId) option.selected = true;
      vendorSelect.append(option);
    }
    vendorWrapper.append(vendorSelect);
    basic.append(vendorWrapper);
  }

  form.append(basic);

  const categoryBlock = node('fieldset');
  const categoryLegend = document.createElement('legend');
  categoryLegend.textContent = 'Category-specific details';
  categoryBlock.append(categoryLegend);

  function categoryField(labelText, category, child) {
    const wrapper = node('label', labelText);
    wrapper.dataset.category = category;
    wrapper.append(child);
    return wrapper;
  }

  const sizeSelect = document.createElement('select');
  sizeSelect.name = 'size';
  for (const size of SIZES) {
    const option = document.createElement('option');
    option.value = size;
    option.textContent = size;
    if ((product?.size || 'M') === size) option.selected = true;
    sizeSelect.append(option);
  }

  const warranty = document.createElement('input');
  warranty.type = 'number';
  warranty.name = 'warrantyMonths';
  warranty.min = '1';
  warranty.step = '1';
  warranty.placeholder = '12';
  warranty.value = product?.warrantyMonths ?? '';

  const material = document.createElement('input');
  material.name = 'material';
  material.placeholder = 'e.g. Oak';
  material.value = product?.material || '';

  const minAge = document.createElement('input');
  minAge.type = 'number';
  minAge.name = 'minAge';
  minAge.min = '0';
  minAge.max = '18';
  minAge.step = '1';
  minAge.placeholder = '6';
  minAge.value = product?.minAge ?? '';

  categoryBlock.append(
    categoryField('Size (XS–XXL)', 'CLOTHES', sizeSelect),
    categoryField('Warranty months', 'ELECTRONICS', warranty),
    categoryField('Material', 'FURNITURE', material),
    categoryField('Minimum age (0–18)', 'TOYS', minAge)
  );
  form.append(categoryBlock);

  categoryFields(form, product, product?.category || 'CLOTHES');
  categorySelect.onchange = () => categoryFields(form, product, categorySelect.value);

  const submit = node('button', editing ? 'Save changes' : 'Add product', 'primary');
  submit.type = 'submit';
  const submitRow = node('div', '', 'submit-row');
  submitRow.append(submit);
  form.append(submitRow);

  form.onsubmit = run(async (event) => {
    event.preventDefault();
    clearFormError(form);
    const values = form.elements;
    const name = values.name.value.trim();
    const price = Number(values.price.value);
    const stock = Number(values.stock.value);
    const category = values.category.value;

    if (!name) { setFormError(form, 'Product name is required.'); values.name.focus(); return; }
    if (!Number.isFinite(price) || price <= 0) { setFormError(form, 'Price must be greater than zero.'); values.price.focus(); return; }
    if (!Number.isInteger(stock) || stock < 0) { setFormError(form, 'Stock must be a whole number of zero or more.'); values.stock.focus(); return; }

    const payload = {
      name,
      description: values.description.value.trim(),
      price,
      stock,
      category,
      size: null,
      warrantyMonths: null,
      material: null,
      minAge: null
    };

    if (category === 'CLOTHES') {
      if (!SIZES.includes(values.size.value)) { setFormError(form, 'Choose a size from XS to XXL.'); values.size.focus(); return; }
      payload.size = values.size.value;
    } else if (category === 'ELECTRONICS') {
      const warrantyValue = Number(values.warrantyMonths.value);
      if (!Number.isInteger(warrantyValue) || warrantyValue < 1) { setFormError(form, 'Warranty must be at least one month.'); values.warrantyMonths.focus(); return; }
      payload.warrantyMonths = warrantyValue;
    } else if (category === 'FURNITURE') {
      if (!values.material.value.trim()) { setFormError(form, 'Material is required for furniture.'); values.material.focus(); return; }
      payload.material = values.material.value.trim();
    } else if (category === 'TOYS') {
      const age = Number(values.minAge.value);
      if (!Number.isInteger(age) || age < 0 || age > 18) { setFormError(form, 'Minimum age must be between 0 and 18.'); values.minAge.focus(); return; }
      payload.minAge = age;
    }

    if (user.role === 'ADMIN') {
      const vendorId = values.vendorId?.value;
      if (!vendorId) { setFormError(form, 'Choose an approved shop.'); values.vendorId?.focus(); return; }
      if (!editing) payload.vendorId = vendorId;
    }

    try {
      await api(`/api/products${editing ? `/${encodeURIComponent(product.productId)}` : ''}`, {
        method: editing ? 'PUT' : 'POST',
        body: payload
      });
      toast(editing ? 'Product updated' : 'Product created', `${name} was saved successfully.`, 'success');
      if (!editing) form.reset();
      await productsPanel();
    } catch (error) {
      setFormError(form, errorMessage(error));
      throw error;
    }
  }, { form });

  return form;
}

async function productsPanel() {
  if (!user || !['ADMIN', 'VENDOR'].includes(user.role)) {
    toast('Access denied', 'Only vendors and administrators can manage products.', 'error');
    return;
  }
  activateNav('products');
  view('workspace');
  setText($('workspaceTitle'), user.role === 'ADMIN' ? 'Manage products' : 'My products');
  const body = $('workspaceBody');
  body.replaceChildren(node('p', 'Loading products…', 'muted'));

  if (user.role === 'VENDOR' && user.vendorStatus !== 'APPROVED') {
    body.replaceChildren();
    const alert = node('div', '', 'alert warn');
    alert.append(
      node('strong', 'Shop approval required'),
      node('p', 'Your shop must be approved by an administrator before you can manage products. You can still browse the catalog.')
    );
    body.append(alert);
    const browse = node('button', 'Browse products', 'primary');
    browse.type = 'button';
    browse.onclick = run(openCatalog);
    body.append(browse);
    return;
  }

  try {
    const products = await allProducts();
    const own = user.role === 'ADMIN'
      ? products
      : products.filter((product) => product.vendorId === user.vendorId);
    const vendors = user.role === 'ADMIN'
      ? (await api('/api/admin/vendors')).filter((vendor) => vendor.status === 'APPROVED')
      : [];

    body.replaceChildren();

    if (user.role === 'ADMIN' && !vendors.length) {
      const alert = node('div', '', 'alert warn');
      alert.append(node('strong', 'No approved shops'), node('p', 'Approve a vendor before creating products on their behalf.'));
      body.append(alert);
    }

    const addDetails = document.createElement('details');
    const addSummary = document.createElement('summary');
    addSummary.textContent = '+ Add product';
    addDetails.append(addSummary, productEditor({}, vendors));
    if (user.role !== 'ADMIN' || vendors.length) body.append(addDetails);

    const heading = node('div', '', 'panel-head');
    heading.append(node('h3', user.role === 'ADMIN' ? `All products (${own.length})` : `My products (${own.length})`));
    body.append(heading);

    if (!own.length) {
      body.append(emptyState('No products yet', user.role === 'ADMIN' ? 'Create a product for an approved shop.' : 'Add your first product using the form above.'));
      return;
    }

    for (const product of own) {
      const card = node('article', '', 'panel product-row');
      const header = node('header', '', 'panel-head');
      const title = node('div');
      title.append(
        node('h3', product.name),
        node('p', `${categoryLabel(product.category)} · ${money(product.price)} · ${product.stock} in stock`, 'muted')
      );
      header.append(title, badge(categoryLabel(product.category), 'cat'));
      card.append(header);

      if (user.role === 'ADMIN') card.append(node('p', `Shop: ${shortId(product.vendorId)}`, 'muted small'));

      const editDetails = document.createElement('details');
      const editSummary = document.createElement('summary');
      editSummary.textContent = 'Edit product';
      editDetails.append(editSummary, productEditor(product, vendors));
      card.append(editDetails);

      const remove = node('button', 'Delete product', 'danger');
      remove.type = 'button';
      remove.onclick = () => run(async () => {
        if (!window.confirm(`Delete “${product.name}”? This cannot be undone.`)) return;
        await withButtonBusy(remove, 'Deleting…', async () => {
          await api(`/api/products/${encodeURIComponent(product.productId)}`, { method: 'DELETE' });
          toast('Product deleted', `${product.name} was removed.`, 'success');
          await productsPanel();
        });
      })();
      card.append(node('div', '', 'order-actions'), remove);
      body.append(card);
    }
  } catch (error) {
    body.replaceChildren(errorState('Could not load products', errorMessage(error), productsPanel));
    notifyError(error);
  }
}

/* ---------- inventory ---------- */

async function receivePanel() {
  if (!user || !['STAFF', 'ADMIN'].includes(user.role)) {
    toast('Access denied', 'Staff or administrator access is required.', 'error');
    return;
  }
  activateNav('inventory');
  view('workspace');
  setText($('workspaceTitle'), 'Receive stock');
  const body = $('workspaceBody');
  body.replaceChildren(node('p', 'Loading products…', 'muted'));

  try {
    const products = await allProducts();
    body.replaceChildren();
    body.append(node('p', 'Choose a product and enter the scanner sequence. This adds the decoded units to inventory.', 'intro'));

    if (!products.length) {
      body.append(emptyState('No products available', 'A product must exist before stock can be received.'));
      return;
    }

    const card = node('article', '', 'panel');
    card.append(node('h3', 'Scan delivery'));
    const form = node('form');
    form.noValidate = true;
    const productWrapper = node('label', 'Product');
    const select = document.createElement('select');
    select.name = 'productId';
    for (const product of products) {
      const option = document.createElement('option');
      option.value = product.productId;
      option.textContent = `${product.name} · ${product.stock} in stock`;
      select.append(option);
    }
    productWrapper.append(select);

    const sequenceWrapper = node('label', 'Barcode sequence');
    const sequence = document.createElement('input');
    sequence.name = 'sequence';
    sequence.placeholder = 'e.g. abbcc';
    sequence.autocomplete = 'off';
    sequence.spellcheck = false;
    sequence.required = true;
    sequence.pattern = '[a-z_]+';
    sequenceWrapper.append(sequence);

    const submit = node('button', 'Scan delivery', 'primary');
    submit.type = 'submit';
    form.append(productWrapper, sequenceWrapper, submit);
    card.append(form);

    const result = node('div', '', 'alert info');
    result.hidden = true;
    card.append(result);

    const history = node('button', 'View scan history', 'ghost');
    history.type = 'button';
    history.onclick = run(historyPanel);
    card.append(node('div', '', 'order-actions'), history);
    body.append(card);

    form.onsubmit = run(async (event) => {
      event.preventDefault();
      clearFormError(form);
      const sequenceValue = sequence.value.trim();
      if (!sequenceValue) {
        setFormError(form, 'Enter a scanner sequence.');
        sequence.focus();
        return;
      }
      if (!/^[a-z_]+$/.test(sequenceValue)) {
        setFormError(form, 'Use lowercase letters a–z and underscores only.');
        sequence.focus();
        return;
      }
      try {
        const scan = await api('/api/inventory/scans', {
          method: 'POST',
          body: { productId: select.value, sequence: sequenceValue }
        });
        result.hidden = false;
        result.className = 'alert info';
        result.replaceChildren();
        result.append(
          node('strong', 'Delivery received'),
          node('p', `Boxes: [${(scan.boxes || []).join(', ')}] · Units added: ${scan.unitsAdded} · New stock: ${scan.stockNow}`),
          node('p', `Recorded by ${scan.scannedBy}`)
        );
        toast('Stock received', `${scan.unitsAdded} unit(s) added. New stock: ${scan.stockNow}.`, 'success');
        sequence.value = '';
        const option = select.options[select.selectedIndex];
        if (option) {
          const product = products.find((item) => item.productId === select.value);
          if (product) option.textContent = `${product.name} · ${scan.stockNow} in stock`;
        }
      } catch (error) {
        setFormError(form, errorMessage(error));
        throw error;
      }
    }, { form });
  } catch (error) {
    body.replaceChildren(errorState('Could not load products', errorMessage(error), receivePanel));
    notifyError(error);
  }
}

async function historyPanel() {
  if (!user || !['STAFF', 'ADMIN'].includes(user.role)) {
    toast('Access denied', 'Staff or administrator access is required.', 'error');
    return;
  }
  activateNav('history');
  view('workspace');
  setText($('workspaceTitle'), 'Scan history');
  const body = $('workspaceBody');
  body.replaceChildren(node('p', 'Loading scans…', 'muted'));

  try {
    const scans = await api('/api/inventory/scans');
    body.replaceChildren();
    const head = node('div', '', 'panel-head');
    const copy = node('div');
    copy.append(node('h3', 'Inventory scans'), node('p', `${scans.length} scan record(s), newest first.`, 'muted'));
    head.append(copy);

    if (user.role === 'ADMIN' && scans.length) {
      const clear = node('button', 'Clear history', 'danger');
      clear.type = 'button';
      clear.onclick = run(async () => {
        if (!window.confirm('Clear the entire scan history? This permanently deletes all scan records.')) return;
        await withButtonBusy(clear, 'Clearing…', async () => {
          await api('/api/inventory/scans', { method: 'DELETE' });
          toast('History cleared', 'All scan records were removed.', 'success');
          await historyPanel();
        });
      });
      head.append(clear);
    }
    body.append(head);

    if (!scans.length) {
      body.append(emptyState('No scan records', 'Receive a delivery to create the first scan record.'));
      return;
    }

    const table = node('table', '', 'data-table');
    const thead = document.createElement('thead');
    const headRow = document.createElement('tr');
    const labels = ['Sequence', 'Boxes', 'Units', 'Stock after', 'Scanned by', 'Time', 'Correction'];
    for (const label of labels) headRow.append(headerCell(label));
    thead.append(headRow);
    const tbody = document.createElement('tbody');

    for (const scan of scans) {
      const row = document.createElement('tr');
      row.append(
        bodyCell(scan.input || '—', 'Sequence'),
        bodyCell(`[${(scan.boxes || []).join(', ')}]`, 'Boxes'),
        bodyCell(String(scan.unitsAdded), 'Units'),
        bodyCell(String(scan.stockNow), 'Stock after'),
        bodyCell(scan.scannedBy || '—', 'Scanned by'),
        bodyCell(dateText(scan.timestamp), 'Time')
      );

      if (user.role === 'ADMIN') {
        const form = node('form');
        form.noValidate = true;
        const input = document.createElement('input');
        input.name = 'sequence';
        input.value = scan.input || '';
        input.required = true;
        input.pattern = '[a-z_]+';
        const submit = node('button', 'Update', 'primary');
        submit.type = 'submit';
        form.append(input, submit);
        form.onsubmit = run(async (event) => {
          event.preventDefault();
          clearFormError(form);
          const value = input.value.trim();
          if (!value || !/^[a-z_]+$/.test(value)) {
            setFormError(form, 'Use lowercase letters and underscores.');
            input.focus();
            return;
          }
          try {
            await api(`/api/inventory/scans/${encodeURIComponent(scan.scanId)}`, {
              method: 'PATCH',
              body: { sequence: value }
            });
            toast('Scan corrected', 'Stock and scan totals were recalculated.', 'success');
            await historyPanel();
          } catch (error) {
            setFormError(form, errorMessage(error));
            throw error;
          }
        }, { form });
        row.append(bodyCell(form, 'Correction'));
      } else {
        row.append(bodyCell('Staff read-only', 'Correction'));
      }
      tbody.append(row);
    }

    table.append(thead, tbody);
    body.append(tableWrap(table));
  } catch (error) {
    body.replaceChildren(errorState('Could not load scan history', errorMessage(error), historyPanel));
    notifyError(error);
  }
}

/* ---------- admin: reports ---------- */

function reportCard(title, rows, formatter) {
  const card = node('div', '', 'report-card');
  card.append(node('h3', title, 'report-title'));
  if (!rows.length) {
    card.append(node('p', 'No records', 'muted'));
    return card;
  }
  const list = node('ul', '', 'report-list');
  for (const row of rows) {
    const item = node('li');
    const formatted = formatter(row);
    item.append(node('span', formatted.label), node('strong', formatted.value));
    list.append(item);
  }
  card.append(list);
  return card;
}

async function reportsPanel() {
  if (!user || user.role !== 'ADMIN') {
    toast('Access denied', 'Administrator access is required.', 'error');
    return;
  }
  activateNav('reports');
  view('workspace');
  setText($('workspaceTitle'), 'Sales reports');
  const body = $('workspaceBody');
  body.replaceChildren(node('p', 'Loading reports…', 'muted'));

  const endpoints = [
    {
      path: '/api/admin/reports/top-products',
      title: 'Top products',
      format: (row) => ({ label: row.productName, value: `${row.totalQuantitySold} sold` })
    },
    {
      path: '/api/admin/reports/vendor-revenue',
      title: 'Vendor revenue',
      format: (row) => ({ label: row.shopName, value: money(row.revenue) })
    },
    {
      path: '/api/admin/reports/category-revenue',
      title: 'Category revenue',
      format: (row) => ({ label: categoryLabel(row.category), value: money(row.revenue) })
    },
    {
      path: '/api/admin/reports/low-stock',
      title: 'Low stock',
      format: (row) => ({ label: row.productName, value: `${row.stock} units` })
    }
  ];

  const results = await Promise.allSettled(endpoints.map((endpoint) => api(endpoint.path)));
  body.replaceChildren();
  const grid = node('div', '', 'report-grid');
  let failures = 0;

  results.forEach((result, index) => {
    const endpoint = endpoints[index];
    if (result.status === 'fulfilled') {
      grid.append(reportCard(endpoint.title, Array.isArray(result.value) ? result.value : [], endpoint.format));
    } else {
      failures += 1;
      const card = node('div', '', 'report-card');
      card.append(node('h3', endpoint.title), node('p', errorMessage(result.reason), 'form-error'));
      grid.append(card);
    }
  });

  if (failures) {
    const alert = node('div', '', 'alert warn');
    alert.append(node('strong', 'Some reports could not be loaded'), node('p', `${failures} of ${endpoints.length} report requests failed. Try refreshing.`));
    body.append(alert);
  }
  body.append(grid);
}

/* ---------- barcode decoder ---------- */

async function decodeSequence() {
  const form = $('decodeForm');
  clearFormError(form);
  const input = String(form.elements.input.value || '');
  if (!/^[a-z_]*$/.test(input)) {
    setFormError(form, 'Only lowercase a–z and underscores are allowed.');
    form.elements.input.focus();
    toast('Invalid sequence', 'Use lowercase a–z and underscores only.', 'error');
    return;
  }
  const result = await api(`/api/scanner/decode?${new URLSearchParams({ input })}`, { credentials: null });
  setText($('decoded'), JSON.stringify(result));
  setText($('decodedTotal'), Array.isArray(result) && result.length
    ? `Total units: ${result.reduce((total, value) => total + Number(value), 0)}`
    : 'No boxes to add.');
  const chips = $('decodedChips');
  chips.replaceChildren();
  if (Array.isArray(result)) {
    for (const value of result) chips.append(node('span', String(value), 'chip'));
  }
}

/* ---------- wire up events ---------- */

function wireEvents() {
  $('login').onsubmit = run(signIn);
  $('signup').onsubmit = run(signUp);
  $('signup').elements.role.onchange = toggleShopName;
  toggleShopName();

  $$('.reveal').forEach((button) => {
    button.onclick = () => {
      const wrapper = button.closest('.password-wrap');
      const input = wrapper?.querySelector('input');
      if (!input) return;
      const showing = input.type === 'text';
      input.type = showing ? 'password' : 'text';
      button.textContent = showing ? 'Show' : 'Hide';
      button.setAttribute('aria-label', showing ? 'Show password' : 'Hide password');
    };
  });

  $('account').onclick = run(() => {
    if (user) accountPanel();
    else view('auth');
  });
  $('logout').onclick = logout;
  $('bagLink').onclick = run(openBag);
  $('dashboard').onclick = run(dashboardPanel);
  $('brandHome').onclick = run((event) => {
    event.preventDefault();
    return openCatalog();
  });
  $('heroBrowse').onclick = run(openCatalog);
  $('heroSignin').onclick = run(() => view('auth'));
  $('menuToggle').onclick = toggleMenu;
  $('sidebarOverlay').onclick = closeMenu;
  $('messageClose').onclick = clearNotice;
  $('resultsBack').onclick = run(() => (user ? dashboardPanel() : openCatalog()));

  $('filters').onsubmit = run(async () => {
    page = 0;
    await loadCatalog();
  });
  $('resetFilters').onclick = run(async () => {
    $('filters').reset();
    page = 0;
    await loadCatalog();
  });
  $('prev').onclick = run(async () => {
    if (page > 0) {
      page -= 1;
      await loadCatalog();
    }
  });
  $('next').onclick = run(async () => {
    if (!lastPage) {
      page += 1;
      await loadCatalog();
    }
  });
  $('checkout').onclick = run(placeOrder);

  $('decodeForm').onsubmit = run(decodeSequence);
  $('decodeExample').onclick = () => {
    $('decodeForm').elements.input.value = 'abbcc';
    $('decodeForm').elements.input.focus();
  };

  $('dialogClose').onclick = () => $('productDialog').close();
  $('productDialog').addEventListener('click', (event) => {
    if (event.target === $('productDialog')) $('productDialog').close();
  });

  document.addEventListener('keydown', (event) => {
    if (event.key === 'Escape') {
      closeMenu();
    }
  });
}

function init() {
  wireEvents();
  setIdentity();
  activateNav('catalog');
  view('catalog');
  loadCatalog();
}

if (document.readyState === 'loading') {
  document.addEventListener('DOMContentLoaded', init);
} else {
  init();
}
