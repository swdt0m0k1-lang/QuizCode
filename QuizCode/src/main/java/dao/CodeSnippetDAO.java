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

public class CodeSnippetDAO {

	/* =========================
	 * 取得系
	 * ========================= */

	public Map<Integer, Integer> countByGroupIds(List<Integer> groupIds, boolean includeDeleted) throws SQLException {
		Map<Integer, Integer> map = new java.util.HashMap<>();
		if (groupIds == null || groupIds.isEmpty())
			return map;

		String in = groupIds.stream().map(x -> "?").collect(java.util.stream.Collectors.joining(","));
		String sql = """
				SELECT GROUP_ID, COUNT(*) AS CNT
				  FROM CODE_SNIPPETS
				 WHERE GROUP_ID IN (""" + in + ")"
				+ (includeDeleted ? "" : " AND DELETED = FALSE")
				+ " GROUP BY GROUP_ID";

		try (Connection con = DbUtil.getConnection();
				PreparedStatement ps = con.prepareStatement(sql)) {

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

	public List<CodeSnippet> findByGroupIdNotDeleted(int groupId) throws SQLException {
		return findByGroupId(groupId, false);
	}

	public List<CodeSnippet> findByGroupIdAll(int groupId) throws SQLException {
		return findByGroupId(groupId, true);
	}

	public List<CodeSnippet> findByGroupId(int groupId, boolean includeDeleted) throws SQLException {
		return findByGroupIdInternal(groupId, includeDeleted);
	}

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
				rs.next();
				return rs.getInt(1);
			}
		}
	}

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

			try (ResultSet keys = ps.getGeneratedKeys()) {
				if (keys.next())
					return keys.getInt(1);
				throw new SQLException("generated key not returned");
			}
		}
	}

	// ※updatedAtが不要ならServlet側もDAO側もこのメソッドは削除してOK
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

			ps.setString(1, like);
			ps.setString(2, like);
			ps.setString(3, like);
			ps.setString(4, like);

			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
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

	// LIKE用の最低限エスケープ（% と _ と \）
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
			ps.setInt(4, snippet.getGroupId());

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

	/** 論理削除（Connectionあり：トランザクション用） */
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

	/** 復元（Connectionあり：トランザクション用） */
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
	 * 論理削除（既存互換：Connectionなし）
	 * - ★削除後「activeが0ならグループをTRUEへ」を同一Txで実行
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
	 * 復元（既存互換：Connectionなし）
	 * - ★復元後は「グループを即FALSEへ」を同一Txで実行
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

	/** グループ内スニペット一括論理削除（Connectionあり：トランザクション用） */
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

	/** 既存互換：Connectionなし */
	public int logicalDeleteByGroupId(int groupId) throws SQLException {
		try (Connection conn = DbUtil.getConnection()) {
			return logicalDeleteByGroupId(conn, groupId);
		}
	}

	/** グループ内スニペット一括復元（Connectionあり） */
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

	public int restoreByGroupId(int groupId) throws SQLException {
		try (Connection conn = DbUtil.getConnection()) {
			return restoreByGroupId(conn, groupId);
		}
	}

	/* =========================
	 * 完全削除（物理）
	 * ========================= */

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
}
