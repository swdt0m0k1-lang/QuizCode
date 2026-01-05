// ファイル名: servlet/SnippetHardDeleteAllServlet.java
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

import dao.CodeSnippetDAO;
import util.DbUtil;

/**
 * SnippetHardDeleteAllServlet
 * ------------------------------------------------------------
 * 役割:
 *  - ゴミ箱に入っている「削除済みスニペット（deleted=true）」を
 *    グループ単位でまとめて物理削除する。
 *
 * このServletの位置づけ:
 *  - ゴミ箱専用の「最終削除」処理。
 *  - 通常画面からは呼ばれず、ゴミ箱UIからのみ実行される想定。
 *
 * 削除対象の条件（安全設計）:
 *  - 対象は code_snippets.deleted = TRUE のものだけ。
 *  - deleted = FALSE（有効なスニペット）は一切削除しない。
 *  - グループ自体が deleted = TRUE（＝ゴミ箱状態）でない場合は
 *    処理を拒否する（409 Conflict）。
 *
 * リクエストパラメータ:
 *  - groupId : 必須。対象グループID。
 *
 * レスポンス仕様:
 *  - 204 No Content:
 *      正常終了（削除対象が0件でも成功扱い）。
 *
 *  - 400 Bad Request:
 *      groupId が無い / 空 / 数値でない。
 *
 *  - 404 Not Found:
 *      指定された groupId が存在しない。
 *
 *  - 409 Conflict:
 *      グループがゴミ箱状態（deleted=true）ではない。
 *
 * 設計上の重要ポイント:
 *  - ★このServletは「削除済みスニペット」しか扱わない。
 *    → 有効データを誤って消さないための強い安全装置。
 *  - グループの存在確認・状態確認を必ず行ってから削除する。
 */
@WebServlet("/SnippetHardDeleteAllServlet")
public class SnippetHardDeleteAllServlet extends HttpServlet {

	/**
	 * POST:
	 *  - 指定グループ内の「削除済みスニペット」を全て物理削除する。
	 *
	 * 注意:
	 *  - この処理は取り消し不可。
	 *  - UI側で十分な確認を行ったうえで呼び出す前提。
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
			// 数値でなければ 400
			groupId = Integer.parseInt(groupIdParam);
		} catch (NumberFormatException e) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST, "invalid groupId");
			return;
		}

		/* =========================
		 * 2) DB接続（自動コミット）
		 * ========================= */

		try (Connection conn = DbUtil.getConnection()) {

			/* =========================
			 * 3) グループ存在確認
			 * ========================= */

			// groupId が存在しない場合のみ 404
			GroupState st = getGroupState(conn, groupId);
			if (!st.exists) {
				response.sendError(HttpServletResponse.SC_NOT_FOUND, "group not found");
				return;
			}

			/* =========================
			 * 4) 安全装置：ゴミ箱状態チェック
			 * ========================= */

			// ゴミ箱（deleted=true）以外のグループでは実行不可
			if (!st.deleted) {
				response.sendError(
						HttpServletResponse.SC_CONFLICT,
						"group is not deleted (not in trash)");
				return;
			}

			/* =========================
			 * 5) 削除済みスニペットの物理削除
			 * ========================= */

			// deleted=true のスニペットのみ物理削除
			// 0件でもエラーにはならない
			CodeSnippetDAO dao = new CodeSnippetDAO();
			dao.hardDeleteByGroupId(groupId);

			/* =========================
			 * 6) 正常終了
			 * ========================= */

			response.setStatus(HttpServletResponse.SC_NO_CONTENT);

		} catch (SQLException e) {
			throw new ServletException("スニペット一括完全削除に失敗しました", e);
		}
	}

	// -----------------------------
	// 内部クラス：グループ状態
	// -----------------------------

	/**
	 * グループの存在有無と deleted 状態を保持する。
	 *
	 * exists  : グループが存在するか
	 * deleted : グループがゴミ箱状態か
	 */
	private static class GroupState {
		boolean exists;
		boolean deleted;
	}

	/**
	 * 指定 groupId のグループ状態を取得する。
	 *
	 * 戻り値:
	 *  - exists=false : グループが存在しない
	 *  - exists=true  : グループが存在（deleted に状態が入る）
	 *
	 * 用途:
	 *  - 一括物理削除前の安全チェック。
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
}
