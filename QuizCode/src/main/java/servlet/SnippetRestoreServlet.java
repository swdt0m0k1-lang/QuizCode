package servlet;

import java.io.IOException;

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
			dao.restore(snippetId);

			response.setStatus(HttpServletResponse.SC_OK);

		} catch (NumberFormatException e) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST, "invalid snippetId");
		}
	}
}
