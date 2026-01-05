package servlet;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import util.DbUtil;

/**
 * SnippetGroupRestoreServlet
 * ------------------------------------------------------------
 * 役割:
 *  - ゴミ箱（論理削除済み）にあるスニペットグループを「元に戻す」。
 *
 * このServletの設計方針:
 *  - 復元対象は「グループ本体のみ」。
 *  - 配下の code_snippets には一切触らない。
 *    （スニペットはゴミ箱内で個別に復元する方針）
 *
 * 処理内容:
 *  - snippet_groups.deleted = TRUE → FALSE に更新する。
 *  - 既に deleted = FALSE の場合は何もしない（冪等）。
 *
 * リクエストパラメータ:
 *  - groupId : 必須。復元対象のグループID。
 *
 * レスポンス仕様:
 *  - 204 No Content:
 *      正常に処理が完了した場合。
 *      ※ 更新件数が 0 件でも成功扱い。
 *
 *  - 400 Bad Request:
 *      groupId が無い / 空 / 数値でない。
 *
 *  - 404 Not Found:
 *      指定された groupId が存在しない。
 *
 * トランザクション:
 *  - 存在確認と復元処理を同一トランザクションで実行。
 *  - 途中で失敗した場合は rollback し、整合性を保つ。
 */
@WebServlet("/SnippetGroupRestoreServlet")
public class SnippetGroupRestoreServlet extends HttpServlet {

	/**
	 * POST:
	 *  - 指定されたグループIDをゴミ箱状態から復元する。
	 *
	 * 注意:
	 *  - 配下スニペットは自動では復元されない。
	 *  - UI側で「スニペットは別途復元が必要」なことを明示する前提。
	 */
	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		/* =========================
		 * 1) groupId の取得・検証
		 * ========================= */

		String groupIdParam = request.getParameter("groupId");
		if (groupIdParam == null || groupIdParam.isBlank()) {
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
		 * 2) トランザクション開始
		 * ========================= */

		try (Connection conn = DbUtil.getConnection()) {
			conn.setAutoCommit(false);
			try {
				/* =========================
				 * 3) グループ存在確認
				 * ========================= */

				// groupId が存在しない場合のみ 404
				if (!existsGroup(conn, groupId)) {
					conn.rollback();
					response.sendError(HttpServletResponse.SC_NOT_FOUND, "group not found");
					return;
				}

				/* =========================
				 * 4) グループ復元（論理削除解除）
				 * ========================= */

				// ★deleted=true のグループだけを対象に復元する
				//    既に deleted=false の場合は何もしない（冪等）
				String sql = """
						UPDATE snippet_groups
						   SET deleted = FALSE
						 WHERE id = ?
						   AND deleted = TRUE
						""";
				try (PreparedStatement ps = conn.prepareStatement(sql)) {
					ps.setInt(1, groupId);
					ps.executeUpdate(); // 更新件数が 0 件でも正常扱い
				}

				/* =========================
				 * 5) コミット & 正常終了
				 * ========================= */

				conn.commit();
				response.setStatus(HttpServletResponse.SC_NO_CONTENT);

			} catch (SQLException e) {
				// 途中で例外が発生した場合は必ずロールバック
				conn.rollback();
				throw e;
			} finally {
				// コネクション再利用を考慮して autoCommit を元に戻す
				conn.setAutoCommit(true);
			}
		} catch (SQLException e) {
			throw new ServletException("グループ復元に失敗しました", e);
		}
	}

	/**
	 * 指定された groupId のグループが存在するかどうかを確認する。
	 *
	 * 戻り値:
	 *  - true  : グループが存在する
	 *  - false : グループが存在しない
	 *
	 * 用途:
	 *  - 存在しない groupId に対して 404 を返すための判定。
	 */
	private boolean existsGroup(Connection conn, int groupId) throws SQLException {
		String sql = "SELECT 1 FROM snippet_groups WHERE id = ?";
		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setInt(1, groupId);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next();
			}
		}
	}
}
