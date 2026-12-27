# バックエンド設計

[← 目次へ戻る](../README.md)

Spring Boot（Java 25）で作った API サーバー。画面（React）からの依頼を受け、PostgreSQL に保存・読み込みする。バージョンは[技術構成](non-functional-requirements.md#52-技術構成)を参照。

## 構成
パッケージは `com.example.taskapp`（`src/main/java/com/example/taskapp/`）。Controller は受け付けて Service に渡すだけにし、処理は Service に置く。入力の形は Controller で Bean Validation（`@Valid`）を使って検証し、DB の状態に依存する規則は Service で確認する。

| 層 | クラス | 役割 |
| --- | --- | --- |
| Controller | `BoardController` | ボードの取得、ラベル一覧、列の操作 API（`/api`） |
| | `CardController` | カードの検索・取得・登録・編集・移動・完了・削除 API（`/api/cards`） |
| | `UserController` | ユーザー登録 API（`/api/users`） |
| Service | `BoardService` | 列の追加・名前変更・削除・並び替え条件の変更、ボード全体の取得 |
| | `CardService` | カードの追加・編集・移動・完了・削除・検索、ラベル一覧 |
| | `UserService` | ユーザー名の重複確認とパスワードのハッシュ化 |
| Repository | `BoardColumnRepository` `CardRepository` `LabelColorRepository` `UserRepository` | Spring Data JPA による DB アクセス |
| Entity | `BoardColumn` `Card` `LabelColor` `User` | テーブルに対応するクラス |
| その他 | `NewCard` `CardEdit` `CardResponse` `CardSearchCondition` `UserResponse` | 受け取る形と返す形、検索条件 |
| | `ApiExceptionHandler` `NotFoundException` `InvalidRequestException` `ConflictException` | エラーを `ProblemDetail` にする |
| | `ColorKey` `SortKey` `Texts` `SecurityConfig` | 色と並び替え条件の定義、前後の空白の除去、`PasswordEncoder` の登録 |
| | `DataInitializer` | 列が1つもない初回起動時だけ「未着手・作業中・完了」を作る |

## API 一覧
| メソッド | パス | 内容 |
| --- | --- | --- |
| POST | `/api/users` | ユーザーの新規登録（201。本文: `username` `password`。入力の不正は400、使用済みの名前は409） |
| GET | `/api/board` | 全列とカードを取得 |
| GET | `/api/labels` | ラベルの色と名前の一覧 |
| GET | `/api/cards` | カード検索。条件: `q` `columnId` `done` `priority` `labelColor` `dueBefore`（すべて任意。`dueBefore` は指定した日を含む） |
| GET | `/api/cards/{id}` | カード1件の取得 |
| POST | `/api/cards` | カード追加（201。`Location` ヘッダーを返す） |
| PUT | `/api/cards/{id}` | カード編集（タイトル・期限・ラベル・説明・優先度） |
| PUT | `/api/cards/{id}/move` | 列と位置を指定して移動 |
| PUT | `/api/cards/{id}/done` | 完了のオン・オフ |
| DELETE | `/api/cards/{id}` | カード削除（204） |
| POST | `/api/columns` | 列追加（201） |
| PUT | `/api/columns/{id}` | 列名の変更 |
| PUT | `/api/columns/{id}/sort` | 列内のカードを並べ替え |
| DELETE | `/api/columns/{id}` | 列削除（204。最後の1列は400） |

空のタスク名など不正な入力はサーバー側でも拒否する（[N9](non-functional-requirements.md#51-非機能要件)）。

### エラーの形式
エラーは `ProblemDetail`（RFC 9457、`application/problem+json`）で返し、`detail` に画面へ表示する日本語の理由を入れる。入力の不正は400、対象がないと404、ユーザー名の重複は409。

## 待ち受け
ログインがないため、`server.address=127.0.0.1` で自分のパソコンからだけ接続できるようにしている。

## データベース
- テーブル: `board_column` `card` `label_color` `users`。定義は `src/main/resources/db/migration/`。ER図は[データ設計](data-design.md)
- テーブルの変更は **Flyway** で行う。適用済みの SQL は書き換えず、`V4__...sql` のように追加する。Hibernate はテーブルを変更せず、Java のクラスと合っているかだけ確認する（`ddl-auto=validate`）
- 接続先は `src/main/resources/application.properties`。パスワードは `.env` の `POSTGRES_PASSWORD` から読む（GitHub に送らない）
- 動作確認用のデータ: `src/main/resources/db/seed/test-data.sql`

## テスト
`./gradlew test`（Docker Desktop が必要）。`src/test/resources/application.properties` で `jdbc:tc:postgresql:17:///testdb` を指定しており、Testcontainers が本物の PostgreSQL を起動して実行する。

| テスト | 内容 |
| --- | --- |
| `BoardApiTests` | ボード・カード・列の API |
| `CardSearchApiTests` | カード検索 API |
| `UserApiTests` | ユーザー登録 API |
| `ServiceLayerApiTests` | 画面用 API と検索 API が、同じ規則・同じ形で動くこと |
| `TaskappApplicationTests` | アプリが起動できること |

`./gradlew check` は、テストに加えて SpotBugs を実行する（除外は `config/spotbugs-exclude.xml`）。コンパイルは `-Xlint:all -Werror`。同じ内容を GitHub Actions（`.github/workflows/ci.yml`）でも実行する。

## ビルドと起動
| 目的 | コマンド（PowerShell） |
| --- | --- |
| 開発で起動（8080番） | `.\gradlew.bat bootRun` |
| jar を作る | `.\gradlew.bat bootJar`（`build/libs/taskapp-0.0.1-SNAPSHOT.jar`） |
| テスト | `.\gradlew.bat test` |

動作確認で起動するときのルールは [CLAUDE.md](../CLAUDE.md) を参照。
