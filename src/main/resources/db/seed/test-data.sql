-- 読み取り API の確認用テストデータ。Flyway の対象外（手動で流す）。何度流しても同じ状態になる。
-- 既存データを消すので、確認用 DB（taskapp_check）にだけ流すこと。
TRUNCATE card, board_column, label_color RESTART IDENTITY;

INSERT INTO board_column (name, sort_key, sort_order) VALUES
  ('未着手', NULL, 1), ('作業中', NULL, 2), ('完了', NULL, 3);

INSERT INTO label_color (color, name) VALUES
  ('blue', '仕事'), ('green', '学習'), ('pink', '私用');

INSERT INTO card (column_id, title, description, is_done, due_date, label, label_color, priority, sort_order) VALUES
  (1, 'レポートの資料を集める', '参考文献を5件探す', false, '2026-12-25', NULL, 'green', 3, 0),
  (1, '牛乳を買う', NULL, false, NULL, NULL, 'pink', 1, 1),
  (1, 'Write unit tests', 'cover the service layer', false, '2026-12-20', NULL, 'blue', 2, 2),
  (1, '歯医者の予約', '電話で予約する', false, '2027-01-10', NULL, 'pink', 2, 3),
  (2, '資料のスライドを作る', 'ゼミ発表用', false, '2026-12-28', NULL, 'green', 3, 0),
  (2, 'Review pull request', NULL, false, '2026-12-23', NULL, 'blue', 3, 1),
  (2, 'API設計書を書く', 'エンドポイント一覧をまとめる', false, NULL, '旧ラベル', NULL, 2, 2),
  (2, '部屋の掃除', NULL, false, NULL, NULL, NULL, 1, 3),
  (3, '課題1を提出', '提出済み', true, '2026-12-10', NULL, 'green', 2, 0),
  (3, 'Set up PostgreSQL', 'docker compose で起動', true, '2026-12-15', NULL, 'blue', 3, 1),
  (3, '年賀状を出す', NULL, true, '2026-12-18', NULL, 'pink', 1, 2),
  (3, '資料の誤字を直す', NULL, true, NULL, NULL, NULL, 1, 3);
