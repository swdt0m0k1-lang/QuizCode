package util;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * アプリ起動時にテーブルが無ければ作成する（安全・シンプル版）
 * - CREATE TABLE IF NOT EXISTS を使う
 * - FKの都合で作成順が重要（親→子）
 */
public class DbBootstrap {

	public static void init() {
		try (Connection con = DbUtil.getConnection()) {
			con.setAutoCommit(false);

			try (Statement st = con.createStatement()) {
				// 1) 親テーブルから順に
				st.executeUpdate(sqlCreateCategories());
				st.executeUpdate(sqlCreateSnippetGroups());
				st.executeUpdate(sqlCreateCodeSnippets());

				st.executeUpdate(sqlCreateQuestions());
				st.executeUpdate(sqlCreateChoices());

				st.executeUpdate(sqlCreateCodeBlocks());

				// 2) 初期データ（必要なら）
				seedCategories(con);

				con.commit();
			} catch (SQLException e) {
				con.rollback();
				throw e;
			} finally {
				con.setAutoCommit(true);
			}

		} catch (SQLException e) {
			throw new RuntimeException("DB bootstrap failed", e);
		}
	}

	// ---------------------------
	// DDL
	// ---------------------------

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

	private static String sqlCreateQuestions() {
		return """
				CREATE TABLE IF NOT EXISTS QUESTIONS (
				  ID INT AUTO_INCREMENT PRIMARY KEY,
				  LEVEL VARCHAR(50) NOT NULL,
				  QUESTION_TEXT CLOB NOT NULL
				)
				""";
	}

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

	private static void seedCategories(Connection con) throws SQLException {
		// 「未分類」を固定で用意（無ければ挿入）
		String sql = """
				MERGE INTO CATEGORIES (TITLE, SORT_ORDER, DELETED)
				KEY (TITLE)
				VALUES ('未分類', 0, FALSE)
				""";
		try (PreparedStatement ps = con.prepareStatement(sql)) {
			ps.executeUpdate();
		}
	}
}
