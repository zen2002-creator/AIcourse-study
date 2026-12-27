import { useState } from 'react';
import { api } from './api.js';
import useAutoFocus from './useAutoFocus.js';

const EMPTY = { username: '', password: '', confirm: '' };

export default function RegisterForm({ onClose }) {
  const [values, setValues] = useState(EMPTY);
  const [result, setResult] = useState(null); // { ok, text }
  const [sending, setSending] = useState(false);
  const set = (key) => (e) => setValues((v) => ({ ...v, [key]: e.target.value }));

  const usernameRef = useAutoFocus(true);

  async function submit(e) {
    e.preventDefault();
    if (values.password !== values.confirm) return setResult({ ok: false, text: '確認用のパスワードが一致しません。' });
    setResult(null);
    setSending(true);
    try {
      await api('POST', '/api/users', { username: values.username, password: values.password });
      setValues(EMPTY);
      setResult({ ok: true, text: '登録しました。' });
    } catch (error) {
      setResult({ ok: false, text: error.detail ?? 'サーバーとの通信に失敗しました。登録されていません。' });
    }
    setSending(false);
  }

  return (
    <form className="register" aria-label="新規登録" onSubmit={submit}>
      <label>ユーザー名（3〜30文字の半角英数字と_）
        <input ref={usernameRef} value={values.username} onChange={set('username')} required minLength={3} maxLength={30}
          pattern="\s*[A-Za-z0-9_]+\s*" autoComplete="username" />
      </label>
      <label>パスワード（8〜72文字の半角英数字と記号）
        <input type="password" value={values.password} onChange={set('password')} required minLength={8}
          maxLength={72} pattern="[!-~]+" autoComplete="new-password" />
      </label>
      <label>パスワード（確認）
        <input type="password" value={values.confirm} onChange={set('confirm')} required autoComplete="new-password" />
      </label>
      <div className="register-buttons">
        <button type="submit" disabled={sending}>登録</button>
        <button type="button" onClick={onClose}>閉じる</button>
      </div>
      {result && <p className={result.ok ? 'register-ok' : 'register-error'} role="alert">{result.text}</p>}
    </form>
  );
}
