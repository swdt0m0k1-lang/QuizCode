// ファイル名: /src/util/InitialDataSeeder.java
package util;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;

/**
 * InitialDataSeeder
 * ------------------------------------------------------------
 * 役割:
 *  - アプリ起動時に「初期データ（サンプルデータ）」を投入するクラス。
 *  - すでに投入済みなら二重投入を避けてスキップする。
 *
 * 特徴（安全・シンプル寄り）:
 *  - APP_META というメタテーブルで「投入済みフラグ」を管理する。
 *  - SEED_KEY を変えると「別バージョンの初期データ」として再投入できる。
 *  - 途中で失敗したらロールバックして、DBを中途半端に汚さない。
 *
 * 注意:
 *  - 例外はログに出して握りつぶす（起動を止めない）方針になっている。
 *    ※「seedに失敗したらアプリも落としたい」ならここは方針変更ポイント。
 */
public class InitialDataSeeder {

	/**
	 * 初期データ投入のバージョンキー。
	 * - これが APP_META に記録されている場合、seed済みと判定する。
	 * - ここを "INITIAL_DATA_V2" などに変えると再投入が走る。
	 */
	private static final String SEED_KEY = "INITIAL_DATA_V1";

	/**
	 * 初期データが未投入の場合のみ投入する。
	 *
	 * 流れ:
	 *  1) トランザクション開始
	 *  2) APP_META テーブル（メタ管理）を用意
	 *  3) 既にseed済みならスキップ
	 *  4) サンプルデータを投入（カテゴリ→グループ→スニペット等）
	 *  5) seed済みフラグを記録して commit
	 */
	public static void seedIfNeeded() {
		try (Connection con = DbUtil.getConnection()) {

			// まとめて投入するのでトランザクション化
			con.setAutoCommit(false);

			try {
				// メタテーブル（無ければ作成）
				ensureMetaTable(con);

				// すでに投入済みなら何もしない
				if (isSeeded(con)) {
					System.out.println("[seed] initial data already seeded -> skip");

					// ここは「何も変更していない」ので commit でも良いが、
					// 安全のため rollback で確実に無変更に戻している。
					con.rollback();
					return;
				}

				// 起動時刻（この値で CREATED_AT / UPDATED_AT を揃える）
				// → サンプルデータの作成・更新時刻がバラけず見やすい
				Timestamp now = new Timestamp(System.currentTimeMillis());

				/* =========================================================
				 * --- CATEGORIES ---
				 * ---------------------------------------------------------
				 * insertCategory は「title が既にあれば既存IDを返す」ので
				 * 何度実行しても重複しにくい（upsert風）。
				 * ========================================================= */
				int catUncategorizedId = insertCategory(con, "未分類", 0, false, now);
				int catJavaId = insertCategory(con, "Java", 10, false, now);
				int catPythonId = insertCategory(con, "Python", 20, false, now);

				/* =========================================================
				 * --- SNIPPET_GROUPS ---
				 * ---------------------------------------------------------
				 * グループも「同名 + category が同じなら既存IDを返す」ので
				 * 重複投入を避けやすい。
				 * ========================================================= */
				int groupId = insertSnippetGroup(
						con,
						"サンプルコードグループ",
						catUncategorizedId,
						false,
						now);

				/* =========================================================
				 * --- CODE_SNIPPETS ---
				 * ---------------------------------------------------------
				 * スニペットは「同一グループ内で同名があればスキップ」。
				 * （同名を許したい場合は判定条件の見直しが必要）
				 * ========================================================= */
				insertCodeSnippet(con, groupId, "HelloWorld",
						"public class HelloWorld {\n" +
								"    public static void main(String[] args) {\n" +
								"        System.out.println(\"Hello World\");\n" +
								"    }\n" +
								"}",
						false, now, 1);

				insertCodeSnippet(con, groupId, "ログインフォーム",
						"<form action=\"login\" method=\"post\">\n\n" +
								"  <input type=\"text\" name=\"username\">\n\n" +
								"  <input type=\"password\" name=\"password\">\n\n" +
								"</form>",
						false, now, 2);

				insertCodeSnippet(con, groupId, "LoginServlet.java",
						"@WebServlet(\"/login\")\n" +
								"public class LoginServlet extends HttpServlet {\n" +
								"    @Override\n" +
								"    protected void doPost(HttpServletRequest request, HttpServletResponse response)\n"
								+
								"        throws ServletException, IOException {\n" +
								"        String username = request.getParameter(\"username\");\n" +
								"        String password = request.getParameter(\"password\");\n" +
								"        if (\"user\".equals(username) && \"pass\".equals(password)) {\n" +
								"            HttpSession session = request.getSession();\n" +
								"            session.setAttribute(\"loginUser\", username);\n" +
								"            response.sendRedirect(\"codeForm\");\n" +
								"        } else {\n" +
								"            request.setAttribute(\"error\", \"ユーザー名またはパスワードが違います\");\n" +
								"            request.getRequestDispatcher(\"login.jsp\").forward(request, response);\n"
								+
								"        }\n" +
								"    }\n" +
								"}",
						false, now, 3);

				/* =========================================================
				 * --- QUESTIONS ---
				 * ---------------------------------------------------------
				 * クイズ問題を投入して、選択肢とコードブロックも紐づける。
				 * ========================================================= */
				int q1 = insertQuestion(con, "レベル1-①",
						"<form action=\"login\" method=\"post\">\n\n" +
								"この form に対応する Servlet の URL はどれ？",
						now);

				/* --- CHOICES（選択肢） --- */
				insertChoice(con, q1, "/LoginServlet", false);
				insertChoice(con, q1, "/login", true);
				insertChoice(con, q1, "/postLogin", false);

				/* --- CODE_BLOCKS（問題の参照コードなど） --- */
				insertCodeBlock(con, groupId, "ログインフォーム",
						"<form action=\"login\" method=\"post\">\n" +
								"  <input type=\"text\" name=\"username\">\n" +
								"  <input type=\"password\" name=\"password\">\n" +
								"</form>");

				insertCodeBlock(con, groupId, "LoginServlet.java",
						"@WebServlet(\"/login\")\n" +
								"public class LoginServlet extends HttpServlet {\n" +
								"    @Override\n" +
								"    protected void doPost(HttpServletRequest request, HttpServletResponse response)\n"
								+
								"        throws ServletException, IOException {\n" +
								"        String username = request.getParameter(\"username\");\n" +
								"        String password = request.getParameter(\"password\");\n" +
								"        if (\"user\".equals(username) && \"pass\".equals(password)) {\n" +
								"            HttpSession session = request.getSession();\n" +
								"            session.setAttribute(\"loginUser\", username);\n" +
								"            response.sendRedirect(\"codeView.jsp\");\n" +
								"        } else {\n" +
								"            request.setAttribute(\"error\", \"ユーザー名またはパスワードが違います\");\n" +
								"            request.getRequestDispatcher(\"login.jsp\").forward(request, response);\n"
								+
								"        }\n" +
								"    }\n" +
								"}");

				// 投入済みフラグを書き込む（次回起動時はスキップ）
				markSeeded(con);

				// すべて成功したら確定
				con.commit();
				System.out.println("[seed] initial data seeded OK");

			} catch (SQLException e) {
				// 途中で失敗したら全部取り消す
				con.rollback();
				throw e;

			} finally {
				// 念のため autocommit を戻す
				con.setAutoCommit(true);
			}

		} catch (Exception e) {
			// ここで例外を握るため、seed失敗してもアプリが落ちにくい
			e.printStackTrace();
			System.err.println("[seed] initial data failed");
		}
	}

	// ==================================================
	// Meta（seed済み管理）
	// ==================================================

	/**
	 * APP_META テーブルを用意する（無ければ作成）。
	 *
	 * 役割:
	 *  - アプリ内のメタ情報を保存するためのテーブル。
	 *  - ここでは「初期データ投入済みか？」を保存する用途に使っている。
	 */
	private static void ensureMetaTable(Connection con) throws SQLException {
		try (Statement st = con.createStatement()) {
			st.executeUpdate("""
					    CREATE TABLE IF NOT EXISTS APP_META (
					      META_KEY VARCHAR(100) PRIMARY KEY,
					      META_VALUE VARCHAR(255) NOT NULL,
					      UPDATED_AT TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
					    )
					""");
		}
	}

	/**
	 * すでに初期データが投入済みか判定する。
	 *
	 * 判定方法:
	 *  - APP_META に SEED_KEY が存在するかどうか。
	 */
	private static boolean isSeeded(Connection con) throws SQLException {
		try (PreparedStatement ps = con.prepareStatement(
				"SELECT 1 FROM APP_META WHERE META_KEY = ?")) {
			ps.setString(1, SEED_KEY);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next();
			}
		}
	}

	/**
	 * 初期データを投入済みとして記録する。
	 *
	 * 実装:
	 *  - MERGE（upsert）で、存在すれば更新・無ければ挿入。
	 *  - H2想定の構文。
	 */
	private static void markSeeded(Connection con) throws SQLException {
		try (PreparedStatement ps = con.prepareStatement("""
				    MERGE INTO APP_META (META_KEY, META_VALUE)
				    KEY (META_KEY)
				    VALUES (?, 'true')
				""")) {
			ps.setString(1, SEED_KEY);
			ps.executeUpdate();
		}
	}

	// ==================================================
	// Inserts（upsertっぽい安全版）
	// ==================================================

	/**
	 * カテゴリを挿入する（同名があれば既存IDを返す）。
	 *
	 * @return 挿入または既存のカテゴリID
	 */
	private static int insertCategory(Connection con, String title, int sortOrder, boolean deleted, Timestamp now)
			throws SQLException {

		// 先に「同名が存在するか」を確認して、存在するならそのIDを使う
		try (PreparedStatement ps = con.prepareStatement(
				"SELECT ID FROM CATEGORIES WHERE TITLE = ?")) {
			ps.setString(1, title);
			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next())
					return rs.getInt(1);
			}
		}

		// 無ければ挿入して生成IDを返す
		try (PreparedStatement ps = con.prepareStatement("""
				    INSERT INTO CATEGORIES (TITLE, SORT_ORDER, DELETED, CREATED_AT, UPDATED_AT)
				    VALUES (?, ?, ?, ?, ?)
				""", Statement.RETURN_GENERATED_KEYS)) {

			ps.setString(1, title);
			ps.setInt(2, sortOrder);
			ps.setBoolean(3, deleted);
			ps.setTimestamp(4, now);
			ps.setTimestamp(5, now);
			ps.executeUpdate();

			try (ResultSet keys = ps.getGeneratedKeys()) {
				keys.next();
				return keys.getInt(1);
			}
		}
	}

	/**
	 * スニペットグループを挿入する（同名 + 同カテゴリがあれば既存IDを返す）。
	 *
	 * @return 挿入または既存のグループID
	 */
	private static int insertSnippetGroup(Connection con, String title, int categoryId, boolean deleted, Timestamp now)
			throws SQLException {

		// 同名 + 同カテゴリ の既存があればそれを使う
		try (PreparedStatement ps = con.prepareStatement(
				"SELECT ID FROM SNIPPET_GROUPS WHERE TITLE = ? AND CATEGORY_ID = ?")) {
			ps.setString(1, title);
			ps.setInt(2, categoryId);
			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next())
					return rs.getInt(1);
			}
		}

		// 無ければ挿入して生成IDを返す
		try (PreparedStatement ps = con.prepareStatement("""
				    INSERT INTO SNIPPET_GROUPS (TITLE, CATEGORY_ID, DELETED, CREATED_AT, UPDATED_AT)
				    VALUES (?, ?, ?, ?, ?)
				""", Statement.RETURN_GENERATED_KEYS)) {
			ps.setString(1, title);
			ps.setInt(2, categoryId);
			ps.setBoolean(3, deleted);
			ps.setTimestamp(4, now);
			ps.setTimestamp(5, now);
			ps.executeUpdate();

			try (ResultSet keys = ps.getGeneratedKeys()) {
				keys.next();
				return keys.getInt(1);
			}
		}
	}

	/**
	 * コードスニペットを挿入する（同一グループ内で同名があればスキップ）。
	 *
	 * 方針:
	 *  - 初期データは「何度起動しても増え続けない」ことが大事なので、
	 *    重複条件を設けている。
	 */
	private static void insertCodeSnippet(Connection con, int groupId, String title, String code,
			boolean deleted, Timestamp now, int sortOrder)
			throws SQLException {

		// 同一グループ内で同名があれば挿入しない
		try (PreparedStatement ps = con.prepareStatement(
				"SELECT 1 FROM CODE_SNIPPETS WHERE GROUP_ID = ? AND TITLE = ?")) {
			ps.setInt(1, groupId);
			ps.setString(2, title);
			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next())
					return;
			}
		}

		// 新規挿入
		try (PreparedStatement ps = con.prepareStatement("""
				    INSERT INTO CODE_SNIPPETS (GROUP_ID, TITLE, CODE, DELETED, CREATED_AT, UPDATED_AT, SORT_ORDER)
				    VALUES (?, ?, ?, ?, ?, ?, ?)
				""")) {
			ps.setInt(1, groupId);
			ps.setString(2, title);
			ps.setString(3, code);
			ps.setBoolean(4, deleted);
			ps.setTimestamp(5, now);
			ps.setTimestamp(6, now);
			ps.setInt(7, sortOrder);
			ps.executeUpdate();
		}
	}

	/**
	 * 問題を挿入する（同レベル + 同文があれば既存IDを返す）。
	 *
	 * @return 挿入または既存の questionId
	 */
	private static int insertQuestion(Connection con, String level, String questionText, Timestamp now)
			throws SQLException {

		// 同レベル＆同文があれば既存を使う
		try (PreparedStatement ps = con.prepareStatement(
				"SELECT ID FROM QUESTIONS WHERE LEVEL = ? AND QUESTION_TEXT = ?")) {
			ps.setString(1, level);
			ps.setString(2, questionText);
			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next())
					return rs.getInt(1);
			}
		}

		// 無ければ挿入して生成IDを返す
		try (PreparedStatement ps = con.prepareStatement("""
				    INSERT INTO QUESTIONS (LEVEL, QUESTION_TEXT)
				    VALUES (?, ?)
				""", Statement.RETURN_GENERATED_KEYS)) {
			ps.setString(1, level);
			ps.setString(2, questionText);
			ps.executeUpdate();

			try (ResultSet keys = ps.getGeneratedKeys()) {
				keys.next();
				return keys.getInt(1);
			}
		}
	}

	/**
	 * 選択肢を挿入する（同じ choiceText があればスキップ）。
	 */
	private static void insertChoice(Connection con, int questionId, String choiceText, boolean isCorrect)
			throws SQLException {

		// 同一問題内で同じ文言があれば挿入しない
		try (PreparedStatement ps = con.prepareStatement(
				"SELECT 1 FROM CHOICES WHERE QUESTION_ID = ? AND CHOICE_TEXT = ?")) {
			ps.setInt(1, questionId);
			ps.setString(2, choiceText);
			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next())
					return;
			}
		}

		// 新規挿入
		try (PreparedStatement ps = con.prepareStatement("""
				    INSERT INTO CHOICES (QUESTION_ID, CHOICE_TEXT, IS_CORRECT)
				    VALUES (?, ?, ?)
				""")) {
			ps.setInt(1, questionId);
			ps.setString(2, choiceText);
			ps.setBoolean(3, isCorrect);
			ps.executeUpdate();
		}
	}

	/**
	 * コードブロックを挿入する（同一グループ内で同名があればスキップ）。
	 */
	private static void insertCodeBlock(Connection con, int groupId, String title, String code)
			throws SQLException {

		// 同一グループ内で同名があれば挿入しない
		try (PreparedStatement ps = con.prepareStatement(
				"SELECT 1 FROM CODE_BLOCKS WHERE GROUP_ID = ? AND TITLE = ?")) {
			ps.setInt(1, groupId);
			ps.setString(2, title);
			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next())
					return;
			}
		}

		// 新規挿入
		try (PreparedStatement ps = con.prepareStatement("""
				    INSERT INTO CODE_BLOCKS (GROUP_ID, TITLE, CODE)
				    VALUES (?, ?, ?)
				""")) {
			ps.setInt(1, groupId);
			ps.setString(2, title);
			ps.setString(3, code);
			ps.executeUpdate();
		}
	}
}
