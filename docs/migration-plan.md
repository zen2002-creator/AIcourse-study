# 技術スタックの移行計画（Gradle + PostgreSQL + React）

## Context
授業の指定は Java + Spring Boot、React（Next.js は対象外）、PostgreSQL。現状は Maven + H2 + 素の HTML/CSS/JS。
課題との差を少なくするため、ビルドは **Gradle** にする。バックエンドは **Java ファイルを作らず**、設定は最小限にする。依存関係は先に追加する。

決定事項: PostgreSQL は Docker／React は JavaScript／H2 のデータは移さない（`data/` は残す）。

## 0. 事前準備（利用者の作業）
Docker Desktop と Node.js LTS を入れる（このPCにはない）。JDK は LTS 最新の **25**（Temurin 25）を入れる（今は 21）。`java -version` が 25 になることを確認する。作業は新しいブランチで行い、段階ごとにコミットする（push はしない）。

## 1. バックエンド: Gradle 化と依存関係（最初に行う）
- `build.gradle`、`settings.gradle`、Gradle Wrapper を追加する。Wrapper は Spring Initializr からSpring Boot 4.2.0 / Java 25 の構成を取得する。`build.gradle` の toolchain は `JavaLanguageVersion.of(25)` にする。文書の「Java 21」も 25 に直す。
- 依存関係は `pom.xml` と同じものから H2 を外し、次を足す。
  - `runtimeOnly 'org.postgresql:postgresql'`
  - `testRuntimeOnly 'org.testcontainers:testcontainers-postgresql'`
- `.gitignore` に `.gradle/` と `.env`、`.gitattributes` に `/gradlew text eol=lf` を追加する。

## 2. バックエンド: PostgreSQL の設定（設定ファイルだけ）
- `compose.yaml`: `postgres:17`、`127.0.0.1:5432` のみ、名前付きボリューム。
- パスワードは `.env` に置き（`.env.example` を用意）、`application.properties` で `spring.config.import=optional:file:.env[.properties]` により読む。
- `application.properties` の接続先を `jdbc:postgresql://localhost:5432/taskapp` にする。
- `src/test/resources/application.properties` は `jdbc:tc:postgresql:17:///testdb` にする。テストの Java は変えずに、本物の PostgreSQL で実行できる。
- 既存の Java ファイルは変更しない。

## 3. フロントエンド: React
実施: #9。React 化を先に行い、その上に検索欄（キーワード・優先度・ラベルの色・完了で絞り込み。一致しないカードを隠し、列ごとに件数を表示。検索中はドラッグ無効）を付ける。検索は実装済みの `GET /api/cards` を使う。
- `frontend/` に Vite + React（JavaScript）。`/api` は `localhost:8080` へ中継する。Gradle との連携設定は入れず、開発時は Spring Boot と `npm run dev` を別々に起動する。
- `src/main/resources/static/` の画面を移す。`style.css` は流用し、`script.js` の動作（保存後の読み直し、失敗の表示、ドラッグの挿入線、Esc で取り消し、削除確認、期限切れ表示）を保つ。

## 4. 文書とルール
- `README.md`、`docs/non-functional-requirements.md`、`docs/data-design.md` を新しい構成と起動方法に合わせる。
- `CLAUDE.md` のテスト起動ルールを次に書き換える。
  - `./gradlew -q bootJar` の後、`build/libs/taskapp-0.0.1-SNAPSHOT.jar` を起動する
  - DB はテスト用の `taskapp_check` を使う（`taskapp` は使わない）
  - 自分が起動した Vite とコンテナもテスト後に止め、ポートを確認する

## 利用者にお願いする削除
削除コマンドは禁止設定のため、こちらでは消さない。動作確認後に消すファイルを伝える。
- Maven: `pom.xml`、`mvnw`、`mvnw.cmd`、`.mvn/`
- 旧画面: `static/` の `index.html`、`script.js`、`style.css`

## 確認方法
1. `./gradlew test`（既存の API テストが PostgreSQL で通る）
2. `frontend/` で `npm run build`
3. ブラウザで追加・編集・削除・完了・ドラッグ移動・列の操作・ラベル、再起動後の保存を確認する。できない場合は手動の確認項目として伝える。
