package servlet;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import dao.CategoryDAO;

@WebServlet("/CategoryRestoreServlet")
public class CategoryRestoreServlet extends HttpServlet {

	private static final int UNCATEGORIZED_ID = 1;

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		int id;
		try {
			id = Integer.parseInt(request.getParameter("id"));
		} catch (Exception e) {
			response.sendRedirect(request.getContextPath() + "/index");
			return;
		}

		// 未分類は復元不要（保険）
		if (id == UNCATEGORIZED_ID) {
			request.getSession().setAttribute("flash", "「未分類」は復元できません");
			response.sendRedirect(request.getContextPath() + "/index?showDeleted=1");
			return;
		}

		CategoryDAO dao = new CategoryDAO();
		int movedBack = dao.restoreCategoryAndMoveGroupsBack(id, UNCATEGORIZED_ID);

		request.getSession().setAttribute("flash",
				"カテゴリを復元しました（戻したグループ " + movedBack + "件）");

		// 削除済み表示中から押すことが多いので、戻り先を showDeleted=1 にしてもOK（好み）
		response.sendRedirect(request.getContextPath() + "/index?showDeleted=1");
	}
}
