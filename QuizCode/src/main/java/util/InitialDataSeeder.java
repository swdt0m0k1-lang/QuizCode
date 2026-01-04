package util;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;

public class InitialDataSeeder {

	// ここを変えると「別バージョンの初期データ」として再投入できる
	private static final String SEED_KEY = "INITIAL_DATA_V1";

	public static void seedIfNeeded() {
		try (Connection con = DbUtil.getConnection()) {
			con.setAutoCommit(false);

			try {
				ensureMetaTable(con);

				if (isSeeded(con)) {
					System.out.println("[seed] initial data already seeded -> skip");
					con.rollback();
					return;
				}

				// 起動時刻（この値で CREATED_AT / UPDATED_AT を揃える）
				Timestamp now = new Timestamp(System.currentTimeMillis());

				// --- CATEGORIES ---
				int catUncategorizedId = insertCategory(con, "未分類", 0, false, now); // IDは返す（既存なら既存ID）
				int catJavaId = insertCategory(con, "Java", 10, false, now);
				int catPythonId = insertCategory(con, "Python", 20, false, now);

				// --- SNIPPET_GROUPS ---
				int groupId = insertSnippetGroup(con,
						"サンプルコードグループ",
						catUncategorizedId,
						false,
						now);

				// --- CODE_SNIPPETS ---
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

				// --- QUESTIONS ---
				int q1 = insertQuestion(con, "レベル1-①",
						"<form action=\"login\" method=\"post\">\n\n" +
								"この form に対応する Servlet の URL はどれ？",
						now);

				// --- CHOICES ---
				insertChoice(con, q1, "/LoginServlet", false);
				insertChoice(con, q1, "/login", true);
				insertChoice(con, q1, "/postLogin", false);

				// --- CODE_BLOCKS ---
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

				markSeeded(con);
				con.commit();
				System.out.println("[seed] initial data seeded OK");

			} catch (SQLException e) {
				con.rollback();
				throw e;
			} finally {
				con.setAutoCommit(true);
			}

		} catch (Exception e) {
			e.printStackTrace();
			System.err.println("[seed] initial data failed");
		}
	}

	// ==================================================
	// Meta
	// ==================================================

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

	private static boolean isSeeded(Connection con) throws SQLException {
		try (PreparedStatement ps = con.prepareStatement(
				"SELECT 1 FROM APP_META WHERE META_KEY = ?")) {
			ps.setString(1, SEED_KEY);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next();
			}
		}
	}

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
	// Inserts (upsertっぽく)
	// ==================================================

	private static int insertCategory(Connection con, String title, int sortOrder, boolean deleted, Timestamp now)
			throws SQLException {

		// タイトルで既存があればそれを使う（重複回避）
		try (PreparedStatement ps = con.prepareStatement(
				"SELECT ID FROM CATEGORIES WHERE TITLE = ?")) {
			ps.setString(1, title);
			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next())
					return rs.getInt(1);
			}
		}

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

	private static int insertSnippetGroup(Connection con, String title, int categoryId, boolean deleted, Timestamp now)
			throws SQLException {

		// サンプルは「同名があればそれを使う」運用が安全
		try (PreparedStatement ps = con.prepareStatement(
				"SELECT ID FROM SNIPPET_GROUPS WHERE TITLE = ? AND CATEGORY_ID = ?")) {
			ps.setString(1, title);
			ps.setInt(2, categoryId);
			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next())
					return rs.getInt(1);
			}
		}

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

	private static void insertCodeSnippet(Connection con, int groupId, String title, String code,
			boolean deleted, Timestamp now, int sortOrder)
			throws SQLException {

		// 同一グループ内で同名があればスキップ（重複回避）
		try (PreparedStatement ps = con.prepareStatement(
				"SELECT 1 FROM CODE_SNIPPETS WHERE GROUP_ID = ? AND TITLE = ?")) {
			ps.setInt(1, groupId);
			ps.setString(2, title);
			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next())
					return;
			}
		}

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

	private static int insertQuestion(Connection con, String level, String questionText, Timestamp now)
			throws SQLException {

		// 同レベル＆同文なら既存を使う（雑だけど安全）
		try (PreparedStatement ps = con.prepareStatement(
				"SELECT ID FROM QUESTIONS WHERE LEVEL = ? AND QUESTION_TEXT = ?")) {
			ps.setString(1, level);
			ps.setString(2, questionText);
			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next())
					return rs.getInt(1);
			}
		}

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

	private static void insertChoice(Connection con, int questionId, String choiceText, boolean isCorrect)
			throws SQLException {

		// 同じ choiceText があればスキップ
		try (PreparedStatement ps = con.prepareStatement(
				"SELECT 1 FROM CHOICES WHERE QUESTION_ID = ? AND CHOICE_TEXT = ?")) {
			ps.setInt(1, questionId);
			ps.setString(2, choiceText);
			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next())
					return;
			}
		}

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

	private static void insertCodeBlock(Connection con, int groupId, String title, String code)
			throws SQLException {

		// 同一グループ内で同名があればスキップ
		try (PreparedStatement ps = con.prepareStatement(
				"SELECT 1 FROM CODE_BLOCKS WHERE GROUP_ID = ? AND TITLE = ?")) {
			ps.setInt(1, groupId);
			ps.setString(2, title);
			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next())
					return;
			}
		}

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
