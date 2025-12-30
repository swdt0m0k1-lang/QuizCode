package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import model.CodeSnippet;
import util.DbUtil;

public class CodeSnippetDAO {

	/* =========================
	 * 取得系
	 * ========================= */

	/** グループIDに紐づくスニペット（削除されていないもののみ） */
	public List<CodeSnippet> findByGroupIdNotDeleted(int groupId) throws SQLException {
		return findByGroupId(groupId, false);
	}

	/** グループIDに紐づくスニペット（削除済含む） */
	public List<CodeSnippet> findByGroupIdAll(int groupId) throws SQLException {
		return findByGroupId(groupId, true);
	}

	/** ★追加：Servlet側でincludeDeletedを直接渡したいとき用 */
	public List<CodeSnippet> findByGroupId(int groupId, boolean includeDeleted) throws SQLException {
		return findByGroupIdInternal(groupId, includeDeleted);
	}

	/** 共通取得（内部） */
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
				while (rs.next()) {
					list.add(mapRow(rs));
				}
			}
		}
		return list;
	}

	/** ID指定で取得（削除済含む） */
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
				if (rs.next()) {
					return mapRow(rs);
				}
			}
		}
		return null;
	}

	/* =========================
	 * 登録系
	 * ========================= */

	/** コードスニペット登録（末尾に sort_order を自動採番） */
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
				if (rs.next()) {
					snippet.setId(rs.getInt(1));
				}
			}
		}
	}

	/* =========================
	 * 論理削除 / 復元
	 * ========================= */

	/** スニペット論理削除 */
	public int logicalDelete(int snippetId) throws SQLException {
		String sql = """
					UPDATE code_snippets
					   SET deleted = TRUE,
					       updated_at = CURRENT_TIMESTAMP
					 WHERE id = ?
					   AND deleted = FALSE
				""";

		try (Connection conn = DbUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {

			ps.setInt(1, snippetId);
			return ps.executeUpdate();
		}
	}

	/** ★復元（RuntimeExceptionにせず throws SQLException に統一） */
	public int restore(int snippetId) throws SQLException {
		String sql = """
					UPDATE code_snippets
					   SET deleted = FALSE,
					       updated_at = CURRENT_TIMESTAMP
					 WHERE id = ?
					   AND deleted = TRUE
				""";

		try (Connection conn = DbUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {

			ps.setInt(1, snippetId);
			return ps.executeUpdate();
		}
	}

	/** グループ内スニペット一括論理削除 */
	public int logicalDeleteByGroupId(int groupId) throws SQLException {
		String sql = """
					UPDATE code_snippets
					   SET deleted = TRUE,
					       updated_at = CURRENT_TIMESTAMP
					 WHERE group_id = ?
					   AND deleted = FALSE
				""";

		try (Connection conn = DbUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {

			ps.setInt(1, groupId);
			return ps.executeUpdate();
		}
	}

	/* =========================
	 * 完全削除（物理削除）
	 * ========================= */

	/**
	 * スニペット完全削除（削除済=TRUE のものだけ消す：誤爆防止）
	 * @return 削除件数（0なら「存在しない」or「まだ削除済ではない」）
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

	/* =========================
	 * 更新系
	 * ========================= */

	/** ★スニペット編集（削除済みは更新しない + UPDATED_AT更新） */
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

	/** スニペット並び替え（同一グループ内） */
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
