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

	private static final int MAX_SNIPPETS_PER_GROUP = 6;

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

		// ★追加：上限チェック（deleted含む総数）
		final int currentCount;
		try {
			currentCount = dao.countByGroupId(groupId);
		} catch (SQLException e) {
			throw new ServletException("SnippetAdd count failed", e);
		}

		if (currentCount >= MAX_SNIPPETS_PER_GROUP) {
			response.setStatus(HttpServletResponse.SC_CONFLICT); // 409
			response.setContentType("application/json; charset=UTF-8");
			response.getWriter().write(
					"{\"error\":\"limit\",\"max\":" + MAX_SNIPPETS_PER_GROUP +
							",\"current\":" + currentCount + "}");
			return;
		}

		// 空スニペットを1件追加
		CodeSnippet snippet = new CodeSnippet(
				0, groupId, "", "", false, null, null);

		try {
			dao.insert(snippet); // ★ここで snippet.id が採番される前提
		} catch (SQLException e) {
			throw new ServletException("SnippetAdd failed", e);
		}

		// JSONで返す（redirect禁止）
		response.setContentType("application/json; charset=UTF-8");
		response.getWriter().write("{\"snippetId\":" + snippet.getId() + "}");
	}
}
