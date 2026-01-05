package servlet;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import dao.CategoryDAO;

/**
 * カテゴリ復元（論理削除解除）用 Servlet
 *
 * 【役割】
 * - 論理削除されたカテゴリ（deleted = TRUE）を復元する
 *
 * 【復元時の挙動】
 * - 削除時に「未分類」へ移動していたスニペットグループを
 *   元のカテゴリへ戻す
 * - その後、カテゴリ自体を deleted = FALSE に戻す
 *
 * 【制約・仕様】
 * - 「未分類」カテゴリ（ID = 1）は復元対象外
 * - 不正なIDが渡された場合は何もせず index に戻る
 *
 * 【画面遷移】
 * - 削除済み表示（showDeleted=1）からの操作を想定し、
 *   復元後も削除済み表示を維持する
 *
 * 【補足】
 * - 戻したグループ件数を flash メッセージで通知する
 */
@WebServlet("/CategoryRestoreServlet")
public class CategoryRestoreServlet extends HttpServlet {

	/**
	 * 「未分類」カテゴリの固定ID
	 * ※ システム上必ず存在する前提
	 */
	private static final int UNCATEGORIZED_ID = 1;

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		// =========================
		// パラメータ取得（カテゴリID）
		// =========================
		int id;
		try {
			id = Integer.parseInt(request.getParameter("id"));
		} catch (Exception e) {
			// 不正なIDの場合は何もせず一覧へ戻す
			response.sendRedirect(request.getContextPath() + "/index");
			return;
		}

		// =========================
		// 復元禁止チェック
		// =========================
		// 「未分類」は常に存在するため復元対象外（保険）
		if (id == UNCATEGORIZED_ID) {
			request.getSession().setAttribute("flash", "「未分類」は復元できません");
			response.sendRedirect(request.getContextPath() + "/index?showDeleted=1");
			return;
		}

		// =========================
		// 復元処理（論理削除解除＋移動）
		// =========================
		CategoryDAO dao = new CategoryDAO();

		// 未分類へ退避していたグループを元のカテゴリへ戻しつつ、
		// カテゴリ自体を復元する
		// 戻り値：元カテゴリへ戻したグループ件数
		int movedBack = dao.restoreCategoryAndMoveGroupsBack(id, UNCATEGORIZED_ID);

		// =========================
		// 完了メッセージ
		// =========================
		request.getSession().setAttribute(
				"flash",
				"カテゴリを復元しました（戻したグループ " + movedBack + "件）");

		// 削除済み一覧表示を維持したまま戻す
		response.sendRedirect(request.getContextPath() + "/index?showDeleted=1");
	}
}
