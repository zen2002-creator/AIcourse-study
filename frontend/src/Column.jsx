import { useRef, useState } from 'react';
import Card from './Card.jsx';
import TextForm from './TextForm.jsx';

// 落とした位置より上にあるカードの数が、新しい順番。cards は動かすカードを除いた列内のカード
function dropPosition(list, id, y) {
  const cards = [...list.querySelectorAll('.card')].filter((el) => el.dataset.id !== id);
  const index = cards.findIndex((el) => {
    const r = el.getBoundingClientRect();
    return y < r.top + r.height / 2;
  });
  return { cards, position: index < 0 ? cards.length : index };
}

export default function Column({ col, cards, total, filtering, isLast, labelNames, dragRef, change }) {
  const [renaming, setRenaming] = useState(false);
  const [over, setOver] = useState(false);
  const [line, setLine] = useState(null); // { id, side: 'before' | 'after' }
  const listRef = useRef(null);
  const renameButton = useRef(null);
  const dragEnabled = !filtering; // 検索中は、絞り込まれた表示では位置が決まらないので入れ替えない

  function clearDrop() { setOver(false); setLine(null); }

  function dragOver(e) {
    if (!dragEnabled) return;
    e.preventDefault();
    setOver(true);
    const dragged = dragRef.current;
    // 並び替え条件がある別の列へは、条件で位置が決まるので線を出さない
    if (!dragged || (col.sortKey && dragged.columnId !== col.id)) return setLine(null);
    const { cards: others, position } = dropPosition(listRef.current, String(dragged.id), e.clientY);
    if (position < others.length) setLine({ id: others[position].dataset.id, side: 'before' });
    else if (others.length) setLine({ id: others.at(-1).dataset.id, side: 'after' });
    else setLine(null);
  }

  function drop(e) {
    if (!dragEnabled) return;
    e.preventDefault();
    clearDrop();
    const id = e.dataTransfer.getData('text/plain');
    if (!id) return;
    const { position } = dropPosition(listRef.current, id, e.clientY);
    change('PUT', `/api/cards/${id}/move`, { columnId: col.id, position });
  }

  function closeRename() {
    setRenaming(false);
    setTimeout(() => renameButton.current?.focus());
  }

  function remove() {
    const message = `列「${col.name}」を削除しますか？\n中のカード${total}枚も削除され、元に戻せません。`;
    if (confirm(message)) change('DELETE', `/api/columns/${col.id}`);
  }

  return (
    <section className={'column' + (over ? ' over' : '')} onDragOver={dragOver} onDrop={drop}
      onDragLeave={(e) => { if (!e.currentTarget.contains(e.relatedTarget)) clearDrop(); }}>
      {renaming ? (
        <TextForm className="add rename" placeholder="列名" label={col.name + 'の新しい名前'} button="保存"
          maxLength={50} value={col.name} onEscape={closeRename}
          onSubmit={(name) => change('PUT', `/api/columns/${col.id}`, { name })} />
      ) : (
        <div className="column-header">
          <h2>
            {col.name}{' '}
            <span className="count">（{filtering ? `${cards.length}/${total}` : total}件）</span>
          </h2>
          <button ref={renameButton} onClick={() => setRenaming(true)}>名前変更</button>
          <button aria-label={col.name + 'の列を削除'} disabled={isLast}
            title={isLast ? '最後の列は削除できません' : undefined} onClick={remove}>削除</button>
        </div>
      )}
      <label className="sort">
        並び替え：
        <select value={col.sortKey ?? ''}
          onChange={(e) => change('PUT', `/api/columns/${col.id}/sort`, { sortKey: e.target.value || null })}>
          <option value="">フリー</option>
          <option value="priority">優先度順</option>
          <option value="due">期限日が近い順</option>
        </select>
      </label>
      <div className="cards" ref={listRef}>
        {cards.map((card) => (
          <Card key={card.id} card={{ ...card, columnId: col.id }} labelNames={labelNames} dragRef={dragRef}
              dragEnabled={dragEnabled} change={change} onDragEnd={clearDrop} lineSide={line?.id === String(card.id) ? line.side : null} />
        ))}
        {filtering && cards.length === 0 && <p className="empty">一致するカードはありません</p>}
      </div>
      <TextForm className="add" placeholder="タスク名" label={col.name + 'に追加するタスク名'} button="追加"
        maxLength={200} description="" dueDate="" tag={{}} priority={2} labelNames={labelNames}
        onSubmit={(title, f) => change('POST', '/api/cards',
          { columnId: col.id, title, dueDate: f.dueDate, ...f.tag, description: f.description, priority: f.priority })} />
    </section>
  );
}
