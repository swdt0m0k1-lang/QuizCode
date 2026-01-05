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
 * SnippetRestoreServlet
 * ------------------------------------------------------------
 * 役割:
 *  - 論理削除（deleted=true）されたスニペットを1件だけ復元する。
 *
 * このServletの位置づけ:
 *  - ゴミ箱機能における「スニペット単体の復元」専用Servlet。
 *  - グループ単位の復元とは分離し、責務を明確にしている。
 *
 * 復元対象:
 *  - code_snippets のうち deleted = TRUE のレコードのみ。
 *  - deleted = FALSE（既に有効なスニペット）は対象外。
 *
 * リクエストパラメータ:
 *  - snippetId : 必須。復元対象のスニペットID。
 *
 * レスポンス仕様:
 *  - 200 OK:
 *      正常に復元が行われた場合。
 *
 *  - 400 Bad Request:
 *      snippetId が無い / 空 / 数値でない。
 *
 *  - 404 Not Found:
 *      - 指定された snippetId が存在しない
 *      - または 既に復元済み（deleted=false）
 *
 * 設計上の考え方:
 *  - 復元の可否は DAO の更新件数で判断する。
 *  - Servlet 側ではビジネスロジックを持たず、
 *    制御フローとHTTPレスポンスの責務に専念する。
 */
@WebServlet("/SnippetRestoreServlet")
public class SnippetRestoreServlet extends HttpServlet {

	/**
	 * POST:
	 *  - 指定されたスニペットIDを論理削除状態から復元する。
	 *
	 * 注意:
	 *  - グループの deleted 状態は変更しない。
	 *  - グループ復元が必要な場合は別Servlet
	 *    （SnippetGroupRestoreServlet / SnippetRestoreAllServlet）を使用する。
	 */
	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		/* =========================
		 * 1) snippetId の取得・検証
		 * ========================= */

		String idStr = request.getParameter("snippetId");

		if (idStr == null || idStr.isBlank()) {
			// 必須パラメータ不足
			response.sendError(HttpServletResponse.SC_BAD_REQUEST, "snippetId required");
			return;
		}

		try {
			/* =========================
			 * 2) snippetId の数値変換
			 * ========================= */

			int snippetId = Integer.parseInt(idStr);

			/* =========================
			 * 3) 復元処理（DAO委譲）
			 * ========================= */

			CodeSnippetDAO dao = new CodeSnippetDAO();

			// deleted=true の行のみ更新される想定
			// 戻り値は更新された行数
			int updated = dao.restore(snippetId); // ★ SQLException が出る可能性あり

			if (updated == 0) {
				// - snippetId が存在しない
				// - 既に deleted=false（復元済み）
				// 上記いずれかの場合は復元不可
				response.sendError(
						HttpServletResponse.SC_NOT_FOUND,
						"snippet not found or already restored");
				return;
			}

			/* =========================
			 * 4) 正常終了
			 * ========================= */

			response.setStatus(HttpServletResponse.SC_OK);

		} catch (NumberFormatException e) {
			// 数値変換できない場合
			response.sendError(HttpServletResponse.SC_BAD_REQUEST, "invalid snippetId");

		} catch (SQLException e) {
			// ★ DAO例外は ServletException に包む（一覧Servletと同じ流儀）
			throw new ServletException("スニペットの復元に失敗しました", e);
		}
	}
}
