package servlet;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import config.AppConfig;

/**
 * ログイン処理用 Servlet
 *
 * 【役割】
 * - ログイン画面の表示
 * - ユーザー認証およびセッション管理
 *
 * 【モード切替】
 * - 開発モード（AppConfig.DEV_MODE = true）
 *   - 認証処理を省略し、自動的にログイン状態にする
 *   - 画面開発・動作確認を優先するための仕組み
 *
 * - 本番想定モード（DEV_MODE = false）
 *   - フォーム入力による通常ログインを行う
 *
 * 【セッション】
 * - ログイン成功時、"loginUser" を session に保存する
 * - 各画面ではこの値の有無でログイン状態を判定する想定
 *
 * 【画面遷移】
 * - GET  : login.jsp を表示
 * - POST : 成功 → index / code 等へリダイレクト
 *          失敗 → エラーメッセージ付きで login.jsp に forward
 */
@WebServlet("/login")
public class LoginServlet extends HttpServlet {

	@Override
	protected void doGet(HttpServletRequest request,
			HttpServletResponse response)
			throws ServletException, IOException {

		// ログイン画面を表示
		request.getRequestDispatcher("/WEB-INF/jsp/login.jsp")
				.forward(request, response);
	}

	@Override
	protected void doPost(HttpServletRequest request,
			HttpServletResponse response)
			throws ServletException, IOException {

		// =========================
		// 開発モード：ログイン省略
		// =========================
		if (AppConfig.DEV_MODE) {

			// 開発用の仮ログインユーザーをセッションにセット
			HttpSession session = request.getSession();
			session.setAttribute("loginUser", "devUser");

			// 開発中はすぐ管理画面へ遷移できるようにする
			// （用途に応じて切り替え可能）
			// response.sendRedirect("code");
			// response.sendRedirect("codeForm");
			response.sendRedirect("index");
			// response.sendRedirect("snippetList");
			return;
		}

		// =========================
		// 本番想定：通常ログイン処理
		// =========================
		String username = request.getParameter("username");
		String password = request.getParameter("password");

		// 認証成功（仮実装）
		if ("user".equals(username) && "pass".equals(password)) {

			// ログイン成功 → セッションにユーザー情報を保存
			HttpSession session = request.getSession();
			session.setAttribute("loginUser", username);

			// 教材表示画面へ
			response.sendRedirect("code");

		} else {
			// 認証失敗 → エラーメッセージ付きで再表示
			request.setAttribute("error",
					"ユーザー名またはパスワードが違います");

			request.getRequestDispatcher("/WEB-INF/jsp/login.jsp")
					.forward(request, response);
		}
	}
}
