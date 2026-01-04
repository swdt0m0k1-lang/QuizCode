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

	public List<Category> findAllNotDeletedOrderBySort() {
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
				Category c = new Category();
				c.setId(rs.getInt("id"));
				c.setTitle(rs.getString("title"));
				c.setSortOrder(rs.getInt("sort_order"));
				c.setDeleted(rs.getBoolean("deleted"));
				// created_at/updated_at はモデルにあればセット（なければ不要）
				list.add(c);
			}

		} catch (SQLException e) {
			throw new RuntimeException(e);
		}

		return list;
	}

	public void updateTitle(int id, String title) {

		String sql = """
					UPDATE categories
					   SET title = ?,
					       updated_at = CURRENT_TIMESTAMP
					 WHERE id = ?
				""";

		try (Connection con = DbUtil.getConnection();
				PreparedStatement ps = con.prepareStatement(sql)) {

			ps.setString(1, title);
			ps.setInt(2, id);
			ps.executeUpdate();

		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
	}

	public int getNextSortOrder(int step) {
		String sql = "SELECT COALESCE(MAX(sort_order), 0) AS max_so FROM categories WHERE deleted = FALSE";

		try (Connection con = DbUtil.getConnection();
				PreparedStatement ps = con.prepareStatement(sql);
				ResultSet rs = ps.executeQuery()) {

			int max = 0;
			if (rs.next())
				max = rs.getInt("max_so");
			return max + step;

		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
	}

	public void insert(String title, int sortOrder) {
		String sql = """
					INSERT INTO categories (title, sort_order, deleted, created_at, updated_at)
					VALUES (?, ?, FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
				""";

		try (Connection con = DbUtil.getConnection();
				PreparedStatement ps = con.prepareStatement(sql)) {

			ps.setString(1, title);
			ps.setInt(2, sortOrder);
			ps.executeUpdate();

		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
	}

	public boolean existsByTitleNotDeleted(String title) {

		String sql = """
					SELECT 1
					  FROM categories
					 WHERE deleted = FALSE
					   AND LOWER(title) = LOWER(?)
					 LIMIT 1
				""";

		try (Connection con = DbUtil.getConnection();
				PreparedStatement ps = con.prepareStatement(sql)) {

			ps.setString(1, title);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next();
			}

		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
	}

	public boolean existsByTitleNotDeletedExceptId(String title, int excludeId) {

		String sql = """
					SELECT 1
					  FROM categories
					 WHERE deleted = FALSE
					   AND id <> ?
					   AND LOWER(title) = LOWER(?)
					 LIMIT 1
				""";

		try (Connection con = DbUtil.getConnection();
				PreparedStatement ps = con.prepareStatement(sql)) {

			ps.setInt(1, excludeId);
			ps.setString(2, title);

			try (ResultSet rs = ps.executeQuery()) {
				return rs.next();
			}

		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
	}

	public String findExistingTitleNotDeleted(String title) {

		String sql = """
					SELECT title
					  FROM categories
					 WHERE deleted = FALSE
					   AND LOWER(title) = LOWER(?)
					 LIMIT 1
				""";

		try (Connection con = DbUtil.getConnection();
				PreparedStatement ps = con.prepareStatement(sql)) {

			ps.setString(1, title);

			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next()) {
					return rs.getString("title"); // ★DBにある正式名
				}
				return null;
			}

		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
	}

	public int softDeleteAndMoveGroupsToUncategorized(int categoryId, int uncategorizedId) {
		if (categoryId == uncategorizedId)
			return 0;

		String moveGroupsSql = """
					UPDATE snippet_groups
					   SET old_category_id = CASE
					         WHEN old_category_id IS NULL THEN category_id
					         ELSE old_category_id
					       END,
					       category_id = ?,
					       updated_at = CURRENT_TIMESTAMP
					 WHERE category_id = ?
				""";

		String deleteCategorySql = """
					UPDATE categories
					   SET deleted = TRUE,
					       updated_at = CURRENT_TIMESTAMP
					 WHERE id = ?
					   AND deleted = FALSE
				""";

		try (Connection con = DbUtil.getConnection()) {
			con.setAutoCommit(false);

			try (PreparedStatement ps1 = con.prepareStatement(moveGroupsSql);
					PreparedStatement ps2 = con.prepareStatement(deleteCategorySql)) {

				ps1.setInt(1, uncategorizedId);
				ps1.setInt(2, categoryId);
				int moved = ps1.executeUpdate();

				ps2.setInt(1, categoryId);
				ps2.executeUpdate();

				con.commit();
				return moved;

			} catch (SQLException e) {
				con.rollback();
				throw e;
			} finally {
				con.setAutoCommit(true);
			}

		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
	}

	public int restoreCategoryAndMoveGroupsBack(int categoryId, int uncategorizedId) {

		String restoreCategorySql = """
					UPDATE categories
					   SET deleted = FALSE,
					       updated_at = CURRENT_TIMESTAMP
					 WHERE id = ?
					   AND deleted = TRUE
				""";

		String moveBackSql = """
					UPDATE snippet_groups
					   SET category_id = old_category_id,
					       old_category_id = NULL,
					       updated_at = CURRENT_TIMESTAMP
					 WHERE old_category_id = ?
					   AND category_id = ?
				""";

		try (Connection con = DbUtil.getConnection()) {
			con.setAutoCommit(false);

			try (PreparedStatement ps1 = con.prepareStatement(restoreCategorySql);
					PreparedStatement ps2 = con.prepareStatement(moveBackSql)) {

				ps1.setInt(1, categoryId);
				ps1.executeUpdate();

				ps2.setInt(1, categoryId);
				ps2.setInt(2, uncategorizedId);
				int movedBack = ps2.executeUpdate();

				con.commit();
				return movedBack;

			} catch (SQLException e) {
				con.rollback();
				throw e;
			} finally {
				con.setAutoCommit(true);
			}

		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
	}

	public List<Category> findAllOrderBySort() {
		String sql = """
					SELECT id, title, sort_order, deleted, created_at, updated_at
					  FROM categories
					 ORDER BY sort_order, id
				""";

		List<Category> list = new java.util.ArrayList<>();

		try (Connection con = DbUtil.getConnection();
				PreparedStatement ps = con.prepareStatement(sql);
				ResultSet rs = ps.executeQuery()) {

			while (rs.next()) {
				Category c = new Category();
				c.setId(rs.getInt("id"));
				c.setTitle(rs.getString("title"));
				c.setSortOrder(rs.getInt("sort_order"));
				c.setDeleted(rs.getBoolean("deleted"));
				c.setCreatedAt(rs.getTimestamp("created_at"));
				c.setUpdatedAt(rs.getTimestamp("updated_at"));
				list.add(c);
			}

			return list;

		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
	}

	public int countGroupsByCategoryId(int categoryId) {

		String sql = """
					SELECT COUNT(*)
					  FROM snippet_groups
					 WHERE category_id = ?
					   AND deleted = FALSE
				""";

		try (Connection con = DbUtil.getConnection();
				PreparedStatement ps = con.prepareStatement(sql)) {

			ps.setInt(1, categoryId);

			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next()) {
					return rs.getInt(1);
				}
				return 0;
			}

		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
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
