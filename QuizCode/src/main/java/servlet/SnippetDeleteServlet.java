// ファイル名: servlet/SnippetDeleteServlet.java
package servlet;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import util.DbUtil;

/**
 * SnippetDeleteServlet
 * ------------------------------------------------------------
 * 役割:
 *  - code_snippets の「論理削除（deleted=true）」を行う。
 *
 * 特徴（このServletの要件）:
 *  - 単純に削除するだけではなく、「最後の有効スニペット1件」を削除する場合は
 *    フロントに確認を返して、明示確認(confirmLast=1)が来るまで削除を実行しない。
 *  - さらに、ユーザーが「グループもゴミ箱へ移動」を選んだ場合のみ
 *    snippet_groups も論理削除（deleted=true）する。
 *
 * 呼び出し想定:
 *  - JS(fetch/Ajax) から POST で呼び出し、JSONで結果を受け取ってUIを更新する。
 *
 * リクエストパラメータ:
 *  - snippetId   : 必須。削除対象のスニペットID
 *  - confirmLast : 任意。"1" のとき、最後の1件でも削除を実行してよい（確認済み）
 *  - moveGroup   : 任意。"1" のとき、グループもゴミ箱へ移動（グループをdeleted=true）
 *
 * レスポンス（JSON）:
 *  - 200 OK（確認が必要）:
 *      {"needsConfirm":true,"groupId":..,"snippetId":..,"activeCount":..}
 *    → 最後の有効1件を削除しようとしているが confirmLast が無いので、削除は未実行
 *
 *  - 200 OK（削除実行）:
 *      {"ok":true,"groupId":..,"snippetId":..,"activeCount":..,"movedGroup":true/false}
 *
 *  - 400 Bad Request:
 *      snippetId が無い/空/数値でない
 *
 *  - 404 Not Found:
 *      snippetId に対応するスニペットが存在しない
 *
 * トランザクション:
 *  - snippet削除 と （必要なら）group削除 を同一トランザクションで行う。
 *    → 途中で失敗したら rollback して整合性を守る。
 */
@WebServlet("/SnippetDeleteServlet")
public class SnippetDeleteServlet extends HttpServlet {

	/**
	 * POST: スニペットの論理削除を行う。
	 * - snippet の存在確認
	 * - 「最後の有効1件」判定と確認フロー
	 * - snippet の deleted=true 更新
	 * - （任意）group の deleted=true 更新
	 * - 結果JSONを返してUI側が反映できるようにする
	 */
	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		/* =========================
		 * 1) snippetId の取得と検証
		 * ========================= */

		String snippetIdStr = request.getParameter("snippetId");
		if (snippetIdStr == null || snippetIdStr.isBlank()) {
			// 必須パラメータが無い
			response.sendError(HttpServletResponse.SC_BAD_REQUEST, "snippetId required");
			return;
		}

		final int snippetId;
		try {
			// 数値でない場合は 400
			snippetId = Integer.parseInt(snippetIdStr);
		} catch (NumberFormatException e) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST, "invalid snippetId");
			return;
		}

		/* =========================
		 * 2) 追加フラグ（2段階）
		 * ========================= */

		// ★2段階フラグ
		// confirmLast: 「最後の有効1件でも削除してよい」を明示的に許可するフラグ
		boolean confirmLast = "1".equals(request.getParameter("confirmLast"));

		// moveGroup: 「グループもゴミ箱へ移動」をユーザーが選んだ場合のフラグ
		boolean moveGroup = "1".equals(request.getParameter("moveGroup"));

		// JSONで返すので contentType を先に固定しておく
		response.setContentType("application/json; charset=UTF-8");

		/* =========================
		 * 3) DBトランザクション開始
		 * ========================= */

		try (Connection conn = DbUtil.getConnection()) {
			// 手動コミットに切り替え（snippet削除とgroup削除の整合性を保つ）
			conn.setAutoCommit(false);

			try {
				/* =========================
				 * 4) 対象スニペットの所属グループを取得
				 * ========================= */

				// 1) snippet の所属 groupId を取る（存在しないなら404）
				Integer groupId = findGroupIdBySnippet(conn, snippetId);
				if (groupId == null) {
					// ここまでの処理はDB変更なしだが、方針としてrollbackしてから返す
					conn.rollback();
					response.sendError(HttpServletResponse.SC_NOT_FOUND, "snippet not found");
					return;
				}

				/* =========================
				 * 5) 「最後の有効1件」判定
				 * ========================= */

				// 2) この削除が「最後の有効1件」か判定
				// activeCount: deleted=false の件数（有効スニペット数）
				int activeCount = countActiveSnippets(conn, groupId);

				// 削除対象snippetが有効(deleted=false)で、かつ group内の有効数が1件なら
				// ＝「最後の有効1件を消す」操作になる
				boolean isLastActiveDelete = (activeCount == 1) && isSnippetActive(conn, snippetId);

				// ★最後の1件で、まだ confirm してないなら「削除しない」で返す
				// → ここで削除は実行せず、フロント側に確認ダイアログ等を出させる
				if (isLastActiveDelete && !confirmLast) {
					conn.rollback(); // DB変更は無いが、トランザクションを閉じるためにrollback
					String json = """
							{"needsConfirm":true,"groupId":%d,"snippetId":%d,"activeCount":%d}
							""".formatted(groupId, snippetId, activeCount);
					response.setStatus(HttpServletResponse.SC_OK);
					response.getWriter().write(json);
					return;
				}

				/* =========================
				 * 6) snippet の論理削除（deleted=true）
				 * ========================= */

				// 3) ここまで来たら削除を実行（論理削除）
				// - deleted=false のときだけ更新する（2回目以降の削除を無害化）
				// - updated_at は現在時刻に更新
				String sql = """
						UPDATE code_snippets
						   SET deleted = TRUE,
						       updated_at = CURRENT_TIMESTAMP
						 WHERE id = ?
						   AND deleted = FALSE
						""";
				try (PreparedStatement ps = conn.prepareStatement(sql)) {
					ps.setInt(1, snippetId);
					ps.executeUpdate();
				}

				/* =========================
				 * 7) 削除後の件数を取得
				 * ========================= */

				// 4) 削除後の activeCount を返す（UI側が「残り件数」を表示する等に使える）
				int activeAfter = countActiveSnippets(conn, groupId);

				/* =========================
				 * 8) （任意）グループもゴミ箱へ移動
				 * ========================= */

				// 5) 「はい」選択時のみグループもゴミ箱へ移動（deleted=true）
				if (moveGroup) {
					// グループも論理削除（deleted=false のときだけ更新）
					String sqlGroup = """
							UPDATE snippet_groups
							   SET deleted = TRUE
							 WHERE id = ?
							   AND deleted = FALSE
							""";
					try (PreparedStatement ps = conn.prepareStatement(sqlGroup)) {
						ps.setInt(1, groupId);
						ps.executeUpdate();
					}
				}

				/* =========================
				 * 9) コミット & 正常レスポンス
				 * ========================= */

				// ここまで成功したら確定
				conn.commit();

				// movedGroup: フロント側が「グループまで移動したか」を判断できるように返す
				String json = """
						{"ok":true,"groupId":%d,"snippetId":%d,"activeCount":%d,"movedGroup":%s}
						""".formatted(groupId, snippetId, activeAfter, moveGroup ? "true" : "false");

				response.setStatus(HttpServletResponse.SC_OK);
				response.getWriter().write(json);

			} catch (SQLException e) {
				// 途中でSQL例外が起きたら必ずロールバックして整合性を守る
				conn.rollback();
				throw e;
			} finally {
				// コネクション再利用を想定して autoCommit を戻す（習慣として安全）
				conn.setAutoCommit(true);
			}

		} catch (SQLException e) {
			// 外側でまとめてServletExceptionへ（エラーメッセージは日本語）
			throw new ServletException("スニペット削除に失敗しました", e);
		}
	}

	/**
	 * 指定 snippetId の所属 group_id を返す。
	 *
	 * 戻り値:
	 *  - 存在する: group_id（Integer）
	 *  - 存在しない: null
	 *
	 * 用途:
	 *  - 削除処理の前に「どのグループの話か」を確定するため。
	 */
	private Integer findGroupIdBySnippet(Connection conn, int snippetId) throws SQLException {
		String sql = "SELECT group_id FROM code_snippets WHERE id = ?";
		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setInt(1, snippetId);
			try (ResultSet rs = ps.executeQuery()) {
				if (!rs.next())
					return null;
				return rs.getInt(1);
			}
		}
	}

	/**
	 * 指定 snippetId が「有効（active）」かどうかを返す。
	 *
	 * 定義:
	 *  - deleted=false を active とみなす。
	 *
	 * 戻り値:
	 *  - snippetが存在しない場合: false
	 *  - deleted=true の場合    : false
	 *  - deleted=false の場合   : true
	 *
	 * 用途:
	 *  - 「最後の有効1件」判定を行うために必要。
	 */
	private boolean isSnippetActive(Connection conn, int snippetId) throws SQLException {
		String sql = "SELECT deleted FROM code_snippets WHERE id = ?";
		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setInt(1, snippetId);
			try (ResultSet rs = ps.executeQuery()) {
				if (!rs.next())
					return false;
				return !rs.getBoolean(1); // deleted=false が active
			}
		}
	}

	/**
	 * 指定 groupId に属する「有効スニペット数（deleted=false）」を返す。
	 *
	 * 用途:
	 *  - これから消そうとしているスニペットが「最後の1件」かどうかを判定する
	 *  - 削除後の残数をUIへ返して、画面表示を更新しやすくする
	 */
	private int countActiveSnippets(Connection conn, int groupId) throws SQLException {
		String sql = "SELECT COUNT(*) FROM code_snippets WHERE group_id = ? AND deleted = FALSE";
		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setInt(1, groupId);
			try (ResultSet rs = ps.executeQuery()) {
				rs.next();
				return rs.getInt(1);
			}
		}
	}
}
