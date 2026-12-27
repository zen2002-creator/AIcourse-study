import { useRef, useState } from 'react';
import { PRIORITIES, LABEL_COLORS } from './api.js';
import useAutoFocus from './useAutoFocus.js';

// カードの追加と編集の入力欄。card は今の値（追加のときは空）。
// onSubmit には { title, dueDate, label, labelColor, description, priority } を渡す
export default function CardForm({ className, label, button, card = {}, labelNames, onSubmit, onEscape }) {
  const [title, setTitle] = useState(card.title ?? '');
  const [note, setNote] = useState(card.description ?? '');
  const [date, setDate] = useState(card.dueDate ?? '');
  const [priority, setPriority] = useState(card.priority ?? 2);
  const legacy = !card.labelColor && card.label; // 色のない、以前からのラベル
  const [color, setColor] = useState(legacy ? 'keep' : card.labelColor ?? '');
  // 利用者が書き換えたラベル名。null は触っていないことを表し、登録済みの名前を表示する
  const [typedName, setTypedName] = useState(null);
  const saving = useRef(false); // 保存中は、もう一度送らない
  const titleRef = useAutoFocus(Boolean(onEscape));
  const realColor = color in LABEL_COLORS ? color : null;
  const labelName = typedName ?? (realColor ? labelNames[realColor] ?? '' : '');

  function changeColor(next) {
    setColor(next);
    setTypedName(null);
  }

  function labelValue() {
    if (color === 'keep') return { labelColor: null, label: card.label };
    // 名前を変えていなければ送らない（サーバーは登録済みの名前を使う）
    const name = typedName?.trim();
    return { labelColor: realColor, label: realColor && name && name !== labelNames[realColor] ? name : null };
  }

  async function submit(e) {
    e.preventDefault();
    if (!title.trim() || saving.current) return; // タスク名が空欄なら送らない
    saving.current = true;
    await onSubmit({
      title: title.trim(), dueDate: date || null, ...labelValue(), description: note || null,
      priority: Number(priority),
    });
    saving.current = false;
  }

  function keyDown(e) {
    if (e.key !== 'Escape' || e.nativeEvent.isComposing || !onEscape) return; // 変換中のEscは変換の取り消し
    onEscape();
  }

  return (
    // eslint-disable-next-line jsx-a11y/no-noninteractive-element-interactions -- どの入力欄でも Esc で取り消せるようにする
    <form className={className} onSubmit={submit} onKeyDown={keyDown}>
      <input ref={titleRef} placeholder="タスク名" maxLength={200} value={title} aria-label={label}
        onFocus={onEscape ? (e) => e.target.select() : undefined} onChange={(e) => setTitle(e.target.value)} />
      <button type="submit">{button}</button>
      <input className="description-input" placeholder="説明文（任意）" maxLength={200} value={note}
        aria-label="説明文（任意）" onChange={(e) => setNote(e.target.value)} />
      <input type="date" max="9999-12-31" value={date} title="期限日（任意）" aria-label="期限日（任意）"
        onChange={(e) => setDate(e.target.value)} />
      <select className="label-select" aria-label="ラベルの色" value={color}
        onChange={(e) => changeColor(e.target.value)}>
        <option value="">ラベル：なし</option>
        {legacy && <option value="keep">ラベル：そのまま（{card.label}）</option>}
        {Object.entries(LABEL_COLORS).map(([c, t]) => (
          <option key={c} value={c}>{t}：{labelNames[c] ?? '（未登録）'}</option>
        ))}
      </select>
      <input className="label-input" placeholder="ラベル名（20文字まで）" maxLength={20} pattern=".*\S.*"
        aria-label="ラベル名" hidden={!realColor} disabled={!realColor}
        required={Boolean(realColor) && !labelNames[realColor]} value={labelName}
        onChange={(e) => setTypedName(e.target.value)} />
      <select className="priority-select" aria-label="優先度" value={priority}
        onChange={(e) => setPriority(e.target.value)}>
        {[3, 2, 1].map((v) => <option key={v} value={v}>優先度：{PRIORITIES[v].text}</option>)}
      </select>
    </form>
  );
}
