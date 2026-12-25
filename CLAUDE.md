# 作業のルール

## テストで起動したアプリ
- テストで起動したアプリは、テストが終わったら必ずプロセスを終了し、ポートが閉じたことを確認する。
- ポートは固定する。バックエンドは **8080**、フロント（`frontend/`）は **5173**。臨時の別ポート（`--server.port` の変更、`API_TARGET` の付け替えなど）は使わない。
- 起動する前に 8080 と 5173 の使用状況を確認する（`netstat -ano | grep -E ":(8080|5173) "`）。埋まっていたら、先に止めてから既定ポートで起動する。
  - 止めてよいのは自分が起動したものだけ（その起動タスクを停止する）。
  - 自分が起動していないプロセスが使っている場合は終了せず、PID とプロセス名をユーザーに伝えて判断を仰ぐ。
- バックエンドは `gradlew bootRun` を使わない（タスクを止めても Java のプロセスが残ることがある）。次の方法で起動する。
  1. `./gradlew -q bootJar`
  2. `exec java -jar build/libs/taskapp-0.0.1-SNAPSHOT.jar --server.port=8080 --spring.datasource.url=jdbc:postgresql://localhost:5432/taskapp_check`（バックグラウンドで実行）
- フロントは `cd frontend && npm run dev`（バックグラウンドで実行）。`vite.config.js` で 5173 固定（`strictPort`）にしてあり、埋まっていると別ポートへ移らずエラーで止まる。
- 終了は、その起動タスクを停止する。停止後、8080 と 5173 が閉じたことを確認する。
- DB はテスト用の `taskapp_check` を使う（普段の `taskapp` は使わない）。
- 自分が起動したコンテナもテスト後に止め、ポートを確認する。
- 自分が起動していないプロセスは終了しない。

## GitHub運用（厳守）
- 作業を始める前に、必ずイシューを作る（既にあればそれに紐づける）。イシューがないままブランチを切ったりコミットしたりしない。
- ブランチは最新の `main` から切り、名前は `<種別>/<イシュー番号>-<内容>` にする。例: `feature/12-login`。種別は `feature` `fix` `chore` `docs` `refactor` のどれか。
- `main` には直接コミットも push もしない。force push もしない。変更は必ずプルリクエスト経由にする。
- コミットメッセージとPR本文に、イシュー番号を入れる（PR本文は `Closes #番号`）。
- PR のマージはユーザーが行う。Claude はマージしない。
- ユーザーが「マージした」と伝えたら、次の順で片付ける。
  1. `git checkout main` と `git pull --ff-only` で最新にする。
  2. `git fetch --prune` で、リモートで消えた追跡ブランチを消す。
  3. マージ済みのローカルブランチを `git branch -d <ブランチ名>` で消す。`-d` はマージ済みでないと拒否されるので、拒否されたら強制せずユーザーに伝える（`-D` は使わない）。
  - 消すのはそのイシューで自分が切ったブランチだけ。例外の3ブランチ（`chore/claude-deny-rules` `feature/context-meter` `feature/stack-migration`）や、他のブランチは消さない。
- `main` への push など、このルールに反する依頼を受けたら実行せず、先にユーザーへ確認する。
- 既存の `chore/claude-deny-rules` `feature/context-meter` `feature/stack-migration` は規約前のブランチなので、名前はそのまま使う（例外）。
