package servlet;

import java.io.IOException;
import java.sql.SQLException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import dao.CodeSnippetDAO;
import dao.SnippetGroupDAO;
import model.CodeSnippet;

@WebServlet("/SnippetUpdateServlet")
public class SnippetUpdateServlet extends HttpServlet {

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		request.setCharacterEncoding("UTF-8");

		String idStr = request.getParameter("editSnippetId");
		String groupIdStr = request.getParameter("editGroupId");
		String groupTitle = request.getParameter("groupTitle");
		String title = request.getParameter("title");
		String code = request.getParameter("code");

		if (idStr == null || idStr.isBlank()) {
			response.sendRedirect(request.getContextPath() + "/codeForm");
			return;
		}

		int snippetId = Integer.parseInt(idStr);

		CodeSnippetDAO snippetDao = new CodeSnippetDAO();
		SnippetGroupDAO groupDao = new SnippetGroupDAO();

		try {
			// 1) スニペット更新
			snippetDao.updateSnippet(snippetId, title, code);

			// 2) groupId を確定（hiddenが来ない/空の時に備えてDBから引く）
			Integer groupId = null;

			if (groupIdStr != null && !groupIdStr.isBlank()) {
				groupId = Integer.parseInt(groupIdStr);
			} else {
				CodeSnippet s = snippetDao.findById(snippetId);
				if (s != null)
					groupId = s.getGroupId();
			}

			// 3) グループ名更新（空は更新しない）
			if (groupId != null && groupTitle != null) {
				String trimmed = groupTitle.trim();
				if (!trimmed.isEmpty()) {
					groupDao.updateTitle(groupId, trimmed);
				}
			}

		} catch (SQLException e) {
			throw new ServletException(e);
		}

		// ★ここが404の原因だった：/codeForm に戻す
		response.sendRedirect(request.getContextPath() + "/codeForm");
	}
}
