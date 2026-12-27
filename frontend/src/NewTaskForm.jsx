import { useEffect, useRef, useState } from 'react';
import TextForm from './TextForm.jsx';
import { SAVE_FAILED } from './api.js';

// タスクを登録するダイアログ。入力欄は TextForm を使う。
// columnId は「＋」を押した列（画面上部の「＋」は null で、左端の列を選ぶ）。
// onSubmit は、保存に成功したら true を返す
export default function NewTaskForm({ columns, columnId, labelNames, onSubmit, onClose }) {
  const [selected, setSelected] = useState(columnId);
  const [failed, setFailed] = useState(false);
  const dialogRef = useRef(null);
  const saving = useRef(false); // 保存中は、もう一度送らない
  const column = columns.find((c) => c.id === selected) ?? columns[0];

  useEffect(() => {
    const dialog = dialogRef.current;
    if (!dialog || dialog.open) return;
    dialog.showModal(); // 背景の操作の禁止と Esc で閉じる動作は、標準の機能
    dialog.querySelector('input').focus(); // タスク名の欄
  }, []);

  if (!column) return null;

  async function submit(title, f) {
    if (saving.current) return;
    saving.current = true;
    setFailed(false);
    const ok = await onSubmit(
      { columnId: column.id, title, dueDate: f.dueDate, ...f.tag, description: f.description, priority: f.priority });
    saving.current = false;
    if (!dialogRef.current) return; // 保存中に閉じられた
    if (ok) dialogRef.current.close();
    else setFailed(true);
  }

  return (
    <dialog ref={dialogRef} className="task-dialog" aria-labelledby="task-dialog-title" onClose={onClose}>
      <div className="task-dialog-header">
        <h2 id="task-dialog-title">タスクを追加</h2>
        <button type="button" aria-label="閉じる" onClick={() => dialogRef.current.close()}>✕</button>
      </div>
      {failed && <p className="task-dialog-error" role="alert">{SAVE_FAILED}</p>}
      <label>登録する列
        <select value={column.id} onChange={(e) => setSelected(Number(e.target.value))}>
          {columns.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
        </select>
      </label>
      <TextForm className="add" placeholder="タスク名" label="登録するタスク名" button="登録"
        maxLength={200} description="" dueDate="" tag={{}} priority={2} labelNames={labelNames}
        onSubmit={submit} />
    </dialog>
  );
}
