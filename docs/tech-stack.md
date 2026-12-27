# 技術スタック（講師の構成との比較）

[← 目次へ戻る](../README.md)

講師の技術スタックと同じ形式でまとめた、このプロジェクトの技術スタック。バージョンは 2026-12-25 時点（`build.gradle`、`frontend/package.json`、`compose.yaml` が正）。ライブラリを含む詳細は[技術構成](non-functional-requirements.md#52-技術構成)を参照。

## 技術スタック

### 1. フロントエンド
| 項目 | 技術 | バージョン |
| --- | --- | --- |
| フレームワーク | React | 19.3.x |
| 言語 | JavaScript | - |
| ビルドツール | Vite | 8.4.x |
| ドラッグ&ドロップ | ブラウザ標準（HTML5 Drag and Drop） | - |
| スタイリング | CSS（`style.css`） | - |
| パッケージ管理 | npm | 11.21.x |

### 2. バックエンド
| 項目 | 技術 | バージョン |
| --- | --- | --- |
| 言語 | Java | 25 |
| フレームワーク | Spring Boot | 4.2.0 |
| ビルドツール | Gradle | 9.9.4 |
| API形式 | REST API | - |

### 3. データベース
| 項目 | 技術 | バージョン |
| --- | --- | --- |
| RDBMS | PostgreSQL | 17 |

### 4. 開発ツール
| 項目 | 技術 | バージョン |
| --- | --- | --- |
| バージョン管理 | Git + GitHub | - |

## 講師の構成との差分
| 項目 | 講師 | このプロジェクト | 差 |
| --- | --- | --- | --- |
| フロントの言語 | TypeScript 5.9.x | JavaScript | 違う |
| React | 19.2.x | 19.3.x | マイナー版が新しい |
| Vite | 7.3.x | 8.4.x | メジャー版が新しい |
| ドラッグ&ドロップ | dnd-kit | ブラウザ標準 | 違う |
| スタイリング | Tailwind CSS 4.2.x | CSS | 違う |
| npm | 10.9.x | 11.21.x | メジャー版が新しい |
| Java | 25 | 25 | 同じ |
| Spring Boot | 4.0.3 | 4.2.0 | マイナー版が新しい |
| Gradle | 9.3.1 | 9.9.4 | マイナー版が新しい |
| API形式 | REST API | REST API | 同じ |
| RDBMS | PostgreSQL 17 | PostgreSQL 17 | 同じ |
| バージョン管理 | Git + GitHub | Git + GitHub | 同じ |

## このプロジェクトだけにあるもの
| 項目 | 技術 | バージョン |
| --- | --- | --- |
| DBの起動 | Docker（`postgres:17`、`compose.yaml`） | - |
| DBマイグレーション | Flyway | 12.11.0 |
| DBアクセス | Spring Data JPA（Hibernate） | 7.4.15 |
| テスト | JUnit 6 + Testcontainers | Spring Boot 管理 |
| 入力の検証 | Bean Validation | Spring Boot 管理 |
| Java の静的解析 | SpotBugs | 4.10.5 |
| フロントのテスト | Vitest + Testing Library | 5.1.x |
| CI | GitHub Actions | - |
| フロントの静的解析 | ESLint | 9.39.x |
