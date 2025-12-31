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
 * ゴミ箱用：グループを元に戻す（グループだけ）
 * - snippet_groups: deleted=true -> false
 * - code_snippets は触らない（ゴミ箱内で個別復元をしない方針）
 * - groupIdが存在しない場合のみ404
 * - 204
 */
@WebServlet("/SnippetGroupRestoreServlet")
public class SnippetGroupRestoreServlet extends HttpServlet {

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
				if (!existsGroup(conn, groupId)) {
					conn.rollback();
					response.sendError(HttpServletResponse.SC_NOT_FOUND, "group not found");
					return;
				}

				// ★deleted=true のグループだけ戻す（冪等）
				String sql = """
						UPDATE snippet_groups
						   SET deleted = FALSE
						 WHERE id = ?
						   AND deleted = TRUE
						""";
				try (PreparedStatement ps = conn.prepareStatement(sql)) {
					ps.setInt(1, groupId);
					ps.executeUpdate(); // 0でもOK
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
			throw new ServletException("グループ復元に失敗しました", e);
		}
	}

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
