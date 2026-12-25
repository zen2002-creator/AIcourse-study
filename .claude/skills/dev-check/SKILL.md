---
name: dev-check
description: フロント（frontend/）とバックエンド（Spring Boot）を固定ポート（8080 / 5173）で起動して動作確認し、終了後にポートが閉じたことまで確認する。「動作確認して」「サーバーを起動して確認」と頼まれたときに使う。
---

# 動作確認用の起動手順

ポートは固定。バックエンド **8080**、フロント **5173**。臨時の別ポートは使わない（`--server.port` の変更、`API_TARGET` の付け替えもしない）。

## 1. 起動前の確認
1. `netstat -ano | grep -E ":(8080|5173) "` で使用状況を見る。
2. 埋まっていたら先に止めてから既定ポートで起動する。
   - 止めてよいのは**自分が起動したものだけ**（その起動タスクを TaskStop）。
   - 自分が起動していないプロセスが使っている場合は終了せず、PID とプロセス名をユーザーに伝えて判断を仰ぐ。
3. DB コンテナ（5432）が起動していることを確認する。DB はテスト用の `taskapp_check` を使う（普段の `taskapp` は使わない）。

## 2. 起動（どちらもバックグラウンドで実行）
- バックエンド（`gradlew bootRun` は使わない。タスクを止めても Java が残ることがある）
  1. `./gradlew -q bootJar`
  2. `exec java -jar build/libs/taskapp-0.0.1-SNAPSHOT.jar --server.port=8080 --spring.datasource.url=jdbc:postgresql://localhost:5432/taskapp_check`
- フロント（`npm run dev` だと子プロセスが残るため、vite を直接 exec する）
  - `cd frontend && exec node node_modules/vite/bin/vite.js`
  - `vite.config.js` で 5173 は `strictPort`。埋まっていると別ポートへ移らずエラーで止まる。

## 3. 確認
- `curl localhost:5173/` が 200
- `curl localhost:5173/api/board`（フロント経由の中継）と `curl localhost:8080/api/board`（直接）が 200

## 4. 終了（必ず行う）
1. 起動した 2 つのタスクを TaskStop で止める。
2. `netstat -ano | grep LISTEN | grep -E ":(8080|5173) "` が空であることを確認する（TIME_WAIT は無視してよい）。
3. 残っていたら、PID とコマンドラインで自分が起動したものか確認する。自分のものでも `taskkill` / `Stop-Process` は deny ルールで禁止されているので、止め方をユーザーに伝える。
4. 自分が起動したコンテナがあれば止めてポートを確認する。
