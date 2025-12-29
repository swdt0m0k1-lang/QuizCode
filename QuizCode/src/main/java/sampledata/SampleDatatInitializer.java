package sampledata;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.List;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

import dao.CodeSnippetDAO;
import dao.SnippetGroupDAO;
import model.CodeSnippet;
import model.SnippetGroup;
import util.DbUtil;

/**
 * 初回起動時のみサンプルデータを DB に登録するリスナー
 * データがある場合は登録をスキップ
 */
@WebListener
public class SampleDatatInitializer implements ServletContextListener {

	@Override
	public void contextInitialized(ServletContextEvent sce) {
		try (Connection conn = DbUtil.getConnection();
				Statement stmt = conn.createStatement()) {

			// --- テーブル作成（存在しなければ作成） ---
			stmt.executeUpdate(
					"CREATE TABLE IF NOT EXISTS SNIPPET_GROUPS (" +
							"ID INT AUTO_INCREMENT PRIMARY KEY, " +
							"TITLE VARCHAR(255) NOT NULL, " +
							"CREATED_AT TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
							"DELETED BOOLEAN DEFAULT FALSE)");

			stmt.executeUpdate(
					"CREATE TABLE IF NOT EXISTS CODE_SNIPPETS (" +
							"ID INT AUTO_INCREMENT PRIMARY KEY, " +
							"GROUP_ID INT NOT NULL, " +
							"TITLE VARCHAR(255) NOT NULL, " +
							"CODE CLOB, " +
							"DELETED BOOLEAN DEFAULT FALSE, " +
							"CREATED_AT TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
							"UPDATED_AT TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

			System.out.println("テーブル SNIPPET_GROUPS と CODE_SNIPPETS を確認/作成しました。");

		} catch (SQLException e) {
			e.printStackTrace();
			System.err.println("テーブル作成に失敗しました。");
			return;
		}

		try {
			SnippetGroupDAO groupDAO = new SnippetGroupDAO();
			CodeSnippetDAO snippetDAO = new CodeSnippetDAO();

			// --- 既存データがある場合は登録しない ---
			List<SnippetGroup> existingGroups = groupDAO.findAllGroups();
			if (existingGroups != null && !existingGroups.isEmpty()) {
				System.out.println("既にデータが存在するため、サンプル登録はスキップします。");
				return;
			}

			// --- サンプルグループ作成 ---
			int groupId = groupDAO.insertGroup("サンプルコードグループ");
			Timestamp now = new Timestamp(System.currentTimeMillis());

			// --- サンプルスニペット登録 ---
			snippetDAO.insert(new CodeSnippet(0, groupId,
					"HelloWorld",
					"public class HelloWorld {\n" +
							"    public static void main(String[] args) {\n" +
							"        System.out.println(\"Hello World\");\n" +
							"    }\n" +
							"}",
					false, now, now));

			snippetDAO.insert(new CodeSnippet(0, groupId,
					"ログインフォーム",
					"<form action=\"login\" method=\"post\">\n" +
							"  <input type=\"text\" name=\"username\">\n" +
							"  <input type=\"password\" name=\"password\">\n" +
							"</form>",
					false, now, now));

			snippetDAO.insert(new CodeSnippet(0, groupId,
					"LoginServlet.java",
					"@WebServlet(\"/login\")\n" +
							"public class LoginServlet extends HttpServlet {\n" +
							"    @Override\n" +
							"    protected void doPost(HttpServletRequest request, HttpServletResponse response)\n" +
							"            throws ServletException, IOException {\n" +
							"        String username = request.getParameter(\"username\");\n" +
							"        String password = request.getParameter(\"password\");\n" +
							"        if (\"user\".equals(username) && \"pass\".equals(password)) {\n" +
							"            HttpSession session = request.getSession();\n" +
							"            session.setAttribute(\"loginUser\", username);\n" +
							"            response.sendRedirect(\"codeForm\");\n" +
							"        } else {\n" +
							"            request.setAttribute(\"error\", \"ユーザー名またはパスワードが違います\");\n" +
							"            request.getRequestDispatcher(\"login.jsp\").forward(request, response);\n" +
							"        }\n" +
							"    }\n" +
							"}",
					false, now, now));

			System.out.println("初回起動用サンプルグループとスニペットを登録しました。");

		} catch (Exception e) {
			e.printStackTrace();
			System.err.println("サンプルデータ登録に失敗しました。");
		}
	}

	@Override
	public void contextDestroyed(ServletContextEvent sce) {
		// 特に処理なし
	}
}
