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
 * ゴミ箱用：グループ内「削除済みスニペット」を全て物理削除
 * - code_snippets: deleted=true のみ DELETE
 * - groupId が存在しない場合のみ 404
 * - group が deleted=true（＝ゴミ箱）でない場合は 409（安全装置）
 * - 0件でもOK（204）
 */
@WebServlet("/SnippetHardDeleteAllServlet")
public class SnippetHardDeleteAllServlet extends HttpServlet {

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		String groupIdParam = request.getParameter("groupId");
		if (groupIdParam == null || groupIdParam.isBlank()) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST, "groupId required");
			return;
		}

		final int groupId;
		try {
			groupId = Integer.parseInt(groupIdParam);
		} catch (NumberFormatException e) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST, "invalid groupId");
			return;
		}

		try (Connection conn = DbUtil.getConnection()) {

			// 1) group存在確認（無ければ404）
			GroupState st = getGroupState(conn, groupId);
			if (!st.exists) {
				response.sendError(HttpServletResponse.SC_NOT_FOUND, "group not found");
				return;
			}

			// 2) 安全装置：ゴミ箱（deleted=true）以外では実行させない
			if (!st.deleted) {
				response.sendError(HttpServletResponse.SC_CONFLICT, "group is not deleted (not in trash)");
				return;
			}

			// 3) 削除済みスニペットだけ物理削除（0件でもOK）
			CodeSnippetDAO dao = new CodeSnippetDAO();
			dao.hardDeleteByGroupId(groupId);

			// 4) 204
			response.setStatus(HttpServletResponse.SC_NO_CONTENT);

		} catch (SQLException e) {
			throw new ServletException("スニペット一括完全削除に失敗しました", e);
		}
	}

	// -----------------------------
	// 内部：グループ状態（存在/削除フラグ）
	// -----------------------------
	private static class GroupState {
		boolean exists;
		boolean deleted;
	}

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
