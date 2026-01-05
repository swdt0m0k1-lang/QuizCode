package servlet;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import dao.CategoryDAO;
import model.Category;

/**
 * インデックス（入口）画面用 Servlet
 *
 * 【役割】
 * - アプリ起点となるカテゴリ一覧画面を表示する
 * - カテゴリの作成／編集／削除／復元操作の起点となる
 *
 * 【表示切替】
 * - showDeleted=1 が指定された場合、論理削除済みカテゴリも含めて表示する
 * - 指定が無い場合は deleted = FALSE のみ表示する
 *
 * 【取得データ】
 * - カテゴリ一覧（表示順 sort_order でソート）
 * - 各カテゴリ配下のスニペットグループ件数
 *   → 削除確認ダイアログ等での表示に使用
 *
 * 【画面遷移】
 * - /WEB-INF/jsp/index.jsp へ forward
 *
 * 【補足】
 * - この画面内でカテゴリ管理（CRUD）が完結する設計
 */
@WebServlet("/index")
public class IndexServlet extends HttpServlet {

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		// =========================
		// 表示モード判定
		// =========================
		// showDeleted=1 の場合は削除済みカテゴリも含める
		String showDeleted = request.getParameter("showDeleted");
		boolean includeDeleted = "1".equals(showDeleted);

		// =========================
		// カテゴリ一覧取得
		// =========================
		CategoryDAO dao = new CategoryDAO();
		List<Category> categories = includeDeleted
				? dao.findAllOrderBySort() // 削除済み含む
				: dao.findAllNotDeletedOrderBySort(); // 削除済み除外

		// =========================
		// 配下グループ件数マップ作成
		// =========================
		// key   : categoryId
		// value : 配下スニペットグループ件数
		// ※ 削除確認表示などで使用
		Map<Integer, Integer> groupCountMap = new HashMap<>();
		for (Category c : categories) {
			int cnt = dao.countGroupsByCategoryId(c.getId());
			groupCountMap.put(c.getId(), cnt);
		}

		// =========================
		// JSP へ渡すデータをセット
		// =========================
		request.setAttribute("categories", categories);
		request.setAttribute("groupCountMap", groupCountMap);
		request.setAttribute("includeDeleted", includeDeleted);

		// =========================
		// 表示画面へフォワード
		// =========================
		request.getRequestDispatcher("/WEB-INF/jsp/index.jsp")
				.forward(request, response);
	}
}
