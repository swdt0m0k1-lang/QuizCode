package servlet;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import dao.CategoryDAO;

/**
 * カテゴリ削除（論理削除）用 Servlet
 *
 * 【役割】
 * - 指定されたカテゴリを論理削除（deleted = TRUE）する
 *
 * 【削除時の挙動】
 * - 配下のスニペットグループはすべて「未分類」カテゴリへ移動する
 * - 移動後に対象カテゴリを論理削除する
 *
 * 【制約・仕様】
 * - 「未分類」カテゴリ（ID = 1）は削除不可
 * - 不正なIDが渡された場合は何もせず index に戻る
 *
 * 【補足】
 * - 移動したグループ件数を flash メッセージで通知する
 */
@WebServlet("/CategoryDeleteServlet")
public class CategoryDeleteServlet extends HttpServlet {

	/**
	 * 「未分類」カテゴリの固定ID
	 * ※ システム上必ず存在する前提
	 */
	private static final int UNCATEGORIZED_ID = 1;

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		// 文字化け対策
		request.setCharacterEncoding("UTF-8");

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
		// 削除禁止チェック
		// =========================
		// 「未分類」はシステム固定のため削除不可
		if (id == UNCATEGORIZED_ID) {
			request.getSession().setAttribute("flash", "「未分類」は削除できません");
			response.sendRedirect(request.getContextPath() + "/index");
			return;
		}

		// =========================
		// 削除処理（論理削除＋移動）
		// =========================
		CategoryDAO dao = new CategoryDAO();

		// 配下グループを未分類へ移動しつつカテゴリを論理削除
		// 戻り値：移動したグループ件数
		int moved = dao.softDeleteAndMoveGroupsToUncategorized(id, UNCATEGORIZED_ID);

		// =========================
		// 完了メッセージ
		// =========================
		request.getSession().setAttribute(
				"flash",
				"カテゴリを削除しました（未分類へ移動: " + moved + "件）");

		// 一覧画面へ戻る
		response.sendRedirect(request.getContextPath() + "/index");
	}
}
