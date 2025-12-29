package servlet;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import dao.CodeSnippetDAO;

@WebServlet("/SnippetReorderServlet")
public class SnippetReorderServlet extends HttpServlet {

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		request.setCharacterEncoding("UTF-8");

		String groupIdStr = request.getParameter("groupId");
		String orderStr = request.getParameter("order"); // "7,8,6,9"

		if (groupIdStr == null || groupIdStr.isBlank() || orderStr == null) {
			response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
			return;
		}

		int groupId;
		try {
			groupId = Integer.parseInt(groupIdStr);
		} catch (NumberFormatException e) {
			response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
			return;
		}

		List<Integer> ids = new ArrayList<>();
		for (String s : orderStr.split(",")) {
			s = s.trim();
			if (s.isEmpty())
				continue;
			try {
				ids.add(Integer.parseInt(s));
			} catch (NumberFormatException ignored) {
			}
		}

		if (ids.isEmpty()) {
			response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
			return;
		}

		CodeSnippetDAO dao = new CodeSnippetDAO();
		try {
			dao.updateSortOrders(groupId, ids);
		} catch (SQLException e) {
			throw new ServletException("並び順更新に失敗しました", e);
		}

		response.setStatus(HttpServletResponse.SC_OK);
	}
}
