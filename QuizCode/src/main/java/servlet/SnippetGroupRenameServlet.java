package servlet;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import dao.SnippetGroupDAO;

@WebServlet("/SnippetGroupRenameServlet")
public class SnippetGroupRenameServlet extends HttpServlet {

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {

		req.setCharacterEncoding("UTF-8");

		String groupIdParam = req.getParameter("groupId");
		String title = req.getParameter("title");
		if (title == null)
			title = "";

		int groupId;
		try {
			groupId = Integer.parseInt(groupIdParam);
		} catch (Exception e) {
			resp.sendError(400, "invalid groupId");
			return;
		}

		// ここで title のバリデーションをするなら入れる
		// 例: 長さ上限など

		try {
			new SnippetGroupDAO().updateTitle(groupId, title);
			resp.setStatus(204); // No Content
		} catch (Exception e) {
			e.printStackTrace();
			resp.sendError(500, "rename failed");
		}
	}
}
