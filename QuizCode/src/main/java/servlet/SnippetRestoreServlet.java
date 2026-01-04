package servlet;

import java.io.IOException;
import java.sql.SQLException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import dao.CodeSnippetDAO;

@WebServlet("/SnippetRestoreServlet")
public class SnippetRestoreServlet extends HttpServlet {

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
			int updated = dao.restore(snippetId); // ★ SQLException が出る可能性あり

			if (updated == 0) {
				// 既に復元済み or 存在しないID
				response.sendError(HttpServletResponse.SC_NOT_FOUND, "snippet not found or already restored");
				return;
			}

			response.setStatus(HttpServletResponse.SC_OK);

		} catch (NumberFormatException e) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST, "invalid snippetId");

		} catch (SQLException e) {
			// ★ DAO例外は ServletException に包む（一覧Servletと同じ流儀）
			throw new ServletException("スニペットの復元に失敗しました", e);
		}
	}
}
