// ファイル名: dao/CategoryDAO.java
package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import model.Category;
import util.DbUtil;

/**
 * CategoryDAO
 *
 * - categories テーブル操作
 * - 「削除フラグ(deleted)」前提で active / all を使い分け
 * - 変更系は RuntimeException で包んでいる（呼び出し側を簡単にする方針）
 *
 * ※要望: ロジックは変えず「扱いやすい並び」に整理＋コメント追加
 */
public class CategoryDAO {

	// ==================================================
	// 1) 取得系（Read）
	// ==================================================

	/** 削除されていないカテゴリを表示順で取得（= active だけ） */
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

	/** ID指定でカテゴリ1件取得（deleted問わず） */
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

	/** 全カテゴリ（deleted含む）を表示順で取得 */
	public List<Category> findAllOrderBySort() {
		String sql = """
					SELECT id, title, sort_order, deleted, created_at, updated_at
					  FROM categories
					 ORDER BY sort_order, id
				""";

		List<Category> list = new ArrayList<>();

		try (Connection con = DbUtil.getConnection();
				PreparedStatement ps = con.prepareStatement(sql);
				ResultSet rs = ps.executeQuery()) {

			while (rs.next()) {
				// mapRow に統一しても良いが、現状の「逐次set」も残す（要望: 削除しない）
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

	/**
	 * 削除されていないカテゴリを表示順で取得（activeのみ）
	 * ※ findAllActive と実質同じ用途。返り値/例外方針が違うだけ。
	 */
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

	/** ★未分類カテゴリのIDを取得（無ければ例外） */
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

	/**
	 * 指定カテゴリに紐づく「未削除グループ数」を返す
	 * （カテゴリ削除/復元時の制御やUI表示で利用）
	 */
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

	// ==================================================
	// 2) 存在チェック系（Read: utility）
	// ==================================================

	/** title が（deleted=FALSE の範囲で）存在するか（大小文字は無視） */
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

	/** title が（deleted=FALSE の範囲で）存在するか（ただし指定IDは除外、大小文字は無視） */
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

	/**
	 * title を大小文字無視で検索し、実在する「DB上の正式タイトル」を返す
	 * - 見つからなければ null
	 */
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

	// ==================================================
	// 3) 更新・登録系（Write）
	// ==================================================

	/** カテゴリ名を更新 */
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

	/**
	 * sort_order の次の値を返す
	 * - step を足す設計（例: 10刻みなど）
	 */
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

	/** カテゴリを新規作成 */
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

	// ==================================================
	// 4) トランザクション系（Write: categoryとgroupsを一括で動かす）
	// ==================================================

	/**
	 * カテゴリを論理削除し、配下グループを「未分類」へ移動する
	 * - old_category_id が null の時だけ元カテゴリを保存（復元用）
	 * - 戻り値: 移動したグループ件数
	 */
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

	/**
	 * カテゴリを復元し、未分類へ移していたグループを元カテゴリへ戻す
	 * - 条件: old_category_id = categoryId かつ category_id = uncategorizedId のものだけ戻す
	 * - 戻り値: 戻したグループ件数
	 */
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

	// ==================================================
	// 5) 共通処理
	// ==================================================

	/** ResultSet → Category の共通マッピング（列は select に揃える前提） */
	private Category mapRow(ResultSet rs) throws SQLException {
		return new Category(
				rs.getInt("id"),
				rs.getString("title"),
				rs.getInt("sort_order"),
				rs.getBoolean("deleted"),
				rs.getTimestamp("created_at"),
				rs.getTimestamp("updated_at"));
	}

	// ==================================================
	// スリム化の余地（コメントだけ・削除/変更はしない）
	// ==================================================
	/*
	 * [スリム化候補]
	 * 1) findAllActive と findAllNotDeletedOrderBySort はSQLが同じなので統合可能。
	 *    - 方針として「throws SQLException 版」と「RuntimeException 版」を分けたいなら、
	 *      内部メソッド private List<Category> findAllNotDeletedInternal() を作って両方から呼ぶのが綺麗。
	 *
	 * 2) findAllNotDeletedOrderBySort / findAllOrderBySort の「逐次set」は mapRow に寄せられる。
	 *    - いまは created_at/updated_at をセットしたりしなかったりしてるので、
	 *      モデルの要件が固まったら統一すると読みやすい。
	 *
	 * 3) 例外方針が混在（SQLException を投げるメソッドと RuntimeException に包むメソッド）。
	 *    - DAO全体で統一すると、呼び出し側(Servlet)の try/catch が簡潔になる。
	 *
	 * 4) LOWER(title)=LOWER(?) はDBによってはインデックスが効きづらい。
	 *    - 将来的に件数が増えるなら「正規化列(title_lower)」やDBの照合順序で対応する余地あり。
	 */
}
