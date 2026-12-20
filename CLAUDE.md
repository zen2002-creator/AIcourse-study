# 作業のルール

## テストで起動したアプリ
- テストで起動したアプリは、テストが終わったら必ずプロセスを終了し、ポートが閉じたことを確認する。
- `gradlew bootRun` はタスクを止めても Java のプロセスが残ることがあるので、テストでは使わない。次の方法で起動する。
  1. `./gradlew -q bootJar`
  2. `exec java -jar build/libs/taskapp-0.0.1-SNAPSHOT.jar --server.port=<空いているポート> --spring.datasource.url=jdbc:postgresql://localhost:5432/taskapp_check`（バックグラウンドで実行）
- 終了は、その起動タスクを停止する。
- 起動する前にポートが空いていることを確認する。DB はテスト用の `taskapp_check` を使う（普段の `taskapp` は使わない）。
- 自分が起動したコンテナもテスト後に止め、ポートを確認する。
- 自分が起動していないプロセスは終了しない。
