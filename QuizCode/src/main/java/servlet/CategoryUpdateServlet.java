package servlet;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import dao.CategoryDAO;

@WebServlet("/CategoryUpdateServlet")
public class CategoryUpdateServlet extends HttpServlet {

	private static final int UNCATEGORIZED_ID = 1;

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		request.setCharacterEncoding("UTF-8");

		String idStr = request.getParameter("id");
		String title = request.getParameter("title");

		int id;
		try {
			id = Integer.parseInt(idStr);
		} catch (Exception e) {
			response.sendRedirect(request.getContextPath() + "/index");
			return;
		}

		// ★未分類は更新不可
		if (id == UNCATEGORIZED_ID) {
			response.sendRedirect(request.getContextPath() + "/index");
			return;
		}

		if (title == null)
			title = "";
		title = title.trim();

		// 空は更新しない（index.jsp では required だがサーバでも守る）
		if (title.isEmpty()) {
			response.sendRedirect(request.getContextPath() + "/index");
			return;
		}

		// 「未分類」という名前にも変えさせない（事故防止）
		if ("未分類".equals(title)) {
			response.sendRedirect(request.getContextPath() + "/index");
			return;
		}

		CategoryDAO dao = new CategoryDAO();

		// ★既存カテゴリ名を取得
		String existingTitle = dao.findExistingTitleNotDeleted(title);
		if (existingTitle != null) {
			request.getSession().setAttribute(
					"flash",
					"すでに「" + existingTitle + "」カテゴリがあります");
			response.sendRedirect(request.getContextPath() + "/index");
			return;
		}

		dao.updateTitle(id, title);

		response.sendRedirect(request.getContextPath() + "/index");
	}
}
