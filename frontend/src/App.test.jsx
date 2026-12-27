import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, beforeEach, expect, test, vi } from 'vitest';
import App from './App.jsx';
import CardForm from './CardForm.jsx';

const card = (id, title) => ({
  id, columnId: 1, title, done: false, dueDate: null, label: null, labelColor: null, description: null, priority: 2,
});

let columns;
let failure; // 保存を失敗させるときの理由
let requests;

const json = (body, status = 200) => new Response(JSON.stringify(body), {
  status, headers: { 'Content-Type': status < 400 ? 'application/json' : 'application/problem+json' },
});

beforeEach(() => {
  columns = [{ id: 1, name: '未着手', sortKey: null, cards: [card(1, '一つ目'), card(2, '二つ目')] }];
  failure = null;
  requests = [];
  vi.stubGlobal('fetch', vi.fn(async (url, { method }) => {
    requests.push(`${method} ${url}`);
    if (method === 'GET') return json(url === '/api/board' ? columns : {});
    if (failure) return json({ detail: failure }, 400);
    if (url.endsWith('/done')) columns = [{ ...columns[0], cards: [card(1, '一つ目'), { ...card(2, '二つ目'), done: true }] }];
    return json(null);
  }));
});

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

async function start() {
  render(<App />);
  await screen.findByText('一つ目');
  return userEvent.setup();
}

test('別のカードをチェックしても、編集中の入力とフォーカスが残る', async () => {
  const user = await start();
  await user.click(screen.getByRole('button', { name: '一つ目を編集' }));
  const input = screen.getByRole('textbox', { name: '一つ目の新しいタスク名' });
  await user.clear(input);
  await user.type(input, '書きかけ');

  const checkbox = screen.getByRole('checkbox', { name: '二つ目を完了' });
  await user.click(checkbox);

  await waitFor(() => expect(checkbox.checked).toBe(true));
  expect(input.value).toBe('書きかけ');
  expect(document.activeElement).toBe(checkbox);
});

test('列の追加に失敗したら入力を残して理由を出し、成功したら空にする', async () => {
  const user = await start();
  const input = screen.getByRole('textbox', { name: '追加する列の名前' });
  failure = '列名は1〜50文字で入力してください';
  await user.type(input, '保留{Enter}');

  expect((await screen.findByRole('alert')).textContent).toContain(failure);
  expect(input.value).toBe('保留');

  failure = null;
  await user.type(input, '{Enter}');
  await waitFor(() => expect(input.value).toBe(''));
  expect(screen.queryByRole('alert')).toBeNull();
});

test('編集の保存に失敗したら欄を開いたままにし、成功したら閉じる', async () => {
  const user = await start();
  await user.click(screen.getByRole('button', { name: '一つ目を編集' }));
  failure = 'タスク名は1〜200文字で入力してください';
  await user.click(screen.getByRole('button', { name: '保存' }));

  await screen.findByRole('alert');
  expect(screen.getByRole('textbox', { name: '一つ目の新しいタスク名' })).toBeTruthy();

  failure = null;
  await user.click(screen.getByRole('button', { name: '保存' }));
  await waitFor(() => expect(screen.queryByRole('textbox', { name: '一つ目の新しいタスク名' })).toBeNull());
});

test('カード以外を落としても、移動の要求を送らない', async () => {
  await start();
  fireEvent.drop(screen.getByText('一つ目'), { dataTransfer: { getData: () => '画面外の文字' } });
  expect(requests.filter((r) => r.startsWith('PUT'))).toEqual([]);
});

test('開いたままの編集欄は、後から変わったラベル名を巻き戻さない', async () => {
  const onSubmit = vi.fn();
  const current = { ...card(1, 'a'), labelColor: 'blue', label: '仕事' };
  const form = (name) => (
    <CardForm label="名前" button="保存" card={current} labelNames={{ blue: name }} onSubmit={onSubmit} />
  );
  const { rerender } = render(form('仕事'));
  rerender(form('学習'));

  expect(screen.getByRole('textbox', { name: 'ラベル名' }).value).toBe('学習');
  await userEvent.click(screen.getByRole('button', { name: '保存' }));
  expect(onSubmit).toHaveBeenCalledWith(expect.objectContaining({ labelColor: 'blue', label: null }));
});
