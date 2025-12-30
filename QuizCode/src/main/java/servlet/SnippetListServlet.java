package servlet;

import java.io.IOException;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import dao.CategoryDAO;
import dao.CodeSnippetDAO;
import dao.SnippetGroupDAO;
import model.Category;
import model.CodeSnippet;
import model.SnippetGroup;

@WebServlet("/snippetList")
public class SnippetListServlet extends HttpServlet {

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		CategoryDAO categoryDAO = new CategoryDAO();
		SnippetGroupDAO groupDAO = new SnippetGroupDAO();
		CodeSnippetDAO snippetDAO = new CodeSnippetDAO();

		try {
			// -----------------------------
			// 左：カテゴリ → グループ
			// -----------------------------
			List<Category> categories = categoryDAO.findAllActive();

			Map<Integer, List<SnippetGroup>> groupsByCategory = new LinkedHashMap<>();
			for (Category c : categories) {
				groupsByCategory.put(c.getId(), groupDAO.findByCategoryId(c.getId()));
			}

			// -----------------------------
			// 右：選択グループ → スニペット
			// -----------------------------
			String selectedGroupId = request.getParameter("groupId");
			if (selectedGroupId == null)
				selectedGroupId = "";

			boolean includeDeleted = "1".equals(request.getParameter("includeDeleted"));

			SnippetGroup selectedGroup = null;
			List<CodeSnippet> snippets = null;

			if (!selectedGroupId.isBlank()) {
				int groupId = Integer.parseInt(selectedGroupId);

				// クリックされたグループ情報（見出し用）
				selectedGroup = groupDAO.findById(groupId);

				// 存在するグループだけ表示（nullなら不正ID扱いで空表示）
				if (selectedGroup != null) {
					snippets = snippetDAO.findByGroupId(groupId, includeDeleted);
				}
			}

			// -----------------------------
			// request に詰める
			// -----------------------------
			request.setAttribute("categories", categories);
			request.setAttribute("groupsByCategory", groupsByCategory);

			request.setAttribute("selectedGroupId", selectedGroupId);
			request.setAttribute("selectedGroup", selectedGroup);
			request.setAttribute("snippets", snippets);
			request.setAttribute("includeDeleted", includeDeleted);

			request.getRequestDispatcher("/WEB-INF/jsp/snippetList.jsp")
					.forward(request, response);

		} catch (NumberFormatException e) {
			// groupId に数字以外が来た場合
			throw new ServletException("groupId が不正です", e);

		} catch (SQLException e) {
			throw new ServletException("スニペット一覧の取得に失敗しました", e);
		}
	}
}
