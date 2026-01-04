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
// ★追加：全体表JOIN用DAO
import dao.SnippetTableDAO;
import model.Category;
import model.CodeSnippet;
import model.SnippetGroup;
import model.SnippetSearchRow;
// ★追加：全体表1行モデル
import model.SnippetTableRow;

@WebServlet("/snippetList")
public class SnippetListServlet extends HttpServlet {

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		CategoryDAO categoryDAO = new CategoryDAO();
		SnippetGroupDAO groupDAO = new SnippetGroupDAO();
		CodeSnippetDAO snippetDAO = new CodeSnippetDAO();

		// ★追加
		SnippetTableDAO tableDAO = new SnippetTableDAO();

		try {
			// -----------------------------
			// パラメータ
			// -----------------------------
			// ★全体表モード
			boolean allMode = "1".equals(request.getParameter("all"));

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

			// ★全体表(all=1)のときは検索モードにしない
			boolean searchMode = (!allMode) && !q.isBlank() && selectedGroupId.isBlank();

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
			// 右：表示内容
			//  - all=1 : 全体表（JOIN結果）
			//  - qあり  : 全体検索
			//  - group  : グループ内一覧
			// -----------------------------
			SnippetGroup selectedGroup = null;
			List<CodeSnippet> snippets = null;
			List<SnippetSearchRow> searchResults = null;

			// ★全体表（検索中はやらない想定：必要なら allMode && !q.isBlank() で拡張）
			List<SnippetTableRow> allRows = null;

			if (allMode && !searchMode) {
				// グループ削除済みも表に出したいなら true
				boolean includeDeletedGroups = true;

				allRows = tableDAO.fetchAll(includeDeleted, includeDeletedGroups);

				// 全体表のときは「選択グループ」を空扱いにする（JSPが安全）
				selectedGroupId = "";
				selectedGroup = null;
				snippets = null;

			} else if (searchMode) {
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

			// ★全体表系
			request.setAttribute("allMode", allMode);
			request.setAttribute("allRows", allRows);

			request.getRequestDispatcher("/WEB-INF/jsp/snippetList.jsp")
					.forward(request, response);

		} catch (NumberFormatException e) {
			throw new ServletException("groupId が不正です", e);
		} catch (SQLException e) {
			throw new ServletException("スニペット一覧の取得に失敗しました", e);
		}
	}
}
