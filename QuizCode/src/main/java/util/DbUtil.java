package util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DbUtil {

	private static final String JDBC_URL = "jdbc:h2:file:C:/pleiades/2024-12/workspace/QuizCode/quizdb";
	private static final String DB_USER = "sa";
	private static final String DB_PASS = "";

	static {
		try {
			Class.forName("org.h2.Driver");
		} catch (ClassNotFoundException e) {
			throw new RuntimeException(e);
		}
	}

	public static Connection getConnection() throws SQLException {
		return DriverManager.getConnection(
				JDBC_URL, DB_USER, DB_PASS);
	}

}
