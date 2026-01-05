// ファイル名: dao/CodeSnippetDAO.java
package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import model.CodeSnippet;
import model.SnippetSearchRow;
import util.DbUtil;

/**
 * CodeSnippetDAO
 *
 * code_snippets テーブル専用DAO。
 *
 * 主な責務:
 *  - グループ単位でのスニペット取得/件数取得
 *  - 登録（INSERT）
 *  - 論理削除 / 復元（単体・グループ単位）
 *  - 物理削除（deleted=TRUE のものだけ消す安全設計）
 *  - 更新（title/code、並び順）
 *  - 検索（カテゴリ/グループ/スニペット横断）
 *
 * 設計メモ:
 *  - includeDeleted=true/false を引数に持ち、一覧や検索の「ゴミ箱表示」を切り替える
 *  - 単体削除/復元は SnippetGroupDAO と同期する（active件数によりグループの deleted を更新）
 *  - Connectionあり版/なし版を両方持ち、呼び出し側がトランザクションを組めるようにしている
 */
public class CodeSnippetDAO {

	/* =========================
	 * 取得系
	 * ========================= */

	/**
	 * 複数 group_id を対象に、スニペット件数をグループ別に集計して返す
	 *
	 * - groupIds が空なら空Map
	 * - includeDeleted=false の場合は deleted=FALSE だけ数える
	 * - 戻り値のMapは「group_id -> 件数」
	 *
	 * 用途例:
	 * - 一覧画面で「グループごとの件数」をまとめて取って表示する（N+1回避）
	 */
	public Map<Integer, Integer> countByGroupIds(List<Integer> groupIds, boolean includeDeleted) throws SQLException {
		Map<Integer, Integer> map = new java.util.HashMap<>();
		if (groupIds == null || groupIds.isEmpty())
			return map;

		// IN (?, ?, ?, ...) を groupIds の個数分生成
		String in = groupIds.stream().map(x -> "?").collect(java.util.stream.Collectors.joining(","));

		String sql = """
				SELECT GROUP_ID, COUNT(*) AS CNT
				  FROM CODE_SNIPPETS
				 WHERE GROUP_ID IN (""" + in + ")"
				+ (includeDeleted ? "" : " AND DELETED = FALSE")
				+ " GROUP BY GROUP_ID";

		try (Connection con = DbUtil.getConnection();
				PreparedStatement ps = con.prepareStatement(sql)) {

			// IN句の ? を順に埋める
			int i = 1;
			for (Integer id : groupIds)
				ps.setInt(i++, id);

			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					map.put(rs.getInt("GROUP_ID"), rs.getInt("CNT"));
				}
			}
		}
		return map;
	}

	/** 互換用ショートカット: deleted=FALSE のみ取得 */
	public List<CodeSnippet> findByGroupIdNotDeleted(int groupId) throws SQLException {
		return findByGroupId(groupId, false);
	}

	/** 互換用ショートカット: deleted含めて全件取得 */
	public List<CodeSnippet> findByGroupIdAll(int groupId) throws SQLException {
		return findByGroupId(groupId, true);
	}

	/**
	 * グループID指定で取得
	 * - includeDeleted=false なら active（deleted=FALSE）のみ
	 * - includeDeleted=true なら全件（TRUEも含む）
	 */
	public List<CodeSnippet> findByGroupId(int groupId, boolean includeDeleted) throws SQLException {
		return findByGroupIdInternal(groupId, includeDeleted);
	}

	/**
	 * 実処理（内部）
	 *
	 * 並び順:
	 * - sort_order があればそれ優先、未設定(null)は id を代理にして最後にまとめる
	 * - 同一sort_order時は id で安定化
	 */
	private List<CodeSnippet> findByGroupIdInternal(int groupId, boolean includeDeleted) throws SQLException {
		List<CodeSnippet> list = new ArrayList<>();

		String sql = """
					SELECT id, group_id, title, code, deleted, created_at, updated_at, sort_order
					  FROM code_snippets
					 WHERE group_id = ?
				""" + (includeDeleted ? "" : " AND deleted = FALSE")
				+ " ORDER BY COALESCE(sort_order, id), id";

		try (Connection conn = DbUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {

			ps.setInt(1, groupId);

			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next())
					list.add(mapRow(rs));
			}
		}
		return list;
	}

	/**
	 * group_id 内の件数（deleted問わず）を返す
	 * ※画面表示や削除判定などで使う想定
	 */
	public int countByGroupId(int groupId) throws SQLException {
		String sql = """
				    SELECT COUNT(*)
				      FROM CODE_SNIPPETS
				     WHERE GROUP_ID = ?
				""";

		try (Connection con = DbUtil.getConnection();
				PreparedStatement ps = con.prepareStatement(sql)) {

			ps.setInt(1, groupId);

			try (ResultSet rs = ps.executeQuery()) {
				rs.next(); // COUNT(*) は必ず1行返る前提
				return rs.getInt(1);
			}
		}
	}

	/** id 指定で1件取得（deleted問わず） */
	public CodeSnippet findById(int id) throws SQLException {
		String sql = """
					SELECT id, group_id, title, code, deleted, created_at, updated_at, sort_order
					  FROM code_snippets
					 WHERE id = ?
				""";

		try (Connection conn = DbUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {

			ps.setInt(1, id);

			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next())
					return mapRow(rs);
			}
		}
		return null;
	}

	/**
	 * group_id 内の active件数（deleted=FALSE）だけ返す
	 *
	 * 用途例:
	 * - 「グループ内に生存スニペットがあるか」判定
	 * - グループの deleted 同期処理に利用
	 */
	public int countNotDeletedByGroupId(int groupId) throws SQLException {
		String sql = """
					SELECT COUNT(*)
					  FROM code_snippets
					 WHERE group_id = ?
					   AND deleted = FALSE
				""";

		try (Connection con = DbUtil.getConnection();
				PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setInt(1, groupId);
			try (ResultSet rs = ps.executeQuery()) {
				rs.next();
				return rs.getInt(1);
			}
		}
	}

	/**
	 * 新規INSERTして採番IDを返す（呼び出し側がIDをすぐ欲しい場合のため）
	 *
	 * - title/code は空文字 "" を許可（呼び出し側要件）
	 * - sort_order を 1 で初期化している（※設計に合わせた初期値）
	 */
	public int insertAndGetId(int groupId, String title, String code) throws SQLException {
		String sql = """
					INSERT INTO code_snippets (group_id, title, code, deleted, created_at, updated_at, sort_order)
					VALUES (?, ?, ?, FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 1)
				""";

		try (Connection con = DbUtil.getConnection();
				PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

			ps.setInt(1, groupId);
			ps.setString(2, title); // "" OK
			ps.setString(3, code); // "" OK

			ps.executeUpdate();

			// 自動採番キーを取り出す
			try (ResultSet keys = ps.getGeneratedKeys()) {
				if (keys.next())
					return keys.getInt(1);
				throw new SQLException("generated key not returned");
			}
		}
	}

	/**
	 * updated_at を文字列で取得（必要な場合のみ）
	 * ※コメント通り: updatedAtが不要ならこのメソッド自体を削除候補
	 */
	public String findUpdatedAtById(int id) throws SQLException {
		String sql = "SELECT updated_at FROM code_snippets WHERE id = ?";
		try (Connection con = DbUtil.getConnection();
				PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setInt(1, id);
			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next())
					return rs.getString(1);
				return null;
			}
		}
	}

	/**
	 * 全体検索（スニペット/グループ/カテゴリ横断）
	 *
	 * - 検索対象:
	 *   - snippet.title / snippet.code
	 *   - group.title
	 *   - category.title
	 * - LIKE検索のため %...% で前後一致
	 * - ESCAPE '\\' を使い、%/_/\ をエスケープして安全に検索
	 * - includeDeleted=false の場合は s.DELETED=FALSE のみに制限
	 * - ORDER BY updated_at DESC（最近更新が上）
	 * - LIMIT 200 で検索負荷を抑える
	 *
	 * 戻り値:
	 * - 画面表示用の SnippetSearchRow（JOIN結果の投影用DTO）
	 */
	public List<SnippetSearchRow> searchAll(String q, boolean includeDeleted) throws SQLException {
		List<SnippetSearchRow> list = new ArrayList<>();

		String like = "%" + escapeLike(q) + "%";

		String sql = """
				SELECT
				  s.ID         AS SNIPPET_ID,
				  s.GROUP_ID   AS GROUP_ID,
				  g.TITLE      AS GROUP_TITLE,
				  c.ID         AS CATEGORY_ID,
				  c.TITLE      AS CATEGORY_TITLE,
				  s.TITLE      AS SNIPPET_TITLE,
				  s.DELETED    AS SNIPPET_DELETED,
				  s.UPDATED_AT AS UPDATED_AT
				FROM CODE_SNIPPETS s
				JOIN SNIPPET_GROUPS g ON g.ID = s.GROUP_ID
				JOIN CATEGORIES c     ON c.ID = g.CATEGORY_ID
				WHERE c.DELETED = FALSE
				  -- グループ自体が削除済でも、検索対象に含めたいならここは外す（今回は含める）
				  -- AND g.DELETED = FALSE
				  AND (
				    LOWER(COALESCE(s.TITLE,'')) LIKE LOWER(?) ESCAPE '\\'
				    OR LOWER(COALESCE(s.CODE,'')) LIKE LOWER(?) ESCAPE '\\'
				    OR LOWER(COALESCE(g.TITLE,'')) LIKE LOWER(?) ESCAPE '\\'
				    OR LOWER(COALESCE(c.TITLE,'')) LIKE LOWER(?) ESCAPE '\\'
				  )
				""" + (includeDeleted ? "" : " AND s.DELETED = FALSE ") + """
				ORDER BY s.UPDATED_AT DESC, s.ID DESC
				LIMIT 200
				""";

		try (Connection con = DbUtil.getConnection();
				PreparedStatement ps = con.prepareStatement(sql)) {

			// 同じ LIKE 条件を4カラムに適用
			ps.setString(1, like);
			ps.setString(2, like);
			ps.setString(3, like);
			ps.setString(4, like);

			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					// JOIN結果を「検索結果表示用DTO」に詰め替える
					SnippetSearchRow r = new SnippetSearchRow();
					r.setSnippetId(rs.getInt("SNIPPET_ID"));
					r.setGroupId(rs.getInt("GROUP_ID"));
					r.setGroupTitle(rs.getString("GROUP_TITLE"));
					r.setCategoryId(rs.getInt("CATEGORY_ID"));
					r.setCategoryTitle(rs.getString("CATEGORY_TITLE"));
					r.setTitle(rs.getString("SNIPPET_TITLE"));
					r.setDeleted(rs.getBoolean("SNIPPET_DELETED"));
					r.setUpdatedAt(rs.getString("UPDATED_AT"));
					list.add(r);
				}
			}
		}

		return list;
	}

	/**
	 * LIKE用の最低限エスケープ
	 * - % と _ は LIKE のワイルドカードなのでエスケープ
	 * - \ 自体も ESCAPE 文字として使うので二重化
	 */
	private String escapeLike(String s) {
		if (s == null)
			return "";
		return s.replace("\\", "\\\\")
				.replace("%", "\\%")
				.replace("_", "\\_");
	}

	/* =========================
	 * 登録系
	 * ========================= */

	/**
	 * CodeSnippet を新規登録（モデルに生成IDをセット）
	 *
	 * - sort_order は「そのグループ内の最大+1」を付与して末尾追加
	 * - deleted は FALSE で登録
	 * - created_at/updated_at は現在時刻
	 */
	public void insert(CodeSnippet snippet) throws SQLException {
		String sql = """
					INSERT INTO code_snippets
					  (group_id, title, code, deleted, created_at, updated_at, sort_order)
					VALUES
					  (?, ?, ?, FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,
					   COALESCE((SELECT MAX(sort_order) FROM code_snippets WHERE group_id = ?), 0) + 1)
				""";

		try (Connection conn = DbUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

			ps.setInt(1, snippet.getGroupId());
			ps.setString(2, snippet.getTitle());
			ps.setString(3, snippet.getCode());
			ps.setInt(4, snippet.getGroupId()); // サブクエリ用

			ps.executeUpdate();

			try (ResultSet rs = ps.getGeneratedKeys()) {
				if (rs.next())
					snippet.setId(rs.getInt(1));
			}
		}
	}

	/* =========================
	 * 論理削除 / 復元（単体）
	 *  - ★グループ同期込み（トランザクション）
	 * ========================= */

	/**
	 * 論理削除（Connectionあり）
	 * - 既に deleted=TRUE のものは更新しない（0件）
	 * - 呼び出し側トランザクションに参加できる
	 */
	public int logicalDelete(Connection conn, int snippetId) throws SQLException {
		String sql = """
					UPDATE code_snippets
					   SET deleted = TRUE,
					       updated_at = CURRENT_TIMESTAMP
					 WHERE id = ?
					   AND deleted = FALSE
				""";

		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setInt(1, snippetId);
			return ps.executeUpdate();
		}
	}

	/**
	 * 復元（Connectionあり）
	 * - 既に deleted=FALSE のものは更新しない（0件）
	 * - 呼び出し側トランザクションに参加できる
	 */
	public int restore(Connection conn, int snippetId) throws SQLException {
		String sql = """
					UPDATE code_snippets
					   SET deleted = FALSE,
					       updated_at = CURRENT_TIMESTAMP
					 WHERE id = ?
					   AND deleted = TRUE
				""";

		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setInt(1, snippetId);
			return ps.executeUpdate();
		}
	}

	/**
	 * 論理削除（Connectionなし・互換API）
	 *
	 * - 内部でTxを開始し、スニペット削除とグループ同期を「同一Tx」で行う
	 * - 処理順:
	 *   1) snippetId から group_id を取得（同一コネクション）
	 *   2) スニペットを deleted=TRUE
	 *   3) 削除後、activeが0ならグループを deleted=TRUE にする
	 */
	public int logicalDelete(int snippetId) throws SQLException {
		SnippetGroupDAO groupDAO = new SnippetGroupDAO();

		try (Connection conn = DbUtil.getConnection()) {
			conn.setAutoCommit(false);
			try {
				Integer groupId = findGroupIdBySnippetId(conn, snippetId);
				if (groupId == null) {
					conn.rollback();
					return 0;
				}

				int updated = logicalDelete(conn, snippetId);
				if (updated == 0) {
					conn.rollback(); // 変更なし（すでにTRUE等）
					return 0;
				}

				// 削除後、DELETED=FALSE が1件もなければグループを TRUE に
				groupDAO.markDeletedIfNoActive(conn, groupId);

				conn.commit();
				return updated;

			} catch (SQLException e) {
				conn.rollback();
				throw e;
			} finally {
				conn.setAutoCommit(true);
			}
		}
	}

	/**
	 * 復元（Connectionなし・互換API）
	 *
	 * - 内部でTxを開始し、スニペット復元とグループ同期を「同一Tx」で行う
	 * - 処理順:
	 *   1) snippetId から group_id を取得
	 *   2) スニペットを deleted=FALSE
	 *   3) 復元できたなら、グループも deleted=FALSE へ戻す（即戻しでOK）
	 */
	public int restore(int snippetId) throws SQLException {
		SnippetGroupDAO groupDAO = new SnippetGroupDAO();

		try (Connection conn = DbUtil.getConnection()) {
			conn.setAutoCommit(false);
			try {
				Integer groupId = findGroupIdBySnippetId(conn, snippetId);
				if (groupId == null) {
					conn.rollback();
					return 0;
				}

				int updated = restore(conn, snippetId);
				if (updated == 0) {
					conn.rollback();
					return 0;
				}

				// 復元した時点で active は必ず増えるので即 FALSE でOK
				groupDAO.markUndeleted(conn, groupId);

				conn.commit();
				return updated;

			} catch (SQLException e) {
				conn.rollback();
				throw e;
			} finally {
				conn.setAutoCommit(true);
			}
		}
	}

	/* =========================
	 * グループ単位（★Connection版を追加）
	 * ========================= */

	/**
	 * グループ内スニペットを一括論理削除（Connectionあり）
	 * - deleted=FALSE のものだけ TRUE にする
	 * - 0件でもOK（0を返す）
	 */
	public int logicalDeleteByGroupId(Connection conn, int groupId) throws SQLException {
		String sql = """
					UPDATE code_snippets
					   SET deleted = TRUE,
					       updated_at = CURRENT_TIMESTAMP
					 WHERE group_id = ?
					   AND deleted = FALSE
				""";
		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setInt(1, groupId);
			return ps.executeUpdate(); // 0でもOK
		}
	}

	/** 互換用（Connectionなし）: 単純にコネクションを作って上のメソッドを呼ぶ */
	public int logicalDeleteByGroupId(int groupId) throws SQLException {
		try (Connection conn = DbUtil.getConnection()) {
			return logicalDeleteByGroupId(conn, groupId);
		}
	}

	/**
	 * グループ内スニペットを一括復元（Connectionあり）
	 * - deleted=TRUE のものだけ FALSE に戻す
	 */
	public int restoreByGroupId(Connection conn, int groupId) throws SQLException {
		String sql = """
					UPDATE code_snippets
					   SET deleted = FALSE,
					       updated_at = CURRENT_TIMESTAMP
					 WHERE group_id = ?
					   AND deleted = TRUE
				""";
		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setInt(1, groupId);
			return ps.executeUpdate();
		}
	}

	/** 互換用（Connectionなし） */
	public int restoreByGroupId(int groupId) throws SQLException {
		try (Connection conn = DbUtil.getConnection()) {
			return restoreByGroupId(conn, groupId);
		}
	}

	/* =========================
	 * 完全削除（物理）
	 * ========================= */

	/**
	 * 物理削除（単体）
	 * - 安全のため deleted=TRUE のものだけ DELETE できる（誤削除防止）
	 */
	public int hardDelete(int snippetId) throws SQLException {
		String sql = """
					DELETE FROM code_snippets
					 WHERE id = ?
					   AND deleted = TRUE
				""";

		try (Connection conn = DbUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {

			ps.setInt(1, snippetId);
			return ps.executeUpdate();
		}
	}

	/**
	 * 物理削除（グループ単位 / Connectionなし）
	 * - deleted=TRUE のものだけ消す
	 */
	public int hardDeleteByGroupId(int groupId) throws SQLException {
		String sql = """
					DELETE FROM code_snippets
					 WHERE group_id = ?
					   AND deleted = TRUE
				""";

		try (Connection conn = DbUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {

			ps.setInt(1, groupId);
			return ps.executeUpdate();
		}
	}

	/**
	 * 物理削除（グループ単位 / Connectionあり）
	 * - 呼び出し側Txに参加したい場合に使う
	 */
	public int hardDeleteByGroupId(Connection conn, int groupId) throws SQLException {
		String sql = """
				    DELETE FROM code_snippets
				     WHERE group_id = ?
				       AND deleted = TRUE
				""";
		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setInt(1, groupId);
			return ps.executeUpdate();
		}
	}

	/* =========================
	 * 更新系
	 * ========================= */

	/**
	 * タイトル/コードを更新（activeのみ）
	 * - deleted=TRUE のものは更新しない（編集対象外扱い）
	 * - updated_at を更新
	 */
	public int updateSnippet(int id, String title, String code) throws SQLException {
		String sql = """
					UPDATE code_snippets
					   SET title = ?,
					       code = ?,
					       updated_at = CURRENT_TIMESTAMP
					 WHERE id = ?
					   AND deleted = FALSE
				""";

		try (Connection conn = DbUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {

			ps.setString(1, title);
			ps.setString(2, code);
			ps.setInt(3, id);
			return ps.executeUpdate();
		}
	}

	/**
	 * 並び順（sort_order）をまとめて更新する
	 *
	 * - idsInOrder の順番通りに sort_order = 1,2,3... を振る
	 * - groupId も条件に入れて「別グループのID混入」を防ぐ
	 * - batch + 1Tx でまとめて更新
	 */
	public void updateSortOrders(int groupId, List<Integer> idsInOrder) throws SQLException {
		if (idsInOrder == null || idsInOrder.isEmpty())
			return;

		String sql = """
					UPDATE code_snippets
					   SET sort_order = ?,
					       updated_at = CURRENT_TIMESTAMP
					 WHERE id = ?
					   AND group_id = ?
				""";

		try (Connection conn = DbUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {

			conn.setAutoCommit(false);
			try {
				int order = 1;
				for (Integer id : idsInOrder) {
					if (id == null)
						continue;
					ps.setInt(1, order++);
					ps.setInt(2, id);
					ps.setInt(3, groupId);
					ps.addBatch();
				}
				ps.executeBatch();
				conn.commit();
			} catch (SQLException e) {
				conn.rollback();
				throw e;
			} finally {
				conn.setAutoCommit(true);
			}
		}
	}

	/* =========================
	 * ★追加：同一Tx内で group_id を取得
	 * ========================= */

	/**
	 * snippetId から group_id を取得する（Connectionあり）
	 * - 単体削除/復元で「同一Tx内」で group_id を参照したい用途
	 */
	private Integer findGroupIdBySnippetId(Connection conn, int snippetId) throws SQLException {
		String sql = "SELECT group_id FROM code_snippets WHERE id = ?";
		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setInt(1, snippetId);
			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next())
					return rs.getInt(1);
				return null;
			}
		}
	}

	/* =========================
	 * 共通マッピング
	 * ========================= */

	/**
	 * ResultSet 1行 -> CodeSnippet へ変換
	 * - sort_order が null の場合は 0 扱いにしている
	 *   （COALESCE(sort_order, id) の ORDER と整合を取りやすい）
	 */
	private CodeSnippet mapRow(ResultSet rs) throws SQLException {
		int sortOrder = rs.getInt("sort_order");
		if (rs.wasNull())
			sortOrder = 0;

		return new CodeSnippet(
				rs.getInt("id"),
				rs.getInt("group_id"),
				rs.getString("title"),
				rs.getString("code"),
				rs.getBoolean("deleted"),
				rs.getTimestamp("created_at"),
				rs.getTimestamp("updated_at"),
				sortOrder);
	}

	/*
	 * =========================
	 * スリム化の余地（コメントのみ）
	 * =========================
	 *
	 * 1) countByGroupId と countNotDeletedByGroupId は内部共通化できる
	 *    - 例: private int countByGroupId(int groupId, Boolean deletedFilter)
	 *
	 * 2) findByGroupId / findByGroupIdInternal は public 1本 + includeDeleted で十分
	 *    - ただし呼び出し側の可読性（All/NotDeleted）を優先するなら現状もアリ
	 *
	 * 3) insertAndGetId と insert は「sort_order初期値」が別（1固定 vs max+1）
	 *    - 意図が明確ならOK。混在が気になるなら用途別にコメントを強める or 片方に寄せる余地
	 *
	 * 4) Connectionなし版（logicalDelete/restore）はTx開始まで含む便利API。
	 *    - ただしDAOが「グループDAO」を new して呼ぶ構造になるため、
	 *      将来Service層を作るならそちらへ同期処理を移す余地がある（DAOを薄くできる）
	 *
	 * 5) searchAll は LIKE + LOWER なので件数が増えると重くなりやすい
	 *    - 将来的には全文検索（FTS）や検索対象の絞り込み、インデックス設計の余地あり
	 */
}
