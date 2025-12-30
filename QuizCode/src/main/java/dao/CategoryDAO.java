package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import model.Category;
import util.DbUtil;

public class CategoryDAO {

	/** 削除されていないカテゴリを表示順で取得 */
	public List<Category> findAllActive() throws SQLException {
		String sql = """
					SELECT id, title, sort_order, deleted, created_at, updated_at
					  FROM categories
					 WHERE deleted = FALSE
					 ORDER BY sort_order, id
				""";

		List<Category> list = new ArrayList<>();

		try (Connection con = DbUtil.getConnection();
				PreparedStatement ps = con.prepareStatement(sql);
				ResultSet rs = ps.executeQuery()) {

			while (rs.next()) {
				list.add(mapRow(rs));
			}
		}
		return list;
	}

	/** ID指定で取得 */
	public Category findById(int id) throws SQLException {
		String sql = """
					SELECT id, title, sort_order, deleted, created_at, updated_at
					  FROM categories
					 WHERE id = ?
				""";

		try (Connection con = DbUtil.getConnection();
				PreparedStatement ps = con.prepareStatement(sql)) {

			ps.setInt(1, id);

			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next()) {
					return mapRow(rs);
				}
			}
		}
		return null;
	}

	/** ★未分類のIDを取得（無ければ例外） */
	public int findUncategorizedId() throws SQLException {
		String sql = """
					SELECT id
					  FROM categories
					 WHERE deleted = FALSE
					   AND title = '未分類'
					 ORDER BY id
					 LIMIT 1
				""";

		try (Connection con = DbUtil.getConnection();
				PreparedStatement ps = con.prepareStatement(sql);
				ResultSet rs = ps.executeQuery()) {

			if (rs.next()) {
				return rs.getInt("id");
			}
		}
		throw new SQLException("未分類カテゴリが見つかりません（CATEGORIESに '未分類' を作成してください）");
	}

	/** 共通マッピング */
	private Category mapRow(ResultSet rs) throws SQLException {
		return new Category(
				rs.getInt("id"),
				rs.getString("title"),
				rs.getInt("sort_order"),
				rs.getBoolean("deleted"),
				rs.getTimestamp("created_at"),
				rs.getTimestamp("updated_at"));
	}
}
