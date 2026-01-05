package servlet;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import dao.CodeSnippetDAO;

/**
 * SnippetReorderServlet
 * ------------------------------------------------------------
 * 役割:
 *  - スニペットの表示順（sort_order）を、グループ単位で更新する。
 *
 * 想定ユースケース:
 *  - 一覧画面や編集画面でのドラッグ＆ドロップ操作後に、
 *    並び替え結果をサーバへ送信して保存する。
 *
 * 処理の考え方:
 *  - クライアント側で「並び順」を確定させ、
 *    サーバ側ではその順序をそのまま sort_order に反映する。
 *  - サーバ側では「順序の正しさ」よりも
 *    「指定されたID順を安全に反映する」ことに集中する。
 *
 * リクエストパラメータ:
 *  - groupId : 必須。対象グループID。
 *  - order   : 必須。スニペットIDをカンマ区切りにした文字列。
 *              例: "7,8,6,9"
 *
 * レスポンス仕様:
 *  - 200 OK:
 *      並び順の更新に成功。
 *
 *  - 400 Bad Request:
 *      パラメータ不足 / 不正フォーマット。
 *
 * 設計上のポイント:
 *  - 不正なIDは黙って無視し、正しくパースできたIDのみを処理する。
 *  - 並び順の整合性チェック（重複・他グループ混入など）は
 *    DAO側に委ねるか、将来拡張で追加できる余地を残している。
 */
@WebServlet("/SnippetReorderServlet")
public class SnippetReorderServlet extends HttpServlet {

	/**
	 * POST:
	 *  - 指定グループ内のスニペットの並び順を更新する。
	 */
	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		// 日本語や記号を安全に受け取るため UTF-8 を指定
		request.setCharacterEncoding("UTF-8");

		/* =========================
		 * 1) パラメータ取得
		 * ========================= */

		String groupIdStr = request.getParameter("groupId");
		String orderStr = request.getParameter("order"); // 例: "7,8,6,9"

		if (groupIdStr == null || groupIdStr.isBlank() || orderStr == null) {
			response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
			return;
		}

		/* =========================
		 * 2) groupId の検証
		 * ========================= */

		int groupId;
		try {
			groupId = Integer.parseInt(groupIdStr);
		} catch (NumberFormatException e) {
			response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
			return;
		}

		/* =========================
		 * 3) 並び順文字列のパース
		 * ========================= */

		List<Integer> ids = new ArrayList<>();

		for (String s : orderStr.split(",")) {
			s = s.trim();
			if (s.isEmpty())
				continue;

			try {
				// 数値に変換できたIDのみ採用
				ids.add(Integer.parseInt(s));
			} catch (NumberFormatException ignored) {
				// 不正な値は無視（全体を失敗にはしない）
			}
		}

		// 有効なIDが1件も無い場合は不正
		if (ids.isEmpty()) {
			response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
			return;
		}

		/* =========================
		 * 4) 並び順更新
		 * ========================= */

		CodeSnippetDAO dao = new CodeSnippetDAO();
		try {
			// 指定されたID順に sort_order を更新する
			dao.updateSortOrders(groupId, ids);
		} catch (SQLException e) {
			throw new ServletException("並び順更新に失敗しました", e);
		}

		/* =========================
		 * 5) 正常終了
		 * ========================= */

		response.setStatus(HttpServletResponse.SC_OK);
	}
}
