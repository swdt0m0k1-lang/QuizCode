package servlet;

import java.io.IOException;
import java.sql.SQLException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import dao.CodeSnippetDAO;
import dao.SnippetGroupDAO;
import model.CodeSnippet;

@WebServlet("/CodeFormRegisterServlet")
public class CodeFormRegisterServlet extends HttpServlet {

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		request.setCharacterEncoding("UTF-8");

		String groupTitle = request.getParameter("groupTitle");
		String[] titles = request.getParameterValues("title");
		String[] codes = request.getParameterValues("code");

		if (groupTitle == null || groupTitle.isBlank()
				|| titles == null || codes == null) {
			response.sendRedirect("codeForm");
			return;
		}

		CodeSnippetDAO snippetDao = new CodeSnippetDAO();
		SnippetGroupDAO groupDao = new SnippetGroupDAO();

		int groupId;
		try {
			// ★ グループを作成
			groupId = groupDao.insertAndGetId(groupTitle.trim());
		} catch (SQLException e) {
			throw new ServletException("グループ作成に失敗しました", e);
		}

		int n = Math.min(titles.length, codes.length);

		for (int i = 0; i < n; i++) {

			String title = titles[i] != null ? titles[i].trim() : "";
			String code = codes[i] != null ? codes[i].trim() : "";

			if (title.isEmpty() && code.isEmpty())
				continue;

			String formattedCode = code
					.replace("\t", "    ")
					.replaceAll(" +\n", "\n")
					.trim();

			CodeSnippet snippet = new CodeSnippet(
					0,
					groupId,
					title,
					formattedCode,
					false,
					null,
					null);

			try {
				snippetDao.insert(snippet);
			} catch (SQLException e) {
				throw new ServletException("コード登録処理に失敗しました", e);
			}
		}

		response.sendRedirect("codeForm");
	}
}
