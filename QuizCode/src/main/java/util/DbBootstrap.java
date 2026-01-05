// ファイル名: /src/util/DbBootstrap.java
package util;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * DbBootstrap
 * ------------------------------------------------------------
 * 目的:
 *  - アプリ起動時に「必要なテーブルが存在しなければ作成」するための初期化クラス。
 *
 * 方針（安全・シンプル）:
 *  - CREATE TABLE IF NOT EXISTS を使い、既に存在する場合は何もしない。
 *  - 外部キー（FK）の依存関係があるため、作成順は「親 → 子」を守る。
 *  - 途中で失敗したらロールバックして、DBを中途半端な状態で残さない。
 *
 * 前提:
 *  - DbUtil.getConnection() がDB接続を返す（例: H2 / MySQL 等）。
 *  - DDLと初期データ投入を同一トランザクションで扱えるDBを想定。
 */
public class DbBootstrap {

	/**
	 * 初期化の入口。
	 * - テーブル作成（存在しなければ）
	 * - 初期データ投入（必要なら）
	 *
	 * 例: アプリ起動時に一度だけ呼ぶ想定。
	 */
	public static void init() {
		// try-with-resources により、最後に Connection は必ず close される
		try (Connection con = DbUtil.getConnection()) {

			// DDL（CREATE TABLE）や seed（初期投入）をまとめて安全に行いたいのでトランザクション化
			con.setAutoCommit(false);

			// Statement は「SQL文字列をそのまま投げる」用途
			// DDL作成のようにパラメータ不要なら Statement が簡単
			try (Statement st = con.createStatement()) {

				/* =========================================================
				 * 1) テーブル作成
				 * ---------------------------------------------------------
				 * FK制約があるので、必ず「親→子」の順で実行する。
				 * 例: CATEGORIES が親、SNIPPET_GROUPS が子、CODE_SNIPPETS が孫
				 * ========================================================= */

				// カテゴリ（親）
				st.executeUpdate(sqlCreateCategories());

				// グループ（カテゴリに属する / FKあり）
				st.executeUpdate(sqlCreateSnippetGroups());

				// スニペット（グループに属する / FKあり）
				st.executeUpdate(sqlCreateCodeSnippets());

				// クイズ系（QUESTIONS が親、CHOICES が子）
				st.executeUpdate(sqlCreateQuestions());
				st.executeUpdate(sqlCreateChoices());

				// コードブロック（グループに属する / FKあり）
				st.executeUpdate(sqlCreateCodeBlocks());

				/* =========================================================
				 * 2) 初期データ投入（必要なら）
				 * ---------------------------------------------------------
				 * テーブルが空だと困るもの（例: 「未分類」カテゴリ）を用意。
				 * ========================================================= */
				seedCategories(con);

				// ここまで全部成功したら確定
				con.commit();

			} catch (SQLException e) {
				// 途中で失敗したら、作成途中の変更を取り消す（安全）
				con.rollback();
				throw e;

			} finally {
				// 呼び出し元に影響を残さないように autoCommit を元に戻す
				con.setAutoCommit(true);
			}

		} catch (SQLException e) {
			// 呼び出し側は SQLException を直接扱わずに済むよう RuntimeException で包む
			throw new RuntimeException("DB bootstrap failed", e);
		}
	}

	// ---------------------------
	// DDL（テーブル作成SQL）
	// ---------------------------

	/**
	 * CATEGORIES テーブル作成SQL
	 *
	 * 役割:
	 *  - スニペットを分類するカテゴリ。
	 *
	 * 主な列:
	 *  - ID: 主キー（自動採番）
	 *  - TITLE: 表示名（必須）
	 *  - SORT_ORDER: 並び順（UIでの表示順に使う）
	 *  - DELETED: 論理削除（TRUEなら非表示扱い）
	 *  - CREATED_AT / UPDATED_AT: 監査用の作成・更新時刻
	 *
	 * 注意:
	 *  - UPDATED_AT の自動更新（UPDATE時に勝手に更新）はDBによっては別途トリガ等が必要。
	 *    ここでは「デフォルト値だけ設定」している。
	 */
	private static String sqlCreateCategories() {
		return """
				CREATE TABLE IF NOT EXISTS CATEGORIES (
				  ID INT AUTO_INCREMENT PRIMARY KEY,
				  TITLE VARCHAR(255) NOT NULL,
				  SORT_ORDER INT NOT NULL DEFAULT 0,
				  DELETED BOOLEAN NOT NULL DEFAULT FALSE,
				  CREATED_AT TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
				  UPDATED_AT TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
				)
				""";
	}

	/**
	 * SNIPPET_GROUPS テーブル作成SQL
	 *
	 * 役割:
	 *  - カテゴリの配下にある「グループ」（カテゴリ→グループ→スニペット の中間）
	 *
	 * 主な列:
	 *  - CATEGORY_ID: 親カテゴリのID（FK）
	 *  - DELETED: 論理削除（グループごと非表示にする）
	 *  - OLD_CATEGORY_ID: 以前のカテゴリIDを残す用途（移動機能などのための退避先）
	 *
	 * FK:
	 *  - CATEGORY_ID → CATEGORIES(ID)
	 */
	private static String sqlCreateSnippetGroups() {
		return """
				CREATE TABLE IF NOT EXISTS SNIPPET_GROUPS (
				  ID INT AUTO_INCREMENT PRIMARY KEY,
				  TITLE VARCHAR(255) NOT NULL,
				  CATEGORY_ID INT NOT NULL,
				  DELETED BOOLEAN NOT NULL DEFAULT FALSE,
				  OLD_CATEGORY_ID INT NULL,
				  CREATED_AT TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
				  UPDATED_AT TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
				  CONSTRAINT FK_SNIPPET_GROUPS_CATEGORY
				    FOREIGN KEY (CATEGORY_ID) REFERENCES CATEGORIES(ID)
				)
				""";
	}

	/**
	 * CODE_SNIPPETS テーブル作成SQL
	 *
	 * 役割:
	 *  - 実際のコードスニペット本体を保存する。
	 *
	 * 主な列:
	 *  - GROUP_ID: 所属グループID（FK）
	 *  - TITLE: タイトル（空でも登録できる設計のため DEFAULT ''）
	 *  - CODE: コード本文（長文想定のため CLOB）
	 *  - DELETED: 論理削除
	 *  - SORT_ORDER: 同一グループ内の並び順
	 *
	 * 注意:
	 *  - DBによっては CLOB に DEFAULT を付けられないことがある。
	 *    （H2は可能でも、他DBだと不可のケースあり）
	 */
	private static String sqlCreateCodeSnippets() {
		return """
				CREATE TABLE IF NOT EXISTS CODE_SNIPPETS (
				  ID INT AUTO_INCREMENT PRIMARY KEY,
				  GROUP_ID INT NOT NULL,
				  TITLE VARCHAR(255) NOT NULL DEFAULT '',
				  CODE CLOB NOT NULL DEFAULT '',
				  DELETED BOOLEAN NOT NULL DEFAULT FALSE,
				  SORT_ORDER INT NOT NULL DEFAULT 1,
				  CREATED_AT TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
				  UPDATED_AT TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
				  CONSTRAINT FK_CODE_SNIPPETS_GROUP
				    FOREIGN KEY (GROUP_ID) REFERENCES SNIPPET_GROUPS(ID)
				)
				""";
	}

	/**
	 * QUESTIONS テーブル作成SQL
	 *
	 * 役割:
	 *  - クイズの「問題文」を保持する。
	 *
	 * 主な列:
	 *  - LEVEL: 難易度やカテゴリ（例: "easy", "normal", "hard" など）
	 *  - QUESTION_TEXT: 問題本文（長文可）
	 *
	 * 注意:
	 *  - ここはスニペット系と直接FKで繋いでいない独立ドメイン。
	 */
	private static String sqlCreateQuestions() {
		return """
				CREATE TABLE IF NOT EXISTS QUESTIONS (
				  ID INT AUTO_INCREMENT PRIMARY KEY,
				  LEVEL VARCHAR(50) NOT NULL,
				  QUESTION_TEXT CLOB NOT NULL
				)
				""";
	}

	/**
	 * CHOICES テーブル作成SQL
	 *
	 * 役割:
	 *  - 1つの問題（QUESTION）に紐づく選択肢を保持する。
	 *
	 * 主な列:
	 *  - QUESTION_ID: 親問題ID（FK）
	 *  - CHOICE_TEXT: 選択肢本文
	 *  - IS_CORRECT: 正解フラグ
	 *
	 * FK:
	 *  - QUESTION_ID → QUESTIONS(ID)
	 */
	private static String sqlCreateChoices() {
		return """
				CREATE TABLE IF NOT EXISTS CHOICES (
				  ID INT AUTO_INCREMENT PRIMARY KEY,
				  QUESTION_ID INT NOT NULL,
				  CHOICE_TEXT CLOB NOT NULL,
				  IS_CORRECT BOOLEAN NOT NULL DEFAULT FALSE,
				  CONSTRAINT FK_CHOICES_QUESTION
				    FOREIGN KEY (QUESTION_ID) REFERENCES QUESTIONS(ID)
				)
				""";
	}

	/**
	 * CODE_BLOCKS テーブル作成SQL
	 *
	 * 役割:
	 *  - グループに紐づく「コードブロック」を保存するテーブル。
	 *    （用途例: 1グループに対して複数のコード例・テンプレ等を保存）
	 *
	 * 主な列:
	 *  - GROUP_ID: 所属グループID（FK）
	 *  - TITLE/CODE: 表示用タイトルと本文
	 *
	 * FK:
	 *  - GROUP_ID → SNIPPET_GROUPS(ID)
	 */
	private static String sqlCreateCodeBlocks() {
		return """
				CREATE TABLE IF NOT EXISTS CODE_BLOCKS (
				  ID INT AUTO_INCREMENT PRIMARY KEY,
				  GROUP_ID INT NOT NULL,
				  TITLE VARCHAR(255) NOT NULL DEFAULT '',
				  CODE CLOB NOT NULL DEFAULT '',
				  CONSTRAINT FK_CODE_BLOCKS_GROUP
				    FOREIGN KEY (GROUP_ID) REFERENCES SNIPPET_GROUPS(ID)
				)
				""";
	}

	// ---------------------------
	// Seed（初期データ）
	// ---------------------------

	/**
	 * 初期カテゴリ投入。
	 *
	 * 目的:
	 *  - 最低1つカテゴリがある状態（例: 「未分類」）を保証しておくと、
	 *    UIや登録処理がシンプルになる。
	 *
	 * 実装:
	 *  - MERGE を使い「同じTITLEが既にあれば何もしない / なければ挿入」。
	 *  - KEY(TITLE) を使うため、TITLEが一意である前提（または疑似一意として運用）。
	 *
	 * 注意:
	 *  - DBによって MERGE 構文が異なる（H2はこの形式が使える）。
	 *    他DBへ移植する場合は INSERT ... ON DUPLICATE KEY / UPSERT 等に差し替えが必要。
	 */
	private static void seedCategories(Connection con) throws SQLException {
		// 「未分類」を固定で用意（無ければ挿入）
		String sql = """
				MERGE INTO CATEGORIES (TITLE, SORT_ORDER, DELETED)
				KEY (TITLE)
				VALUES ('未分類', 0, FALSE)
				""";

		// PreparedStatement は「パラメータ付きSQL」だけでなく、
		// 将来パラメータ化しやすい / DBがプリコンパイルしてくれる等の利点があるためここでも利用
		try (PreparedStatement ps = con.prepareStatement(sql)) {
			ps.executeUpdate();
		}
	}
}
