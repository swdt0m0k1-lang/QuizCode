package sampledata;

import java.sql.Timestamp;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

import dao.CodeSnippetDAO;
import dao.SnippetGroupDAO;
import model.CodeSnippet;
import model.SnippetGroup;

/**
 * 初回起動時にサンプルグループ(ID=1目安)とスニペットを登録するリスナー
 * 論理削除済も含めてID=1が存在する場合は登録をスキップ
 */
@WebListener
public class SampleSnippetInitializer implements ServletContextListener {

	@Override
	public void contextInitialized(ServletContextEvent sce) {
		try {
			SnippetGroupDAO groupDAO = new SnippetGroupDAO();
			CodeSnippetDAO snippetDAO = new CodeSnippetDAO();

			// --- ID=1 が既に存在するかチェック（論理削除済も含む） ---
			SnippetGroup group1 = groupDAO.findById(1);
			if (group1 != null) {
				System.out.println("ID=1 のサンプルグループは既に存在するため登録をスキップします。");
				return;
			}

			// --- 新規グループ作成 ---
			int groupId = groupDAO.insertGroup("サンプルコードグループ");
			// 注意: AUTO_INCREMENT のため厳密には ID=1 とは限らない
			System.out.println("サンプルグループを作成しました（ID=" + groupId + "）");

			// 現在時刻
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
