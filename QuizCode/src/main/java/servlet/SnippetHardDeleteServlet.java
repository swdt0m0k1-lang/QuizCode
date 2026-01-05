package servlet;

import java.io.IOException;
import java.sql.SQLException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import dao.CodeSnippetDAO;

/**
 * SnippetHardDeleteServlet
 * ------------------------------------------------------------
 * 役割:
 *  - スニペットを「完全にDBから削除」するためのServlet（物理削除）。
 *
 * このServletの位置づけ:
 *  - ゴミ箱機能の最終段階として使用される。
 *  - 通常の編集・削除画面からは直接呼ばれない想定。
 *
 * 安全設計（重要）:
 *  - 対象は deleted = TRUE（論理削除済み）のスニペットのみ。
 *  - deleted = FALSE（有効なスニペット）は絶対に削除しない。
 *    → 誤操作・バグによる「生データ消失」を防ぐための安全装置。
 *
 * リクエストパラメータ:
 *  - snippetId : 必須。物理削除対象のスニペットID。
 *
 * レスポンス仕様:
 *  - 204 No Content:
 *      正常に物理削除が完了した場合。
 *
 *  - 400 Bad Request:
 *      snippetId が無い / 空 / 数値でない。
 *
 *  - 404 Not Found:
 *      - 指定された snippetId が存在しない
 *      - または deleted = FALSE（まだ論理削除されていない）
 *
 * 設計上の考え方:
 *  - 削除可否の判定は DAO の更新件数で判断する。
 *  - Servlet 側では「削除できたかどうか」の制御のみに集中する。
 */
@WebServlet("/SnippetHardDeleteServlet")
public class SnippetHardDeleteServlet extends HttpServlet {

	/**
	 * POST:
	 *  - 指定されたスニペットIDのレコードを物理削除する。
	 *
	 * 注意:
	 *  - この処理は取り消し不可。
	 *  - UI側で十分な確認を行ったうえで呼び出す前提。
	 */
	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		/* =========================
		 * 1) パラメータ取得
		 * ========================= */

		String idParam = request.getParameter("snippetId");

		if (idParam == null || idParam.isBlank()) {
			// 必須パラメータ不足
			response.sendError(HttpServletResponse.SC_BAD_REQUEST, "snippetId required");
			return;
		}

		try {
			/* =========================
			 * 2) snippetId の検証
			 * ========================= */

			int snippetId = Integer.parseInt(idParam);

			/* =========================
			 * 3) 物理削除実行
			 * ========================= */

			CodeSnippetDAO dao = new CodeSnippetDAO();

			// deleted=TRUE の行のみ DELETE される想定
			// 戻り値は削除された行数
			int deleted = dao.hardDelete(snippetId);

			if (deleted == 0) {
				// - スニペットが存在しない
				// - または deleted=FALSE（まだ論理削除されていない）
				// 上記いずれかの場合は削除不可
				response.sendError(
						HttpServletResponse.SC_NOT_FOUND,
						"snippet not found or not deleted yet");
				return;
			}

			/* =========================
			 * 4) 正常終了
			 * ========================= */

			response.setStatus(HttpServletResponse.SC_NO_CONTENT); // 204

		} catch (NumberFormatException e) {
			// 数値変換できない場合
			response.sendError(HttpServletResponse.SC_BAD_REQUEST, "invalid snippetId");

		} catch (SQLException e) {
			// DBエラーはアプリケーション例外として上位に投げる
			throw new ServletException("スニペットの完全削除に失敗しました", e);
		}
	}
}
