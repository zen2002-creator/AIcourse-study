import { useRef, useState } from 'react';
import useAutoFocus from './useAutoFocus.js';

// 文字を1つ入力して送るフォーム（列の追加と名前変更）。
// onSubmit は、保存に失敗したら理由を返す。成功したときだけ、clearOnSuccess なら欄を空にする
export default function TextForm({
  className, placeholder, label, button, maxLength, value = '', clearOnSuccess, onSubmit, onEscape,
}) {
  const [text, setText] = useState(value);
  const saving = useRef(false); // 保存中は、もう一度送らない
  const inputRef = useAutoFocus(Boolean(onEscape));

  async function submit(e) {
    e.preventDefault();
    const trimmed = text.trim();
    if (!trimmed || saving.current) return; // 空欄は送らない
    saving.current = true;
    const error = await onSubmit(trimmed);
    saving.current = false;
    if (!error && clearOnSuccess) setText('');
  }

  function keyDown(e) {
    if (e.key !== 'Escape' || e.nativeEvent.isComposing || !onEscape) return; // 変換中のEscは変換の取り消し
    onEscape();
  }

  return (
    <form className={className} onSubmit={submit}>
      <input ref={inputRef} placeholder={placeholder} maxLength={maxLength} value={text} aria-label={label}
        onFocus={onEscape ? (e) => e.target.select() : undefined} onKeyDown={keyDown}
        onChange={(e) => setText(e.target.value)} />
      <button type="submit">{button}</button>
    </form>
  );
}
