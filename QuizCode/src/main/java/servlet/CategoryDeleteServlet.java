package servlet;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import dao.CategoryDAO;

@WebServlet("/CategoryDeleteServlet")
public class CategoryDeleteServlet extends HttpServlet {

	private static final int UNCATEGORIZED_ID = 1;

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		request.setCharacterEncoding("UTF-8");

		int id;
		try {
			id = Integer.parseInt(request.getParameter("id"));
		} catch (Exception e) {
			response.sendRedirect(request.getContextPath() + "/index");
			return;
		}

		// 未分類は削除不可
		if (id == UNCATEGORIZED_ID) {
			request.getSession().setAttribute("flash", "「未分類」は削除できません");
			response.sendRedirect(request.getContextPath() + "/index");
			return;
		}

		CategoryDAO dao = new CategoryDAO();
		int moved = dao.softDeleteAndMoveGroupsToUncategorized(id, UNCATEGORIZED_ID);

		request.getSession().setAttribute("flash",
				"カテゴリを削除しました（未分類へ移動: " + moved + "件）");

		response.sendRedirect(request.getContextPath() + "/index");
	}
}
