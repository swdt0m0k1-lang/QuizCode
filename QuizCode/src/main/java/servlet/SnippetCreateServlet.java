package servlet;

import java.io.IOException;
import java.sql.SQLException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import dao.CodeSnippetDAO;

/**
 * SnippetCreateServlet
 * --------------------------------------------------
 * 役割:
 *  - 指定されたグループ(groupId)に、新しいコードスニペットを1件作成する。
 *
 * このServletの位置づけ:
 *  - 「スニペットを1件作る」ことに特化した最小単位の作成API。
 *  - JSP遷移は行わず、JSONレスポンスのみを返す。
 *  - 主に JavaScript(fetch/Ajax) から呼ばれる想定。
 *
 * 担保する要件:
 *  - groupId は必須かつ数値であること。
 *  - title / code は空文字OK（nullのみ "" に補正）。
 *  - 1グループあたり最大6件まで（サーバ側の最終防衛）。
 *  - 上限超過時は 409 Conflict を返す。
 *  - 成功時は snippetId（＋取得できるなら updatedAt）を JSON で返す。
 *
 * 設計上の考え方:
 *  - 入力チェックは最小限（業務ルールのみ）。
 *  - 画面制御や表示文言はフロント側に委ねる。
 */
@WebServlet("/SnippetCreateServlet")
public class SnippetCreateServlet extends HttpServlet {

	/**
	 * 1グループに作成できるスニペットの最大数。
	 * UI側でも制限するが、直接APIを叩かれた場合に備えて
	 * サーバ側で必ずチェックする。
	 */
	private static final int MAX = 6;

	/**
	 * POST: スニペット作成処理
	 *
	 * リクエストパラメータ:
	 *  - groupId : 必須（数値）
	 *  - title   : 任意（null → ""）
	 *  - code    : 任意（null → ""）
	 *
	 * レスポンス:
	 *  - 400: groupId が不正
	 *      {"error":"bad_request"}
	 *
	 *  - 409: 上限超過
	 *      {"error":"limit","max":6,"current":X}
	 *
	 *  - 200: 成功
	 *      {"snippetId":123,"updatedAt":"2026-01-05 12:34:56"}
	 *      ※ updatedAt は取得できる場合のみ付与
	 */
	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		// 日本語や記号を安全に受け取るため UTF-8 を明示
		request.setCharacterEncoding("UTF-8");

		/* =========================
		 * 1) groupId の取得・検証
		 * ========================= */

		String groupIdStr = request.getParameter("groupId");
		int groupId;

		try {
			// null / 空 / 数値でない場合は例外になる
			groupId = Integer.parseInt(groupIdStr);
		} catch (Exception e) {
			// 不正リクエストとして 400 を返す
			response.setStatus(400);
			response.setContentType("application/json; charset=UTF-8");
			response.getWriter().write("{\"error\":\"bad_request\"}");
			return;
		}

		/* =========================
		 * 2) title / code の取得
		 * ========================= */

		String title = request.getParameter("title");
		String code = request.getParameter("code");

		// ★空でもOK → null だけ "" に寄せる
		// フロント側で空入力を許す設計を尊重する
		if (title == null)
			title = "";
		if (code == null)
			code = "";

		/* =========================
		 * 3) DAO 準備
		 * ========================= */

		CodeSnippetDAO dao = new CodeSnippetDAO();

		try {
			/* =========================
			 * 4) 件数上限チェック
			 * ========================= */

			// ★6件上限（サーバ側の最終防衛）
			// 運用に応じて「deleted=false のみ」か「全件」かを選べるが、
			// ここでは「有効（deleted=false）のみ」をカウント対象にしている。
			int current = dao.countNotDeletedByGroupId(groupId);

			if (current >= MAX) {
				// 競合（制限超過）として 409 を返す
				response.setStatus(409);
				response.setContentType("application/json; charset=UTF-8");
				response.getWriter().write(
						"{\"error\":\"limit\",\"max\":" + MAX + ",\"current\":" + current + "}");
				return;
			}

			/* =========================
			 * 5) INSERT 実行
			 * ========================= */

			// 新規スニペットを登録し、採番されたIDを取得
			int snippetId = dao.insertAndGetId(groupId, title, code);

			// updated_at を返せるなら返す
			// DAO側で取得できない設計なら、この行ごと削除しても問題ない
			String updatedAt = dao.findUpdatedAtById(snippetId);

			/* =========================
			 * 6) 正常レスポンス
			 * ========================= */

			response.setStatus(200);
			response.setContentType("application/json; charset=UTF-8");

			// updatedAt が存在する場合のみ JSON に含める
			response.getWriter().write(
					"{\"snippetId\":" + snippetId
							+ (updatedAt != null
									? ",\"updatedAt\":\"" + escapeJson(updatedAt) + "\""
									: "")
							+ "}");

		} catch (SQLException e) {
			// DBエラーはアプリケーション例外として上位に投げる
			throw new ServletException(e);
		}
	}

	/**
	 * JSON文字列用の簡易エスケープ処理。
	 *
	 * 想定用途:
	 *  - updatedAt など、JSONに直接埋め込む文字列の安全対策。
	 *
	 * 対応内容:
	 *  - バックスラッシュ
	 *  - ダブルクォート
	 *
	 * ※ 本格的なJSON生成ライブラリを使う場合は不要。
	 */
	private String escapeJson(String s) {
		return s.replace("\\", "\\\\").replace("\"", "\\\"");
	}
}
