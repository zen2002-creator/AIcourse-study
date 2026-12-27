import { useCallback, useEffect, useRef, useState } from 'react';
import { api, searchUrl, saveErrorText, LOAD_FAILED, PRIORITIES, LABEL_COLORS } from './api.js';
import Column from './Column.jsx';
import TextForm from './TextForm.jsx';
import RegisterForm from './RegisterForm.jsx';
import NewTaskForm from './NewTaskForm.jsx';

const NO_FILTER = { q: '', priority: '', labelColor: '', done: '' };

export default function App() {
  const [columns, setColumns] = useState([]);
  const [labelNames, setLabelNames] = useState({});
  const [error, setError] = useState(null); // { text, fromSave }。保存の失敗は、読み直しに成功しても消さない
  const [filter, setFilter] = useState(NO_FILTER);
  const [matchIds, setMatchIds] = useState(null); // 検索条件に一致したカードの id。条件なしは null
  const [registering, setRegistering] = useState(false);
  const [adding, setAdding] = useState(null); // 追加ダイアログ。閉じているときは null、開いているときは { columnId }
  const filterRef = useRef(filter);
  const searchSeq = useRef(0);
  const dragRef = useRef(null);
  const queue = useRef(Promise.resolve()); // 読み込みと保存を、1つずつ順番に実行する
  const pending = useRef(0); // 終わっていない保存の数

  const loadSucceeded = useCallback(() => setError((e) => (e?.fromSave ? e : null)), []);
  const loadFailed = useCallback(() => setError((e) => (e?.fromSave ? e : { text: LOAD_FAILED })), []);

  // 検索条件に一致するカードを調べる
  const search = useCallback(async (f) => {
    const seq = ++searchSeq.current;
    const url = searchUrl(f);
    try {
      const cards = url ? await api('GET', url) : null;
      if (seq !== searchSeq.current) return; // 新しい検索が始まっていたら捨てる
      setMatchIds(cards && new Set(cards.map((c) => c.id)));
      loadSucceeded();
    } catch {
      if (seq === searchSeq.current) loadFailed();
    }
  }, [loadSucceeded, loadFailed]);

  const load = useCallback(async () => {
    try {
      const [cols, names] = await Promise.all([api('GET', '/api/board'), api('GET', '/api/labels')]);
      const url = searchUrl(filterRef.current);
      const seq = ++searchSeq.current;
      const found = url ? await api('GET', url) : null;
      setColumns(cols);
      setLabelNames(names);
      if (seq !== searchSeq.current) return; // 新しい検索が始まっていたら、一致の結果はそちらに任せる
      setMatchIds(found && new Set(found.map((c) => c.id)));
      loadSucceeded();
    } catch {
      loadFailed();
    }
  }, [loadSucceeded, loadFailed]);

  // マウント時の初期読み込み
  useEffect(() => { queue.current = queue.current.then(load); }, [load]);

  // 検索条件が変わったら調べ直す（キーワードは入力が止まってから）
  useEffect(() => {
    filterRef.current = filter;
    const timer = setTimeout(() => search(filter), filter.q ? 250 : 0);
    return () => clearTimeout(timer);
  }, [filter, search]);

  // 変更したら、サーバーに保存してから読み直す。前の操作が終わるのを待つので、古い内容で上書きされない。
  // 保存に失敗したら理由を返し、成功したら null を返す
  function change(method, url, body) {
    if (pending.current === 0) setError(null);
    pending.current += 1;
    queue.current = queue.current.then(async () => {
      let failure = null;
      try {
        await api(method, url, body);
      } catch (e) {
        failure = saveErrorText(e);
        setError({ text: failure, fromSave: true });
      }
      await load();
      pending.current -= 1;
      return failure;
    });
    return queue.current;
  }

  // ダイアログを閉じたら、押した「＋」に戻る（列が削除されていることがあるので、id で探す）
  function closeAdd() {
    const id = `add-task-${adding.columnId ?? 'top'}`;
    setAdding(null);
    setTimeout(() => document.getElementById(id)?.focus());
  }

  const filtering = matchIds !== null;
  const shown = columns.reduce((n, c) => n + (filtering ? c.cards.filter((k) => matchIds.has(k.id)).length : 0), 0);
  const set = (key) => (e) => setFilter((f) => ({ ...f, [key]: e.target.value }));

  return (
    <>
      <h1>タスク管理アプリ</h1>
      {error && <p id="message" role="alert">{error.text}</p>}
      {registering ? (
        <RegisterForm onClose={() => setRegistering(false)} />
      ) : (
        <button type="button" className="register-open" onClick={() => setRegistering(true)}>ユーザー新規登録</button>
      )}
      <button type="button" id="add-task-top" className="register-open" aria-label="タスクの新規登録"
        title="タスクの新規登録" aria-haspopup="dialog" disabled={columns.length === 0}
        onClick={() => setAdding({ columnId: null })}>＋</button>
      {adding && (
        <NewTaskForm columns={columns} columnId={adding.columnId} labelNames={labelNames} onClose={closeAdd}
          onSubmit={(card) => change('POST', '/api/cards', card)} />
      )}
      <form className="search" role="search" onSubmit={(e) => e.preventDefault()}>
        <input type="search" placeholder="タスク名・説明文を検索" aria-label="キーワード" value={filter.q}
          onChange={set('q')} />
        <select aria-label="優先度で絞り込む" value={filter.priority} onChange={set('priority')}>
          <option value="">優先度：すべて</option>
          {[3, 2, 1].map((v) => <option key={v} value={v}>優先度：{PRIORITIES[v].text}</option>)}
        </select>
        <select aria-label="ラベルの色で絞り込む" value={filter.labelColor} onChange={set('labelColor')}>
          <option value="">ラベル：すべて</option>
          {Object.entries(LABEL_COLORS).map(([c, t]) => (
            <option key={c} value={c}>{t}：{labelNames[c] ?? '（未登録）'}</option>
          ))}
        </select>
        <select aria-label="完了で絞り込む" value={filter.done} onChange={set('done')}>
          <option value="">完了：すべて</option>
          <option value="false">未完了</option>
          <option value="true">完了</option>
        </select>
        {filtering && (
          <>
            <button type="button" onClick={() => setFilter(NO_FILTER)}>条件をクリア</button>
            <span className="search-count" role="status">{shown}件が一致</span>
          </>
        )}
      </form>
      <main id="board">
        {columns.map((col) => (
          <Column key={col.id} col={col} total={col.cards.length} filtering={filtering}
            cards={filtering ? col.cards.filter((k) => matchIds.has(k.id)) : col.cards}
            isLast={columns.length === 1} labelNames={labelNames} dragRef={dragRef} change={change}
            onAdd={() => setAdding({ columnId: col.id })} />
        ))}
        <TextForm className="add add-column" placeholder="列名" label="追加する列の名前"
          button="列を追加" maxLength={50} clearOnSuccess
          onSubmit={(name) => change('POST', '/api/columns', { name })} />
      </main>
    </>
  );
}
