# AIcourse-study
AIcourse-study project

## タスク管理アプリ 要件定義書

### 目次
| 章 | 内容 | ファイル |
| --- | --- | --- |
| 1〜2 | 概要と目的、対象ユーザー | このページ（下記） |
| 3 | 機能要件（F1〜F6）、ユースケース | [docs/functional-requirements.md](docs/functional-requirements.md) |
| 4.0〜4.2 | 画面構成、画面一覧、画面設計、画面遷移 | [docs/screens.md](docs/screens.md) |
| 4.3〜4.4 | データの流れ、ER図 | [docs/data-design.md](docs/data-design.md) |
| 5 | 非機能要件、技術構成 | [docs/non-functional-requirements.md](docs/non-functional-requirements.md) |
| 6〜7 | 対象外の機能、今後追加する機能 | [docs/scope.md](docs/scope.md) |
| - | 画面プロトタイプ（認識合わせ用） | [prototype/](prototype/README.md) |
| 8 | 開発の進め方と完成の条件 | このページ（下記） |

### 起動方法
必要なもの: Java 25、Docker Desktop。コマンドはこのフォルダで実行する（PowerShell）。

1. Docker Desktop を起動する
2. 初回のみ: `.env.example` を `.env` にコピーして、パスワードを決めて書く
3. データベースを起動する: `docker compose up -d --wait`
4. アプリを起動する: `.\gradlew.bat bootRun`
5. ブラウザで http://localhost:8080 を開く

アプリは Ctrl+C、データベースは `docker compose stop` で止める。データは Docker のボリュームに残る。

### 1. 概要と目的
やるべきことをカードにして、進み具合を一目で確認できるTrello風のWebアプリを作る。

スクールの課題として、要件定義から実装までを経験し、HTML・CSS・JavaScriptとGitの使い方を身につける。

### 2. 対象ユーザーと利用シーン
対象は、自分のタスクを1人で管理したい人（学習中の受講生など）。PCのブラウザで次のように使う。

- 課題や予定を思いついたときにカードを追加する
- 作業を始めるとき、終えるときにカードを別の列へ移す
- 次に開いたとき、前回の状態から続ける

### 8. 開発の進め方と完成の条件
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

### 9. 起動方法（開発）
1. `.env.example` を `.env` にコピーし、`POSTGRES_PASSWORD` を決める（初回のみ）
2. `docker compose up -d` でデータベース（PostgreSQL）を起動する
3. `.\gradlew.bat bootRun` でサーバー（8080番）を起動する
4. `frontend/` で `npm install`（初回のみ）と `npm run dev` を実行し、http://localhost:5173 を開く

止めるときは、Ctrl + C と `docker compose stop` を実行する。詳しくは[技術構成](docs/non-functional-requirements.md#52-技術構成)を参照。
