import { useState } from 'react';
import TextForm from './TextForm.jsx';

// 列を選んでタスクを登録するフォーム。入力欄は TextForm を使う。
// version は読み直すたびに増える。入力欄だけを初期化し、選んだ列は残す
export default function NewTaskForm({ columns, labelNames, version, onSubmit }) {
  const [selected, setSelected] = useState(null);
  const column = columns.find((c) => c.id === selected) ?? columns[0]; // 未選択か、選んだ列が消えたら左端の列
  if (!column) return null;
  return (
    <section className="new-task" aria-label="タスクの新規登録">
      <label>登録する列
        <select value={column.id} onChange={(e) => setSelected(Number(e.target.value))}>
          {columns.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
        </select>
      </label>
      <TextForm key={version} className="add" placeholder="タスク名" label="登録するタスク名" button="登録"
        maxLength={200} description="" dueDate="" tag={{}} priority={2} labelNames={labelNames}
        onSubmit={(title, f) => onSubmit(
          { columnId: column.id, title, dueDate: f.dueDate, ...f.tag, description: f.description, priority: f.priority })} />
    </section>
  );
}
