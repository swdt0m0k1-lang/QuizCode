package servlet;

import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import dao.CodeSnippetDAO;
import dao.SnippetGroupDAO;
import util.DbUtil;

/**
 * SnippetGroupDeleteServlet
 * ------------------------------------------------------------
 * 役割:
 *  - スニペットグループを「ゴミ箱へ移動」するための論理削除処理を行う。
 *
 * 処理内容（このServletが保証すること）:
 *  - SNIPPET_GROUPS.DELETED を TRUE にする（未削除のときのみ）。
 *  - 配下の CODE_SNIPPETS はすべて DELETED=TRUE にする（FALSEのみ更新）。
 *  - グループ配下にスニペットが0件でも正常に処理できる。
 *
 * リクエスト仕様:
 *  - groupId : 必須。削除対象のグループID。
 *
 * レスポンス仕様:
 *  - 204 No Content:
 *      正常に削除（論理削除）が完了した場合。
 *      ※ 返却ボディは無し。
 *
 *  - 400 Bad Request:
 *      groupId が無い / 空 / 数値でない。
 *
 *  - 404 Not Found:
 *      指定された groupId が存在しない。
 *
 * 設計上のポイント:
 *  - グループ削除と配下スニペット削除を1トランザクションで実行し、
 *    途中で失敗した場合は rollback して整合性を守る。
 *  - 実際のDB操作は DAO に委譲し、Servlet は制御フローに集中している。
 */
@WebServlet("/SnippetGroupDeleteServlet")
public class SnippetGroupDeleteServlet extends HttpServlet {

	/**
	 * POST:
	 *  - 指定されたグループIDに対して、グループ＋配下スニペットを
	 *    まとめて論理削除（ゴミ箱移動）する。
	 */
	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		/* =========================
		 * 1) groupId の取得・検証
		 * ========================= */

		String groupIdParam = request.getParameter("groupId");
		if (groupIdParam == null || groupIdParam.isBlank()) {
			// 必須パラメータが無い
			response.sendError(HttpServletResponse.SC_BAD_REQUEST, "groupId required");
			return;
		}

		final int groupId;
		try {
			// 数値に変換できない場合は 400
			groupId = Integer.parseInt(groupIdParam);
		} catch (NumberFormatException e) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST, "invalid groupId");
			return;
		}

		/* =========================
		 * 2) DAO 準備
		 * ========================= */

		SnippetGroupDAO groupDAO = new SnippetGroupDAO();
		CodeSnippetDAO snippetDAO = new CodeSnippetDAO();

		/* =========================
		 * 3) トランザクション開始
		 * ========================= */

		try (Connection conn = DbUtil.getConnection()) {
			// 手動コミットに切り替え
			conn.setAutoCommit(false);

			try {
				/* =========================
				 * 4) グループ存在確認
				 * ========================= */

				// 存在しない groupId のみ 404 を返す
				if (!groupDAO.existsById(conn, groupId)) {
					conn.rollback();
					response.sendError(HttpServletResponse.SC_NOT_FOUND, "group not found");
					return;
				}

				/* =========================
				 * 5) 配下スニペットの論理削除
				 * ========================= */

				// 配下のスニペットをすべて論理削除する
				// - deleted=false の行のみ更新
				// - スニペットが0件でもエラーにはならない
				snippetDAO.logicalDeleteByGroupId(conn, groupId);

				/* =========================
				 * 6) グループ本体の論理削除
				 * ========================= */

				// グループ自体も論理削除（未削除のときだけ更新）
				groupDAO.logicalDelete(conn, groupId);

				/* =========================
				 * 7) コミット & 正常終了
				 * ========================= */

				conn.commit();

				// 正常終了時はボディ無しで 204 を返す
				response.setStatus(HttpServletResponse.SC_NO_CONTENT);

			} catch (SQLException e) {
				// 途中で失敗した場合は必ずロールバック
				conn.rollback();
				throw e;
			} finally {
				// コネクション再利用を考慮して autoCommit を元に戻す
				conn.setAutoCommit(true);
			}

		} catch (SQLException e) {
			// DB関連の例外は ServletException に包んで上位へ
			throw new ServletException("グループ一括論理削除に失敗しました", e);
		}
	}
}
