package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

import model.Choice;
import util.DbUtil;

public class ChoiceDAO {

	/**
	 * 指定した問題IDの選択肢をランダム順で取得
	 */
	public List<Choice> findByQuestionId(int questionId) {

		List<Choice> list = new ArrayList<>();

		String sql = """
				    SELECT ID, QUESTION_ID, CHOICE_TEXT, IS_CORRECT
				    FROM CHOICES
				    WHERE QUESTION_ID = ?
				    ORDER BY RAND()
				""";

		try (Connection conn = DbUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {

			ps.setInt(1, questionId);

			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					Choice choice = new Choice(
							rs.getInt("ID"),
							rs.getInt("QUESTION_ID"),
							rs.getString("CHOICE_TEXT"),
							rs.getBoolean("IS_CORRECT"));
					list.add(choice);
				}
			}

		} catch (Exception e) {
			e.printStackTrace();
		}

		return list;
	}
}
