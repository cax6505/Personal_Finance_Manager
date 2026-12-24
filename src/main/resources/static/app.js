import {
  $, MONTHS, api, categoryBars, el, formatDate, formatMonth, handleSubmit, icon, iconButton, legend,
  money, monthChart, openDialog, segmented, shiftMonth, toast, today, track,
} from './lib.js';

const PAGES = {
  overview: ['Overview', renderOverview],
  transactions: ['Transactions', renderTransactions],
  goals: ['Goals', renderGoals],
  reports: ['Reports', renderReports],
  categories: ['Categories', renderCategories],
};
const NO_FILTERS = { search: '', type: '', category: '', period: 'all', from: '', to: '' };

let transactions = [];
let categories = [];
let goals = [];

let month = today().slice(0, 7); // shown on the overview
let filters = { ...NO_FILTERS };
let report = { kind: 'month', month }; // month is also used for its year in yearly reports

// ---------- Data ----------

async function loadData() {
  const [t, c, g] = await Promise.all([api('GET', '/transactions'), api('GET', '/categories'), api('GET', '/goals')]);
  transactions = t.transactions;
  categories = c.categories;
  goals = g.goals;
}

/** Reloads everything after a change, so totals and goal progress are always the server's. */
async function refresh(message, options) {
  await loadData();
  render();
  if (message) toast(message, options);
}

/** Runs an action outside a form and reports a failure in a toast. */
async function attempt(action) {
  try {
    await action();
  } catch (e) {
    if (!$('#app').hidden) toast(e.message, { failed: true });
  }
}

const sum = (list, type) => list.filter((t) => t.type === type).reduce((total, t) => total + t.amount, 0);
const inPeriod = (prefix) => transactions.filter((t) => t.date.startsWith(prefix));
const monthTotals = (key) => ({ key, income: sum(inPeriod(key), 'INCOME'), expense: sum(inPeriod(key), 'EXPENSE') });
const typeClass = (type) => type.toLowerCase();

// ---------- Navigation ----------

const currentPage = () => (Object.hasOwn(PAGES, location.hash.slice(1)) ? location.hash.slice(1) : 'overview');

function render() {
  const page = currentPage();
  $('#nav').replaceChildren(...Object.entries(PAGES).map(([name, [title]]) =>
    el('a', { href: '#' + name, 'aria-current': name === page && 'page' }, icon(name), title)));
  document.title = `${PAGES[page][0]} - Personal Finance Manager`;
  PAGES[page][1]();
}

function goTo(page) {
  if (currentPage() === page) render();
  else location.hash = page;
}

const show = (...children) => $('#page').replaceChildren(...children.flat().filter(Boolean));
const pageHead = (title, ...controls) => el('div', { class: 'page-head' }, el('h1', {}, title), controls);
const addButton = () => el('button', { type: 'button', class: 'primary', onclick: () => transactionDialog() },
  icon('plus'), 'Add transaction', el('kbd', { 'aria-hidden': 'true' }, 'N'));

function stepper(text, onstep, canGoForward) {
  return el('div', { class: 'stepper' }, iconButton('previous', 'Previous', () => onstep(-1)),
    el('strong', {}, text), iconButton('next', 'Next', () => onstep(1), { disabled: !canGoForward }));
}

const emptyState = (title, text, button) => el('div', { class: 'empty' }, el('h2', {}, title), el('p', {}, text), button);

// ---------- Overview ----------

function renderOverview() {
  const now = monthTotals(month);
  const before = monthTotals(shiftMonth(month, -1));
  const net = now.income - now.expense;
  const change = net - (before.income - before.expense);
  const previousName = MONTHS[shiftMonth(month, -1).slice(5) - 1];

  let comparison = 'No transactions this month';
  if (now.income || now.expense) {
    comparison = !before.income && !before.expense ? `Nothing recorded in ${previousName} to compare with`
      : Math.abs(change) < 0.005 ? `The same as ${previousName}`
        : `${money(Math.abs(change))} ${change > 0 ? 'more' : 'less'} than ${previousName}`;
  }

  const head = pageHead('Overview', stepper(formatMonth(month), (step) => {
    month = shiftMonth(month, step);
    renderOverview();
  }, month < today().slice(0, 7)), addButton());

  if (!transactions.length) {
    show(head, el('section', { class: 'panel' }, emptyState('Add your first transaction',
      'Your balance, charts and goal progress will appear here once you record some income or spending.',
      el('button', { type: 'button', class: 'primary', onclick: () => transactionDialog() }, icon('plus'), 'Add transaction'))));
    return;
  }

  const largest = Math.max(now.income, now.expense, 1);
  const flowLine = (label, type, value) => el('div', { class: 'flow-line' },
    el('span', {}, label), el('b', { class: 'num' }, money(value)), track(type, value / largest * 100));
  const spending = {};
  inPeriod(month).filter((t) => t.type === 'EXPENSE').forEach((t) => {
    spending[t.category] = (spending[t.category] || 0) + t.amount;
  });

  show(head,
    el('section', { class: 'panel summary' },
      el('div', {}, el('h2', {}, 'Net savings'), el('span', { class: 'big num' }, money(net)),
        el('p', { class: 'muted' }, comparison)),
      el('div', { class: 'flow' }, flowLine('Income', 'income', now.income), flowLine('Expenses', 'expense', now.expense),
        now.income > 0 && el('p', { class: 'muted' }, `You spent ${Math.round(now.expense / now.income * 100)}% of what you earned.`))),
    el('div', { class: 'split' },
      el('section', { class: 'panel' },
        el('div', { class: 'panel-head' }, el('h2', {}, 'Last 6 months'), legend()),
        monthChart([-5, -4, -3, -2, -1, 0].map((n) => monthTotals(shiftMonth(month, n))), month, (key) => {
          month = key;
          renderOverview();
        })),
      el('section', { class: 'panel' },
        el('div', { class: 'panel-head' }, el('h2', {}, 'Spending by category')),
        now.expense ? categoryBars(spending, 'expense', (category) => {
          filters = { ...NO_FILTERS, category, period: 'custom', from: month + '-01', to: lastDay(month) };
          goTo('transactions');
        }) : el('p', { class: 'empty' }, `No spending in ${formatMonth(month)}.`))),
    el('div', { class: 'split' },
      el('section', { class: 'panel' },
        el('div', { class: 'panel-head' }, el('h2', {}, 'Latest transactions'),
          el('button', { type: 'button', class: 'text', onclick: () => { filters = { ...NO_FILTERS }; goTo('transactions'); } }, 'View all')),
        transactions.slice(0, 5).map((t) => transactionRow(t, false))),
      el('section', { class: 'panel' },
        el('div', { class: 'panel-head' }, el('h2', {}, 'Goals'),
          el('button', { type: 'button', class: 'text', onclick: () => goTo('goals') }, 'View all')),
        goals.length ? goals.slice(0, 4).map((goal) => el('div', { class: 'goal-line' },
          el('div', {}, el('b', {}, goal.goalName), el('span', { class: 'num' }, `${goal.progressPercentage}%`)),
          track('income', goal.progressPercentage)))
          : emptyState('No goals yet', 'Set a target and follow your progress.',
            el('button', { type: 'button', class: 'secondary', onclick: () => goalDialog() }, 'Add a goal')))));
}

const lastDay = (key) => new Date(Date.UTC(key.slice(0, 4), key.slice(5), 0)).toISOString().slice(0, 10);

// ---------- Transactions ----------

function transactionRow(t, editable = true) {
  return el('div', { class: 'row' },
    el('div', { class: 'badge ' + typeClass(t.type) }, icon(t.category)),
    el('div', { class: 'main' }, el('b', {}, t.description || t.category),
      el('span', {}, [t.description && t.category, !editable && formatDate(t.date)].filter(Boolean).join(', '))),
    el('span', { class: 'num amount ' + typeClass(t.type) }, (t.type === 'INCOME' ? '+' : '\u2212') + money(t.amount)),
    editable && el('div', { class: 'actions' },
      iconButton('edit', `Edit ${t.description || t.category}`, () => transactionDialog(t)),
      iconButton('remove', `Delete ${t.description || t.category}`, () => attempt(() => deleteTransaction(t)))));
}

function periodRange() {
  const current = today().slice(0, 7);
  switch (filters.period) {
    case 'month': return [current + '-01', lastDay(current)];
    case 'last': return [shiftMonth(current, -1) + '-01', lastDay(shiftMonth(current, -1))];
    case 'year': return [current.slice(0, 4) + '-01-01', current.slice(0, 4) + '-12-31'];
    case 'custom': return [filters.from, filters.to];
    default: return ['', ''];
  }
}

function renderTransactions() {
  const results = el('div');
  const set = (name) => (event) => {
    filters[name] = event.target.value;
    renderResults(results);
  };
  const select = (name, label, options, onchange = set(name)) => {
    const node = el('select', { 'aria-label': label, onchange },
      options.map(([value, text]) => el('option', { value }, text)));
    node.value = filters[name];
    return node;
  };
  if (!categories.some((c) => c.name === filters.category)) filters.category = '';

  const dates = el('div', { class: 'toolbar', hidden: filters.period !== 'custom' },
    el('label', {}, 'From', el('input', { type: 'date', value: filters.from, onchange: set('from') })),
    el('label', {}, 'To', el('input', { type: 'date', value: filters.to, onchange: set('to') })));

  show(pageHead('Transactions', addButton()),
    el('div', { class: 'toolbar' },
      el('input', { class: 'search', type: 'search', placeholder: 'Search description or category', 'aria-label': 'Search', value: filters.search, oninput: set('search') }),
      segmented('type', 'Type', [['', 'All'], ['INCOME', 'Income'], ['EXPENSE', 'Expenses']], filters.type, (value) => {
        filters.type = value;
        renderResults(results);
      }),
      select('category', 'Category', [['', 'All categories'], ...categories.map((c) => [c.name, c.name])]),
      select('period', 'Period', [['all', 'All time'], ['month', 'This month'], ['last', 'Last month'], ['year', 'This year'], ['custom', 'Choose dates']], (event) => {
        filters.period = event.target.value;
        dates.hidden = filters.period !== 'custom';
        renderResults(results);
      })),
    dates, results);
  renderResults(results);
}

function renderResults(container) {
  const [from, to] = periodRange();
  const search = filters.search.trim().toLowerCase();
  const filtered = search || filters.type || filters.category || from || to;
  const found = transactions.filter((t) => (!filters.type || t.type === filters.type)
    && (!filters.category || t.category === filters.category)
    && (!from || t.date >= from) && (!to || t.date <= to)
    && (!search || `${t.description || ''} ${t.category}`.toLowerCase().includes(search)));
  const clear = (style) => el('button', { type: 'button', class: style, onclick: () => { filters = { ...NO_FILTERS }; render(); } }, 'Clear filters');

  if (!found.length) {
    container.replaceChildren(el('section', { class: 'panel' }, filtered
      ? emptyState('Nothing matches', from && to && from > to ? 'The "From" date is after the "To" date.' : 'Try a different search or filter.', clear('secondary'))
      : emptyState('No transactions yet', 'Record your first income or expense to get started.')));
    return;
  }

  const days = new Map();
  found.forEach((t) => days.set(t.date, [...(days.get(t.date) || []), t]));
  const income = sum(found, 'INCOME');
  const expense = sum(found, 'EXPENSE');
  const figure = (label, value) => el('span', {}, label, el('b', { class: 'num' }, money(value)));
  const dayName = (date) => ({ [today()]: 'Today', [today(-1)]: 'Yesterday' }[date] || formatDate(date));

  container.replaceChildren(
    el('div', { class: 'result' }, el('span', {}, `${found.length} ${found.length === 1 ? 'transaction' : 'transactions'}`),
      figure('Income', income), figure('Expenses', expense), figure('Net', income - expense), filtered && clear('text')),
    el('section', { class: 'panel list' }, [...days].map(([date, list]) => [
      el('div', { class: 'day' }, el('span', {}, dayName(date)),
        el('span', { class: 'num' }, money(sum(list, 'INCOME') - sum(list, 'EXPENSE')))),
      list.map((t) => transactionRow(t))])));
}

function transactionDialog(existing) {
  const chips = el('div', { class: 'chips' });
  const showChips = (type) => chips.replaceChildren(...categories.filter((c) => c.type === type).map((c) =>
    el('label', {}, el('input', { type: 'radio', name: 'category', value: c.name, required: true, checked: existing?.category === c.name }),
      el('span', {}, icon(c.name), c.name))));
  const type = existing?.type || 'EXPENSE';
  showChips(type);
  const date = el('input', { name: 'date', type: 'date', required: true, max: today(), value: existing?.date || today(), disabled: !!existing });
  const setDate = (label, offset) => el('button', { type: 'button', class: 'text', onclick: () => { date.value = today(offset); } }, label);

  openDialog({
    title: existing ? 'Edit transaction' : 'Add transaction',
    submit: existing ? 'Save changes' : 'Add transaction',
    content: [
      segmented('type', 'Type', [['EXPENSE', 'Expense'], ['INCOME', 'Income']], type, showChips),
      el('label', { class: 'field' }, 'Amount', el('input', {
        name: 'amount', class: 'amount-input', type: 'number', inputmode: 'decimal', min: '0.01', max: '999999999999.99', step: '0.01',
        placeholder: '0.00', required: true, value: existing?.amount, 'data-focus': true })),
      el('fieldset', {}, el('legend', {}, 'Category'), chips),
      el('label', { class: 'field' }, 'Description (optional)',
        el('input', { name: 'description', maxlength: 255, autocomplete: 'off', value: existing?.description || undefined })),
      el('div', {}, el('label', { class: 'field' }, 'Date', date),
        existing ? el('p', { class: 'quick muted' }, 'The date of a transaction cannot be changed.')
          : el('div', { class: 'quick' }, setDate('Today', 0), setDate('Yesterday', -1))),
    ],
    async onsubmit({ amount, category, description, date: day }) {
      if (existing) await api('PUT', '/transactions/' + existing.id, { amount, category, description });
      else await api('POST', '/transactions', { amount, category, description, date: day });
      await refresh(existing ? 'Changes saved' : 'Transaction added');
    },
  });
}

async function deleteTransaction(t) {
  await api('DELETE', '/transactions/' + t.id);
  await refresh('Transaction deleted', {
    action: 'Undo',
    onaction: () => attempt(async () => {
      await api('POST', '/transactions', { amount: t.amount, category: t.category, description: t.description, date: t.date });
      await refresh('Transaction restored');
    }),
  });
}

// ---------- Goals ----------

function renderGoals() {
  const add = el('button', { type: 'button', class: 'primary', onclick: () => goalDialog() }, icon('plus'), 'Add goal');
  show(pageHead('Goals', goals.length > 0 && add), goals.length
    ? [el('p', { class: 'muted', style: 'margin:-12px 0 20px' }, 'Progress is your income minus your expenses since each goal\u2019s start date.'),
      el('div', { class: 'goals' }, goals.map(goalCard))]
    : el('section', { class: 'panel' }, emptyState('Set your first savings goal',
      'Choose an amount and a date. Progress is your income minus your expenses since the start date.', add)));
}

function goalAdvice(goal) {
  if (goal.remainingAmount <= 0) return 'You have reached this goal.';
  const days = (new Date(goal.targetDate) - new Date(today())) / 864e5;
  if (days <= 0) return `The target date has passed with ${money(goal.remainingAmount)} to go.`;
  const months = days / 30.44;
  return months < 1 ? `${money(goal.remainingAmount)} to go in ${days} ${days === 1 ? 'day' : 'days'}.`
    : `Save about ${money(goal.remainingAmount / months)} a month to get there in time.`;
}

function goalCard(goal) {
  return el('section', { class: 'panel goal' },
    el('header', {}, el('h2', {}, goal.goalName),
      iconButton('edit', `Edit ${goal.goalName}`, () => goalDialog(goal)),
      iconButton('remove', `Delete ${goal.goalName}`, () => deleteGoalDialog(goal))),
    el('span', { class: 'percent num' }, `${goal.progressPercentage}%`),
    track('income', goal.progressPercentage),
    el('p', {}, el('b', { class: 'num' }, money(goal.currentProgress)), ` of ${money(goal.targetAmount)}`),
    el('p', { class: 'muted' }, `${money(goal.remainingAmount)} remaining`),
    el('p', { class: 'muted' }, `${formatDate(goal.startDate)} to ${formatDate(goal.targetDate)}`),
    el('p', { class: 'advice' }, goalAdvice(goal)));
}

function goalDialog(existing) {
  openDialog({
    title: existing ? `Edit ${existing.goalName}` : 'Add goal',
    submit: existing ? 'Save changes' : 'Add goal',
    content: [
      !existing && el('label', { class: 'field' }, 'What are you saving for?',
        el('input', { name: 'goalName', maxlength: 100, required: true, autocomplete: 'off', 'data-focus': true })),
      el('label', { class: 'field' }, 'Target amount', el('input', {
        name: 'targetAmount', class: 'amount-input', type: 'number', inputmode: 'decimal', min: '0.01', max: '999999999999.99', step: '0.01',
        placeholder: '0.00', required: true, value: existing?.targetAmount, 'data-focus': !!existing })),
      el('div', { class: existing ? '' : 'pair' },
        !existing && el('label', { class: 'field' }, 'Count savings from', el('input', { name: 'startDate', type: 'date', value: today() })),
        el('label', { class: 'field' }, 'Reach it by', el('input', { name: 'targetDate', type: 'date', required: true, value: existing?.targetDate, min: existing ? undefined : today(1) }))),
    ],
    async onsubmit(values) {
      if (existing) {
        // An unchanged date is left out so the amount of an overdue goal can still be corrected.
        if (values.targetDate === existing.targetDate) delete values.targetDate;
        await api('PUT', '/goals/' + existing.id, values);
      } else {
        if (!values.startDate) delete values.startDate;
        await api('POST', '/goals', values);
      }
      await refresh(existing ? 'Changes saved' : 'Goal added');
    },
  });
}

function deleteGoalDialog(goal) {
  openDialog({
    title: 'Delete goal?', submit: 'Delete goal', danger: true,
    content: el('p', {}, `\u201c${goal.goalName}\u201d will be removed. Your transactions are not affected.`),
    async onsubmit() {
      await api('DELETE', '/goals/' + goal.id);
      await refresh('Goal deleted');
    },
  });
}

// ---------- Reports ----------

let latestReport = 0;

async function renderReports() {
  const yearly = report.kind === 'year';
  const year = report.month.slice(0, 4);
  const current = today().slice(0, 7);
  const body = el('div');
  show(pageHead('Reports',
    segmented('kind', 'Report period', [['month', 'Month'], ['year', 'Year']], report.kind, (kind) => {
      report.kind = kind;
      renderReports();
    }),
    stepper(yearly ? year : formatMonth(report.month), (step) => {
      const next = shiftMonth(report.month, yearly ? step * 12 : step);
      report.month = next > current ? current : next;
      renderReports();
    }, yearly ? year < current.slice(0, 4) : report.month < current)), body);

  const load = ++latestReport;
  await attempt(async () => {
    const data = await api('GET', yearly ? `/reports/yearly/${Number(year)}`
      : `/reports/monthly/${Number(year)}/${Number(report.month.slice(5))}`);
    if (load !== latestReport) return; // a newer report is already loading
    const total = (totals) => Object.values(totals).reduce((a, b) => a + b, 0);
    const income = total(data.totalIncome);
    const expense = total(data.totalExpenses);
    const breakdown = (title, totals, type, amount) => el('section', { class: 'panel' },
      el('div', { class: 'panel-head' }, el('h2', {}, title), el('b', { class: 'num' }, money(amount))),
      amount ? categoryBars(totals, type) : el('p', { class: 'empty' }, 'Nothing recorded.'));
    const months = MONTHS.map((_, i) => monthTotals(`${year}-${String(i + 1).padStart(2, '0')}`));

    body.replaceChildren(
      el('section', { class: 'panel' }, el('h2', {}, 'Net savings'),
        el('div', { class: 'summary' }, el('span', { class: 'big num' }, money(data.netSavings)),
          el('p', { class: 'muted' }, income > 0
            ? `Income was ${money(income)} and expenses were ${money(expense)}. You spent ${Math.round(expense / income * 100)}% of what you earned.`
            : `Income was ${money(income)} and expenses were ${money(expense)}.`))),
      ...(yearly ? [el('section', { class: 'panel table-panel' },
        el('div', { class: 'panel-head' }, el('h2', {}, 'Month by month'), legend()),
        monthChart(months, '', (key) => {
          if (key > current) return;
          report = { kind: 'month', month: key };
          renderReports();
        }))] : []),
      el('div', { class: 'split even' }, breakdown('Income', data.totalIncome, 'income', income),
        breakdown('Expenses', data.totalExpenses, 'expense', expense)),
      ...(yearly ? [el('section', { class: 'panel table-panel' }, el('div', { class: 'scroll' }, el('table', {},
        el('thead', {}, el('tr', {}, ['Month', 'Income', 'Expenses', 'Net'].map((name) => el('th', { scope: 'col' }, name)))),
        el('tbody', {}, months.map((m) => el('tr', {}, el('td', {}, MONTHS[m.key.slice(5) - 1]),
          [m.income, m.expense, m.income - m.expense].map((value) => el('td', { class: 'num' }, money(value)))))))))] : []));
  });
}

// ---------- Categories ----------

function renderCategories() {
  const group = (type, title) => el('section', { class: 'panel' },
    el('div', { class: 'panel-head' }, el('h2', {}, title)),
    categories.filter((c) => c.type === type).map((c) => {
      const uses = transactions.filter((t) => t.category === c.name).length;
      return el('div', { class: 'row' }, el('div', { class: 'badge ' + typeClass(type) }, icon(c.name)),
        el('div', { class: 'main' }, el('b', {}, c.name),
          el('span', {}, `${uses || 'No'} ${uses === 1 ? 'transaction' : 'transactions'}`)),
        c.isCustom ? iconButton('remove', uses ? `${c.name} is in use and cannot be deleted` : `Delete ${c.name}`,
          () => deleteCategoryDialog(c), { disabled: uses > 0 }) : el('span', { class: 'muted' }, 'Default'));
    }));
  show(pageHead('Categories', el('button', { type: 'button', class: 'primary', onclick: categoryDialog }, icon('plus'), 'Add category')),
    el('p', { class: 'muted', style: 'margin:-12px 0 0' }, 'Default categories are always available. Your own can be deleted while no transaction uses them.'),
    el('div', { class: 'split even' }, group('EXPENSE', 'Expenses'), group('INCOME', 'Income')));
}

function categoryDialog() {
  openDialog({
    title: 'Add category', submit: 'Add category',
    content: [
      segmented('type', 'Type', [['EXPENSE', 'Expense'], ['INCOME', 'Income']], 'EXPENSE'),
      el('label', { class: 'field' }, 'Name', el('input', { name: 'name', maxlength: 50, required: true, autocomplete: 'off', 'data-focus': true })),
    ],
    async onsubmit(values) {
      await api('POST', '/categories', values);
      await refresh('Category added');
    },
  });
}

function deleteCategoryDialog(category) {
  openDialog({
    title: 'Delete category?', submit: 'Delete category', danger: true,
    content: el('p', {}, `\u201c${category.name}\u201d will no longer be available for new transactions.`),
    async onsubmit() {
      await api('DELETE', '/categories/' + encodeURIComponent(category.name));
      await refresh('Category deleted');
    },
  });
}

// ---------- Log in, registration, log out ----------

function showAuth(notice = '') {
  document.querySelectorAll('dialog').forEach((dialog) => dialog.close());
  transactions = categories = goals = [];
  $('#page').replaceChildren();
  $('#toast').hidden = true;
  $('#app').hidden = true;
  $('#auth').hidden = false;
  $('#login-form .notice').textContent = notice;
  document.title = 'Personal Finance Manager';
}

async function openApp() {
  await loadData();
  month = today().slice(0, 7);
  filters = { ...NO_FILTERS };
  report = { kind: 'month', month };
  $('#account-email').textContent = localStorage.getItem('email') || '';
  $('#login-form .notice').textContent = '';
  $('#auth').hidden = true;
  $('#app').hidden = false;
  render();
}

async function logIn(form, { username, password }) {
  await api('POST', '/auth/login', { username, password });
  localStorage.setItem('email', username);
  form.reset();
  await openApp();
}

handleSubmit($('#login-form'), (values) => logIn($('#login-form'), values));
handleSubmit($('#register-form'), async (values) => {
  await api('POST', '/auth/register', values);
  await logIn($('#register-form'), values);
});

document.querySelectorAll('[data-show]').forEach((button) => button.addEventListener('click', () => {
  $('#login-form').hidden = $('#register-form').hidden = true;
  const form = $('#' + button.dataset.show);
  form.hidden = false;
  form.querySelector('input').focus();
}));

document.querySelectorAll('[data-reveal]').forEach((button) => button.addEventListener('click', () => {
  const input = button.previousElementSibling;
  input.type = input.type === 'password' ? 'text' : 'password';
  button.textContent = input.type === 'password' ? 'Show' : 'Hide';
}));

$('#logout').addEventListener('click', () => attempt(async () => {
  await api('POST', '/auth/logout');
  localStorage.removeItem('email');
  showAuth();
}));

window.addEventListener('session-ended', () => {
  if (!$('#app').hidden) showAuth('Your session has ended. Please log in again.');
});

window.addEventListener('hashchange', () => {
  if ($('#app').hidden) return;
  render();
  window.scrollTo(0, 0);
  $('#page').focus({ preventScroll: true });
});

// Press N to add a transaction from any page.
document.addEventListener('keydown', (event) => {
  if (event.key.toLowerCase() !== 'n' || event.ctrlKey || event.metaKey || event.altKey) return;
  if ($('#app').hidden || $('dialog[open]') || event.target.matches('input, select')) return;
  event.preventDefault();
  transactionDialog();
});

openApp().catch(() => showAuth());
