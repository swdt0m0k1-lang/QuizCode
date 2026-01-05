package servlet;

import java.io.IOException;
import java.sql.SQLException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import dao.CodeBlockDAO;
import model.CodeBlock;

/**
 * コードブロック登録用 Servlet
 *
 * 【役割】
 * - フォームから送信された複数のタイトル・コードを受け取り、
 *   CodeBlock（教材・参考用コード）として一括登録する
 *
 * 【前提・仕様】
 * - title / code は配列で送信され、同じ index 同士が1件分のペアとなる
 * - 両方が空の行は登録しない
 * - groupId は暫定的に固定値を使用（将来的に動的指定へ拡張可能）
 *
 * 【コード整形】
 * - タブ文字はスペース4つに変換
 * - 行末の余分なスペースを削除
 * - 前後の空白は trim
 *
 * 【エラーハンドリング】
 * - 登録中に SQLException が発生した場合は ServletException として送出する
 *
 * 【画面遷移】
 * - 登録完了後は codeForm へリダイレクトする
 */
@WebServlet("/CodeRegisterServlet")
public class CodeRegisterServlet extends HttpServlet {

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		// 文字化け対策
		request.setCharacterEncoding("UTF-8");

		// =========================
		// パラメータ取得
		// =========================
		// フォームから送信されたタイトル・コード配列を取得
		String[] titles = request.getParameterValues("title");
		String[] codes = request.getParameterValues("code");

		// 必要なパラメータが無い場合は何もせず戻る
		if (titles != null && codes != null) {

			CodeBlockDAO dao = new CodeBlockDAO();

			// TODO: 将来的には画面や選択状態から動的に取得する
			int groupId = 1; // 仮の固定グループID

			// =========================
			// 登録処理
			// =========================
			// title / code の短い方に合わせて処理（配列不揃い対策）
			int n = Math.min(titles.length, codes.length);
			for (int i = 0; i < n; i++) {

				String title = titles[i] != null ? titles[i].trim() : "";
				String code = codes[i] != null ? codes[i].trim() : "";

				// title と code が両方空の行は登録しない
				if (title.isEmpty() && code.isEmpty()) {
					continue;
				}

				// =========================
				// コード整形
				// =========================
				// タブ → 4スペース、行末スペース削除
				String formattedCode = code
						.replaceAll("\t", "    ")
						.replaceAll(" +\n", "\n")
						.trim();

				// CodeBlock を生成して登録
				CodeBlock block = new CodeBlock(0, groupId, title, formattedCode);

				try {
					dao.insert(block);
				} catch (SQLException e) {
					// DB登録失敗時はServlet例外として上位へ
					throw new ServletException("コードブロックの登録に失敗しました", e);
				}
			}
		}

		// =========================
		// 登録後遷移
		// =========================
		// 一覧／入力画面へ戻る
		response.sendRedirect("codeForm");
	}
}
