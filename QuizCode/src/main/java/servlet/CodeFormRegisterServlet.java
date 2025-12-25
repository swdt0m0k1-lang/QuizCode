package servlet;

import java.io.IOException;
import java.sql.SQLException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import dao.CodeBlockDAO;
import model.CodeBlock;

@WebServlet("/CodeFormRegisterServlet")
public class CodeFormRegisterServlet extends HttpServlet {

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		request.setCharacterEncoding("UTF-8");

		// フォームから送信されたタイトルとコードの配列を取得
		String[] titles = request.getParameterValues("title");
		String[] codes = request.getParameterValues("code");

		if (titles != null && codes != null) {
			CodeBlockDAO dao = new CodeBlockDAO();
			int groupId = 1; // 固定のグループID

			int n = Math.min(titles.length, codes.length);
			for (int i = 0; i < n; i++) {
				String title = titles[i].trim();
				String code = codes[i].trim();

				// 空タイトルか空コードならスキップ
				if (title.isEmpty() && code.isEmpty())
					continue;

				// 簡易整形（タブ→スペース、行末空白削除）
				String formattedCode = code.replaceAll("\t", "    ").replaceAll(" +\n", "\n").trim();

				// CodeBlock を作成して DAO に登録
				CodeBlock block = new CodeBlock(0, groupId, title, formattedCode);
				try {
					dao.insert(block);
				} catch (SQLException e) {
					e.printStackTrace();
					throw new ServletException("コードブロックの登録に失敗しました", e);
				}
			}
		}

		// 登録完了後は codeForm ページに戻す
		response.sendRedirect("codeForm");
	}
}
