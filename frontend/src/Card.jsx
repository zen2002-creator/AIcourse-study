import { useRef, useState } from 'react';
import TextForm from './TextForm.jsx';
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

  return (
    <div className={'card' + (card.done ? ' done' : '') + (lineSide ? ' drop-' + lineSide : '')} data-id={card.id}
      draggable={dragEnabled && !editing} // 編集中は入力欄の文字をマウスで選択できるようにする
      onDragStart={(e) => { e.dataTransfer.setData('text/plain', String(card.id)); dragRef.current = card; }}
      onDragEnd={() => { dragRef.current = null; onDragEnd(); }}>
      {editing ? (
        <TextForm className="add edit-card" placeholder="タスク名" label={card.title + 'の新しいタスク名'}
          button="保存" maxLength={200} value={card.title} description={card.description ?? ''}
          dueDate={card.dueDate ?? ''} tag={card} priority={card.priority} labelNames={labelNames}
          onEscape={closeEdit}
          onSubmit={(title, f) => change('PUT', `/api/cards/${card.id}`,
            { title, dueDate: f.dueDate, ...f.tag, description: f.description, priority: f.priority })} />
      ) : (
        <>
          <span className={'priority ' + p.className}>優先度：{p.text}</span>
          {card.label && (
            <div className="label-row">
              <span className={'label ' + (card.labelColor ?? 'gray')}>{card.label}</span>
            </div>
          )}
          <input type="checkbox" defaultChecked={card.done} aria-label="完了"
            onChange={(e) => change('PUT', `/api/cards/${card.id}/done`, { done: e.target.checked })} />
          <span className="title">{card.title}</span>
          <button ref={editButton} aria-label={card.title + 'を編集'} onClick={() => setEditing(true)}>編集</button>
          <button onClick={() => change('DELETE', `/api/cards/${card.id}`)}>削除</button>
          {card.description && <span className="description" title={card.description}>{card.description}</span>}
          {card.dueDate && <Due card={card} />}
        </>
      )}
    </div>
  );
}
