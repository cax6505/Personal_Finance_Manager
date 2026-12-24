// Shared helpers: API calls, element creation, formatting, dialogs and charts.

export const $ = (selector) => document.querySelector(selector);
export const MONTHS = ['January', 'February', 'March', 'April', 'May', 'June', 'July',
  'August', 'September', 'October', 'November', 'December'];

// ---------- API ----------

/** Calls the API and returns the JSON body. Throws an Error with the server's message on failure. */
export async function api(method, path, body) {
  let response;
  try {
    response = await fetch('/api' + path, {
      method,
      headers: body ? { 'Content-Type': 'application/json' } : {},
      body: body ? JSON.stringify(body) : undefined,
    });
  } catch {
    throw new Error('Could not reach the server. Please try again.');
  }
  const data = await response.json().catch(() => ({}));
  if (!response.ok) {
    if (response.status === 401 && path !== '/auth/login') window.dispatchEvent(new Event('session-ended'));
    throw new Error(data.message || 'Something went wrong');
  }
  return data;
}

// ---------- Elements ----------

/** Creates an element. Children are added as text or nodes, so user input is never parsed as HTML. */
export function el(tag, props = {}, ...children) {
  const node = document.createElement(tag);
  for (const [name, value] of Object.entries(props)) {
    if (value === undefined || value === false) continue;
    if (name.startsWith('on')) node.addEventListener(name.slice(2), value);
    else if (name === 'style') node.style.cssText = value;
    else node.setAttribute(name, value === true ? '' : value);
  }
  node.append(...children.flat(Infinity).filter((child) => child !== null && child !== undefined && child !== false));
  return node;
}

const ICONS = {
  overview: '<path d="M4 11l8-7 8 7v9H4zM10 20v-6h4v6"/>',
  transactions: '<path d="M7 4v14m0 0l-3-3m3 3l3-3M17 20V6m0 0l-3 3m3-3l3 3"/>',
  goals: '<path d="M6 21V4m0 1h12l-3 4 3 4H6"/>',
  reports: '<path d="M4 20h16M7 16v-5M12 16V6M17 16v-8"/>',
  categories: '<path d="M4 4h7l9 9-7 7-9-9zM8 8h.01"/>',
  plus: '<path d="M12 5v14M5 12h14"/>',
  edit: '<path d="M4 20l1-4L16 5l3 3L8 19zM14 7l3 3"/>',
  remove: '<path d="M5 7h14M10 7V4h4v3M7 7l1 13h8l1-13M10.5 11v5M13.5 11v5"/>',
  previous: '<path d="M14 6l-6 6 6 6"/>',
  next: '<path d="M10 6l6 6-6 6"/>',
  close: '<path d="M6 6l12 12M18 6L6 18"/>',
  Salary: '<path d="M3 7h18v11H3zM12 15a2.5 2.5 0 100-5 2.5 2.5 0 000 5M6 10v5M18 10v5"/>',
  Food: '<path d="M7 3v7a2 2 0 01-4 0V3M5 12v9M5 3v6M17 3c-3 2-4 6-3 10h3zM17 13v8"/>',
  Rent: '<path d="M8 13a4 4 0 100-8 4 4 0 000 8M11 11l9 9M16 16l2-2M8 9h.01"/>',
  Transportation: '<path d="M5 4h14v13H5zM5 11h14M8 17v3M16 17v3M8.5 14h.01M15.5 14h.01"/>',
  Entertainment: '<path d="M3 7h18v3a2 2 0 000 4v3H3v-3a2 2 0 000-4zM14 7v10"/>',
  Healthcare: '<path d="M9 4h6v5h5v6h-5v5H9v-5H4V9h5z"/>',
  Utilities: '<path d="M13 3L5 14h6l-1 7 8-11h-6z"/>',
};

/** One of the fixed icons above; unknown names (custom categories) get the tag icon. */
export function icon(name) {
  const holder = document.createElement('template');
  holder.innerHTML = `<svg class="icon" viewBox="0 0 24 24" aria-hidden="true">${
    Object.hasOwn(ICONS, name) ? ICONS[name] : ICONS.categories}</svg>`;
  return holder.content.firstChild;
}

export function iconButton(name, label, onclick, props = {}) {
  return el('button', { type: 'button', class: 'icon-button ' + name, 'aria-label': label, title: label, onclick, ...props },
    icon(name));
}

/** Radio buttons drawn as one control. Options are [value, label] pairs. */
export function segmented(name, label, options, selected, onchange) {
  return el('fieldset', { class: 'segmented', 'aria-label': label }, options.map(([value, text]) =>
    el('label', {}, el('input', { type: 'radio', name, value, checked: value === selected, onchange: () => onchange?.(value) }),
      el('span', {}, text))));
}

// ---------- Formatting ----------

export const money = (value) => (value < 0 ? '\u2212' : '')
  + Math.abs(value).toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 });
const compact = (value) => value.toLocaleString(undefined, value < 10000
  ? { maximumFractionDigits: 2 } : { notation: 'compact', maximumFractionDigits: 1 });

// The server decides what "today" is in UTC, so the page does the same.
export const today = (offset = 0) => new Date(Date.now() + offset * 864e5).toISOString().slice(0, 10);
export const formatDate = (iso) => `${Number(iso.slice(8))} ${MONTHS[iso.slice(5, 7) - 1].slice(0, 3)} ${iso.slice(0, 4)}`;
export const formatMonth = (key) => `${MONTHS[key.slice(5) - 1]} ${key.slice(0, 4)}`;

/** Moves a "YYYY-MM" key by a number of months. */
export function shiftMonth(key, count) {
  const index = Number(key.slice(0, 4)) * 12 + Number(key.slice(5)) - 1 + count;
  return `${String(Math.floor(index / 12)).padStart(4, '0')}-${String(index % 12 + 1).padStart(2, '0')}`;
}

// ---------- Feedback ----------

let toastTimer;

/** Shows a short message at the bottom of the screen, optionally with a button such as Undo. */
export function toast(message, { failed = false, action, onaction } = {}) {
  clearTimeout(toastTimer);
  const node = $('#toast');
  node.className = failed ? 'failed' : '';
  node.replaceChildren(message);
  if (action) node.append(el('button', { type: 'button', onclick: () => { node.hidden = true; onaction(); } }, action));
  node.hidden = false;
  toastTimer = setTimeout(() => { node.hidden = true; }, action ? 8000 : 3500);
}

/** Submits a form through an async action: blocks double clicks and shows any error in the form. */
export function handleSubmit(form, action) {
  form.addEventListener('submit', async (event) => {
    event.preventDefault();
    const button = form.querySelector('.primary, .delete');
    const error = form.querySelector('.error');
    if (button.disabled) return;
    button.disabled = true;
    error.textContent = '';
    try {
      await action(Object.fromEntries(new FormData(form)));
    } catch (e) {
      error.textContent = e.message;
    }
    button.disabled = false;
  });
}

/** Opens a dialog with a form. It closes when the submit action succeeds. */
export function openDialog({ title, content, submit, danger = false, onsubmit }) {
  const close = () => dialog.close();
  const form = el('form', {},
    el('header', {}, el('h2', {}, title), iconButton('close', 'Close', close)),
    content,
    el('p', { class: 'error', role: 'alert' }),
    el('footer', {}, el('button', { type: 'button', class: 'secondary', onclick: close }, 'Cancel'),
      el('button', { class: danger ? 'delete' : 'primary' }, submit)));
  const dialog = el('dialog', { 'aria-label': title, onclose: () => dialog.remove() }, form);
  handleSubmit(form, async (values) => {
    await onsubmit(values);
    close();
  });
  document.body.append(dialog);
  dialog.showModal();
  (form.querySelector('[data-focus]') || form.querySelector('footer button')).focus();
  return dialog;
}

// ---------- Charts ----------

/**
 * Columns of income and expenses per month. Each month is a button with a tooltip.
 * months: [{ key: 'YYYY-MM', income, expense }]
 */
export function monthChart(months, selected, onselect) {
  const largest = Math.max(1, ...months.flatMap((m) => [m.income, m.expense]));
  const magnitude = 10 ** Math.floor(Math.log10(largest / 4));
  const step = [1, 2, 2.5, 5, 10].map((n) => n * magnitude).find((n) => n * 4 >= largest);
  const top = step * 4;
  const bar = (type, value) => el('i', { class: type, style: `height:${value / top * 100}%` });
  return el('div', { class: 'chart' }, el('div', { class: 'plot' },
    [0, 1, 2, 3, 4].map((n) => el('div', { class: 'grid-line', style: `bottom:${n * 25}%` }, el('span', {}, compact(n * step)))),
    el('div', { class: 'months' }, months.map((m, i) => el('button', {
      type: 'button',
      class: m.key === selected ? 'month selected' : 'month',
      'aria-label': `${formatMonth(m.key)}: income ${money(m.income)}, expenses ${money(m.expense)}`,
      onclick: () => onselect(m.key),
    },
    bar('income', m.income), bar('expense', m.expense),
    el('span', { class: 'name' }, MONTHS[m.key.slice(5) - 1].slice(0, 3)),
    el('span', { class: i < months.length / 2 ? 'tip' : 'tip left' }, el('b', {}, formatMonth(m.key)),
      el('span', {}, 'Income'), el('span', { class: 'num' }, money(m.income)),
      el('span', {}, 'Expenses'), el('span', { class: 'num' }, money(m.expense)),
      el('span', {}, 'Net'), el('span', { class: 'num' }, money(m.income - m.expense))))))));
}

export const legend = () => el('div', { class: 'legend' }, el('span', {}, 'Income'), el('span', {}, 'Expenses'));

export const track = (type, percent) => el('div', { class: 'track' },
  el('div', { class: 'fill ' + type, style: `width:${Math.min(100, Math.max(0, percent))}%` }));

/** Horizontal bars for category totals, largest first. totals: { name: amount } */
export function categoryBars(totals, type, onselect) {
  const rows = Object.entries(totals).sort((a, b) => b[1] - a[1]);
  const sum = rows.reduce((total, [, value]) => total + value, 0);
  return rows.map(([name, value]) => el(onselect ? 'button' : 'div', {
    class: 'bar-row', type: onselect && 'button', title: onselect && `Show ${name} transactions`,
    onclick: onselect ? () => onselect(name) : undefined,
  },
  el('span', {}, name),
  el('span', { class: 'num' }, el('b', {}, money(value)), el('span', { class: 'muted' }, ` ${Math.round(value / sum * 100)}%`)),
  track(type, value / rows[0][1] * 100)));
}
