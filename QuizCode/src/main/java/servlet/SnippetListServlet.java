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
			// 左：カテゴリ → グループ（通常/削除済み）
			// -----------------------------
			List<Category> categories = categoryDAO.findAllActive();
			List<SnippetGroup> deletedGroups = groupDAO.findAllDeleted();
			request.setAttribute("deletedGroups", deletedGroups);

			Map<Integer, List<SnippetGroup>> groupsByCategory = new LinkedHashMap<>();
			Map<Integer, List<SnippetGroup>> deletedGroupsByCategory = new LinkedHashMap<>();

			for (Category c : categories) {
				groupsByCategory.put(c.getId(), groupDAO.findByCategoryId(c.getId())); // deleted=FALSE
				deletedGroupsByCategory.put(c.getId(), groupDAO.findDeletedByCategoryId(c.getId())); // deleted=TRUE
			}

			// -----------------------------
			// 右：選択グループ → スニペット
			// -----------------------------
			String selectedGroupId = request.getParameter("groupId");
			if (selectedGroupId == null)
				selectedGroupId = "";

			// ★変更点：デフォルトON（パラメータ無しなら true）
			String includeDeletedParam = request.getParameter("includeDeleted");
			boolean includeDeleted = (includeDeletedParam == null) ? true : "1".equals(includeDeletedParam);

			SnippetGroup selectedGroup = null;
			List<CodeSnippet> snippets = null;

			if (!selectedGroupId.isBlank()) {
				int groupId = Integer.parseInt(selectedGroupId);

				// deleted=TRUE も含めて取得（見出し用）
				selectedGroup = groupDAO.findById(groupId);

				if (selectedGroup != null) {
					// 右側は、削除済みグループでも中身は見れる（includeDeleted で切り替え）
					snippets = snippetDAO.findByGroupId(groupId, includeDeleted);
				}
			}

			// -----------------------------
			// request に詰める
			// -----------------------------
			request.setAttribute("categories", categories);
			request.setAttribute("groupsByCategory", groupsByCategory);
			request.setAttribute("deletedGroupsByCategory", deletedGroupsByCategory);

			request.setAttribute("selectedGroupId", selectedGroupId);
			request.setAttribute("selectedGroup", selectedGroup);
			request.setAttribute("snippets", snippets);
			request.setAttribute("includeDeleted", includeDeleted);

			request.getRequestDispatcher("/WEB-INF/jsp/snippetList.jsp")
					.forward(request, response);

		} catch (NumberFormatException e) {
			throw new ServletException("groupId が不正です", e);

		} catch (SQLException e) {
			throw new ServletException("スニペット一覧の取得に失敗しました", e);
		}
	}
}
