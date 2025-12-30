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

	// ひとまず「未分類」カテゴリIDを固定（あとでCategoryDAOで解決してもOK）
	private static final int DEFAULT_CATEGORY_ID = 1;

	/** 最新のグループを取得（削除されていない） */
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

			if (rs.next()) {
				return mapRowWithCategory(rs);
			}
		}
		return null;
	}

	/** ID指定でグループ取得 */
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
				if (rs.next()) {
					return mapRowWithCategory(rs);
				}
			}
		}
		return null;
	}

	/** 新しいグループを作成して自動採番 ID を返す（タイトルあり）
	 *  ※カテゴリ未指定の場合は未分類(1)に入れる
	 */
	public int insertGroup(String title) throws SQLException {
		return insertGroup(title, DEFAULT_CATEGORY_ID);
	}

	/** ★追加：カテゴリIDを指定してグループ作成 */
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
				if (rs.next()) {
					return rs.getInt(1);
				}
			}
		}
		throw new SQLException("グループ登録に失敗しました");
	}

	/** 新しいグループを作成して ID を返す（タイトルなし用） */
	public int insertAndGetId(String title) throws SQLException {
		return insertGroup(title); // insertGroup と同じ処理で統一
	}

	/** 論理削除 */
	public void deleteGroup(int groupId) throws SQLException {
		String sql = "UPDATE snippet_groups SET deleted = TRUE WHERE id = ?";

		try (Connection conn = DbUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {

			ps.setInt(1, groupId);
			ps.executeUpdate();
		}
	}

	/** ★全グループ取得（削除済含む） */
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

			while (rs.next()) {
				list.add(mapRowWithCategory(rs));
			}
		}
		return list;
	}

	/** カテゴリ別にグループ一覧（deleted=falseのみ） */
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
				while (rs.next()) {
					list.add(mapRowWithCategory(rs));
				}
			}
		}
		return list;
	}

	// グループ名更新（削除済は更新しない）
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

	/** 既存の共通マッピング（カテゴリ無し） */
	private SnippetGroup mapRow(ResultSet rs) throws SQLException {
		return new SnippetGroup(
				rs.getInt("id"),
				rs.getString("title"),
				rs.getBoolean("deleted"),
				rs.getTimestamp("created_at"));
	}

	/** ★カテゴリ込みマッピング */
	private SnippetGroup mapRowWithCategory(ResultSet rs) throws SQLException {
		SnippetGroup g = mapRow(rs);
		g.setCategoryId(rs.getInt("category_id"));
		return g;
	}
}
