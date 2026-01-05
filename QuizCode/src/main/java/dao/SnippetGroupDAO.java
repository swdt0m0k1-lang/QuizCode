// ファイル名: dao/SnippetGroupDAO.java
package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement; // ※INSERT時の generated key 取得に使用
import java.util.ArrayList;
import java.util.List;

import model.SnippetGroup;
import util.DbUtil;

/**
 * SnippetGroupDAO
 *
 * snippet_groups テーブル専用DAO。
 *
 * 主な責務:
 *  - グループの取得（カテゴリ別 / deleted別 / 最新など）
 *  - グループの登録（INSERT + generated key）
 *  - グループの論理削除（deleted=TRUE）
 *  - ★スニペット実態に応じたグループ状態同期（active件数でdeletedを調整）
 *  - タイトル更新
 *
 * 設計メモ:
 *  - CodeSnippetDAO 側の削除/復元処理と連携し、
 *    「グループ配下に active が無いならグループも deleted=TRUE」などの同期を行う想定。
 *  - Connectionあり/なし両対応のメソッドがあり、呼び出し側でTxを組める。
 */
public class SnippetGroupDAO {

	/**
	 * デフォルトカテゴリID
	 * - insertGroup(String title) の簡易APIで使う
	 * - ※実運用では「未分類」のIDをDBから引く方式に寄せた方が安全（CategoryDAOにある）
	 */
	private static final int DEFAULT_CATEGORY_ID = 1;

	/* =========================
	 * 取得系（単体）
	 * ========================= */

	/**
	 * 「未削除グループ」の中で最新（idが最大）を1件取得
	 * - 新規作成直後のグループを拾う用途など
	 */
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

	/**
	 * id 指定で1件取得（deleted問わず）
	 * - 管理画面や復元処理などで利用
	 */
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

	/* =========================
	 * 登録系
	 * ========================= */

	/**
	 * グループ登録（カテゴリ指定なし）
	 * - DEFAULT_CATEGORY_ID に入れる簡易API
	 */
	public int insertGroup(String title) throws SQLException {
		return insertGroup(title, DEFAULT_CATEGORY_ID);
	}

	/**
	 * グループ登録（カテゴリ指定あり）
	 * - generated key（採番ID）を返す
	 * - deleted=false, created_at=現在時刻 で作成
	 */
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

			// DB採番IDを返す
			try (ResultSet rs = ps.getGeneratedKeys()) {
				if (rs.next())
					return rs.getInt(1);
			}
		}
		throw new SQLException("グループ登録に失敗しました");
	}

	/**
	 * insertGroup の別名（互換/呼び出し側の可読性のため）
	 * - 「IDがほしい」用途で呼ぶ想定
	 */
	public int insertAndGetId(String title) throws SQLException {
		return insertGroup(title);
	}

	/**
	 * insertGroup とほぼ同等の「ID採番取得」メソッド（カテゴリ指定あり）
	 * - こちらも generated key を返す
	 * - ※ insertGroup(String,int) と重複しているが、既存互換として残している形
	 */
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

	/**
	 * groupId が存在するか（Connectionあり）
	 * - 同一Tx内で存在確認したい用途向け
	 */
	public boolean existsById(Connection conn, int groupId) throws SQLException {
		String sql = "SELECT 1 FROM snippet_groups WHERE id = ?";
		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setInt(1, groupId);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next();
			}
		}
	}

	/**
	 * groupId が存在するか（Connectionなし）
	 * - 便利API（単発呼び出し用）
	 */
	public boolean existsById(int groupId) throws SQLException {
		try (Connection conn = DbUtil.getConnection()) {
			return existsById(conn, groupId);
		}
	}

	/* =========================
	 * 論理削除（★Connection版を追加）
	 * ========================= */

	/**
	 * 論理削除（Connectionあり）
	 * - 呼び出し側Txに参加できる
	 * - ※ここは deleted=FALSE 条件が無いので、既にTRUEでも更新0/1の挙動はDB依存
	 */
	public int logicalDelete(Connection conn, int groupId) throws SQLException {
		String sql = "UPDATE snippet_groups SET deleted = TRUE WHERE id = ?";
		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setInt(1, groupId);
			return ps.executeUpdate();
		}
	}

	/** 既存互換：Connectionなし（単発実行用） */
	public int logicalDelete(int groupId) throws SQLException {
		try (Connection conn = DbUtil.getConnection()) {
			return logicalDelete(conn, groupId);
		}
	}

	/* =========================
	 * ★追加：グループ状態同期（スニペット実態で）
	 * ========================= */

	/**
	 * 配下に DELETED=FALSE のスニペットが1件も無ければ、グループを DELETED=TRUE にする。
	 *
	 * - 0件グループも "no active" 扱いで TRUE になる
	 * - CodeSnippetDAO の「単体削除」後の同期処理で使用される想定
	 * - Connectionあり：同一Tx内で呼べる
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
			return ps.executeUpdate(); // 0でもOK（条件不一致なら何もしない）
		}
	}

	/**
	 * グループを DELETED=FALSE に戻す（復元時に使用）
	 * - スニペットを復元した時点で active は必ず存在する前提なので即戻しでOK
	 * - Connectionあり：同一Tx内で呼べる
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
	 * 取得系（一覧）
	 * ========================= */

	/**
	 * 全グループを取得（deleted含む）
	 * - ORDER BY id（作成順）
	 */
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

	/**
	 * カテゴリIDで「未削除グループ」だけ取得
	 * - deleted=FALSE
	 * - ORDER BY id
	 */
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

	/**
	 * カテゴリIDで「全グループ（deleted含む）」を取得
	 * - モデルへの詰め替えが手書き（created_at もセットしている）
	 * - ORDER BY id
	 */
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

	/**
	 * カテゴリIDで「deleted=TRUE のグループ」だけ取得
	 * - ゴミ箱表示用
	 */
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

	/**
	 * 全 deleted グループを取得
	 * - ORDER BY id DESC（新しい削除が上）
	 */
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

	/* =========================
	 * 更新系
	 * ========================= */

	/**
	 * グループタイトル更新（未削除のみ）
	 * - deleted=TRUE のグループは編集対象外
	 */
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

	/* =========================
	 * 共通マッピング
	 * ========================= */

	/**
	 * ResultSet 1行 -> SnippetGroup へ変換（category_id は含めない）
	 * - category_id を持つ版は mapRowWithCategory を使う
	 */
	private SnippetGroup mapRow(ResultSet rs) throws SQLException {
		return new SnippetGroup(
				rs.getInt("id"),
				rs.getString("title"),
				rs.getBoolean("deleted"),
				rs.getTimestamp("created_at"));
	}

	/**
	 * ResultSet 1行 -> SnippetGroup へ変換（category_id もセット）
	 * - mapRow を使い回してから category_id を詰める
	 */
	private SnippetGroup mapRowWithCategory(ResultSet rs) throws SQLException {
		SnippetGroup g = mapRow(rs);
		g.setCategoryId(rs.getInt("category_id"));
		return g;
	}

	/*
	 * =========================
	 * スリム化の余地（コメントのみ）
	 * =========================
	 *
	 * 1) insertGroup と insertAndGetId(String,int) はSQL/処理が重複している
	 *    - どちらかに寄せて内部メソッド化するとスッキリ（互換メソッドは残して中身を委譲）
	 *
	 * 2) DEFAULT_CATEGORY_ID=1 はDB状態に依存しやすい
	 *    - CategoryDAO.findUncategorizedId() のように「未分類」を検索してID取得へ寄せると安全
	 *
	 * 3) logicalDelete(Connection,int) は deleted=FALSE 条件が無い
	 *    - 「すでにTRUEなら更新しない」方針にするなら AND deleted=FALSE を追加する余地
	 *
	 * 4) findByCategoryIdAll の手書きマッピングは mapRowWithCategory に統一できる
	 *    - select列が揃っていれば mapRowWithCategory(rs) で済む
	 */
}
