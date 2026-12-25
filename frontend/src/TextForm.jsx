import { useState } from 'react';
import { PRIORITIES, LABEL_COLORS } from './api.js';

// 文字を1つ入力して送るフォーム。description、dueDate、tag、priority を渡すと、その入力欄も付く
// （カードの追加・編集で使う。tag は { labelColor, label }）
export default function TextForm({
  className, placeholder, label, button, maxLength, value = '', description, dueDate, tag, priority,
  labelNames, onSubmit, onEscape,
}) {
  const [text, setText] = useState(value);
  const [note, setNote] = useState(description ?? '');
  const [date, setDate] = useState(dueDate ?? '');
  const [prio, setPrio] = useState(priority ?? 2);
  const legacy = tag && !tag.labelColor && tag.label; // 色のない、以前からのラベル
  const [color, setColor] = useState(tag ? (legacy ? 'keep' : tag.labelColor ?? '') : '');
  const [labelText, setLabelText] = useState(tag?.labelColor ? labelNames[tag.labelColor] ?? '' : '');
  const realColor = color in LABEL_COLORS ? color : null;

  function changeColor(next) {
    setColor(next);
    setLabelText(next in LABEL_COLORS ? labelNames[next] ?? '' : '');
  }

  function submit(e) {
    e.preventDefault();
    const title = text.trim();
    if (!title) return; // タスク名が空欄なら送らない
    let tagValue;
    if (tag) {
      if (color === 'keep') tagValue = { labelColor: null, label: tag.label };
      else {
        const name = labelText.trim();
        // 名前を変えていなければ送らない（サーバーは登録済みの名前を使う）
        tagValue = { labelColor: realColor, label: realColor && name !== labelNames[realColor] ? name || null : null };
      }
    }
    onSubmit(title, {
      dueDate: dueDate !== undefined ? date || null : undefined,
      description: description !== undefined ? note || null : undefined,
      priority: priority !== undefined ? Number(prio) : undefined,
      tag: tagValue,
    });
  }

  function keyDown(e) {
    if (e.key !== 'Escape' || e.nativeEvent.isComposing || !onEscape) return; // 変換中のEscは変換の取り消し
    onEscape();
  }

  return (
    <form className={className} onSubmit={submit} onKeyDown={keyDown}>
      <input placeholder={placeholder} maxLength={maxLength} value={text} aria-label={label}
        autoFocus={Boolean(onEscape)} onFocus={onEscape ? (e) => e.target.select() : undefined}
        onChange={(e) => setText(e.target.value)} />
      <button>{button}</button>
      {description !== undefined && (
        <input className="description-input" placeholder="説明文（任意）" maxLength={200} value={note}
          aria-label="説明文（任意）" onChange={(e) => setNote(e.target.value)} />
      )}
      {dueDate !== undefined && (
        <input type="date" max="9999-12-31" value={date} title="期限日（任意）" aria-label="期限日（任意）"
          onChange={(e) => setDate(e.target.value)} />
      )}
      {tag !== undefined && (
        <>
          <select className="label-select" aria-label="ラベルの色" value={color}
            onChange={(e) => changeColor(e.target.value)}>
            <option value="">ラベル：なし</option>
            {legacy && <option value="keep">ラベル：そのまま（{tag.label}）</option>}
            {Object.entries(LABEL_COLORS).map(([c, t]) => (
              <option key={c} value={c}>{t}：{labelNames[c] ?? '（未登録）'}</option>
            ))}
          </select>
          <input className="label-input" placeholder="ラベル名（20文字まで）" maxLength={20} pattern=".*\S.*"
            aria-label="ラベル名" hidden={!realColor} disabled={!realColor}
            required={Boolean(realColor) && !labelNames[realColor]} value={labelText}
            onChange={(e) => setLabelText(e.target.value)} />
        </>
      )}
      {priority !== undefined && (
        <select className="priority-select" aria-label="優先度" value={prio} onChange={(e) => setPrio(e.target.value)}>
          {[3, 2, 1].map((v) => <option key={v} value={v}>優先度：{PRIORITIES[v].text}</option>)}
        </select>
      )}
    </form>
  );
}
