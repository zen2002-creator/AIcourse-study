---
name: dev-check
description: このプロジェクトでフロント（frontend/ の Vite）とバックエンド（Spring Boot）を起動して動作確認するときの手順。ポートは 8080 / 5173 に固定し、終了後にポートが閉じたことまで確認する。「動作確認して」「サーバーを起動して」「画面を確認して」「APIが動くか見て」「起動テスト」など、アプリを立ち上げて確かめる依頼では、明示されなくても必ずこのスキルを使うこと。
---

# 動作確認の起動手順

アプリを立ち上げて確かめるときの決まり事。ポートがぶれると、フロントの中継先（8080）とずれたり、前回のプロセスと競合したりして、確認結果が信用できなくなる。そのためポートを固定し、起動前の確認と終了後の確認をセットで行う。

| 対象 | ポート |
|---|---|
| バックエンド | 8080 |
| フロント | 5173 |

臨時の別ポートは使わない（`--server.port` の変更、`API_TARGET` の付け替えもしない）。

## 1. 起動前
1. `netstat -ano | grep -E ":(8080|5173) "` で使用状況を見る。
2. 埋まっていたら、先に止めてから既定ポートで起動する。
   - 止めてよいのは**自分が起動したもの**だけ（その起動タスクを TaskStop）。
   - 自分が起動していないプロセスなら、終了せず PID とプロセス名をユーザーに伝えて判断を仰ぐ。持ち主が分からないものを止めると、ユーザーの作業を壊しかねない。
3. DB コンテナ（5432）が動いていることを確認する。DB はテスト用の `taskapp_check` を使い、普段の `taskapp` には触らない。

## 2. 起動（どちらもバックグラウンドで）
- バックエンド: `gradlew bootRun` は使わない（タスクを止めても Java が残ることがある）。
  1. `./gradlew -q bootJar`
  2. `exec java -jar build/libs/taskapp-0.0.1-SNAPSHOT.jar --server.port=8080 --spring.datasource.url=jdbc:postgresql://localhost:5432/taskapp_check`
- フロント: `npm run dev` だと子プロセスが残って 5173 が閉じないので、vite を直接 exec する。
  `cd frontend && exec node node_modules/vite/bin/vite.js`
  `vite.config.js` で `strictPort` にしてあるので、5173 が埋まっていても別ポートには移らずエラーで止まる。

## 3. 確認
- `curl localhost:5173/` が 200
- `curl localhost:5173/api/board`（フロント経由の中継）と `curl localhost:8080/api/board`（直接）が 200
- 起動に時間がかかるので、API は 200 が返るまで数秒ごとに再試行する。

## 4. 終了（必ず行う）
1. 起動した 2 つのタスクを TaskStop で止める。
2. `netstat -ano | grep LISTEN | grep -E ":(8080|5173) "` が空であることを確認する（TIME_WAIT は無視してよい）。
3. 残っていたら、PID とコマンドラインで自分が起動したものか確かめる。自分のものでも `taskkill` / `Stop-Process` は deny ルールで禁止なので、止め方をユーザーに伝える。
4. 自分が起動したコンテナがあれば止め、ポートを確認する。
