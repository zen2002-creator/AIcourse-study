import { useEffect, useRef, useState } from 'react';
import CardForm from './CardForm.jsx';

// タスクを登録するダイアログ。入力欄は CardForm を使う。
// columnId は「＋」を押した列（画面上部の「＋」は null で、左端の列を選ぶ）。
// onSubmit は、保存に失敗したら理由を返す
export default function NewTaskForm({ columns, columnId, labelNames, onSubmit, onClose }) {
  const [selected, setSelected] = useState(columnId);
  const [error, setError] = useState(null);
  const dialogRef = useRef(null);
  const column = columns.find((c) => c.id === selected) ?? columns[0];

  useEffect(() => {
    const dialog = dialogRef.current;
    if (!dialog || dialog.open) return;
    dialog.showModal(); // 背景の操作の禁止と Esc で閉じる動作は、標準の機能
    dialog.querySelector('input').focus(); // タスク名の欄
  }, []);

  if (!column) return null;

  async function submit(values) {
    setError(null);
    const failure = await onSubmit({ columnId: column.id, ...values });
    if (!dialogRef.current) return; // 保存中に閉じられた
    if (failure) setError(failure);
    else dialogRef.current.close();
  }

  return (
    <dialog ref={dialogRef} className="task-dialog" aria-labelledby="task-dialog-title" onClose={onClose}>
      <div className="task-dialog-header">
        <h2 id="task-dialog-title">タスクを追加</h2>
        <button type="button" aria-label="閉じる" onClick={() => dialogRef.current.close()}>✕</button>
      </div>
      {error && <p className="task-dialog-error" role="alert">{error}</p>}
      <label>登録する列
        <select value={column.id} onChange={(e) => setSelected(Number(e.target.value))}>
          {columns.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
        </select>
      </label>
      <CardForm className="add" label="登録するタスク名" button="登録" labelNames={labelNames} onSubmit={submit} />
    </dialog>
  );
}
