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

public class CodeBlockDAO {

    public List<CodeBlock> findByGroupId(int groupId) throws SQLException {
        List<CodeBlock> blocks = new ArrayList<>();
        String sql = "SELECT id, group_id, title, code FROM code_blocks WHERE group_id = ? ORDER BY id";

        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, groupId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    blocks.add(new CodeBlock(
                        rs.getInt("id"),
                        rs.getInt("group_id"),
                        rs.getString("title"),
                        rs.getString("code")
                    ));
                }
            }
        }

        return blocks;
    }

    // 登録用
    public void insert(CodeBlock block) throws SQLException {
        String sql = "INSERT INTO code_blocks(group_id, title, code) VALUES (?, ?, ?)";

        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, block.getGroupId());
            ps.setString(2, block.getTitle());
            ps.setString(3, block.getCode());
            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    block.setId(rs.getInt(1));
                }
            }
        }
    }
}
