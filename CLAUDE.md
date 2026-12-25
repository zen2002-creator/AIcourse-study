# 作業のルール

## テストで起動したアプリ
- テストで起動したアプリは、テストが終わったら必ずプロセスを終了し、ポートが閉じたことを確認する。
- `gradlew bootRun` はタスクを止めても Java のプロセスが残ることがあるので、テストでは使わない。次の方法で起動する。
  1. `./gradlew -q bootJar`
  2. `exec java -jar build/libs/taskapp-0.0.1-SNAPSHOT.jar --server.port=<空いているポート> --spring.datasource.url=jdbc:postgresql://localhost:5432/taskapp_check`（バックグラウンドで実行）
- 終了は、その起動タスクを停止する。
- 起動する前にポートが空いていることを確認する。DB はテスト用の `taskapp_check` を使う（普段の `taskapp` は使わない）。
- 自分が起動したコンテナもテスト後に止め、ポートを確認する。
- 画面（`frontend/`）の確認で `npm run dev` を起動したら、その起動タスクも止め、ポート（5173）が閉じたことを確認する。Vite の中継先は環境変数 `API_TARGET`（例: `http://localhost:18080`）で起動した API に合わせる。
- 自分が起動していないプロセスは終了しない。

## GitHub運用（厳守）
- 作業を始める前に、必ずイシューを作る（既にあればそれに紐づける）。イシューがないままブランチを切ったりコミットしたりしない。
- ブランチは最新の `main` から切り、名前は `<種別>/<イシュー番号>-<内容>` にする。例: `feature/12-login`。種別は `feature` `fix` `chore` `docs` `refactor` のどれか。
- `main` には直接コミットも push もしない。force push もしない。変更は必ずプルリクエスト経由にする。
- コミットメッセージとPR本文に、イシュー番号を入れる（PR本文は `Closes #番号`）。
- PR のマージはユーザーが行う。Claude はマージしない。
- `main` への push など、このルールに反する依頼を受けたら実行せず、先にユーザーへ確認する。
- 既存の `chore/claude-deny-rules` `feature/context-meter` `feature/stack-migration` は規約前のブランチなので、名前はそのまま使う（例外）。
