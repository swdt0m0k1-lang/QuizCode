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
 * コードグループ単位の論理削除 Servlet
 * 同じグループIDを持つ全スニペットを論理削除
 */
@WebServlet("/SnippetGroupDeleteServlet")
public class SnippetGroupDeleteServlet extends HttpServlet {

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		String groupIdParam = request.getParameter("groupId");

		if (groupIdParam == null || groupIdParam.isBlank()) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST, "groupId required");
			return;
		}

		try {
			int groupId = Integer.parseInt(groupIdParam);

			CodeSnippetDAO dao = new CodeSnippetDAO();
			int updated = dao.logicalDeleteByGroupId(groupId);

			if (updated == 0) {
				// 対象なしまたは既に削除済み
				response.sendError(HttpServletResponse.SC_NOT_FOUND);
				return;
			}

			// 成功時は204 No Content
			response.setStatus(HttpServletResponse.SC_NO_CONTENT);

		} catch (NumberFormatException e) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST, "invalid groupId");
		} catch (SQLException e) {
			throw new ServletException(e);
		}
	}
}
