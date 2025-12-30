package servlet;

import java.io.IOException;
import java.sql.SQLException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import dao.CodeSnippetDAO;

/**
 * スニペット完全削除 Servlet（物理削除）
 * - deleted=TRUE のものだけ削除（誤爆防止）
 * - 成功: 204
 * - 対象なし: 404
 */
@WebServlet("/SnippetHardDeleteServlet")
public class SnippetHardDeleteServlet extends HttpServlet {

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		String idParam = request.getParameter("snippetId");

		if (idParam == null || idParam.isBlank()) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST, "snippetId required");
			return;
		}

		try {
			int snippetId = Integer.parseInt(idParam);

			CodeSnippetDAO dao = new CodeSnippetDAO();
			int deleted = dao.hardDelete(snippetId);

			if (deleted == 0) {
				// 存在しない or まだ削除済みではない（deleted=FALSE）
				response.sendError(HttpServletResponse.SC_NOT_FOUND,
						"snippet not found or not deleted yet");
				return;
			}

			response.setStatus(HttpServletResponse.SC_NO_CONTENT); // 204

		} catch (NumberFormatException e) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST, "invalid snippetId");

		} catch (SQLException e) {
			throw new ServletException("スニペットの完全削除に失敗しました", e);
		}
	}
}
