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
 * グループ単位の論理削除 Servlet
 * - グループを「削除済み（ゴミ箱）」へ移す（SNIPPET_GROUPS.DELETED=TRUE）
 * - 配下 CODE_SNIPPETS は全て DELETED=TRUE にする（FALSEのみ更新）
 * - 0件グループでもOK（204）
 * - 存在しない groupId は 404
 */
@WebServlet("/SnippetGroupDeleteServlet")
public class SnippetGroupDeleteServlet extends HttpServlet {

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

		SnippetGroupDAO groupDAO = new SnippetGroupDAO();
		CodeSnippetDAO snippetDAO = new CodeSnippetDAO();

		try (Connection conn = DbUtil.getConnection()) {
			conn.setAutoCommit(false);

			try {
				// 1) 存在確認（存在しないIDだけ404）
				if (!groupDAO.existsById(conn, groupId)) {
					conn.rollback();
					response.sendError(HttpServletResponse.SC_NOT_FOUND, "group not found");
					return;
				}

				// 2) 配下スニペットを論理削除（FALSEのみ、0件でもOK）
				snippetDAO.logicalDeleteByGroupId(conn, groupId);

				// 3) グループ本体を論理削除（未削除のときだけ）
				groupDAO.logicalDelete(conn, groupId);

				conn.commit();
				response.setStatus(HttpServletResponse.SC_NO_CONTENT); // 204

			} catch (SQLException e) {
				conn.rollback();
				throw e;
			} finally {
				conn.setAutoCommit(true);
			}

		} catch (SQLException e) {
			throw new ServletException("グループ一括論理削除に失敗しました", e);
		}
	}
}
