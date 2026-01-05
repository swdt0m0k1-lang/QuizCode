// ファイル名: dao/CodeBlockDAO.java
package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import model.CodeBlock;
import util.DbUtil;

/**
 * CodeBlockDAO
 *
 * code_blocks テーブル専用の DAO。
 * 
 * - CodeBlock は「教材・参考用コードブロック」を表す
 * - スニペット(CodeSnippet)とは役割が異なり、ユーザー編集対象ではない想定
 * - 現在は「取得」「登録」のみを扱うシンプル構成
 */
public class CodeBlockDAO {

	/**
	 * 指定グループに属する CodeBlock 一覧を取得する
	 *
	 * - group_id で絞り込み
	 * - 表示順は id 昇順（登録順）
	 * - deleted フラグ等は持たない前提
	 *
	 * @param groupId code_blocks.group_id
	 * @return 該当グループの CodeBlock リスト（0件の場合は空リスト）
	 */
	public List<CodeBlock> findByGroupId(int groupId) throws SQLException {
		List<CodeBlock> blocks = new ArrayList<>();

		String sql = """
				    SELECT id, group_id, title, code
				      FROM code_blocks
				     WHERE group_id = ?
				     ORDER BY id
				""";

		try (Connection conn = DbUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {

			// 検索条件: group_id
			ps.setInt(1, groupId);

			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					// 1行 = 1 CodeBlock としてモデルに詰め替える
					blocks.add(new CodeBlock(
							rs.getInt("id"),
							rs.getInt("group_id"),
							rs.getString("title"),
							rs.getString("code")));
				}
			}
		}

		return blocks;
	}

	/**
	 * CodeBlock を新規登録する
	 *
	 * - group_id / title / code を登録
	 * - DBで採番された id を block にセットする
	 * - トランザクション制御は呼び出し側に委ねる
	 *
	 * @param block 登録対象の CodeBlock（id は未設定）
	 */
	public void insert(CodeBlock block) throws SQLException {
		String sql = """
				    INSERT INTO code_blocks (group_id, title, code)
				    VALUES (?, ?, ?)
				""";

		try (Connection conn = DbUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

			ps.setInt(1, block.getGroupId());
			ps.setString(2, block.getTitle());
			ps.setString(3, block.getCode());
			ps.executeUpdate();

			// DBで自動生成された id を取得してモデルに反映
			try (ResultSet rs = ps.getGeneratedKeys()) {
				if (rs.next()) {
					block.setId(rs.getInt(1));
				}
			}
		}
	}

	/*
	 * ---- 将来の拡張メモ（参考）----
	 *
	 * - 更新(update) / 削除(delete) が必要になったらここに追加
	 * - sort_order を持たせる場合は ORDER BY id を差し替える
	 * - 論理削除を導入するなら deleted カラム追加＋WHERE条件調整
	 */
}
