package servlet;

import java.io.IOException;
import java.sql.SQLException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import dao.CategoryDAO; // ★追加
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

		if (groupTitle == null || groupTitle.isBlank() || titles == null || codes == null) {
			response.sendRedirect("codeForm");
			return;
		}

		// ★categoryId を受け取る（無ければ未分類）
		int categoryId;
		try {
			CategoryDAO categoryDAO = new CategoryDAO();
			int uncategorizedId = categoryDAO.findUncategorizedId();

			categoryId = uncategorizedId;
			String categoryIdParam = request.getParameter("categoryId");
			if (categoryIdParam != null && !categoryIdParam.isBlank()) {
				try {
					categoryId = Integer.parseInt(categoryIdParam);
				} catch (NumberFormatException ignored) {
					categoryId = uncategorizedId;
				}
			}
		} catch (SQLException e) {
			throw new ServletException("未分類カテゴリ取得に失敗しました", e);
		}

		CodeSnippetDAO snippetDao = new CodeSnippetDAO();
		SnippetGroupDAO groupDao = new SnippetGroupDAO();

		int groupId;
		try {
			// ★カテゴリ付きでグループ作成
			groupId = groupDao.insertAndGetId(groupTitle.trim(), categoryId);
		} catch (SQLException e) {
			throw new ServletException("グループ作成に失敗しました", e);
		}

		int n = Math.min(titles.length, codes.length);

		// ★非空スニペットがあるか判定
		boolean anyNonBlank = false;
		for (int i = 0; i < n; i++) {
			String t = titles[i] != null ? titles[i].trim() : "";
			String c = codes[i] != null ? codes[i].trim() : "";
			if (!t.isEmpty() || !c.isEmpty()) {
				anyNonBlank = true;
				break;
			}
		}

		try {
			if (!anyNonBlank) {
				// 全部空 → 空スニペットを1件登録
				CodeSnippet emptySnippet = new CodeSnippet(
						0,
						groupId,
						"",
						"",
						false,
						null,
						null);
				snippetDao.insert(emptySnippet);

			} else {
				// 通常処理：非空だけ登録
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

					snippetDao.insert(snippet);
				}
			}

		} catch (SQLException e) {
			throw new ServletException("コード登録処理に失敗しました", e);
		}

		// ★登録後も同じカテゴリを表示したいので categoryId 付きで戻す
		response.sendRedirect("codeForm?categoryId=" + categoryId);
	}
}
