# AIcourse-study

やるべきことをカードにして、進み具合を一目で確認できる Trello 風のタスク管理 Web アプリ。スクールの課題として、要件定義から実装までを経験し、Web 開発と Git / GitHub の使い方を身につけるために作っている。

## 技術スタック
| 区分 | 技術 | バージョン |
| --- | --- | --- |
| バックエンド | Java（Temurin） / Spring Boot / Gradle | 25 / 4.2.0 / 9.9.4 |
| DB | PostgreSQL（Docker） / Flyway | 17 / 12.11.0 |
| フロントエンド | React / Vite | 19.3.1 / 8.4.6 |
| 開発ツール | Node.js / npm / ESLint | 26.15.1 / 11.21.3 / 9.39.5 |

ライブラリを含む一覧と用途は[技術構成](docs/non-functional-requirements.md#52-技術構成)を参照。

## 構成
```
.
├── src/main/java/        バックエンド（Spring Boot）
├── src/main/resources/   設定（application.properties）、DB定義（db/migration）
├── src/test/             バックエンドのテスト
├── config/               静的解析の設定
├── .github/workflows/    CI（テスト、静的解析、lint、ビルド）
├── frontend/             フロントエンド（React + Vite）
├── docs/                 設計・要件のドキュメント
├── prototype/            画面プロトタイプ（認識合わせ用）
├── compose.yaml          DB（PostgreSQL）の起動設定
├── build.gradle          バックエンドのビルド設定
└── CLAUDE.md             開発の作業ルール（動作確認の起動方法、GitHub運用）
```

## 起動方法
必要なもの: Java 25、Docker Desktop、Node.js。コマンドはこのフォルダで実行する（PowerShell）。

1. Docker Desktop を起動する
2. 初回のみ: `.env.example` を `.env` にコピーして、`POSTGRES_PASSWORD` を決めて書く
3. データベースを起動する: `docker compose up -d --wait`
4. バックエンドを起動する（8080番）: `.\gradlew.bat bootRun`
5. フロントエンドを起動する（5173番）。別のターミナルで `cd frontend`、初回のみ `npm install`、続けて `npm run dev`
6. ブラウザで http://localhost:5173 を開く

止めるときは、各ターミナルで Ctrl + C、データベースは `docker compose stop`。データは Docker のボリューム（`db-data`）に残る。

## よく使うコマンド
| 場所 | コマンド | 内容 |
| --- | --- | --- |
| ルート | `.\gradlew.bat test` | バックエンドのテスト（Docker が必要） |
| ルート | `.\gradlew.bat check` | テストと静的解析（SpotBugs） |
| ルート | `.\gradlew.bat bootJar` | 実行用 jar の作成 |
| `frontend/` | `npm run lint` | ESLint で静的解析 |
| `frontend/` | `npm test` | フロントのテスト |
| `frontend/` | `npm run build` | フロントの本番ビルド |

## ドキュメント
### 設計
| ドキュメント | 内容 |
| --- | --- |
| [バックエンド設計](docs/backend.md) | 構成、API 一覧、DB とマイグレーション、テスト |
| [フロントエンド設計](docs/frontend.md) | コンポーネント構成、動作の方針、コマンド |
| [技術スタック比較](docs/tech-stack.md) | 講師の構成との比較、バージョン一覧 |
| [データ設計](docs/data-design.md) | データの流れ、ER 図 |
| [画面設計](docs/screens.md) | 画面構成、画面一覧、画面遷移 |
| [画面プロトタイプ](prototype/README.md) | 認識合わせ用のプロトタイプ |

### 要件定義
| 章 | 内容 | ファイル |
| --- | --- | --- |
| 1〜2 | 概要と目的、対象ユーザー | このページ（下記） |
| 3 | 機能要件（F1〜F6、E1〜E10、U1）、ユースケース | [docs/functional-requirements.md](docs/functional-requirements.md) |
| 4.0〜4.2 | 画面構成、画面一覧、画面設計、画面遷移 | [docs/screens.md](docs/screens.md) |
| 4.3〜4.4 | データの流れ、ER図 | [docs/data-design.md](docs/data-design.md) |
| 5 | 非機能要件、技術構成 | [docs/non-functional-requirements.md](docs/non-functional-requirements.md) |
| 6〜7 | 対象外の機能、今後追加する機能 | [docs/scope.md](docs/scope.md) |
| 8 | 開発の進め方と完成の条件 | このページ（下記） |

### その他
- [技術スタック移行計画](docs/migration-plan.md)（Maven + H2 + 素の JS から Gradle + PostgreSQL + React へ）

## 1. 概要と目的
やるべきことをカードにして、進み具合を一目で確認できるTrello風のWebアプリを作る。

スクールの課題として、要件定義から実装までを経験し、Web 開発と Git / GitHub の使い方を身につける。

## 2. 対象ユーザーと利用シーン
対象は、自分のタスクを1人で管理したい人（学習中の受講生など）。PCのブラウザで次のように使う。

- 課題や予定を思いついたときにカードを追加する
- 作業を始めるとき、終えるときにカードを別の列へ移す
- 次に開いたとき、前回の状態から続ける

## 8. 開発の進め方と完成の条件
次の順に作り、1段階ごとに動作を確認してコミットする。

1. 3列の表示（F1）
2. カードの追加（F2）
3. カードの削除（F4）
4. カードの移動（F3）
5. 完了チェック（F6）
6. データの保存（F5）

機能の詳細は[機能要件](docs/functional-requirements.md)を参照。

完成の条件は次のとおり。

- [ ] F1〜F6が対象ブラウザで動く
- [ ] 再読み込み後も、ブラウザを閉じて開き直した後も、アプリを再起動した後も、カードが同じ列に残る
- [ ] ソースコードがGitHubに反映されている

## 開発のルール
- 作業はイシューを作ってから始め、ブランチは `<種別>/<イシュー番号>-<内容>`（例: `feature/12-login`）にする
- `main` へ直接コミット・push せず、プルリクエスト経由で変更する（マージは利用者が行う）
- 詳しくは [CLAUDE.md](CLAUDE.md) を参照
