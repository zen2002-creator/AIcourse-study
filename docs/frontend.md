# フロントエンド設計

[← 目次へ戻る](../README.md)

`frontend/` に置いた React（JavaScript）の画面。Vite の開発サーバー（5173番）で動き、`/api` へのリクエストは Spring Boot（8080番）へ中継される。バージョンは[技術構成](non-functional-requirements.md#52-技術構成)を参照。

## 構成
| ファイル | 役割 |
| --- | --- |
| `index.html` / `src/main.jsx` | 入口 |
| `src/App.jsx` | ボード全体。データの読み込み、検索欄、失敗時のメッセージ表示 |
| `src/Column.jsx` | 列。カードの並び、ドラッグでの移動（挿入線）、列名の変更・削除 |
| `src/Card.jsx` | カード1枚。完了チェック、優先度・ラベル・期限（期限切れ表示）、削除確認 |
| `src/TextForm.jsx` | 1行の入力欄（列の追加と名前変更）。名前変更は Esc で取り消し |
| `src/CardForm.jsx` | カードの追加・編集の入力欄。編集は Esc で取り消し |
| `src/useAutoFocus.js` | 開いた入力欄へのフォーカス移動 |
| `src/App.test.jsx` | 画面のテスト（Vitest と Testing Library） |
| `src/RegisterForm.jsx` | ユーザーの新規登録フォーム（`POST /api/users`） |
| `src/NewTaskForm.jsx` | タスクの追加ダイアログ（「＋」から開き、`POST /api/cards`） |
| `src/api.js` | サーバーとの通信を関数にまとめたもの（[N13](non-functional-requirements.md#51-非機能要件)）。優先度・ラベル色の定義も置く |
| `src/style.css` | スタイル |
| `vite.config.js` | ポート 5173 固定（`strictPort`）、`/api` の中継設定 |
| `eslint.config.js` | ESLint の設定 |

## 動作の方針
- 操作のたびにサーバーへ保存し、成功後に読み直して表示する。保存に失敗したら、サーバーが返した理由を画面に知らせ、入力欄は内容を残したまま開いておく（保存されていない操作を成功と見せない）
- 読み直しでは、ボードとラベル名を取得し、検索中は検索もやり直す。入力中の欄は作り直さない
- 保存と読み直しは、前の操作が終わってから順番に行う。保存失敗の表示は、次の操作を始めるまで残す
- 検索は `GET /api/cards` を使う。検索中は一致しないカードを隠し、列ごとに件数を表示する。検索中はドラッグ移動を無効にする
- 入力した文字は HTML として解釈せず、文字のまま表示する（React の標準動作）

## タスクを登録するときの流れ
```mermaid
sequenceDiagram
    participant F as フォーム（NewTaskForm / CardForm）
    participant A as App.change
    participant C as CardController
    participant S as CardService.add
    participant D as DB（card テーブル）
    F->>F: 空欄を確認し、入力値をまとめる
    F->>A: 登録する内容
    A->>C: POST /api/cards（本文は JSON）
    C->>S: NewCard（@Valid で検証済み）
    S->>S: 検証（列、ラベル）
    S->>D: INSERT（CardRepository.save）
    C-->>A: 201 Created
    A->>C: GET /api/board と /api/labels（読み直し）
    A-->>F: 一覧と件数を表示し直す
```

## コマンド
`frontend/` で実行する。

| コマンド | 内容 |
| --- | --- |
| `npm install` | 依存パッケージのインストール（初回のみ） |
| `npm run dev` | 開発サーバー起動（http://localhost:5173）。バックエンドが 8080番で動いている必要がある |
| `npm run build` | `dist/` に本番用ファイルを作る |
| `npm run preview` | ビルド結果の確認 |
| `npm run lint` | ESLint で静的解析（React、Hooks、jsx-a11y） |
| `npm test` | 画面のテスト |

Gradle との連携設定は入れていないため、Spring Boot と `npm run dev` は別々に起動する。
