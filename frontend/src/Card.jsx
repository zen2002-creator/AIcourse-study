import { useRef, useState } from 'react';
import CardForm from './CardForm.jsx';
import { PRIORITIES } from './api.js';

// 今日の日付（パソコンの時刻）を YYYY-MM-DD にする
function today() {
  const d = new Date();
  const pad = (n) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
}

// カード右下の期限表示。未完了で今日より前なら「期限切れ」
function Due({ card }) {
  const [year, month, day] = card.dueDate.split('-').map(Number);
  const overdue = !card.done && card.dueDate < today();
  return (
    <span className={'due' + (overdue ? ' overdue' : '')} title={`${year}年${month}月${day}日`}>
      {(overdue ? '期限切れ ' : '') + `${month}/${day}`}
    </span>
  );
}

export default function Card({ card, labelNames, dragRef, dragEnabled, change, onDragEnd, lineSide }) {
  const [editing, setEditing] = useState(false);
  const editButton = useRef(null);
  const p = PRIORITIES[card.priority];

  function closeEdit() {
    setEditing(false);
    setTimeout(() => editButton.current?.focus());
  }

  async function save(values) {
    if (!(await change('PUT', `/api/cards/${card.id}`, values))) closeEdit(); // 失敗したら入力を残す
  }

  return (
    <div className={'card' + (card.done ? ' done' : '') + (lineSide ? ' drop-' + lineSide : '')} data-id={card.id}
      draggable={dragEnabled && !editing} // 編集中は入力欄の文字をマウスで選択できるようにする
      onDragStart={(e) => { e.dataTransfer.setData('text/plain', String(card.id)); dragRef.current = card; }}
      onDragEnd={() => { dragRef.current = null; onDragEnd(); }}>
      {editing ? (
        <CardForm className="add edit-card" label={card.title + 'の新しいタスク名'} button="保存" card={card}
          labelNames={labelNames} onEscape={closeEdit} onSubmit={save} />
      ) : (
        <>
          <span className={'priority ' + p.className}>優先度：{p.text}</span>
          {card.label && (
            <div className="label-row">
              <span className={'label ' + (card.labelColor ?? 'gray')}>{card.label}</span>
            </div>
          )}
          <input type="checkbox" checked={card.done} aria-label={card.title + 'を完了'}
            onChange={(e) => change('PUT', `/api/cards/${card.id}/done`, { done: e.target.checked })} />
          <span className="title">{card.title}</span>
          <button type="button" ref={editButton} aria-label={card.title + 'を編集'} onClick={() => setEditing(true)}>編集</button>
          <button type="button" aria-label={card.title + 'を削除'}
            onClick={() => change('DELETE', `/api/cards/${card.id}`)}>削除</button>
          {card.description && <span className="description" title={card.description}>{card.description}</span>}
          {card.dueDate && <Due card={card} />}
        </>
      )}
    </div>
  );
}
