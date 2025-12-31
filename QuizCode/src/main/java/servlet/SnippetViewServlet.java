package servlet;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import dao.CodeSnippetDAO;
import model.CodeSnippet;

@WebServlet("/snippetView")
public class SnippetViewServlet extends HttpServlet {

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		String idParam = request.getParameter("snippetId");
		if (idParam == null || idParam.isBlank()) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST, "snippetId is required");
			return;
		}

		final int snippetId;
		try {
			snippetId = Integer.parseInt(idParam);
		} catch (NumberFormatException e) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST, "snippetId must be a number");
			return;
		}

		// /snippetView?snippetId=1&includeDeleted=1
		boolean includeDeleted = "1".equals(request.getParameter("includeDeleted"));

		try {
			CodeSnippetDAO dao = new CodeSnippetDAO();
			CodeSnippet s = dao.findById(snippetId);

			if (s == null) {
				response.sendError(HttpServletResponse.SC_NOT_FOUND);
				return;
			}

			if (!includeDeleted && s.isDeleted()) {
				response.sendError(HttpServletResponse.SC_NOT_FOUND);
				return;
			}

			response.setCharacterEncoding("UTF-8");
			response.setContentType("application/json; charset=UTF-8");
			response.setHeader("Cache-Control", "no-store");

			String updatedAt = (s.getUpdatedAt() == null) ? "-" : s.getUpdatedAt().toString();

			String json = "{"
					+ "\"id\":" + s.getId() + ","
					+ "\"groupId\":" + s.getGroupId() + ","
					+ "\"title\":\"" + escJson(s.getTitle()) + "\","
					+ "\"code\":\"" + escJson(s.getCode()) + "\","
					+ "\"deleted\":" + s.isDeleted() + ","
					+ "\"updatedAt\":\"" + escJson(updatedAt) + "\""
					+ "}";

			response.getWriter().write(json);

		} catch (Exception e) {
			throw new ServletException(e);
		}
	}

	private String escJson(String s) {
		if (s == null)
			return "";
		return s.replace("\\", "\\\\")
				.replace("\"", "\\\"")
				.replace("\r", "\\r")
				.replace("\n", "\\n")
				.replace("\t", "\\t");
	}
}
