package servlet;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import dao.SnippetGroupDAO;

/**
 * SnippetGroupRenameServlet
 * ------------------------------------------------------------
 * 役割:
 *  - 既存スニペットグループの「タイトルのみ」を変更する。
 *
 * このServletの位置づけ:
 *  - グループ編集機能の中でも「名前変更」だけに責務を限定した軽量Servlet。
 *  - JSP遷移は行わず、ステータスコードのみで結果を返す。
 *  - 主に JavaScript(fetch/Ajax) から呼ばれる想定。
 *
 * リクエストパラメータ:
 *  - groupId : 必須。変更対象のグループID
 *  - title   : 任意。null の場合は "" に補正（空文字も許容）
 *
 * レスポンス仕様:
 *  - 204 No Content:
 *      正常に名称変更が完了した場合
 *
 *  - 400 Bad Request:
 *      groupId が不正（数値でない等）
 *
 *  - 500 Internal Server Error:
 *      更新処理中に例外が発生した場合
 *
 * 設計上の考え方:
 *  - バリデーションは最小限にとどめ、業務ルールはDAO側または呼び出し側で管理する。
 *  - Servletは「入力の受け取り」と「処理の委譲」に専念する。
 */
@WebServlet("/SnippetGroupRenameServlet")
public class SnippetGroupRenameServlet extends HttpServlet {

	/**
	 * POST:
	 *  - 指定されたグループIDのタイトルを更新する。
	 */
	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {

		// 日本語入力を安全に扱うため、文字コードをUTF-8に設定
		req.setCharacterEncoding("UTF-8");

		/* =========================
		 * 1) パラメータ取得
		 * ========================= */

		String groupIdParam = req.getParameter("groupId");
		String title = req.getParameter("title");

		// タイトルは空文字を許容する設計のため、
		// null の場合のみ "" に補正する
		if (title == null)
			title = "";

		/* =========================
		 * 2) groupId の検証
		 * ========================= */

		int groupId;
		try {
			// 数値変換できない場合は不正リクエスト
			groupId = Integer.parseInt(groupIdParam);
		} catch (Exception e) {
			resp.sendError(400, "invalid groupId");
			return;
		}

		/* =========================
		 * 3) タイトル更新
		 * ========================= */

		// ここで title のバリデーションをするなら入れる
		// 例: 長さ上限、禁止文字など

		try {
			// DAOに処理を委譲し、タイトルのみ更新する
			new SnippetGroupDAO().updateTitle(groupId, title);

			// 正常終了時はボディ無しで 204 を返す
			resp.setStatus(204); // No Content

		} catch (Exception e) {
			// 想定外の例外はサーバエラーとして扱う
			e.printStackTrace();
			resp.sendError(500, "rename failed");
		}
	}
}
