package servlet;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import config.AppConfig;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {

	@Override
	protected void doGet(HttpServletRequest request,
			HttpServletResponse response)
			throws ServletException, IOException {

		request.getRequestDispatcher("/WEB-INF/jsp/login.jsp")
				.forward(request, response);
	}

	@Override
	protected void doPost(HttpServletRequest request,
			HttpServletResponse response)
			throws ServletException, IOException {

		/* =========================
		 * 開発モード：ログイン省略
		 * ========================= */
		if (AppConfig.DEV_MODE) {
			HttpSession session = request.getSession();
			session.setAttribute("loginUser", "devUser");

			// 教材トップ（Servlet）へ
			response.sendRedirect("code");
			return;
		}

		/* =========================
		 * 本番想定：通常ログイン
		 * ========================= */
		String username = request.getParameter("username");
		String password = request.getParameter("password");

		if ("user".equals(username) && "pass".equals(password)) {

			HttpSession session = request.getSession();
			session.setAttribute("loginUser", username);

			response.sendRedirect("code");

		} else {
			request.setAttribute("error",
					"ユーザー名またはパスワードが違います");

			request.getRequestDispatcher("/WEB-INF/jsp/login.jsp")
					.forward(request, response);
		}
	}
}
