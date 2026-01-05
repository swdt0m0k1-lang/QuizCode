package servlet;

import java.io.IOException;
import java.sql.SQLException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import dao.CategoryDAO; // ★追加
import dao.CodeSnippetDAO;
import dao.SnippetGroupDAO;
import model.CodeSnippet;

/**
 * codeForm からの登録処理 Servlet（グループ作成＋スニペット一括登録）
 *
 * 【役割】
 * - 入力された groupTitle をもとに SNIPPET_GROUPS を新規作成する
 * - 同時に、配下の CODE_SNIPPETS を登録する
 *
 * 【カテゴリの扱い】
 * - categoryId を受け取る（無い/不正の場合は「未分類」にフォールバック）
 * - 「未分類」ID は DB から取得する（固定値に依存しない）
 *
 * 【スニペット登録ルール】
 * - title/code がどちらも空の行は通常スキップする
 * - ただし「全行が空」の場合は、グループを空にしないため空スニペットを1件登録する
 *
 * 【コード整形】
 * - タブはスペース4つに置換
 * - 行末スペース（" +\n"）は除去
 * - 前後の余計な空白は trim
 *
 * 【画面遷移】
 * - 登録後は codeForm にリダイレクト（選択中カテゴリを維持するため categoryId を付与）
 */
@WebServlet("/CodeFormRegisterServlet")
public class CodeFormRegisterServlet extends HttpServlet {

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		// 文字化け対策
		request.setCharacterEncoding("UTF-8");

		// =========================
		// パラメータ取得
		// =========================
		String groupTitle = request.getParameter("groupTitle");
		String[] titles = request.getParameterValues("title");
		String[] codes = request.getParameterValues("code");

		// 必須パラメータが不足している場合は登録せず戻る
		if (groupTitle == null || groupTitle.isBlank() || titles == null || codes == null) {
			response.sendRedirect("codeForm");
			return;
		}

		// =========================
		// categoryId 決定（無ければ未分類）
		// =========================
		// 未分類IDをDBから取得し、それをデフォルトとして使う
		int categoryId;
		try {
			CategoryDAO categoryDAO = new CategoryDAO();
			int uncategorizedId = categoryDAO.findUncategorizedId();

			// デフォルトは未分類
			categoryId = uncategorizedId;

			// リクエストに categoryId があれば採用（不正なら未分類へフォールバック）
			String categoryIdParam = request.getParameter("categoryId");
			if (categoryIdParam != null && !categoryIdParam.isBlank()) {
				try {
					categoryId = Integer.parseInt(categoryIdParam);
				} catch (NumberFormatException ignored) {
					categoryId = uncategorizedId;
				}
			}
		} catch (SQLException e) {
			// 未分類IDが取れない＝登録の前提が崩れるためServlet例外として扱う
			throw new ServletException("未分類カテゴリ取得に失敗しました", e);
		}

		CodeSnippetDAO snippetDao = new CodeSnippetDAO();
		SnippetGroupDAO groupDao = new SnippetGroupDAO();

		// =========================
		// グループ作成（カテゴリ付き）
		// =========================
		int groupId;
		try {
			// categoryId を付与してグループを作成し、採番されたIDを受け取る
			groupId = groupDao.insertAndGetId(groupTitle.trim(), categoryId);
		} catch (SQLException e) {
			throw new ServletException("グループ作成に失敗しました", e);
		}

		// titles と codes の短い方に合わせる（不揃い対策）
		int n = Math.min(titles.length, codes.length);

		// =========================
		// 「全行空」かどうか判定
		// =========================
		// 全部空なら、空スニペット1件を登録して「0件グループ」を作らない
		boolean anyNonBlank = false;
		for (int i = 0; i < n; i++) {
			String t = titles[i] != null ? titles[i].trim() : "";
			String c = codes[i] != null ? codes[i].trim() : "";
			if (!t.isEmpty() || !c.isEmpty()) {
				anyNonBlank = true;
				break;
			}
		}

		// =========================
		// スニペット登録
		// =========================
		try {
			if (!anyNonBlank) {
				// 全部空 → 空スニペットを1件だけ登録
				CodeSnippet emptySnippet = new CodeSnippet(
						0,
						groupId,
						"",
						"",
						false,
						null,
						null);
				snippetDao.insert(emptySnippet);

			} else {
				// 通常：非空行だけ登録
				for (int i = 0; i < n; i++) {

					String title = titles[i] != null ? titles[i].trim() : "";
					String code = codes[i] != null ? codes[i].trim() : "";

					// title と code が両方空の行は登録しない
					if (title.isEmpty() && code.isEmpty())
						continue;

					// 入力コードを整形（表示/保存の見た目を安定させる）
					String formattedCode = code
							.replace("\t", "    ") // タブ → 4スペース
							.replaceAll(" +\n", "\n") // 行末スペース除去
							.trim(); // 前後の空白除去

					CodeSnippet snippet = new CodeSnippet(
							0,
							groupId,
							title,
							formattedCode,
							false,
							null,
							null);

					snippetDao.insert(snippet);
				}
			}

		} catch (SQLException e) {
			throw new ServletException("コード登録処理に失敗しました", e);
		}

		// =========================
		// 登録後遷移
		// =========================
		// 登録後も同じカテゴリを表示したいので categoryId を付けて戻す
		response.sendRedirect("codeForm?categoryId=" + categoryId);
	}
}
