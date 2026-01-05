// ファイル名: dao/SnippetTableDAO.java
package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import model.SnippetTableRow;
import util.DbUtil;

/**
 * SnippetTableDAO
 *
 * 一覧ページ（全体表）向けの「表示専用DAO」。
 *
 * 特徴:
 * - categories → snippet_groups → code_snippets を JOIN/LEFT JOIN して
 *   1クエリで階層表示用の行（SnippetTableRow）を作る。
 * - 表示用DTO（SnippetTableRow）に投影するだけで、
 *   更新・削除などの責務は持たない（読み取り専用）。
 *
 * includeDeletedSnippets / includeDeletedGroups で
 * 「ゴミ箱表示（削除も含める）」の切替をSQL側で行う。
 */
public class SnippetTableDAO {

	/**
	 * 一覧表示用の全データを取得する。
	 *
	 * 返却される1行（SnippetTableRow）は下記いずれかになる:
	 * - カテゴリ + グループ + スニペット（通常行）
	 * - カテゴリ + グループ + スニペットなし（LEFT JOINでNULLになる行）
	 *
	 * 条件:
	 * - カテゴリは常に deleted=FALSE のみ（カテゴリ削除は表示しない）
	 * - グループは includeDeletedGroups に応じて表示/非表示を切替
	 * - スニペットは includeDeletedSnippets に応じて表示/非表示を切替
	 *
	 * 並び順:
	 * - カテゴリ: sort_order → id
	 * - グループ: id（※現状 sort_order が無い前提）
	 * - スニペット: sort_order → id
	 *
	 * @param includeDeletedSnippets trueなら deleted=TRUE のスニペットも含める
	 * @param includeDeletedGroups   trueなら deleted=TRUE のグループも含める
	 * @return 表示用の SnippetTableRow リスト（0件なら空リスト）
	 */
	public List<SnippetTableRow> fetchAll(boolean includeDeletedSnippets, boolean includeDeletedGroups)
			throws SQLException {

		List<SnippetTableRow> list = new ArrayList<>();

		/*
		 * SQLのポイント:
		 *
		 * 1) categories → snippet_groups は JOIN（グループはカテゴリに属する前提）
		 *
		 * 2) snippet は LEFT JOIN
		 *    - スニペットが0件のグループも「グループ行」として出したい
		 *    - そのため snippet列は NULL になり得る
		 *
		 * 3) deleted の切替は「(?=TRUE OR deleted=FALSE)」方式
		 *    - includeDeletedX=true のときは常に条件がTRUEになり、全件が通る
		 *    - includeDeletedX=false のときは deleted=FALSE のみが通る
		 *
		 * 4) スニペット側のフィルタは LEFT JOIN の ON 句に置く
		 *    - WHEREに置くと LEFT JOIN が実質 INNER JOIN になり、
		 *      「スニペット0件グループ」が消えてしまうため
		 */
		String sql = """
				  SELECT
				    c.id   AS category_id,
				    c.title AS category_title,

				    g.id   AS group_id,
				    g.title AS group_title,
				    g.deleted AS group_deleted,

				    s.id   AS snippet_id,
				    s.title AS snippet_title,
				    s.deleted AS snippet_deleted,
				    s.updated_at AS snippet_updated_at

				  FROM categories c
				  JOIN snippet_groups g
				    ON g.category_id = c.id

				  LEFT JOIN code_snippets s
				    ON s.group_id = g.id
				   AND (? = TRUE OR s.deleted = FALSE)

				  WHERE c.deleted = FALSE
				    AND (? = TRUE OR g.deleted = FALSE)

				  ORDER BY
				    c.sort_order, c.id,
				    g.id,
				    s.sort_order, s.id
				""";

		try (Connection con = DbUtil.getConnection();
				PreparedStatement ps = con.prepareStatement(sql)) {

			// 1つ目の ? : スニペットの deleted 含めるか
			ps.setBoolean(1, includeDeletedSnippets);

			// 2つ目の ? : グループの deleted 含めるか
			ps.setBoolean(2, includeDeletedGroups);

			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {

					// 1行 = 表示用DTO 1件（カテゴリ/グループは必ず存在）
					SnippetTableRow r = new SnippetTableRow();
					r.setCategoryId(rs.getInt("category_id"));
					r.setCategoryTitle(rs.getString("category_title"));

					r.setGroupId(rs.getInt("group_id"));
					r.setGroupTitle(rs.getString("group_title"));
					r.setGroupDeleted(rs.getBoolean("group_deleted"));

					// LEFT JOIN のため snippet は NULL になり得る
					int sid = rs.getInt("snippet_id");
					if (rs.wasNull()) {
						// スニペット無し行（0件グループを表す）
						r.setSnippetId(null);
						r.setSnippetTitle(null);

						// snippet列が無いので deleted/updated_at も無い扱い
						// ※ snippetDeleted を false にしているのは表示上の都合（NULL相当）
						r.setSnippetDeleted(false);
						r.setSnippetUpdatedAt(null);

					} else {
						// スニペット有り行
						r.setSnippetId(sid);
						r.setSnippetTitle(rs.getString("snippet_title"));
						r.setSnippetDeleted(rs.getBoolean("snippet_deleted"));
						r.setSnippetUpdatedAt(rs.getTimestamp("snippet_updated_at"));
					}

					list.add(r);
				}
			}
		}
		return list;
	}

	/*
	 * =========================
	 * スリム化/改善の余地（コメントのみ）
	 * =========================
	 *
	 * 1) 行の詰め替えが長いので private SnippetTableRow mapRow(ResultSet rs) に切り出せる
	 *
	 * 2) snippetがNULLのときの「deleted=false固定」は表示ロジック依存
	 *    - DTO側で Boolean にして null を表現できるとより厳密
	 *
	 * 3) ORDER BY g.id はグループ並び順としては十分だが、
	 *    将来グループにも sort_order を持たせるならここを差し替えるだけで対応可能
	 */
}
