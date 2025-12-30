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
 * スニペット論理削除 Servlet
 * POST /SnippetDeleteServlet
 * param: snippetId
 */
@WebServlet("/SnippetDeleteServlet")
public class SnippetDeleteServlet extends HttpServlet {

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		String idStr = request.getParameter("snippetId");

		if (idStr == null || idStr.isBlank()) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST, "snippetId required");
			return;
		}

		try {
			int snippetId = Integer.parseInt(idStr);

			CodeSnippetDAO dao = new CodeSnippetDAO();
			int updated = dao.logicalDelete(snippetId);

			if (updated == 0) {
				// 存在しない or すでに削除済
				response.sendError(HttpServletResponse.SC_NOT_FOUND, "snippet not found or already deleted");
				return;
			}

			// 成功：204 No Content（bodyなし）
			response.setStatus(HttpServletResponse.SC_NO_CONTENT);

		} catch (NumberFormatException e) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST, "invalid snippetId");

		} catch (SQLException e) {
			// restore と同じ流儀：ServletException に包んでメッセージを付ける
			throw new ServletException("スニペットの削除に失敗しました", e);
		}
	}
}
