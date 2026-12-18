# データ設計

[← 目次へ戻る](../README.md)

## 4.3 データの流れ
```mermaid
flowchart LR
    User([利用者]) -->|操作| UI[画面]
    UI -->|イベント| JS[script.js]
    JS -->|再表示| UI
    JS -->|API呼び出し fetch| API[Spring Boot]
    API -->|SQLで保存・読み込み| DB[(RDB: H2)]
```

## 4.4 ER図
RDBのテーブル構造。1つの列は0枚以上のカードを持つ。COLUMN はSQLの予約語のため、実際のテーブル名は board_column とする。

```mermaid
erDiagram
    COLUMN ||--o{ CARD : "持つ"
    LABEL_COLOR |o--o{ CARD : "色を付ける"
    LABEL_COLOR {
        varchar color PK "blue、green、purple、pink、sky"
        varchar name "ラベル名（20文字まで）"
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

関連: [技術構成](non-functional-requirements.md#52-技術構成)／[画面構成](screens.md)
