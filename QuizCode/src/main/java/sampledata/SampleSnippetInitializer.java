package sampledata;

import java.sql.Timestamp;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

import dao.CodeSnippetDAO;
import dao.SnippetGroupDAO;
import model.CodeSnippet;
import model.SnippetGroup;

@WebListener
public class SampleSnippetInitializer implements ServletContextListener {

	@Override
	public void contextInitialized(ServletContextEvent sce) {
		try {
			SnippetGroupDAO groupDAO = new SnippetGroupDAO();
			CodeSnippetDAO snippetDAO = new CodeSnippetDAO();

			// --- サンプルグループが既に存在するかチェック ---
			SnippetGroup latestGroup = groupDAO.findLatestGroupNotDeleted();
			if (latestGroup != null && !latestGroup.isDeleted()
					&& "サンプルコードグループ".equals(latestGroup.getTitle())) {
				System.out.println("サンプルグループはすでに存在するため登録しません。");
				return; // すでに存在する場合は登録しない
			}

			// --- 新規グループ作成 ---
			int groupId = groupDAO.insertGroup("サンプルコードグループ");

			// 現在時刻を作成
			Timestamp now = new Timestamp(System.currentTimeMillis());

			// --- サンプルコード登録 ---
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
							"        throws ServletException, IOException {\n" +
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

			System.out.println("サンプル snippet_group と code_snippets を登録しました。");

		} catch (Exception e) {
			e.printStackTrace();
			System.err.println("サンプルデータ登録に失敗しました。");
		}
	}

	@Override
	public void contextDestroyed(ServletContextEvent sce) {
		// 特に何もしません
	}
}
