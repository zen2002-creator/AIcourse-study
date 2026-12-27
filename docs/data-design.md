# データ設計

[← 目次へ戻る](../README.md)

## 4.3 データの流れ
```mermaid
flowchart LR
    User([利用者]) -->|操作| UI[画面]
    UI -->|イベント| JS[React]
    JS -->|再表示| UI
    JS -->|API呼び出し fetch| API[Spring Boot]
    API -->|SQLで保存・読み込み| DB[(RDB: PostgreSQL)]
```

## 4.4 ER図
RDBのテーブル構造。1つの列は0枚以上のカードを持つ。USERS（ユーザー）は、今は他のテーブルと関係を持たない。COLUMN はSQLの予約語のため、実際のテーブル名は board_column とする。

```mermaid
erDiagram
    COLUMN ||--o{ CARD : "持つ"
    LABEL_COLOR |o--o{ CARD : "色を付ける"
    LABEL_COLOR {
        varchar color PK "blue、green、purple、pink、sky"
        varchar name "ラベル名（20文字まで）"
    }
    USERS {
        bigint id PK
        varchar username UK "ユーザー名（小文字で保存、30文字まで）"
        varchar password_hash "パスワードのハッシュ（BCrypt）"
    }
    COLUMN {
        bigint id PK
        varchar name "列名"
        int sort_order "左からの順番"
        varchar sort_key "並び替え条件（priority、due。フリーはNULL）"
    }
    CARD {
        bigint id PK
        bigint column_id FK "所属する列"
        varchar title "タスク名（200文字まで）"
        boolean is_done "完了チェック"
        int sort_order "列内の順番"
        date due_date "期限日（なしはNULL）"
        varchar label "色のないラベル（色分け前のもの。なしはNULL）"
        varchar label_color FK "ラベルの色（なしはNULL）"
        varchar description "説明文（200文字まで、なしはNULL）"
        int priority "優先度（1=低、2=中、3=高。初期値2）"
    }
```

### テーブル定義の管理
テーブル定義は [src/main/resources/db/migration](../src/main/resources/db/migration) の SQL で管理し、アプリの起動時に Flyway が未適用の分を順に適用する。ER図の「FK」には、DB の外部キー制約を付けている（`card.column_id`、`card.label_color`）。`priority` は 1〜3 に限る CHECK 制約を付け、`card (column_id, sort_order)` に索引を作る。

テーブルのカラムの追加・削除・名前の変更は、次のように行う。

1. 適用済みの SQL は書き換えず、新しいファイルを追加する（例: `V4__rename_card_title.sql`。`V` の後は連番、`__` の後は内容）
2. 変更の SQL を書く（例: `ALTER TABLE card RENAME COLUMN title TO name;`、`ALTER TABLE card DROP COLUMN label;`）
3. 対応する Java のクラス（`Card.java` など）も同じ内容に直す。合っていないと起動時にエラーになる

カラムを削除すると、そのカラムのデータは元に戻せない。

関連: [技術構成](non-functional-requirements.md#52-技術構成)／[画面構成](screens.md)
