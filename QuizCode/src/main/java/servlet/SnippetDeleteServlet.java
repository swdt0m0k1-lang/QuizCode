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
 */
@WebServlet("/SnippetDeleteServlet")
public class SnippetDeleteServlet extends HttpServlet {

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
			int updated = dao.logicalDelete(snippetId);

			if (updated == 0) {
				// 対象なし or 既に削除済
				response.sendError(HttpServletResponse.SC_NOT_FOUND);
				return;
			}

			response.setStatus(HttpServletResponse.SC_NO_CONTENT); // 204

		} catch (NumberFormatException e) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST, "invalid snippetId");

		} catch (SQLException e) {
			throw new ServletException(e);
		}
	}
}
