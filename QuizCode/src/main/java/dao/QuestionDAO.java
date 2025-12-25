package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import model.Question;
import util.DbUtil;

public class QuestionDAO {

    /**
     * IDで問題を1件取得
     */
    public Question findById(int id) {

        Question question = null;

        String sql = """
            SELECT ID, LEVEL, QUESTION_TEXT
            FROM QUESTIONS
            WHERE ID = ?
        """;

        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    question = new Question(
                            rs.getInt("ID"),
                            rs.getString("LEVEL"),
                            rs.getString("QUESTION_TEXT")
                    );
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return question;
    }
}
