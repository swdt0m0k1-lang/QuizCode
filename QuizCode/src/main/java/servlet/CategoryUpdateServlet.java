package servlet;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import dao.CategoryDAO;

/**
 * カテゴリ名更新用 Servlet
 *
 * 【役割】
 * - 既存カテゴリの「名前（title）」のみを更新する
 *
 * 【更新制約・ルール】
 * - 「未分類」カテゴリ（ID = 1）は更新不可
 * - 空文字・空白のみへの更新は禁止
 * - カテゴリ名を「未分類」に変更することは禁止（事故防止）
 * - deleted = FALSE の既存カテゴリと名前が重複する場合は更新不可
 *
 * 【補足】
 * - クライアント側で required 指定があっても、
 *   サーバ側でも必ずバリデーションを行う
 * - 更新後は index 画面へリダイレクトする
 */
@WebServlet("/CategoryUpdateServlet")
public class CategoryUpdateServlet extends HttpServlet {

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
		// パラメータ取得
		// =========================
		String idStr = request.getParameter("id");
		String title = request.getParameter("title");

		// =========================
		// IDチェック
		// =========================
		int id;
		try {
			id = Integer.parseInt(idStr);
		} catch (Exception e) {
			// 不正なIDの場合は何もせず一覧へ戻す
			response.sendRedirect(request.getContextPath() + "/index");
			return;
		}

		// =========================
		// 更新禁止チェック
		// =========================
		// 「未分類」はシステム固定カテゴリのため更新不可
		if (id == UNCATEGORIZED_ID) {
			response.sendRedirect(request.getContextPath() + "/index");
			return;
		}

		// =========================
		// タイトル整形・入力チェック
		// =========================
		if (title == null)
			title = "";

		// 前後の空白を除去
		title = title.trim();

		// 空文字は禁止（クライアント制約に依存しない）
		if (title.isEmpty()) {
			response.sendRedirect(request.getContextPath() + "/index");
			return;
		}

		// 「未分類」という名称への変更を禁止（事故防止）
		if ("未分類".equals(title)) {
			response.sendRedirect(request.getContextPath() + "/index");
			return;
		}

		// =========================
		// 重複チェック
		// =========================
		CategoryDAO dao = new CategoryDAO();

		// deleted = FALSE の既存カテゴリと重複しないか確認
		String existingTitle = dao.findExistingTitleNotDeleted(title);
		if (existingTitle != null) {
			request.getSession().setAttribute(
					"flash",
					"すでに「" + existingTitle + "」カテゴリがあります");
			response.sendRedirect(request.getContextPath() + "/index");
			return;
		}

		// =========================
		// 更新処理
		// =========================
		dao.updateTitle(id, title);

		// 一覧画面へ戻る
		response.sendRedirect(request.getContextPath() + "/index");
	}
}
