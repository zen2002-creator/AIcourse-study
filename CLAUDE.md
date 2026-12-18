# 作業のルール

## テストで起動したアプリ
- テストで起動したアプリは、テストが終わったら必ずプロセスを終了し、ポートが閉じたことを確認する。
- `mvnw spring-boot:run` はタスクを止めても Java のプロセスが残るので、テストでは使わない。次の方法で起動する。
  1. `./mvnw -q package -DskipTests`
  2. `exec java -jar target/taskapp-0.0.1-SNAPSHOT.jar --server.port=<空いているポート> --spring.datasource.url=jdbc:h2:mem:check`（バックグラウンドで実行）
- 終了は、その起動タスクを停止する。
- 起動する前にポートが空いていることを確認する。普段の `data/` は使わない。
- 自分が起動していないプロセスは終了しない。
