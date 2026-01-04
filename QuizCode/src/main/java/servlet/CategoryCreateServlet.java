package servlet;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import dao.CategoryDAO;

@WebServlet("/CategoryCreateServlet")
public class CategoryCreateServlet extends HttpServlet {

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		request.setCharacterEncoding("UTF-8");

		String title = request.getParameter("title");
		if (title == null)
			title = "";
		title = title.trim();

		// 空は作らない
		if (title.isEmpty()) {
			response.sendRedirect(request.getContextPath() + "/index");
			return;
		}

		// 「未分類」は固定
		if ("未分類".equals(title)) {
			response.sendRedirect(request.getContextPath() + "/index");
			return;
		}

		CategoryDAO dao = new CategoryDAO();

		// ★重複禁止（deleted=FALSE の中で）
		// ★既存カテゴリ名を取得
		String existingTitle = dao.findExistingTitleNotDeleted(title);
		if (existingTitle != null) {
			request.getSession().setAttribute(
					"flash",
					"すでに「" + existingTitle + "」カテゴリがあります");
			response.sendRedirect(request.getContextPath() + "/index");
			return;
		}

		if (title.isEmpty()) {
			request.getSession().setAttribute("flash", "カテゴリ名を入力してください");
			response.sendRedirect(request.getContextPath() + "/index");
			return;
		}

		if ("未分類".equals(title)) {
			request.getSession().setAttribute("flash", "「未分類」は固定カテゴリなので作成できません");
			response.sendRedirect(request.getContextPath() + "/index");
			return;
		}

		int sortOrder = dao.getNextSortOrder(10);
		dao.insert(title, sortOrder);

		response.sendRedirect(request.getContextPath() + "/index");

	}
}
