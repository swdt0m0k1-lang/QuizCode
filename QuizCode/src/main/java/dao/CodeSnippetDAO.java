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

	/** 共通取得メソッド */
	private List<CodeSnippet> findByGroupId(int groupId, boolean includeDeleted) throws SQLException {
		List<CodeSnippet> list = new ArrayList<>();

		// ★ sort_order を必ずSELECTする（mapRowが読むため）
		String sql = "SELECT id, group_id, title, code, deleted, created_at, updated_at, sort_order "
				+ "FROM code_snippets "
				+ "WHERE group_id = ?"
				+ (includeDeleted ? "" : " AND deleted = FALSE")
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
		String sql = "SELECT id, group_id, title, code, deleted, created_at, updated_at, sort_order "
				+ "FROM code_snippets WHERE id = ?";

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
				INSERT INTO CODE_SNIPPETS
				  (GROUP_ID, TITLE, CODE, DELETED, CREATED_AT, UPDATED_AT, SORT_ORDER)
				VALUES
				  (?, ?, ?, FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,
				   COALESCE((SELECT MAX(SORT_ORDER) FROM CODE_SNIPPETS WHERE GROUP_ID = ?), 0) + 1)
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
	 * 論理削除
	 * ========================= */

	/** スニペット論理削除 */
	public int logicalDelete(int snippetId) throws SQLException {
		String sql = "UPDATE code_snippets "
				+ "SET deleted = TRUE, updated_at = CURRENT_TIMESTAMP "
				+ "WHERE id = ? AND deleted = FALSE";

		try (Connection conn = DbUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {

			ps.setInt(1, snippetId);
			return ps.executeUpdate();
		}
	}

	public void restore(int snippetId) {
		String sql = """
				    UPDATE CODE_SNIPPETS
				       SET DELETED = FALSE,
				           UPDATED_AT = CURRENT_TIMESTAMP
				     WHERE ID = ?
				""";

		try (Connection con = DbUtil.getConnection();
				PreparedStatement ps = con.prepareStatement(sql)) {

			ps.setInt(1, snippetId);
			ps.executeUpdate();

		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
	}

	// コードグループの一括削除 (論理)
	public int logicalDeleteByGroupId(int groupId) throws SQLException {
		String sql = """
					UPDATE CODE_SNIPPETS
					   SET DELETED = TRUE,
					       UPDATED_AT = CURRENT_TIMESTAMP
					 WHERE GROUP_ID = ?
					   AND DELETED = FALSE
				""";
		try (Connection conn = DbUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {

			ps.setInt(1, groupId);
			return ps.executeUpdate();
		}
	}

	// スニペットの編集（削除済みは更新しない + UPDATED_AT更新）
	public int updateSnippet(int id, String title, String code) {
		String sql = """
					UPDATE CODE_SNIPPETS
					   SET TITLE = ?,
					       CODE = ?,
					       UPDATED_AT = CURRENT_TIMESTAMP
					 WHERE ID = ?
					   AND DELETED = FALSE
				""";

		try (Connection conn = DbUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {

			ps.setString(1, title);
			ps.setString(2, code);
			ps.setInt(3, id);

			return ps.executeUpdate();
		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
	}

	// スニペット並び替え（同一グループ内）
	public void updateSortOrders(int groupId, List<Integer> idsInOrder) throws SQLException {
		if (idsInOrder == null || idsInOrder.isEmpty())
			return;

		String sql = "UPDATE CODE_SNIPPETS "
				+ "SET sort_order = ?, updated_at = CURRENT_TIMESTAMP "
				+ "WHERE id = ? AND group_id = ?";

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
			sortOrder = 0; // NULLなら0に寄せる（運用次第で 9999 とかでもOK）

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
