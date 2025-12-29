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

	/** 最新のグループを取得（削除されていない） */
	public SnippetGroup findLatestGroupNotDeleted() throws SQLException {
		String sql = "SELECT id, title, created_at, deleted "
				+ "FROM snippet_groups WHERE deleted = FALSE "
				+ "ORDER BY id DESC LIMIT 1";

		try (Connection conn = DbUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql);
				ResultSet rs = ps.executeQuery()) {

			if (rs.next()) {
				return mapRow(rs);
			}
		}
		return null;
	}

	/** ID指定でグループ取得 */
	public SnippetGroup findById(int id) throws SQLException {
		String sql = "SELECT id, title, created_at, deleted FROM snippet_groups WHERE id = ?";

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

	/** 新しいグループを作成して自動採番 ID を返す（タイトルあり） */
	public int insertGroup(String title) throws SQLException {
		String sql = "INSERT INTO snippet_groups(title, deleted, created_at) "
				+ "VALUES (?, FALSE, CURRENT_TIMESTAMP)";

		try (Connection conn = DbUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

			ps.setString(1, title);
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
		String sql = "SELECT id, title, created_at, deleted FROM snippet_groups ORDER BY id";

		try (Connection conn = DbUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql);
				ResultSet rs = ps.executeQuery()) {

			while (rs.next()) {
				list.add(mapRow(rs));
			}
		}
		return list;
	}

	// グループ名更新（削除済は更新しない）
	public int updateTitle(int groupId, String title) throws SQLException {
		String sql = "UPDATE SNIPPET_GROUPS "
				+ "SET TITLE = ?  "
				+ "WHERE ID = ? AND DELETED = FALSE";

		try (Connection conn = DbUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {

			ps.setString(1, title);
			ps.setInt(2, groupId);
			return ps.executeUpdate();
		}
	}

	/** 共通マッピング */
	private SnippetGroup mapRow(ResultSet rs) throws SQLException {
		return new SnippetGroup(
				rs.getInt("id"),
				rs.getString("title"),
				rs.getBoolean("deleted"),
				rs.getTimestamp("created_at"));
	}
}
