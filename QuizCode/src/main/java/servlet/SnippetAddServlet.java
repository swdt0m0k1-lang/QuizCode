package servlet;

import java.io.IOException;
import java.sql.SQLException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import dao.CodeSnippetDAO;
import model.CodeSnippet;

@WebServlet("/SnippetAddServlet")
public class SnippetAddServlet extends HttpServlet {

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		request.setCharacterEncoding("UTF-8");

		String groupIdParam = request.getParameter("groupId");
		if (groupIdParam == null || groupIdParam.isBlank()) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST, "groupId is required");
			return;
		}

		int groupId;
		try {
			groupId = Integer.parseInt(groupIdParam);
		} catch (NumberFormatException e) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST, "groupId is invalid");
			return;
		}

		CodeSnippetDAO dao = new CodeSnippetDAO();

		// 空スニペットを1件追加
		CodeSnippet snippet = new CodeSnippet(
				0,
				groupId,
				"",
				"",
				false,
				null,
				null);

		try {
			dao.insert(snippet); // ★ここで snippet.id が採番される前提（あなたのDAOはOK）
		} catch (SQLException e) {
			throw new ServletException("SnippetAdd failed", e);
		}

		// JSONで返す（redirect禁止）
		response.setContentType("application/json; charset=UTF-8");
		response.getWriter().write("{\"snippetId\":" + snippet.getId() + "}");
	}
}
