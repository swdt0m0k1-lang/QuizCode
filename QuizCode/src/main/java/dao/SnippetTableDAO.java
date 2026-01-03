package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import model.SnippetTableRow;
import util.DbUtil;

public class SnippetTableDAO {

	public List<SnippetTableRow> fetchAll(boolean includeDeletedSnippets, boolean includeDeletedGroups)
			throws SQLException {
		List<SnippetTableRow> list = new ArrayList<>();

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

			ps.setBoolean(1, includeDeletedSnippets);
			ps.setBoolean(2, includeDeletedGroups);

			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					SnippetTableRow r = new SnippetTableRow();
					r.setCategoryId(rs.getInt("category_id"));
					r.setCategoryTitle(rs.getString("category_title"));

					r.setGroupId(rs.getInt("group_id"));
					r.setGroupTitle(rs.getString("group_title"));
					r.setGroupDeleted(rs.getBoolean("group_deleted"));

					int sid = rs.getInt("snippet_id");
					if (rs.wasNull()) {
						r.setSnippetId(null);
						r.setSnippetTitle(null);
						r.setSnippetDeleted(false);
						r.setSnippetUpdatedAt(null);
					} else {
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
}
