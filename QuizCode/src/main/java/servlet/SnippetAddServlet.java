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

		final int groupId;
		try {
			groupId = Integer.parseInt(groupIdParam);
		} catch (NumberFormatException e) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST, "groupId is invalid");
			return;
		}

		// ★空でも "" として受け取ってOK（要件）
		String title = request.getParameter("title");
		String code = request.getParameter("code");
		if (title == null)
			title = "";
		if (code == null)
			code = "";

		// ★整形はお好み（空を許すなら trim() は付けない方が安全）
		String formattedCode = code
				.replace("\t", "    ")
				.replaceAll(" +\n", "\n");
		// formattedCode = formattedCode.trim(); // ←空白だけも消えるので要件次第

		CodeSnippetDAO dao = new CodeSnippetDAO();

		final int currentCount;
		try {
			// ★deleted含む総数で上限を統一するなら countByGroupId()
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

		CodeSnippet snippet = new CodeSnippet(
				0, groupId, title, formattedCode, false, null, null);

		try {
			dao.insert(snippet); // ★insert後に snippet.getId() が取れる実装が前提
		} catch (SQLException e) {
			throw new ServletException("SnippetAdd failed", e);
		}

		response.setContentType("application/json; charset=UTF-8");
		// updatedAt も返せるなら返した方がUIが安定（daoが取得できるなら）
		response.getWriter().write("{\"snippetId\":" + snippet.getId() + "}");
	}
}
