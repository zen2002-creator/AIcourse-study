'use strict';

const boardEl = document.getElementById('board');
const messageEl = document.getElementById('message');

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
    showMessage('サーバーとの通信に失敗しました。操作は保存されていません。');
    throw e;
  }
}

async function load() {
  try {
    render(await api('GET', '/api/board'));
  } catch (e) { /* メッセージ表示済み */ }
}

// 変更したら、サーバーに保存してから画面を作り直す
async function change(method, url, body) {
  try { await api(method, url, body); } catch (e) { /* メッセージ表示済み */ }
  await load();
}

function render(columns) {
  boardEl.replaceChildren(...columns.map(renderColumn));
}

function renderColumn(col) {
  const section = document.createElement('section');
  section.className = 'column';

  const h2 = document.createElement('h2');
  h2.textContent = col.name;

  const list = document.createElement('div');
  list.className = 'cards';
  list.dataset.columnId = col.id;
  col.cards.forEach((card) => list.appendChild(renderCard(card)));

  // ドロップ先の設定
  section.addEventListener('dragover', (e) => { e.preventDefault(); section.classList.add('over'); });
  section.addEventListener('dragleave', (e) => {
    if (!section.contains(e.relatedTarget)) section.classList.remove('over');
  });
  section.addEventListener('drop', (e) => {
    e.preventDefault();
    section.classList.remove('over');
    const id = e.dataTransfer.getData('text/plain');
    if (!id) return;
    // 落とした位置より上にあるカードの数が、新しい順番
    const cards = [...list.querySelectorAll('.card')].filter((el) => el.dataset.id !== id);
    let position = cards.length;
    for (let i = 0; i < cards.length; i++) {
      const r = cards[i].getBoundingClientRect();
      if (e.clientY < r.top + r.height / 2) { position = i; break; }
    }
    change('PUT', `/api/cards/${id}/move`, { columnId: col.id, position });
  });

  // 追加フォーム
  const form = document.createElement('form');
  form.className = 'add';
  const input = document.createElement('input');
  input.placeholder = 'タスク名';
  input.maxLength = 200;
  input.setAttribute('aria-label', col.name + 'に追加するタスク名');
  const btn = document.createElement('button');
  btn.textContent = '追加';
  form.append(input, btn);
  form.addEventListener('submit', (e) => {
    e.preventDefault();
    const title = input.value.trim();
    if (!title) return; // 空欄は追加しない
    change('POST', '/api/cards', { columnId: col.id, title });
  });

  section.append(h2, list, form);
  return section;
}

function renderCard(card) {
  const el = document.createElement('div');
  el.className = 'card' + (card.done ? ' done' : '');
  el.draggable = true;
  el.dataset.id = card.id;
  el.addEventListener('dragstart', (e) => e.dataTransfer.setData('text/plain', String(card.id)));

  const check = document.createElement('input');
  check.type = 'checkbox';
  check.checked = card.done;
  check.setAttribute('aria-label', '完了');
  check.addEventListener('change', () => change('PUT', `/api/cards/${card.id}/done`, { done: check.checked }));

  const title = document.createElement('span');
  title.className = 'title';
  title.textContent = card.title; // HTMLとして解釈させない

  const del = document.createElement('button');
  del.textContent = '削除';
  del.addEventListener('click', () => change('DELETE', `/api/cards/${card.id}`));

  el.append(check, title, del);
  return el;
}

load();
