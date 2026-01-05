package servlet;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import dao.CodeSnippetDAO;
import model.CodeSnippet;

/**
 * SnippetViewServlet
 * ------------------------------------------------------------
 * 役割:
 *  - 指定されたスニペットIDの内容を取得し、
 *    JSON形式でクライアントへ返却する。
 *
 * このServletの位置づけ:
 *  - 一覧画面・編集画面・モーダル表示などから、
 *    「スニペット詳細を1件だけ取得したい」場合に使われる。
 *  - JSPへのフォワードは行わず、JSONレスポンス専用。
 *
 * 主な用途:
 *  - Ajax / fetch によるスニペット詳細取得
 *  - 編集画面の初期表示
 *  - ゴミ箱表示時の参照
 *
 * リクエストパラメータ:
 *  - snippetId      : 必須。取得対象のスニペットID
 *  - includeDeleted : 任意。"1" の場合、deleted=true のスニペットも取得対象に含める
 *
 * レスポンス仕様:
 *  - 200 OK:
 *      指定スニペットを JSON で返却
 *
 *  - 400 Bad Request:
 *      snippetId が無い / 空 / 数値でない
 *
 *  - 404 Not Found:
 *      - 指定された snippetId が存在しない
 *      - deleted=true で、かつ includeDeleted != 1 の場合
 *
 * セキュリティ・設計上の配慮:
 *  - deleted=true のデータは、明示的に許可された場合のみ返す
 *  - Cache-Control: no-store を指定し、ブラウザキャッシュを防止
 *  - JSON文字列は手動エスケープして安全に返却
 */
@WebServlet("/snippetView")
public class SnippetViewServlet extends HttpServlet {

	/**
	 * GET:
	 *  - 指定されたスニペットIDの詳細を JSON で返す。
	 */
	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		/* =========================
		 * 1) snippetId の取得・検証
		 * ========================= */

		String idParam = request.getParameter("snippetId");
		if (idParam == null || idParam.isBlank()) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST, "snippetId is required");
			return;
		}

		final int snippetId;
		try {
			// 数値に変換できない場合は 400
			snippetId = Integer.parseInt(idParam);
		} catch (NumberFormatException e) {
			response.sendError(
					HttpServletResponse.SC_BAD_REQUEST,
					"snippetId must be a number");
			return;
		}

		/* =========================
		 * 2) 削除済みデータを含めるか
		 * ========================= */

		// /snippetView?snippetId=1&includeDeleted=1
		boolean includeDeleted = "1".equals(request.getParameter("includeDeleted"));

		try {
			/* =========================
			 * 3) スニペット取得
			 * ========================= */

			CodeSnippetDAO dao = new CodeSnippetDAO();
			CodeSnippet s = dao.findById(snippetId);

			// 存在しないID
			if (s == null) {
				response.sendError(HttpServletResponse.SC_NOT_FOUND);
				return;
			}

			// 削除済みで、かつ取得を許可していない場合
			if (!includeDeleted && s.isDeleted()) {
				response.sendError(HttpServletResponse.SC_NOT_FOUND);
				return;
			}

			/* =========================
			 * 4) レスポンスヘッダ設定
			 * ========================= */

			response.setCharacterEncoding("UTF-8");
			response.setContentType("application/json; charset=UTF-8");

			// スニペット内容はキャッシュさせない
			response.setHeader("Cache-Control", "no-store");

			/* =========================
			 * 5) JSON生成
			 * ========================= */

			String updatedAt = (s.getUpdatedAt() == null)
					? "-"
					: s.getUpdatedAt().toString();

			String json = "{"
					+ "\"id\":" + s.getId() + ","
					+ "\"groupId\":" + s.getGroupId() + ","
					+ "\"title\":\"" + escJson(s.getTitle()) + "\","
					+ "\"code\":\"" + escJson(s.getCode()) + "\","
					+ "\"deleted\":" + s.isDeleted() + ","
					+ "\"updatedAt\":\"" + escJson(updatedAt) + "\""
					+ "}";

			response.getWriter().write(json);

		} catch (Exception e) {
			// DAO / IO / その他例外をまとめて ServletException に包む
			throw new ServletException(e);
		}
	}

	/**
	 * JSON出力用の簡易エスケープ処理。
	 *
	 * 対象:
	 *  - バックスラッシュ
	 *  - ダブルクォート
	 *  - 改行・タブ文字
	 *
	 * 目的:
	 *  - JSON構造の破壊防止
	 *  - クライアント側パースエラー防止
	 *
	 * ※ JSONライブラリを使う場合は不要になる。
	 */
	private String escJson(String s) {
		if (s == null)
			return "";
		return s.replace("\\", "\\\\")
				.replace("\"", "\\\"")
				.replace("\r", "\\r")
				.replace("\n", "\\n")
				.replace("\t", "\\t");
	}
}
