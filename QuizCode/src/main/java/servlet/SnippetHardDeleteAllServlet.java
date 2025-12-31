package servlet;

import java.io.IOException;
import java.sql.SQLException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import dao.CodeSnippetDAO;

@WebServlet("/SnippetHardDeleteAllServlet")
public class SnippetHardDeleteAllServlet extends HttpServlet {

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		String groupIdStr = request.getParameter("groupId");
		if (groupIdStr == null || groupIdStr.isBlank()) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST, "groupId required");
			return;
		}

		try {
			int groupId = Integer.parseInt(groupIdStr);

			CodeSnippetDAO dao = new CodeSnippetDAO();
			dao.hardDeleteByGroupId(groupId);

			// 完全削除は 204 が気持ちいい
			response.setStatus(HttpServletResponse.SC_NO_CONTENT);

		} catch (NumberFormatException e) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST, "invalid groupId");

		} catch (SQLException e) {
			throw new ServletException("スニペット一括完全削除に失敗しました", e);
		}
	}
}
