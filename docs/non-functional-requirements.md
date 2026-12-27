# 非機能要件と技術構成

[← 目次へ戻る](../README.md)

## 5. 非機能要件と技術構成
### 5.1 非機能要件
| No. | 分類 | 要件 | 確認方法 |
| --- | --- | --- | --- |
| N1 | 対応環境 | PC版の Google Chrome と Microsoft Edge の最新版で動く | 両方のブラウザでF1〜F6を操作する |
| N2 | 画面サイズ | 幅1280px以上で、横スクロールなしに3列が表示される | ウィンドウ幅を1280pxにして確認する |
| N3 | 性能（起動） | カード200枚の状態で、2秒以内に表示される | テストデータを入れて開発者ツールで測る |
| N4 | 性能（操作） | カード200枚の状態で、追加・移動・チェック・削除が0.5秒以内に画面へ反映される | 同上 |
| N5 | 使いやすさ | 説明を読まなくても、追加・移動・削除ができる | 初めて使う人に操作してもらう |
| N6 | 見やすさ | 長いタスク名は折り返し、ボタンや他の列にはみ出さない | 長いタスク名を追加して確認する |
| N7 | アクセシビリティ | 追加・チェック・削除はキーボードでも操作できる（移動は対象外） | Tab、Enter、スペースキーで操作する |
| N8 | 信頼性（保存） | 操作のたびにRDBへ保存し、ブラウザを閉じても、アプリを再起動しても状態が残る | 操作後にブラウザを閉じ、アプリを再起動して開く |
| N9 | 信頼性（異常時） | サーバーとの通信や保存に失敗したら画面に知らせる（保存されていない操作を成功と見せない）。不正な入力（空のタスク名など）はサーバー側でも拒否する | アプリを止めた状態で操作する。APIに空のタスク名を送る |
| N10 | セキュリティ | 入力した文字はHTMLとして解釈せず、文字のまま表示する | タグを含むタスク名を追加する |
| N11 | プライバシー | タスクのデータは、自分のパソコン上のアプリ（localhost）とデータベースファイルだけで扱い、外部へ送信しない | 開発者ツールの通信記録を確認する |
| N12 | データの保護 | データベースは暗号化しないため、個人情報や機密情報は入力しない前提とする。データベースのパスワード（.env）はGitHubに送らない | 利用者への説明と .gitignore を確認する |
| N13 | 保守性 | 画面（React）とサーバー（Spring Boot）を分け、サーバーとの通信は関数にまとめる。DBの接続先は設定ファイルだけで変えられる | コードと application.properties を確認する |
| N14 | 可用性・バックアップ | 自分のパソコンでアプリを起動している間だけ使える（稼働時間は保証しない）。バックアップ機能は作らないが、Docker のボリューム（db-data）に保存データがある。退避は pg_dump で行える | 利用者への説明を確認する |

### 5.2 技術構成
バージョンは 2026-12-25 時点で動作を確認したもの。`build.gradle` と `frontend/package.json` が正で、変えたらここも直す。

| 区分 | 技術 | バージョン | 用途 |
| --- | --- | --- | --- |
| 言語（バックエンド） | Java（Temurin） | 25 | サーバーの実装。Gradle の toolchain で 25 に固定 |
| フレームワーク | Spring Boot | 4.2.0 | API の提供（spring-boot-starter-webmvc） |
| ORM | Spring Data JPA（Hibernate） | Hibernate 7.4.15 | DB へのアクセス。`ddl-auto=validate` |
| マイグレーション | Flyway | 12.11.0 | 起動時にテーブル定義（`db/migration`）を適用 |
| 入力の検証 | Bean Validation | Spring Boot 管理 | 受け取る値の検証 |
| パスワードのハッシュ化 | spring-security-crypto | Spring Boot 管理 | BCrypt。認証の仕組みは使わない |
| ビルド | Gradle（Wrapper） | 9.9.4 | `gradlew` で実行。事前の Gradle インストールは不要 |
| DB | PostgreSQL（Docker イメージ `postgres:17`） | 17 | データの保存。`compose.yaml` で起動 |
| DB ドライバ | PostgreSQL JDBC | 42.7.14 | Java から PostgreSQL へ接続 |
| テスト | JUnit 6 + Testcontainers | Spring Boot 管理 | 本物の PostgreSQL でAPIをテスト（Docker が必要） |
| 静的解析（Java） | SpotBugs（Gradle プラグイン） | 4.10.5（6.5.15） | `gradlew check` |
| 画面 | React | 19.3.1 | 画面の実装（JavaScript） |
| ビルドツール | Vite（@vitejs/plugin-react） | 8.4.6（6.4.0） | 開発サーバー（5173番）とビルド |
| 静的解析（フロント） | ESLint（jsx-a11y 6.10） | 9.39.5 | `npm run lint` |
| テスト（フロント） | Vitest + Testing Library | 5.1 / 16.3 | `npm test` |
| CI | GitHub Actions | - | プルリクエストと `main` への反映でチェックする |
| 実行環境（フロント） | Node.js / npm | 26.15.1 / 11.21.3 | `frontend/` の実行。確認した版 |
| コンテナ | Docker Desktop | - | DB の起動に使う |
| 管理 | Git と GitHub | - | 公開リポジトリのため、個人情報は含めない |

- **画面:** `frontend/` に置く。検索欄では、サーバーの検索 API（`GET /api/cards`）で絞り込む。詳しくは[フロントエンド設計](frontend.md)
- **サーバー:** 画面からの依頼（API）を受けてRDBに保存・読み込みする。詳しくは[バックエンド設計](backend.md)
- **保存先:** Spring Data JPA でアクセスする。パスワードは `.env` に書く
- **起動:** ① `docker compose up -d --wait` ② `.\gradlew.bat bootRun` ③ `frontend/` で `npm install`（初回のみ）と `npm run dev` を実行し、ブラウザで http://localhost:5173 を開く。止めるときは Ctrl + C と `docker compose stop`

関連: [機能要件（F1〜F6）](functional-requirements.md)／[データ設計](data-design.md)
