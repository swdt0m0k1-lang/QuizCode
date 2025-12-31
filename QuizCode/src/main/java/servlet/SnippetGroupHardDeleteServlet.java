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
 * ゴミ箱用：グループ物理削除（最終段階）
 * 条件:
 * - group が deleted = TRUE の場合のみ
 * - 配下スニペットが 0 件のときのみ（先に全完全削除で空にする）
 */
@WebServlet("/SnippetGroupHardDeleteServlet")
public class SnippetGroupHardDeleteServlet extends HttpServlet {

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
			conn.setAutoCommit(false);
			try {
				GroupState st = getGroupState(conn, groupId);
				if (!st.exists) {
					conn.rollback();
					response.sendError(HttpServletResponse.SC_NOT_FOUND, "group not found");
					return;
				}
				if (!st.deleted) {
					conn.rollback();
					response.sendError(HttpServletResponse.SC_CONFLICT, "group is not deleted");
					return;
				}

				// まず削除済みスニペットは消せるだけ消す（冪等）
				CodeSnippetDAO snippetDAO = new CodeSnippetDAO();
				snippetDAO.hardDeleteByGroupId(groupId); // deleted=true のみ消える

				// 配下が残ってたら（deleted=false が残ってる or まだ件数がある）グループは消さない
				if (countSnippets(conn, groupId) != 0) {
					conn.rollback();
					response.sendError(HttpServletResponse.SC_CONFLICT, "snippets still exist in the group");
					return;
				}

				// グループ物理削除
				String sql = "DELETE FROM snippet_groups WHERE id = ? AND deleted = TRUE";
				try (PreparedStatement ps = conn.prepareStatement(sql)) {
					ps.setInt(1, groupId);
					ps.executeUpdate();
				}

				conn.commit();
				response.setStatus(HttpServletResponse.SC_NO_CONTENT);

			} catch (SQLException e) {
				conn.rollback();
				throw e;
			} finally {
				conn.setAutoCommit(true);
			}

		} catch (SQLException e) {
			throw new ServletException("グループ物理削除に失敗しました", e);
		}
	}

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
