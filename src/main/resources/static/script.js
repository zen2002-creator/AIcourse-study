'use strict';

const boardEl = document.getElementById('board');
const messageEl = document.getElementById('message');
const SAVE_FAILED = 'サーバーとの通信に失敗しました。操作は保存されていません。';

const PRIORITIES = {
  3: { text: '高', className: 'high' },
  2: { text: '中', className: 'middle' },
  1: { text: '低', className: 'low' },
};

const LABEL_COLORS = { blue: '青', green: '緑', purple: '紫', pink: '桃', sky: '水色' };
let labelNames = {}; // 色→登録した名前

function showMessage(text) {
  messageEl.textContent = text;
  messageEl.hidden = !text;
}

// サーバー（RDB）へ送る共通の関数。失敗したら利用者に知らせる。
async function api(method, url, body) {
  try {
    const res = await fetch(url, {
      method,
      headers: body ? { 'Content-Type': 'application/json' } : {},
      body: body ? JSON.stringify(body) : undefined,
    });
    if (!res.ok) throw new Error('status ' + res.status);
    showMessage('');
    return res.status === 200 && res.headers.get('Content-Type')?.includes('json') ? res.json() : null;
  } catch (e) {
    showMessage(SAVE_FAILED);
    throw e;
  }
}

async function load() {
  try {
    const [columns, names] = await Promise.all([api('GET', '/api/board'), api('GET', '/api/labels')]);
    labelNames = names;
    render(columns);
  } catch (e) { /* メッセージ表示済み */ }
}

// 変更したら、サーバーに保存してから画面を作り直す
async function change(method, url, body) {
  let failed = false;
  try { await api(method, url, body); } catch (e) { failed = true; }
  await load();
  // 読み直しに成功するとメッセージが消えるので、保存の失敗はもう一度表示する
  if (failed) showMessage(SAVE_FAILED);
}

function render(columns) {
  const isLast = columns.length === 1;
  boardEl.replaceChildren(...columns.map((col) => renderColumn(col, isLast)), renderAddColumn());
}

// 文字を1つ入力して送るフォーム（カードの追加・編集、列の追加、列名の変更で使う）
// description、dueDate、tag、priority を指定すると説明文、期限日、ラベル、優先度の入力欄も付ける
// （カードの追加・編集で使う。説明文、期限日のなしは ''。tag は { labelColor, label }）
function textForm({ className, placeholder, label, button, maxLength, value = '', description, dueDate, tag, priority, onSubmit }) {
  const form = document.createElement('form');
  form.className = className;
  const input = document.createElement('input');
  input.placeholder = placeholder;
  input.maxLength = maxLength;
  input.value = value;
  input.setAttribute('aria-label', label);
  const btn = document.createElement('button');
  btn.textContent = button;
  form.append(input, btn);
  let noteInput;
  if (description !== undefined) {
    noteInput = document.createElement('input');
    noteInput.className = 'description-input';
    noteInput.placeholder = '説明文（任意）';
    noteInput.maxLength = 200;
    noteInput.value = description;
    noteInput.setAttribute('aria-label', '説明文（任意）');
    form.append(noteInput);
  }
  let date;
  if (dueDate !== undefined) {
    date = document.createElement('input');
    date.type = 'date';
    date.max = '9999-12-31';
    date.value = dueDate;
    date.title = '期限日（任意）';
    date.setAttribute('aria-label', '期限日（任意）');
    form.append(date);
  }
  let tagFields;
  if (tag !== undefined) {
    tagFields = labelFields(tag);
    form.append(...tagFields.elements);
  }
  let select;
  if (priority !== undefined) {
    select = document.createElement('select');
    select.className = 'priority-select';
    select.setAttribute('aria-label', '優先度');
    select.append(...[3, 2, 1].map((v) => new Option('優先度：' + PRIORITIES[v].text, v)));
    select.value = priority;
    form.append(select);
  }
  form.addEventListener('submit', (e) => {
    e.preventDefault();
    const text = input.value.trim();
    if (text) onSubmit(text, date?.value || null, tagFields?.value(), noteInput?.value || null,
      select && Number(select.value)); // タスク名が空欄なら送らない
  });
  return form;
}

// ラベルの色の選択と、名前の入力欄。色を選んだときだけ名前欄を出し、登録済みの名前を入れる
function labelFields({ labelColor, label }) {
  const select = document.createElement('select');
  select.className = 'label-select';
  select.setAttribute('aria-label', 'ラベルの色');
  select.append(new Option('ラベル：なし', ''));
  const legacy = !labelColor && label; // 色のない、以前からのラベル
  if (legacy) select.append(new Option(`ラベル：そのまま（${label}）`, 'keep'));
  for (const [color, text] of Object.entries(LABEL_COLORS)) {
    select.append(new Option(`${text}：${labelNames[color] ?? '（未登録）'}`, color));
  }
  select.value = legacy ? 'keep' : labelColor ?? '';

  const input = document.createElement('input');
  input.className = 'label-input';
  input.placeholder = 'ラベル名（20文字まで）';
  input.maxLength = 20;
  input.pattern = '.*\\S.*'; // 空白だけは不可
  input.setAttribute('aria-label', 'ラベル名');

  const fill = () => {
    const color = select.value in LABEL_COLORS ? select.value : null;
    input.hidden = input.disabled = !color;
    input.value = (color && labelNames[color]) ?? '';
    input.required = Boolean(color) && !labelNames[color];
  };
  select.addEventListener('change', fill);
  fill();

  return {
    elements: [select, input],
    value() {
      if (select.value === 'keep') return { labelColor: null, label };
      const color = select.value || null;
      const name = input.value.trim();
      // 名前を変えていなければ送らない（サーバーは登録済みの名前を使う）
      return { labelColor: color, label: color && name !== labelNames[color] ? name || null : null };
    },
  };
}

function renderAddColumn() {
  return textForm({
    className: 'add add-column', placeholder: '列名', label: '追加する列の名前',
    button: '列を追加', maxLength: 50,
    onSubmit: (name) => change('POST', '/api/columns', { name }),
  });
}

function renderColumnHeader(col, isLast) {
  const header = document.createElement('div');
  header.className = 'column-header';

  const h2 = document.createElement('h2');
  h2.textContent = col.name;

  const rename = document.createElement('button');
  rename.textContent = '名前変更';
  rename.addEventListener('click', () => {
    const form = textForm({
      className: 'add rename', placeholder: '列名', label: col.name + 'の新しい名前',
      button: '保存', maxLength: 50, value: col.name,
      onSubmit: (name) => change('PUT', `/api/columns/${col.id}`, { name }),
    });
    form.addEventListener('keydown', (e) => {
      if (e.key !== 'Escape') return;
      form.replaceWith(header);
      rename.focus();
    });
    header.replaceWith(form);
    form.querySelector('input').select();
  });

  const del = document.createElement('button');
  del.textContent = '削除';
  del.setAttribute('aria-label', col.name + 'の列を削除');
  del.disabled = isLast;
  if (isLast) del.title = '最後の列は削除できません';
  del.addEventListener('click', () => {
    const message = `列「${col.name}」を削除しますか？\n中のカード${col.cards.length}枚も削除され、元に戻せません。`;
    if (confirm(message)) change('DELETE', `/api/columns/${col.id}`);
  });

  header.append(h2, rename, del);
  return header;
}

// 列の並び替え条件の選択。カードを手動で入れ替えると、サーバー側で「フリー」に戻る
function renderSort(col) {
  const label = document.createElement('label');
  label.className = 'sort';
  const select = document.createElement('select');
  select.append(new Option('フリー', ''), new Option('優先度順', 'priority'), new Option('期限日が近い順', 'due'));
  select.value = col.sortKey ?? '';
  select.addEventListener('change', () =>
    change('PUT', `/api/columns/${col.id}/sort`, { sortKey: select.value || null }));
  label.append('並び替え：', select);
  return label;
}

// ドラッグ中のカード（dragover では e.dataTransfer の中身が読めないので覚えておく）
let dragged = null;

// 落とした位置より上にあるカードの数が、新しい順番。cards は動かすカードを除いた列内のカード
function dropPosition(list, id, y) {
  const cards = [...list.querySelectorAll('.card')].filter((el) => el.dataset.id !== id);
  const index = cards.findIndex((el) => {
    const r = el.getBoundingClientRect();
    return y < r.top + r.height / 2;
  });
  return { cards, position: index < 0 ? cards.length : index };
}

function clearDropLine(root) {
  root.querySelectorAll('.drop-before, .drop-after')
    .forEach((el) => el.classList.remove('drop-before', 'drop-after'));
}

// 挿入位置の線。並び替え条件がある別の列へは、条件で位置が決まるので出さない
function showDropLine(list, col, y) {
  clearDropLine(list);
  if (!dragged || (col.sortKey && dragged.parentElement !== list)) return;
  const { cards, position } = dropPosition(list, dragged.dataset.id, y);
  if (position < cards.length) cards[position].classList.add('drop-before');
  else cards.at(-1)?.classList.add('drop-after');
}

function renderColumn(col, isLast) {
  const section = document.createElement('section');
  section.className = 'column';

  const list = document.createElement('div');
  list.className = 'cards';
  list.dataset.columnId = col.id;
  col.cards.forEach((card) => list.appendChild(renderCard(card)));

  // ドロップ先の設定
  section.addEventListener('dragover', (e) => {
    e.preventDefault();
    section.classList.add('over');
    showDropLine(list, col, e.clientY);
  });
  section.addEventListener('dragleave', (e) => {
    if (section.contains(e.relatedTarget)) return;
    section.classList.remove('over');
    clearDropLine(section);
  });
  section.addEventListener('drop', (e) => {
    e.preventDefault();
    section.classList.remove('over');
    clearDropLine(section);
    const id = e.dataTransfer.getData('text/plain');
    if (!id) return;
    const { position } = dropPosition(list, id, e.clientY);
    change('PUT', `/api/cards/${id}/move`, { columnId: col.id, position });
  });

  // 追加フォーム
  const form = textForm({
    className: 'add', placeholder: 'タスク名', label: col.name + 'に追加するタスク名',
    button: '追加', maxLength: 200, description: '', dueDate: '', tag: {}, priority: 2,
    onSubmit: (title, dueDate, tag, description, priority) =>
      change('POST', '/api/cards', { columnId: col.id, title, dueDate, ...tag, description, priority }),
  });

  section.append(renderColumnHeader(col, isLast), renderSort(col), list, form);
  return section;
}

// 今日の日付（パソコンの時刻）を YYYY-MM-DD にする
function today() {
  const d = new Date();
  const pad = (n) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
}

// カード右下の期限表示。未完了で今日より前なら「期限切れ」
function renderDue(card) {
  const [year, month, day] = card.dueDate.split('-').map(Number);
  const overdue = !card.done && card.dueDate < today();
  const due = document.createElement('span');
  due.className = 'due' + (overdue ? ' overdue' : '');
  due.textContent = (overdue ? '期限切れ ' : '') + `${month}/${day}`;
  due.title = `${year}年${month}月${day}日`;
  return due;
}

function renderCard(card) {
  const el = document.createElement('div');
  el.className = 'card' + (card.done ? ' done' : '');
  el.draggable = true;
  el.dataset.id = card.id;
  el.addEventListener('dragstart', (e) => {
    e.dataTransfer.setData('text/plain', String(card.id));
    dragged = el;
  });
  // Escで取り消したときや、列の外で離したときも表示を消す
  el.addEventListener('dragend', () => {
    dragged = null;
    clearDropLine(boardEl);
    boardEl.querySelectorAll('.column.over').forEach((c) => c.classList.remove('over'));
  });

  const check = document.createElement('input');
  check.type = 'checkbox';
  check.checked = card.done;
  check.setAttribute('aria-label', '完了');
  check.addEventListener('change', () => change('PUT', `/api/cards/${card.id}/done`, { done: check.checked }));

  const title = document.createElement('span');
  title.className = 'title';
  title.textContent = card.title; // HTMLとして解釈させない

  const edit = document.createElement('button');
  edit.textContent = '編集';
  edit.setAttribute('aria-label', card.title + 'を編集');

  const del = document.createElement('button');
  del.textContent = '削除';
  del.addEventListener('click', () => change('DELETE', `/api/cards/${card.id}`));

  const parts = [check, title, edit, del];
  if (card.label) {
    const row = document.createElement('div');
    row.className = 'label-row';
    const tag = document.createElement('span');
    tag.className = 'label ' + (card.labelColor ?? 'gray');
    tag.textContent = card.label; // HTMLとして解釈させない
    row.append(tag);
    parts.unshift(row);
  }
  if (card.description) {
    const note = document.createElement('span');
    note.className = 'description';
    note.textContent = card.description; // HTMLとして解釈させない
    note.title = card.description;
    parts.push(note);
  }
  const priority = document.createElement('span');
  priority.className = 'priority ' + PRIORITIES[card.priority].className;
  priority.textContent = '優先度：' + PRIORITIES[card.priority].text;
  parts.unshift(priority);
  if (card.dueDate) parts.push(renderDue(card));

  edit.addEventListener('click', () => {
    const form = textForm({
      className: 'add edit-card', placeholder: 'タスク名', label: card.title + 'の新しいタスク名',
      button: '保存', maxLength: 200, value: card.title,
      description: card.description ?? '', dueDate: card.dueDate ?? '', tag: card,
      priority: card.priority,
      onSubmit: (text, dueDate, tag, description, priority) =>
        change('PUT', `/api/cards/${card.id}`, { title: text, dueDate, ...tag, description, priority }),
    });
    form.addEventListener('keydown', (e) => {
      if (e.key !== 'Escape' || e.isComposing) return; // 日本語の変換中のEscは変換の取り消し
      el.draggable = true;
      el.replaceChildren(...parts);
      edit.focus();
    });
    el.draggable = false; // 入力欄の文字をマウスで選択できるようにする
    el.replaceChildren(form);
    form.querySelector('input').select();
  });

  el.append(...parts);
  return el;
}

load();
