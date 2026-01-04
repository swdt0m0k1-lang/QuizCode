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
 * グループ内「削除済み」を全復元
 * - code_snippets: deleted=true -> false
 * - snippet_groups: deleted=true -> false （★同期）
 * - 0件でもOK（204）
 * - groupIdが存在しない場合のみ404
 */
@WebServlet("/SnippetRestoreAllServlet")
public class SnippetRestoreAllServlet extends HttpServlet {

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
				// 1) group存在確認（無ければ404）
				if (!existsGroup(conn, groupId)) {
					conn.rollback();
					response.sendError(HttpServletResponse.SC_NOT_FOUND, "group not found");
					return;
				}

				// 2) スニペット復元（deleted=trueのみ）
				String sqlSnippets = """
						UPDATE code_snippets
						   SET deleted = FALSE,
						       updated_at = CURRENT_TIMESTAMP
						 WHERE group_id = ?
						   AND deleted = TRUE
						""";
				try (PreparedStatement ps = conn.prepareStatement(sqlSnippets)) {
					ps.setInt(1, groupId);
					ps.executeUpdate(); // 0でもOK
				}

				// 3) グループも復元（★同期：deleted=trueのみ）
				String sqlGroup = """
						UPDATE snippet_groups
						   SET deleted = FALSE
						 WHERE id = ?
						   AND deleted = TRUE
						""";
				try (PreparedStatement ps = conn.prepareStatement(sqlGroup)) {
					ps.setInt(1, groupId);
					ps.executeUpdate(); // 0でもOK
				}

				conn.commit();
				response.setStatus(HttpServletResponse.SC_NO_CONTENT); // 204

			} catch (SQLException e) {
				conn.rollback();
				throw e;
			} finally {
				conn.setAutoCommit(true);
			}

		} catch (SQLException e) {
			throw new ServletException("削除済の全復元に失敗しました", e);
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
