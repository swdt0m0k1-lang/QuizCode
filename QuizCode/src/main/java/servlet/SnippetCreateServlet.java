package servlet;

import java.io.IOException;
import java.sql.SQLException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import dao.CodeSnippetDAO;

@WebServlet("/SnippetCreateServlet")
public class SnippetCreateServlet extends HttpServlet {

	private static final int MAX = 6;

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		request.setCharacterEncoding("UTF-8");

		String groupIdStr = request.getParameter("groupId");
		int groupId;
		try {
			groupId = Integer.parseInt(groupIdStr);
		} catch (Exception e) {
			response.setStatus(400);
			response.setContentType("application/json; charset=UTF-8");
			response.getWriter().write("{\"error\":\"bad_request\"}");
			return;
		}

		String title = request.getParameter("title");
		String code = request.getParameter("code");

		// ★空でもOK → null は "" に寄せる
		if (title == null)
			title = "";
		if (code == null)
			code = "";

		CodeSnippetDAO dao = new CodeSnippetDAO();

		try {
			// ★6件上限（サーバ側の最終防衛）
			// ここは運用に合わせて「deleted=false のみ」か「全件」か選べる
			// ひとまず「有効のみ」をカウントにしておく（deleted=true は枠外）
			int current = dao.countNotDeletedByGroupId(groupId);
			if (current >= MAX) {
				response.setStatus(409);
				response.setContentType("application/json; charset=UTF-8");
				response.getWriter().write(
						"{\"error\":\"limit\",\"max\":" + MAX + ",\"current\":" + current + "}");
				return;
			}

			int snippetId = dao.insertAndGetId(groupId, title, code);

			// updated_at を返せるなら返す（DAO側で取る/取れないなら null でもOK）
			String updatedAt = dao.findUpdatedAtById(snippetId); // 無ければこの行は消してOK

			response.setStatus(200);
			response.setContentType("application/json; charset=UTF-8");
			response.getWriter().write(
					"{\"snippetId\":" + snippetId
							+ (updatedAt != null ? ",\"updatedAt\":\"" + escapeJson(updatedAt) + "\"" : "") + "}");

		} catch (SQLException e) {
			throw new ServletException(e);
		}
	}

	private String escapeJson(String s) {
		return s.replace("\\", "\\\\").replace("\"", "\\\"");
	}
}
