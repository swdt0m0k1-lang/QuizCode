package servlet;

import java.io.IOException;
import java.sql.SQLException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import dao.CodeSnippetDAO;
import model.CodeSnippet;

/**
 * SnippetAddServlet
 * --------------------------------------------
 * 役割:
 *  - 指定されたグループ(groupId)に対して、新しいコードスニペットを1件追加する。
 *
 * 想定ユースケース:
 *  - 一覧ページや codeForm などの画面から「追加」ボタン等で呼ばれ、
 *    画面側（JS）が groupId / title / code を POST して登録する。
 *
 * 要件（このServletが担保すること）:
 *  - groupId は必須（無い/空/数値でない場合は 400）。
 *  - title / code は空でも良い（null の場合のみ "" に補正）。
 *  - グループ内のスニペット数は最大 6 件まで。
 *    上限に達している場合は 409(Conflict) を返し、JSONで理由を返す。
 *  - 成功時は JSON で新規 snippetId を返す（画面側がDOMに反映する用途）。
 *
 * 注意:
 *  - ここでは「整形」だけ行い、入力バリデーション（禁止文字など）は行わない。
 *  - insert後に snippet.getId() が取得できる（DAO側が採番IDをセットする）前提。
 */
@WebServlet("/SnippetAddServlet")
public class SnippetAddServlet extends HttpServlet {

	/**
	 * 1グループに登録できるスニペット上限。
	 * UI側でも制限する想定だが、サーバ側でも最終防衛として必ずチェックする。
	 */
	private static final int MAX_SNIPPETS_PER_GROUP = 6;

	/**
	 * POSTのみ対応（追加処理）。
	 *
	 * リクエストパラメータ:
	 *  - groupId : 必須。追加先のグループID（数値）。
	 *  - title   : 任意。nullの場合のみ "" に補正（空文字OK）。
	 *  - code    : 任意。nullの場合のみ "" に補正（空文字OK）。
	 *
	 * レスポンス:
	 *  - 400: groupIdが無い/空/数値でない
	 *  - 409: 上限超過（JSON: {"error":"limit","max":6,"current":X}）
	 *  - 200: 成功（JSON: {"snippetId":新規ID}）
	 */
	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		// リクエストの文字コード。フォーム/Fetchの日本語を安全に受け取るためUTF-8を指定。
		request.setCharacterEncoding("UTF-8");

		/* =========================
		 * 1) groupId の取得と検証
		 * ========================= */

		// 追加先グループID（必須）
		String groupIdParam = request.getParameter("groupId");
		if (groupIdParam == null || groupIdParam.isBlank()) {
			// 必須パラメータ欠落
			response.sendError(HttpServletResponse.SC_BAD_REQUEST, "groupId is required");
			return;
		}

		// 数値化（不正なら400）
		final int groupId;
		try {
			groupId = Integer.parseInt(groupIdParam);
		} catch (NumberFormatException e) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST, "groupId is invalid");
			return;
		}

		/* =========================
		 * 2) title / code の取得
		 *    - 要件: 空を許容する
		 * ========================= */

		// ★空でも "" として受け取ってOK（要件）
		String title = request.getParameter("title");
		String code = request.getParameter("code");

		// request.getParameter() が null の場合のみ "" に補正。
		// 文字列が空("")であること自体は許可する。
		if (title == null)
			title = "";
		if (code == null)
			code = "";

		/* =========================
		 * 3) code の軽い整形
		 * ========================= */

		// UIから来るコードの見た目を軽く整える:
		// - タブをスペース4つに置換
		// - 行末の余計なスペースを除去（" +\n" を "\n" に）
		//
		// ※ trim() は付けると「先頭/末尾の空白」や「空白だけコード」を消すため、
		//    空を許す要件では安易に入れない方が安全。
		String formattedCode = code
				.replace("\t", "    ")
				.replaceAll(" +\n", "\n");
		// formattedCode = formattedCode.trim(); // ←空白だけも消えるので要件次第

		/* =========================
		 * 4) 上限チェック（最大6件）
		 * ========================= */

		// DAOでDB操作。
		CodeSnippetDAO dao = new CodeSnippetDAO();

		// 現在の件数を取得し、上限を超える場合は 409 を返す。
		final int currentCount;
		try {
			// ★deleted含む総数で上限を統一するなら countByGroupId()
			//   （削除済みも含めて「枠」を消費する設計の場合）
			currentCount = dao.countByGroupId(groupId);
		} catch (SQLException e) {
			// DBエラーはアプリ側の例外としてServletExceptionにラップ
			throw new ServletException("SnippetAdd count failed", e);
		}

		if (currentCount >= MAX_SNIPPETS_PER_GROUP) {
			// 追加できない（競合/制限超過）として 409 を返す。
			response.setStatus(HttpServletResponse.SC_CONFLICT); // 409
			response.setContentType("application/json; charset=UTF-8");

			// 画面側が理由を判定できるよう、error種別と max/current を返す。
			response.getWriter().write(
					"{\"error\":\"limit\",\"max\":" + MAX_SNIPPETS_PER_GROUP +
							",\"current\":" + currentCount + "}");
			return;
		}

		/* =========================
		 * 5) 登録（INSERT）
		 * ========================= */

		// 登録用モデルを生成。
		// - id: 0（DB採番前提）
		// - deleted: false（新規なので未削除）
		// - createdAt/updatedAt: null（DBでCURRENT_TIMESTAMP等を入れる想定）
		CodeSnippet snippet = new CodeSnippet(
				0, groupId, title, formattedCode, false, null, null);

		try {
			// INSERT実行。
			// ★insert後に snippet.getId() が取れる実装が前提（生成キーをモデルへ反映）
			dao.insert(snippet);
		} catch (SQLException e) {
			throw new ServletException("SnippetAdd failed", e);
		}

		/* =========================
		 * 6) レスポンス（JSON）
		 * ========================= */

		// 成功時は新しく採番された snippetId を返す。
		// （フロント側でDOM更新・編集モード開始などに使う）
		response.setContentType("application/json; charset=UTF-8");

		// updatedAt も返せるなら返した方がUIが安定（daoが取得できるなら）
		response.getWriter().write("{\"snippetId\":" + snippet.getId() + "}");
	}
}
