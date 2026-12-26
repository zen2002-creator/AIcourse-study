export const SAVE_FAILED = 'サーバーとの通信に失敗しました。操作は保存されていません。';

export const PRIORITIES = {
  3: { text: '高', className: 'high' },
  2: { text: '中', className: 'middle' },
  1: { text: '低', className: 'low' },
};

export const LABEL_COLORS = { blue: '青', green: '緑', purple: '紫', pink: '桃', sky: '水色' };

// サーバーへ送る共通の関数。失敗したら例外を投げる（メッセージ表示は呼び出し側）
export async function api(method, url, body) {
  const res = await fetch(url, {
    method,
    headers: body ? { 'Content-Type': 'application/json' } : {},
    body: body ? JSON.stringify(body) : undefined,
  });
  if (!res.ok) throw Object.assign(new Error('status ' + res.status), { status: res.status });
  return res.status === 200 && res.headers.get('Content-Type')?.includes('json') ? res.json() : null;
}

// 検索条件（空の項目は送らない）。条件がなければ null
export function searchUrl(filter) {
  const p = new URLSearchParams();
  if (filter.q.trim()) p.set('q', filter.q.trim());
  if (filter.priority) p.set('priority', filter.priority);
  if (filter.labelColor) p.set('labelColor', filter.labelColor);
  if (filter.done) p.set('done', filter.done);
  return p.size ? '/api/cards?' + p : null;
}
