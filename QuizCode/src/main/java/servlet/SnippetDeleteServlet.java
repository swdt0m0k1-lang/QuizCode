// ファイル名: servlet/SnippetDeleteServlet.java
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

@WebServlet("/SnippetDeleteServlet")
public class SnippetDeleteServlet extends HttpServlet {

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		String snippetIdStr = request.getParameter("snippetId");
		if (snippetIdStr == null || snippetIdStr.isBlank()) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST, "snippetId required");
			return;
		}

		final int snippetId;
		try {
			snippetId = Integer.parseInt(snippetIdStr);
		} catch (NumberFormatException e) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST, "invalid snippetId");
			return;
		}

		// ★2段階フラグ
		boolean confirmLast = "1".equals(request.getParameter("confirmLast")); // 最後1件でも削除を実行してよい
		boolean moveGroup = "1".equals(request.getParameter("moveGroup")); // グループもゴミ箱へ移動

		response.setContentType("application/json; charset=UTF-8");

		try (Connection conn = DbUtil.getConnection()) {
			conn.setAutoCommit(false);

			try {
				// 1) snippet の所属 groupId を取る（存在しないなら404）
				Integer groupId = findGroupIdBySnippet(conn, snippetId);
				if (groupId == null) {
					conn.rollback();
					response.sendError(HttpServletResponse.SC_NOT_FOUND, "snippet not found");
					return;
				}

				// 2) この削除が「最後の有効1件」か判定
				int activeCount = countActiveSnippets(conn, groupId); // deleted=false の数
				boolean isLastActiveDelete = (activeCount == 1) && isSnippetActive(conn, snippetId);

				// ★最後の1件で、まだ confirm してないなら「削除しない」で返す
				if (isLastActiveDelete && !confirmLast) {
					conn.rollback();
					String json = """
							{"needsConfirm":true,"groupId":%d,"snippetId":%d,"activeCount":%d}
							""".formatted(groupId, snippetId, activeCount);
					response.setStatus(HttpServletResponse.SC_OK);
					response.getWriter().write(json);
					return;
				}

				// 3) ここまで来たら削除を実行（論理削除）
				String sql = """
						UPDATE code_snippets
						   SET deleted = TRUE,
						       updated_at = CURRENT_TIMESTAMP
						 WHERE id = ?
						   AND deleted = FALSE
						""";
				try (PreparedStatement ps = conn.prepareStatement(sql)) {
					ps.setInt(1, snippetId);
					ps.executeUpdate();
				}

				// 4) 削除後の activeCount を返す
				int activeAfter = countActiveSnippets(conn, groupId);

				// 5) 「はい」選択時のみグループもゴミ箱へ移動（deleted=true）
				if (moveGroup) {
					String sqlGroup = """
							UPDATE snippet_groups
							   SET deleted = TRUE
							 WHERE id = ?
							   AND deleted = FALSE
							""";
					try (PreparedStatement ps = conn.prepareStatement(sqlGroup)) {
						ps.setInt(1, groupId);
						ps.executeUpdate();
					}
				}

				conn.commit();

				String json = """
						{"ok":true,"groupId":%d,"snippetId":%d,"activeCount":%d,"movedGroup":%s}
						""".formatted(groupId, snippetId, activeAfter, moveGroup ? "true" : "false");

				response.setStatus(HttpServletResponse.SC_OK);
				response.getWriter().write(json);

			} catch (SQLException e) {
				conn.rollback();
				throw e;
			} finally {
				conn.setAutoCommit(true);
			}

		} catch (SQLException e) {
			throw new ServletException("スニペット削除に失敗しました", e);
		}
	}

	private Integer findGroupIdBySnippet(Connection conn, int snippetId) throws SQLException {
		String sql = "SELECT group_id FROM code_snippets WHERE id = ?";
		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setInt(1, snippetId);
			try (ResultSet rs = ps.executeQuery()) {
				if (!rs.next())
					return null;
				return rs.getInt(1);
			}
		}
	}

	private boolean isSnippetActive(Connection conn, int snippetId) throws SQLException {
		String sql = "SELECT deleted FROM code_snippets WHERE id = ?";
		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setInt(1, snippetId);
			try (ResultSet rs = ps.executeQuery()) {
				if (!rs.next())
					return false;
				return !rs.getBoolean(1); // deleted=false が active
			}
		}
	}

	private int countActiveSnippets(Connection conn, int groupId) throws SQLException {
		String sql = "SELECT COUNT(*) FROM code_snippets WHERE group_id = ? AND deleted = FALSE";
		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setInt(1, groupId);
			try (ResultSet rs = ps.executeQuery()) {
				rs.next();
				return rs.getInt(1);
			}
		}
	}
}
