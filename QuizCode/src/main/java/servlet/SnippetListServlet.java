package servlet;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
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
import model.SnippetSearchRow;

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
				groupsByCategory.put(c.getId(), groupDAO.findByCategoryId(c.getId()));
				deletedGroupsByCategory.put(c.getId(), groupDAO.findDeletedByCategoryId(c.getId()));
			}

			// -----------------------------
			// パラメータ
			// -----------------------------
			String selectedGroupId = request.getParameter("groupId");
			if (selectedGroupId == null)
				selectedGroupId = "";

			String includeDeletedParam = request.getParameter("includeDeleted");
			boolean includeDeleted = (includeDeletedParam == null) ? true : "1".equals(includeDeletedParam);

			// ★サーバー検索用
			String q = request.getParameter("q");
			if (q == null)
				q = "";
			q = q.trim();

			boolean searchMode = !q.isBlank() && selectedGroupId.isBlank(); // ★グループ未選択のときは「全体検索」にする

			// -----------------------------
			// ★左サイド用：グループ件数Mapを作成（通常＋削除済み）
			// -----------------------------
			List<Integer> allGroupIds = new ArrayList<>();

			// 通常グループ
			for (List<SnippetGroup> gs : groupsByCategory.values()) {
				if (gs == null)
					continue;
				for (SnippetGroup g : gs)
					allGroupIds.add(g.getId());
			}

			// 削除済みグループ（ゴミ箱に出す分）
			if (deletedGroups != null) {
				for (SnippetGroup g : deletedGroups)
					allGroupIds.add(g.getId());
			}

			Map<Integer, Integer> snippetCountByGroup = snippetDAO.countByGroupIds(allGroupIds, includeDeleted);

			request.setAttribute("snippetCountByGroup", snippetCountByGroup);

			// -----------------------------
			// 右：選択グループ → スニペット（従来）
			// -----------------------------
			SnippetGroup selectedGroup = null;
			List<CodeSnippet> snippets = null;

			// ★検索結果（全体検索）
			List<SnippetSearchRow> searchResults = null;

			if (searchMode) {
				searchResults = snippetDAO.searchAll(q, includeDeleted);
			} else {
				if (!selectedGroupId.isBlank()) {
					int groupId = Integer.parseInt(selectedGroupId);
					selectedGroup = groupDAO.findById(groupId);

					if (selectedGroup != null) {
						snippets = snippetDAO.findByGroupId(groupId, includeDeleted);
					}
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

			// ★検索系
			request.setAttribute("searchMode", searchMode);
			request.setAttribute("q", q);
			request.setAttribute("searchResults", searchResults);

			request.getRequestDispatcher("/WEB-INF/jsp/snippetList.jsp")
					.forward(request, response);

		} catch (NumberFormatException e) {
			throw new ServletException("groupId が不正です", e);
		} catch (SQLException e) {
			throw new ServletException("スニペット一覧の取得に失敗しました", e);
		}
	}
}