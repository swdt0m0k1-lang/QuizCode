package servlet;

import java.io.IOException;
import java.sql.SQLException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import dao.CodeSnippetDAO;
import dao.SnippetGroupDAO;
import model.CodeSnippet;

/**
 * SnippetUpdateServlet
 * ------------------------------------------------------------
 * 役割:
 *  - 既存スニペットの内容（タイトル・コード）を更新する。
 *  - 併せて、指定があれば所属グループのタイトルも更新する。
 *
 * このServletの位置づけ:
 *  - codeForm 画面の「編集保存」処理を担当する。
 *  - 編集後は画面遷移（リダイレクト）を行い、JSONは返さない。
 *
 * 処理対象:
 *  - スニペット本体:
 *      title / code を更新
 *
 *  - グループ:
 *      groupTitle が指定され、かつ空でない場合のみタイトルを更新
 *
 * 設計方針:
 *  - スニペット更新とグループ名更新を1リクエストで完結させる。
 *  - groupId が hidden で送られないケースにも耐えられるよう、
 *    必要に応じてDBからスニペット情報を引き直す安全設計。
 *
 * リクエストパラメータ:
 *  - editSnippetId : 必須。更新対象のスニペットID
 *  - editGroupId   : 任意。所属グループID（hidden想定）
 *  - groupTitle    : 任意。グループ名（空文字は更新しない）
 *  - title         : 任意。スニペットタイトル
 *  - code          : 任意。スニペット本文
 *
 * レスポンス:
 *  - 成功 / 失敗にかかわらず codeForm へリダイレクト
 *    （エラー時は例外として上位に投げる）
 */
@WebServlet("/SnippetUpdateServlet")
public class SnippetUpdateServlet extends HttpServlet {

	/**
	 * POST:
	 *  - スニペット内容を更新し、必要に応じてグループ名も更新する。
	 */
	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		// 日本語入力を安全に扱うため文字コードを指定
		request.setCharacterEncoding("UTF-8");

		/* =========================
		 * 1) パラメータ取得
		 * ========================= */

		String idStr = request.getParameter("editSnippetId");
		String groupIdStr = request.getParameter("editGroupId");
		String groupTitle = request.getParameter("groupTitle");
		String title = request.getParameter("title");
		String code = request.getParameter("code");

		// スニペットIDが無い場合は処理できないため、
		// 編集画面へ戻す（保険）
		if (idStr == null || idStr.isBlank()) {
			response.sendRedirect(request.getContextPath() + "/codeForm");
			return;
		}

		int snippetId = Integer.parseInt(idStr);

		/* =========================
		 * 2) DAO 準備
		 * ========================= */

		CodeSnippetDAO snippetDao = new CodeSnippetDAO();
		SnippetGroupDAO groupDao = new SnippetGroupDAO();

		try {
			/* =========================
			 * 3) スニペット本体の更新
			 * ========================= */

			// title / code を更新
			// （null や空の扱いは DAO 側の実装に委ねる）
			snippetDao.updateSnippet(snippetId, title, code);

			/* =========================
			 * 4) groupId の確定
			 * ========================= */

			// hidden の groupId が来ない / 空の場合に備えて、
			// DBからスニペットを再取得して groupId を補完する
			Integer groupId = null;

			if (groupIdStr != null && !groupIdStr.isBlank()) {
				groupId = Integer.parseInt(groupIdStr);
			} else {
				CodeSnippet s = snippetDao.findById(snippetId);
				if (s != null)
					groupId = s.getGroupId();
			}

			/* =========================
			 * 5) グループ名の更新（任意）
			 * ========================= */

			// groupTitle が指定されており、かつ空でない場合のみ更新
			if (groupId != null && groupTitle != null) {
				String trimmed = groupTitle.trim();
				if (!trimmed.isEmpty()) {
					groupDao.updateTitle(groupId, trimmed);
				}
			}

		} catch (SQLException e) {
			// DBエラーは ServletException に包んで上位へ
			throw new ServletException(e);
		}

		/* =========================
		 * 6) 編集画面へリダイレクト
		 * ========================= */

		response.sendRedirect(request.getContextPath() + "/codeForm");
	}
}
