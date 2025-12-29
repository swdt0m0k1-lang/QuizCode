# QuizCode プロジェクト 構成確認ドキュメント

このドキュメントは、テーブル・モデル・DAO・画面（JSP/Servlet）の対応関係を整理し、
**構造把握と保守を容易にするための確認用資料**です。

更新日: 2025-12-28

---

## 1. テーブル ⇔ モデル ⇔ DAO 対応表

| テーブル名          | モデル          | DAO             | 主な役割・備考         |
| -------------- | ------------ | --------------- | --------------- |
| SNIPPET_GROUPS | SnippetGroup | SnippetGroupDAO | スニペットのグループ管理    |
| CODE_SNIPPETS  | CodeSnippet  | CodeSnippetDAO  | ユーザー登録用コードスニペット |
| CODE_BLOCKS    | CodeBlock    | CodeBlockDAO    | 教材・参考用コードブロック   |
| QUESTIONS      | Question     | QuestionDAO     | クイズ問題本体         |
| CHOICES        | Choice       | ChoiceDAO       | 問題の選択肢（正誤含む）    |

---

## 2. テーブル概要

### SNIPPET_GROUPS

* ID
* TITLE
* CREATED_AT
* DELETED

### CODE_SNIPPETS

* ID
* GROUP_ID（SNIPPET_GROUPS.ID）
* TITLE
* CODE
* DELETED
* CREATED_AT
* UPDATED_AT

### CODE_BLOCKS（参考データ）

* ID
* GROUP_ID
* TITLE
* CODE

### QUESTIONS

* ID
* LEVEL
* QUESTION_TEXT

### CHOICES

* ID
* QUESTION_ID（QUESTIONS.ID）
* CHOICE_TEXT
* IS_CORRECT

---

## 3. JSP / Servlet 一覧

| ファイル              | 種別      | 役割        |
| ----------------- | ------- | --------- |
| login.jsp         | JSP     | ログインフォーム  |
| LoginServlet.java | Servlet | ログイン処理    |
| codeForm.jsp      | JSP     | スニペット登録画面 |
| codeView.jsp      | JSP     | スニペット表示画面 |

---

## 4. 初回起動・初期化処理

### AppInitListener（ServletContextListener）

* テーブル作成チェック
* 初期サンプルデータ投入

  * SNIPPET_GROUPS
  * CODE_SNIPPETS
  * QUESTIONS / CHOICES

※ DB初期化処理は **ここに集約する方針**

---

## 5. 共通ユーティリティ

| クラス名           | 用途            |
| -------------- | ------------- |
| DbUtil         | DB接続管理        |
| HtmlEscapeUtil | JSP表示用エスケープ処理 |

---

## 6. 補足メモ

* CODE_BLOCKS は教材・参照用。編集対象は CODE_SNIPPETS
* テーブル追加・変更時は必ずこの.mdを更新する
* DAO追加時も対応関係を追記する

---


