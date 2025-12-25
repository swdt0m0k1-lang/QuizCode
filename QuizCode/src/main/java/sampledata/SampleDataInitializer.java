package sampledata;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

import dao.CodeBlockDAO;
import model.CodeBlock;
import util.DbUtil;

/**
 * 開発・テスト用: サンプルコードを DB に登録するクラス
 */
public class SampleDataInitializer {

    public static void main(String[] args) {
        // --- まずテーブルを初期化 ---
        try (Connection conn = DbUtil.getConnection();
             Statement stmt = conn.createStatement()) {

            stmt.executeUpdate("DROP TABLE IF EXISTS CODE_BLOCKS");
            stmt.executeUpdate(
                "CREATE TABLE CODE_BLOCKS (" +
                "ID INT AUTO_INCREMENT PRIMARY KEY, " +
                "GROUP_ID INT NOT NULL, " +
                "TITLE VARCHAR(255) NOT NULL, " +
                "CODE CLOB)"
            );

            System.out.println("テーブル CODE_BLOCKS を初期化しました。");

        } catch (SQLException e) {
            e.printStackTrace();
            System.err.println("テーブル初期化に失敗しました。");
            return; // 初期化失敗なら終了
        }

        // --- サンプルデータ登録 ---
        CodeBlockDAO dao = new CodeBlockDAO();
        int loginGroupId = 1;

        try {
            // --- ログインフォーム ---
            dao.insert(new CodeBlock(0, loginGroupId,
                    "ログインフォーム",
                    "<form action=\"login\" method=\"post\">\n" +
                            "  <input type=\"text\" name=\"username\">\n" +
                            "  <input type=\"password\" name=\"password\">\n" +
                            "</form>"));

            // --- LoginServlet.java ---
            dao.insert(new CodeBlock(0, loginGroupId,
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
                            "            response.sendRedirect(\"codeView.jsp\");\n" +
                            "        } else {\n" +
                            "            request.setAttribute(\"error\", \"ユーザー名またはパスワードが違います\");\n" +
                            "            request.getRequestDispatcher(\"login.jsp\").forward(request, response);\n" +
                            "        }\n" +
                            "    }\n" +
                            "}"));

            System.out.println("サンプルデータを登録しました。");

        } catch (SQLException e) {
            e.printStackTrace();
            System.err.println("サンプルデータ登録に失敗しました。");
        }
    }
}
