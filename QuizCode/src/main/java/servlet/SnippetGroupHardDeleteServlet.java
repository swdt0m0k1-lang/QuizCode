// ファイル名: servlet/SnippetGroupHardDeleteServlet.java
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
 * SnippetGroupHardDeleteServlet
 * ------------------------------------------------------------
 * 役割:
 *  - ゴミ箱（論理削除済み）に入っているスニペットグループを
 *    「完全にDBから削除する」ための最終段階Servlet。
 *
 * このServletの位置づけ:
 *  - 通常操作では呼ばれない。
 *  - ゴミ箱画面などから「完全削除」を選択したときのみ実行される想定。
 *
 * 実行条件（非常に重要）:
 *  1. 対象グループが存在すること
 *  2. グループが deleted = TRUE（＝ゴミ箱状態）であること
 *  3. 配下の code_snippets が 0 件であること
 *
 * 重要な安全設計:
 *  - ★このServletはスニペットを一切削除しない
 *    → スニペットを誤って巻き込んで消すことを防ぐため。
 *  - 「配下0件」でなければ必ず失敗（409）にする。
 *
 * リクエストパラメータ:
 *  - groupId : 必須。物理削除対象のグループID
 *
 * レスポンス仕様:
 *  - 204 No Content:
 *      正常に物理削除が完了した場合
 *
 *  - 400 Bad Request:
 *      groupId が無い / 空 / 数値でない
 *
 *  - 404 Not Found:
 *      指定された groupId が存在しない
 *
 *  - 409 Conflict:
 *      - グループが deleted = FALSE（まだゴミ箱に入っていない）
 *      - 配下スニペットが1件以上存在する
 *
 * トランザクション:
 *  - 状態確認と DELETE を同一トランザクションで行い、
 *    途中で失敗した場合は rollback して安全性を保つ。
 */
@WebServlet("/SnippetGroupHardDeleteServlet")
public class SnippetGroupHardDeleteServlet extends HttpServlet {

	/**
	 * POST:
	 *  - ゴミ箱状態のスニペットグループを物理削除する。
	 *
	 * 注意:
	 *  - この処理は「取り消し不可」。
	 *  - 呼び出し側（UI）で十分な警告・確認を行う前提。
	 */
	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		/* =========================
		 * 1) groupId の取得・検証
		 * ========================= */

		String groupIdParam = request.getParameter("groupId");
		if (groupIdParam == null || groupIdParam.isBlank()) {
			// 必須パラメータ不足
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
			// 手動コミットに切り替え
			conn.setAutoCommit(false);
			try {
				/* =========================
				 * 3) グループ状態の取得
				 * ========================= */

				// グループの存在有無・deleted状態を取得
				GroupState st = getGroupState(conn, groupId);

				// 存在しない場合は 404
				if (!st.exists) {
					conn.rollback();
					response.sendError(HttpServletResponse.SC_NOT_FOUND, "group not found");
					return;
				}

				// ゴミ箱状態でない場合は物理削除不可
				if (!st.deleted) {
					conn.rollback();
					response.sendError(HttpServletResponse.SC_CONFLICT, "group is not deleted");
					return;
				}

				/* =========================
				 * 4) 配下スニペット件数チェック
				 * ========================= */

				// ★deleted=true / false を問わず「総数」が 0 件であることが条件
				// → スニペットが1件でも残っているグループは物理削除しない
				if (countSnippets(conn, groupId) != 0) {
					conn.rollback();
					response.sendError(HttpServletResponse.SC_CONFLICT,
							"snippets still exist in the group");
					return;
				}

				/* =========================
				 * 5) グループ物理削除
				 * ========================= */

				// deleted = TRUE のグループのみ削除対象とする
				String sql = "DELETE FROM snippet_groups WHERE id = ? AND deleted = TRUE";
				try (PreparedStatement ps = conn.prepareStatement(sql)) {
					ps.setInt(1, groupId);
					ps.executeUpdate();
				}

				/* =========================
				 * 6) コミット & 正常終了
				 * ========================= */

				conn.commit();
				response.setStatus(HttpServletResponse.SC_NO_CONTENT);

			} catch (SQLException e) {
				// 途中で例外が起きた場合は必ずロールバック
				conn.rollback();
				throw e;
			} finally {
				// コネクション再利用を考慮して autoCommit を元に戻す
				conn.setAutoCommit(true);
			}

		} catch (SQLException e) {
			throw new ServletException("グループ物理削除に失敗しました", e);
		}
	}

	/**
	 * グループの存在有無と deleted 状態を保持するための内部クラス。
	 *
	 * exists  : グループが存在するか
	 * deleted : グループが論理削除済みか
	 */
	private static class GroupState {
		boolean exists;
		boolean deleted;
	}

	/**
	 * 指定 groupId の状態（存在有無 / deleted）を取得する。
	 *
	 * 戻り値:
	 *  - exists=false : グループが存在しない
	 *  - exists=true  : グループが存在する（deleted に状態が入る）
	 *
	 * 用途:
	 *  - 物理削除前の安全チェックに使用。
	 */
	private GroupState getGroupState(Connection conn, int groupId) throws SQLException {
		String sql = "SELECT deleted FROM snippet_groups WHERE id = ?";
		GroupState st = new GroupState();
		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setInt(1, groupId);
			try (ResultSet rs = ps.executeQuery()) {
				if (!rs.next()) {
					st.exists = false;
					return st;
				}
				st.exists = true;
				st.deleted = rs.getBoolean("deleted");
				return st;
			}
		}
	}

	/**
	 * 指定 groupId に属するスニペットの総数を返す。
	 *
	 * 注意:
	 *  - deleted=true / false を区別しない。
	 *  - 「グループ配下に何か残っているか」の判定専用。
	 *
	 * 用途:
	 *  - 物理削除の最終安全チェック。
	 */
	private int countSnippets(Connection conn, int groupId) throws SQLException {
		String sql = "SELECT COUNT(*) FROM code_snippets WHERE group_id = ?";
		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setInt(1, groupId);
			try (ResultSet rs = ps.executeQuery()) {
				rs.next();
				return rs.getInt(1);
			}
		}
	}
}
