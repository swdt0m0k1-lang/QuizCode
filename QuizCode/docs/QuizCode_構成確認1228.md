# QuizCode プロジェクト 構成確認ドキュメント

このドキュメントは、テーブル・モデル・DAO・画面（JSP / Servlet）の対応関係を整理し、  
**構造把握・保守・拡張を容易にするための確認用資料**です。

更新日: 2025-12-29

---

## 1. テーブル ⇔ モデル ⇔ DAO 対応表

| テーブル名          | モデル          | DAO             | 主な役割・備考 |
|-------------------|---------------|----------------|--------------|
| SNIPPET_GROUPS    | SnippetGroup  | SnippetGroupDAO | スニペットのグループ管理（階層表示の核） |
| CODE_SNIPPETS     | CodeSnippet   | CodeSnippetDAO  | ユーザー登録用コードスニペット（編集対象） |
| CODE_BLOCKS       | CodeBlock     | CodeBlockDAO    | 教材・参考用コードブロック（参照専用） |
| QUESTIONS         | Question      | QuestionDAO     | クイズ問題本体 |
| CHOICES           | Choice        | ChoiceDAO       | 問題の選択肢（正誤判定含む） |

---

## 2. テーブル概要

### SNIPPET_GROUPS
- ID  
- TITLE  
- CREATED_AT  
- DELETED  

### CODE_SNIPPETS
- ID  
- GROUP_ID（SNIPPET_GROUPS.ID）  
- TITLE  
- CODE  
- DELETED  
- CREATED_AT  
- UPDATED_AT  

### CODE_BLOCKS（教材・参照用）
- ID  
- GROUP_ID  
- TITLE  
- CODE  

### QUESTIONS
- ID  
- LEVEL  
- QUESTION_TEXT  

### CHOICES
- ID  
- QUESTION_ID（QUESTIONS.ID）  
- CHOICE_TEXT  
- IS_CORRECT  

---

## 3. JSP / Servlet 一覧

### JSP

| ファイル名 | 役割 |
|----------|-----|
| login.jsp | ログインフォーム |
| codeForm.jsp | スニペット登録・編集画面 |
| codeView.jsp | スニペット表示・階層閲覧画面 |

### Servlet

| クラス名 | 役割 |
|--------|-----|
| LoginServlet | ログイン処理 |
| CodeFormServlet | 登録フォーム表示 |
| CodeFormRegisterServlet | フォーム登録処理 |
| CodeRegisterServlet | スニペット保存処理 |
| CodeViewServlet | スニペット一覧・階層表示 |
| SnippetDeleteServlet | スニペット論理削除 |
| SnippetRestoreServlet | スニペット復元 |
| SnippetGroupDeleteServlet | グループ論理削除 |

---

## 4. 初回起動・初期化処理

### AppInitListener（ServletContextListener）

- テーブル存在チェック
- 初期サンプルデータ投入
  - SNIPPET_GROUPS
  - CODE_SNIPPETS
  - QUESTIONS
  - CHOICES

※ DB初期化処理は **本クラスに集約する方針**

---

## 5. 共通ユーティリティ

| クラス名 | 用途 |
|--------|-----|
| DbUtil | DB接続管理 |
| HtmlEscapeUtil | JSP表示用HTMLエスケープ処理 |

---

## 6. フロントエンド補足

- CSS  
  - layout-all.css  
    - 全体レイアウト  
    - カラムリサイザー  

- JavaScript  
  - snippet-manager.js  
    - カラム追加 / 削除  
    - リサイズ制御  
    - スニペット表示切替  
    - 削除 / 復元操作  

---

## 7. 補足メモ・運用ルール

- CODE_BLOCKS は教材・参照専用  
  → 編集対象は CODE_SNIPPETS のみ  
- 階層表示の中心は SnippetGroup  
- テーブル・DAO・Servlet を追加／変更した場合は  
  **必ず本 `.md` を更新すること**
- Markdown生成・階層表示ロジックは  
  DAO → Servlet → JSP の責務分離を維持する

---
