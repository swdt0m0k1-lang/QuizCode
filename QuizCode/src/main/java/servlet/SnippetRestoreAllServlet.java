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
 * SnippetRestoreAllServlet
 * ------------------------------------------------------------
 * 役割:
 *  - 指定されたグループ内の「削除済みデータ」をすべて復元する。
 *
 * 復元対象:
 *  - code_snippets:
 *      deleted = TRUE → FALSE
 *      （updated_at も CURRENT_TIMESTAMP に更新）
 *
 *  - snippet_groups:
 *      deleted = TRUE → FALSE
 *      ★スニペット復元と同期してグループも復元する
 *
 * このServletの設計方針:
 *  - 「グループ単位でまとめて元に戻す」ための操作を提供する。
 *  - 個別復元ではなく、ゴミ箱画面などからの一括復元を想定。
 *
 * リクエストパラメータ:
 *  - groupId : 必須。復元対象のグループID。
 *
 * レスポンス仕様:
 *  - 204 No Content:
 *      正常終了。
 *      ※ 削除済みスニペットが0件でも成功扱い。
 *
 *  - 400 Bad Request:
 *      groupId が無い / 空 / 数値でない。
 *
 *  - 404 Not Found:
 *      指定された groupId が存在しない場合のみ。
 *
 * トランザクション:
 *  - スニペット復元とグループ復元を同一トランザクションで実行。
 *  - 途中で失敗した場合は rollback し、状態不整合を防ぐ。
 */
@WebServlet("/SnippetRestoreAllServlet")
public class SnippetRestoreAllServlet extends HttpServlet {

	/**
	 * POST:
	 *  - 指定グループ内の削除済みスニペットをすべて復元し、
	 *    それに合わせてグループ自体も復元する。
	 *
	 * 注意:
	 *  - 既に復元済み（deleted=false）のデータは対象外。
	 *  - 冪等性があり、複数回呼ばれても問題が起きない。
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
			// 数値変換できない場合は 400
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
				 * 4) スニペット一括復元
				 * ========================= */

				// deleted=true のスニペットのみ復元する
				String sqlSnippets = """
						UPDATE code_snippets
						   SET deleted = FALSE,
						       updated_at = CURRENT_TIMESTAMP
						 WHERE group_id = ?
						   AND deleted = TRUE
						""";
				try (PreparedStatement ps = conn.prepareStatement(sqlSnippets)) {
					ps.setInt(1, groupId);
					ps.executeUpdate(); // 0件でも正常扱い
				}

				/* =========================
				 * 5) グループ復元（同期）
				 * ========================= */

				// スニペット復元に合わせてグループも復元する
				// deleted=true の場合のみ更新（冪等）
				String sqlGroup = """
						UPDATE snippet_groups
						   SET deleted = FALSE
						 WHERE id = ?
						   AND deleted = TRUE
						""";
				try (PreparedStatement ps = conn.prepareStatement(sqlGroup)) {
					ps.setInt(1, groupId);
					ps.executeUpdate(); // 0件でもOK
				}

				/* =========================
				 * 6) コミット & 正常終了
				 * ========================= */

				conn.commit();
				response.setStatus(HttpServletResponse.SC_NO_CONTENT); // 204

			} catch (SQLException e) {
				// 途中で例外が発生した場合は必ずロールバック
				conn.rollback();
				throw e;
			} finally {
				// コネクション再利用を考慮して autoCommit を元に戻す
				conn.setAutoCommit(true);
			}

		} catch (SQLException e) {
			throw new ServletException("削除済の全復元に失敗しました", e);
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
	 *  - 存在しない groupId に対してのみ 404 を返すための判定。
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
