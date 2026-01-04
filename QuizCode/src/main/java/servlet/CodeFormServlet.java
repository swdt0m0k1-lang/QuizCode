package servlet;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import jakarta.servlet.RequestDispatcher;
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

@WebServlet("/codeForm")
public class CodeFormServlet extends HttpServlet {

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		List<Category> categories = List.of();
		Category selectedCategory = null;
		int selectedCategoryId = 0;

		List<SnippetGroup> allGroups = List.of();
		Map<Integer, List<CodeSnippet>> groupedSnippets = Map.of();
		SnippetGroup selectedGroup = null;
		CodeSnippet selectedSnippet = null;
		int selectedIndex = 0;

		try {
			CategoryDAO categoryDAO = new CategoryDAO();
			SnippetGroupDAO groupDAO = new SnippetGroupDAO();
			CodeSnippetDAO snippetDAO = new CodeSnippetDAO();

			// ===== 未分類ID（固定1ではなくDBから取得）=====
			int uncategorizedId = categoryDAO.findUncategorizedId();

			// ===== categoryId 決定（無ければ未分類）=====
			selectedCategoryId = uncategorizedId;
			String categoryIdParam = request.getParameter("categoryId");
			if (categoryIdParam != null && !categoryIdParam.isBlank()) {
				try {
					selectedCategoryId = Integer.parseInt(categoryIdParam);
				} catch (NumberFormatException ignored) {
					selectedCategoryId = uncategorizedId;
				}
			}

			// ===== カテゴリ一覧（削除されていないもの）=====
			categories = categoryDAO.findAllActive();

			// 選択カテゴリの実体（存在しなければ未分類へ）
			for (Category c : categories) {
				if (c.getId() == selectedCategoryId) {
					selectedCategory = c;
					break;
				}
			}
			if (selectedCategory == null) {
				selectedCategoryId = uncategorizedId;
				for (Category c : categories) {
					if (c.getId() == selectedCategoryId) {
						selectedCategory = c;
						break;
					}
				}
			}

			// ===== このカテゴリのグループだけ取得 =====
			// ※ SnippetGroupDAO に findByCategoryIdAll(int) を追加してください（下に例）
			allGroups = groupDAO.findByCategoryIdAll(selectedCategoryId);

			// ===== groupedSnippets =====
			groupedSnippets = new LinkedHashMap<>();
			for (SnippetGroup group : allGroups) {
				List<CodeSnippet> snippets = snippetDAO.findByGroupIdAll(group.getId());
				groupedSnippets.put(group.getId(), snippets);
			}

			// ===== 選択中グループ・スニペット =====
			String groupIdParam = request.getParameter("groupId");
			String indexParam = request.getParameter("index");

			if (!allGroups.isEmpty()) {
				// groupId 指定があればそれを優先
				if (groupIdParam != null && !groupIdParam.isBlank()) {
					try {
						int gid = Integer.parseInt(groupIdParam);
						for (SnippetGroup g : allGroups) {
							if (g.getId() == gid) {
								selectedGroup = g;
								break;
							}
						}
					} catch (NumberFormatException ignored) {
					}
				}

				// 無指定なら最後のグループ（現行仕様踏襲）
				if (selectedGroup == null) {
					selectedGroup = allGroups.get(allGroups.size() - 1);
				}

				List<CodeSnippet> snippets = groupedSnippets.getOrDefault(selectedGroup.getId(), List.of());
				if (!snippets.isEmpty()) {
					if (indexParam != null && !indexParam.isBlank()) {
						try {
							selectedIndex = Integer.parseInt(indexParam);
						} catch (NumberFormatException ignored) {
						}
					}
					int size = snippets.size();
					selectedIndex = ((selectedIndex % size) + size) % size;
					selectedSnippet = snippets.get(selectedIndex);
				}
			}

			// ===== JSPへ渡す（カテゴリ関連）=====
			request.setAttribute("categories", categories);
			request.setAttribute("selectedCategory", selectedCategory);
			request.setAttribute("selectedCategoryId", selectedCategoryId);
			request.setAttribute("uncategorizedId", uncategorizedId);

		} catch (Exception e) {
			throw new ServletException("コードフォーム取得中にエラーが発生しました", e);
		}

		// ===== JSP に渡す（従来どおり）=====
		request.setAttribute("allGroups", allGroups);
		request.setAttribute("groupedSnippets", groupedSnippets);
		request.setAttribute("selectedGroup", selectedGroup);
		request.setAttribute("selectedSnippet", selectedSnippet);
		request.setAttribute("selectedIndex", selectedIndex);

		int selectedGroupId = (selectedGroup != null) ? selectedGroup.getId() : 0;
		request.setAttribute("selectedGroupId", selectedGroupId);

		RequestDispatcher rd = request.getRequestDispatcher("/WEB-INF/jsp/codeForm.jsp");
		rd.forward(request, response);
	}
}
