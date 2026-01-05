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

/**
 * SnippetListServlet
 * ------------------------------------------------------------
 * 役割:
 *  - スニペット一覧画面（snippetList.jsp）に必要なデータをすべて組み立てる
 *    「一覧専用の司令塔Servlet」。
 *
 * このServletの責務:
 *  - 左ペイン:
 *      - カテゴリ一覧
 *      - カテゴリ配下のグループ一覧（通常 / 削除済み）
 *      - 各グループのスニペット件数
 *
 *  - 右ペイン:
 *      - グループ内スニペット一覧
 *      - 全体検索結果
 *      - 全体表（JOIN結果）
 *
 * 表示モード:
 *  - 通常モード:
 *      groupId 指定あり → グループ内スニペット一覧
 *
 *  - 検索モード:
 *      q 指定あり & groupId 未指定 & all!=1
 *
 *  - 全体表モード:
 *      all=1 → カテゴリ / グループ / スニペットをJOINした表形式表示
 *
 * 設計方針:
 *  - 表示ロジックは JSP に寄せず、Servlet 側で分岐を完結させる
 *  - JSP は「渡されたデータを描画するだけ」に徹する
 *  - DAO は用途別に分離（通常取得 / 検索 / JOIN）
 */
@WebServlet("/snippetList")
public class SnippetListServlet extends HttpServlet {

	/**
	 * GET:
	 *  - 一覧画面を表示するための全データを取得・整理して JSP に渡す。
	 */
	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		/* =========================
		 * DAO 準備
		 * ========================= */

		CategoryDAO categoryDAO = new CategoryDAO();
		SnippetGroupDAO groupDAO = new SnippetGroupDAO();
		CodeSnippetDAO snippetDAO = new CodeSnippetDAO();

		// ★全体表（JOIN）用
		SnippetTableDAO tableDAO = new SnippetTableDAO();

		try {
			/* =========================
			 * 1) リクエストパラメータ取得
			 * ========================= */

			// ★全体表モード（all=1）
			boolean allMode = "1".equals(request.getParameter("all"));

			// 選択中グループID（未選択時は空文字）
			String selectedGroupId = request.getParameter("groupId");
			if (selectedGroupId == null)
				selectedGroupId = "";

			// 削除済みを含めるか
			// パラメータ未指定時は true（安全側・管理向け）
			String includeDeletedParam = request.getParameter("includeDeleted");
			boolean includeDeleted = (includeDeletedParam == null)
					? true
					: "1".equals(includeDeletedParam);

			// ★サーバー検索用キーワード
			String q = request.getParameter("q");
			if (q == null)
				q = "";
			q = q.trim();

			// ★検索モード判定
			// - 全体表では検索しない
			// - グループ未選択
			// - q が空でない
			boolean searchMode = (!allMode) && !q.isBlank() && selectedGroupId.isBlank();

			/* =========================
			 * 2) 左ペイン：カテゴリ & グループ
			 * ========================= */

			// 通常カテゴリ（削除されていないもの）
			List<Category> categories = categoryDAO.findAllActive();

			// 削除済みグループ（ゴミ箱表示用）
			List<SnippetGroup> deletedGroups = groupDAO.findAllDeleted();
			request.setAttribute("deletedGroups", deletedGroups);

			// カテゴリID → グループ一覧
			Map<Integer, List<SnippetGroup>> groupsByCategory = new LinkedHashMap<>();
			Map<Integer, List<SnippetGroup>> deletedGroupsByCategory = new LinkedHashMap<>();

			for (Category c : categories) {
				groupsByCategory.put(
						c.getId(),
						groupDAO.findByCategoryId(c.getId()));
				deletedGroupsByCategory.put(
						c.getId(),
						groupDAO.findDeletedByCategoryId(c.getId()));
			}

			/* =========================
			 * 3) 左ペイン用：グループ件数Map
			 * ========================= */

			// 表示対象となる全グループIDを集約
			List<Integer> allGroupIds = new ArrayList<>();

			// 通常グループ
			for (List<SnippetGroup> gs : groupsByCategory.values()) {
				if (gs == null)
					continue;
				for (SnippetGroup g : gs)
					allGroupIds.add(g.getId());
			}

			// 削除済みグループ
			if (deletedGroups != null) {
				for (SnippetGroup g : deletedGroups)
					allGroupIds.add(g.getId());
			}

			// groupId → スニペット件数
			Map<Integer, Integer> snippetCountByGroup = snippetDAO.countByGroupIds(allGroupIds, includeDeleted);
			request.setAttribute("snippetCountByGroup", snippetCountByGroup);

			/* =========================
			 * 4) 右ペイン：表示内容分岐
			 * ========================= */

			SnippetGroup selectedGroup = null;
			List<CodeSnippet> snippets = null;
			List<SnippetSearchRow> searchResults = null;

			// ★全体表用
			List<SnippetTableRow> allRows = null;

			// ---- 全体表モード ----
			if (allMode && !searchMode) {

				// グループ削除済みも含めて表示する
				boolean includeDeletedGroups = true;

				allRows = tableDAO.fetchAll(includeDeleted, includeDeletedGroups);

				// JSP側の安全のため、選択状態をリセット
				selectedGroupId = "";
				selectedGroup = null;
				snippets = null;

				// ---- 検索モード ----
			} else if (searchMode) {

				searchResults = snippetDAO.searchAll(q, includeDeleted);

				// ---- グループ内表示 ----
			} else {
				if (!selectedGroupId.isBlank()) {
					int groupId = Integer.parseInt(selectedGroupId);
					selectedGroup = groupDAO.findById(groupId);

					if (selectedGroup != null) {
						snippets = snippetDAO.findByGroupId(groupId, includeDeleted);
					}
				}
			}

			/* =========================
			 * 5) JSP に渡す属性
			 * ========================= */

			// 左ペイン
			request.setAttribute("categories", categories);
			request.setAttribute("groupsByCategory", groupsByCategory);
			request.setAttribute("deletedGroupsByCategory", deletedGroupsByCategory);

			// 右ペイン（共通）
			request.setAttribute("selectedGroupId", selectedGroupId);
			request.setAttribute("selectedGroup", selectedGroup);
			request.setAttribute("snippets", snippets);
			request.setAttribute("includeDeleted", includeDeleted);

			// 検索
			request.setAttribute("searchMode", searchMode);
			request.setAttribute("q", q);
			request.setAttribute("searchResults", searchResults);

			// 全体表
			request.setAttribute("allMode", allMode);
			request.setAttribute("allRows", allRows);

			/* =========================
			 * 6) JSP へフォワード
			 * ========================= */

			request.getRequestDispatcher("/WEB-INF/jsp/snippetList.jsp")
					.forward(request, response);

		} catch (NumberFormatException e) {
			throw new ServletException("groupId が不正です", e);
		} catch (SQLException e) {
			throw new ServletException("スニペット一覧の取得に失敗しました", e);
		}
	}
}
