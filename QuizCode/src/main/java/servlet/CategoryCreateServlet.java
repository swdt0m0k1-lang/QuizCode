package servlet;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import dao.CategoryDAO;

/**
 * カテゴリ新規作成用 Servlet
 *
 * 【役割】
 * - カテゴリ名を受け取り、新しいカテゴリを1件登録する
 *
 * 【制約・仕様】
 * - 空文字・空白のみのカテゴリは作成しない
 * - 「未分類」は固定カテゴリのため作成不可
 * - deleted = FALSE の既存カテゴリと名前が重複する場合は作成不可
 * - 作成後は index ページへリダイレクトする
 *
 * 【補足】
 * - バリデーションエラー時は flash メッセージを session に設定する
 */
@WebServlet("/CategoryCreateServlet")
public class CategoryCreateServlet extends HttpServlet {

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		// 文字化け対策
		request.setCharacterEncoding("UTF-8");

		// フォームからカテゴリ名を取得
		String title = request.getParameter("title");
		if (title == null)
			title = "";

		// 前後の空白を除去
		title = title.trim();

		// =========================
		// 入力チェック①：空文字禁止
		// =========================
		// 空文字・空白のみの場合は何もせず一覧へ戻す
		if (title.isEmpty()) {
			response.sendRedirect(request.getContextPath() + "/index");
			return;
		}

		// =========================
		// 入力チェック②：「未分類」は固定
		// =========================
		// システム固定カテゴリのため作成不可
		if ("未分類".equals(title)) {
			response.sendRedirect(request.getContextPath() + "/index");
			return;
		}

		CategoryDAO dao = new CategoryDAO();

		// =========================
		// 重複チェック（論理削除されていないもの）
		// =========================
		// deleted = FALSE の既存カテゴリ名と一致するか確認
		String existingTitle = dao.findExistingTitleNotDeleted(title);
		if (existingTitle != null) {
			request.getSession().setAttribute(
					"flash",
					"すでに「" + existingTitle + "」カテゴリがあります");
			response.sendRedirect(request.getContextPath() + "/index");
			return;
		}

		// =========================
		// 表示順を決定して登録
		// =========================
		// sort_order は 10 刻みで採番
		int sortOrder = dao.getNextSortOrder(10);

		// カテゴリ登録
		dao.insert(title, sortOrder);

		// 登録後は一覧画面へ
		response.sendRedirect(request.getContextPath() + "/index");
	}
}
