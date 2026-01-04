package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import model.SnippetGroup;
import util.DbUtil;

public class SnippetGroupDAO {

	private static final int DEFAULT_CATEGORY_ID = 1;

	public SnippetGroup findLatestGroupNotDeleted() throws SQLException {
		String sql = """
					SELECT id, title, created_at, deleted, category_id
					  FROM snippet_groups
					 WHERE deleted = FALSE
					 ORDER BY id DESC
					 LIMIT 1
				""";

		try (Connection conn = DbUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql);
				ResultSet rs = ps.executeQuery()) {

			if (rs.next())
				return mapRowWithCategory(rs);
		}
		return null;
	}

	public SnippetGroup findById(int id) throws SQLException {
		String sql = """
					SELECT id, title, created_at, deleted, category_id
					  FROM snippet_groups
					 WHERE id = ?
				""";

		try (Connection conn = DbUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {

			ps.setInt(1, id);

			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next())
					return mapRowWithCategory(rs);
			}
		}
		return null;
	}

	public int insertGroup(String title) throws SQLException {
		return insertGroup(title, DEFAULT_CATEGORY_ID);
	}

	public int insertGroup(String title, int categoryId) throws SQLException {
		String sql = """
					INSERT INTO snippet_groups(title, category_id, deleted, created_at)
					VALUES (?, ?, FALSE, CURRENT_TIMESTAMP)
				""";

		try (Connection conn = DbUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

			ps.setString(1, title);
			ps.setInt(2, categoryId);

			ps.executeUpdate();

			try (ResultSet rs = ps.getGeneratedKeys()) {
				if (rs.next())
					return rs.getInt(1);
			}
		}
		throw new SQLException("グループ登録に失敗しました");
	}

	public int insertAndGetId(String title) throws SQLException {
		return insertGroup(title);
	}

	public int insertAndGetId(String title, int categoryId) throws SQLException {

		String sql = """
					INSERT INTO snippet_groups (title, category_id, deleted, created_at)
					VALUES (?, ?, FALSE, CURRENT_TIMESTAMP)
				""";

		try (Connection con = DbUtil.getConnection();
				PreparedStatement ps = con.prepareStatement(sql, java.sql.Statement.RETURN_GENERATED_KEYS)) {

			ps.setString(1, title);
			ps.setInt(2, categoryId);
			ps.executeUpdate();

			try (ResultSet rs = ps.getGeneratedKeys()) {
				if (rs.next()) {
					return rs.getInt(1);
				}
			}
		}

		throw new SQLException("グループIDの採番取得に失敗しました");
	}

	/* =========================
	 * ★追加：存在チェック
	 * ========================= */
	public boolean existsById(Connection conn, int groupId) throws SQLException {
		String sql = "SELECT 1 FROM snippet_groups WHERE id = ?";
		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setInt(1, groupId);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next();
			}
		}
	}

	public boolean existsById(int groupId) throws SQLException {
		try (Connection conn = DbUtil.getConnection()) {
			return existsById(conn, groupId);
		}
	}

	/* =========================
	 * 論理削除（★Connection版を追加）
	 * ========================= */

	/** 論理削除（Connectionあり：トランザクション用） */
	public int logicalDelete(Connection conn, int groupId) throws SQLException {
		String sql = "UPDATE snippet_groups SET deleted = TRUE WHERE id = ?";
		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setInt(1, groupId);
			return ps.executeUpdate();
		}
	}

	/** 既存互換：Connectionなし */
	public int logicalDelete(int groupId) throws SQLException {
		try (Connection conn = DbUtil.getConnection()) {
			return logicalDelete(conn, groupId);
		}
	}

	/* =========================
	 * ★追加：グループ状態同期（スニペット実態で）
	 * ========================= */

	/**
	 * 配下に DELETED=FALSE が1件も無ければ、グループを DELETED=TRUE にする。
	 * 0件グループも "no active" なので TRUE になる。
	 * ※トランザクション用（Connectionあり）
	 */
	public int markDeletedIfNoActive(Connection conn, int groupId) throws SQLException {
		String sql = """
				UPDATE snippet_groups g
				   SET deleted = TRUE
				 WHERE g.id = ?
				   AND g.deleted = FALSE
				   AND NOT EXISTS (
				       SELECT 1
				         FROM code_snippets s
				        WHERE s.group_id = g.id
				          AND s.deleted = FALSE
				   )
				""";
		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setInt(1, groupId);
			return ps.executeUpdate(); // 0でもOK
		}
	}

	/**
	 * グループを DELETED=FALSE に戻す（復元時に使用）。
	 * ※トランザクション用（Connectionあり）
	 */
	public int markUndeleted(Connection conn, int groupId) throws SQLException {
		String sql = """
				UPDATE snippet_groups
				   SET deleted = FALSE
				 WHERE id = ?
				   AND deleted = TRUE
				""";
		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setInt(1, groupId);
			return ps.executeUpdate(); // 0でもOK
		}
	}

	/* =========================
	 * 取得系
	 * ========================= */

	public List<SnippetGroup> findAllGroups() throws SQLException {
		List<SnippetGroup> list = new ArrayList<>();
		String sql = """
					SELECT id, title, created_at, deleted, category_id
					  FROM snippet_groups
					 ORDER BY id
				""";

		try (Connection conn = DbUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql);
				ResultSet rs = ps.executeQuery()) {

			while (rs.next())
				list.add(mapRowWithCategory(rs));
		}
		return list;
	}

	public List<SnippetGroup> findByCategoryId(int categoryId) throws SQLException {
		String sql = """
					SELECT id, title, created_at, deleted, category_id
					  FROM snippet_groups
					 WHERE deleted = FALSE
					   AND category_id = ?
					 ORDER BY id
				""";

		List<SnippetGroup> list = new ArrayList<>();

		try (Connection conn = DbUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {

			ps.setInt(1, categoryId);

			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next())
					list.add(mapRowWithCategory(rs));
			}
		}
		return list;
	}

	public List<SnippetGroup> findByCategoryIdAll(int categoryId) throws SQLException {
		String sql = """
				    SELECT id, category_id, title, deleted, created_at
				      FROM snippet_groups
				     WHERE category_id = ?
				     ORDER BY id
				""";

		List<SnippetGroup> list = new ArrayList<>();

		try (Connection con = DbUtil.getConnection();
				PreparedStatement ps = con.prepareStatement(sql)) {

			ps.setInt(1, categoryId);

			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					SnippetGroup g = new SnippetGroup();
					g.setId(rs.getInt("id"));
					g.setCategoryId(rs.getInt("category_id"));
					g.setTitle(rs.getString("title"));
					g.setDeleted(rs.getBoolean("deleted"));
					g.setCreatedAt(rs.getTimestamp("created_at")); // ★モデルにあるのでセット
					list.add(g);
				}
			}
		}
		return list;
	}

	public List<SnippetGroup> findDeletedByCategoryId(int categoryId) throws SQLException {
		String sql = """
				SELECT id, title, created_at, deleted, category_id
				  FROM snippet_groups
				 WHERE deleted = TRUE
				   AND category_id = ?
				 ORDER BY id
				""";
		List<SnippetGroup> list = new ArrayList<>();
		try (Connection conn = DbUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setInt(1, categoryId);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next())
					list.add(mapRowWithCategory(rs));
			}
		}
		return list;
	}

	public List<SnippetGroup> findAllDeleted() throws SQLException {
		String sql = """
				SELECT id, title, created_at, deleted, category_id
				  FROM snippet_groups
				 WHERE deleted = TRUE
				 ORDER BY id DESC
				""";

		List<SnippetGroup> list = new ArrayList<>();

		try (Connection conn = DbUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql);
				ResultSet rs = ps.executeQuery()) {

			while (rs.next())
				list.add(mapRowWithCategory(rs));
		}
		return list;
	}

	public int updateTitle(int groupId, String title) throws SQLException {
		String sql = """
					UPDATE snippet_groups
					   SET title = ?
					 WHERE id = ?
					   AND deleted = FALSE
				""";

		try (Connection conn = DbUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {

			ps.setString(1, title);
			ps.setInt(2, groupId);
			return ps.executeUpdate();
		}
	}

	private SnippetGroup mapRow(ResultSet rs) throws SQLException {
		return new SnippetGroup(
				rs.getInt("id"),
				rs.getString("title"),
				rs.getBoolean("deleted"),
				rs.getTimestamp("created_at"));
	}

	private SnippetGroup mapRowWithCategory(ResultSet rs) throws SQLException {
		SnippetGroup g = mapRow(rs);
		g.setCategoryId(rs.getInt("category_id"));
		return g;
	}
}
