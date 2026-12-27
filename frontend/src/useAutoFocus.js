import { useEffect, useRef } from 'react';

// 利用者の操作で開いた入力欄に、フォーカスを移す
export default function useAutoFocus(enabled) {
  const ref = useRef(null);
  useEffect(() => {
    if (enabled) ref.current.focus();
  }, [enabled]);
  return ref;
}
