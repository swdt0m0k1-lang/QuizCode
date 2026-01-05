// ファイル名: /src/util/DbUtil.java
package util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * DbUtil
 * ------------------------------------------------------------
 * 役割:
 *  - アプリ全体で共通に使う「DB接続取得用ユーティリティ」。
 *  - JDBC接続に関する設定（URL / ユーザー / パスワード）を
 *    このクラスに集約することで、修正箇所を最小限にする。
 *
 * 想定DB:
 *  - H2 Database（ファイルモード）
 *
 * 設計方針:
 *  - シンプル最優先（コネクションプール等は使わない）
 *  - Servlet / DAO から直接 getConnection() を呼ぶ前提
 *  - 例外は上位に投げる（呼び出し側でまとめて処理）
 */
public class DbUtil {

	/* =========================================================
	 * DB接続設定
	 * ========================================================= */

	/**
	 * JDBC接続URL
	 *
	 * jdbc:h2:file:... 形式は「ファイルDB」。
	 * - DBは指定パスにファイルとして作成される
	 * - アプリ再起動後もデータが残る
	 *
	 * 注意:
	 * - パスを変更すると「別DB」として扱われる
	 * - Windows環境では / と \\ の混在に注意
	 */
	private static final String JDBC_URL = "jdbc:h2:file:~/.quizcode/quizdb";
	//"jdbc:h2:file:C:/pleiades/2024-12/workspace/QuizCode/quizdb";

	/**
	 * DB接続ユーザー名
	 *
	 * H2のデフォルト管理ユーザーは "sa"
	 */
	private static final String DB_USER = "sa";

	/**
	 * DB接続パスワード
	 *
	 * 開発用途では空文字が一般的。
	 * 本番環境では必ず設定すること。
	 */
	private static final String DB_PASS = "";

	/* =========================================================
	 * JDBCドライバ初期化
	 * ========================================================= */

	/**
	 * static 初期化ブロック
	 *
	 * クラスが最初にロードされたタイミングで1回だけ実行される。
	 * ここで JDBCドライバを明示的にロードしておく。
	 *
	 * Class.forName(...) の意味:
	 * - JDBCドライバクラスを読み込む
	 * - ドライバが DriverManager に自動登録される
	 *
	 * 注意:
	 * - JDBC 4.0 以降では不要なケースも多いが、
	 *   環境差異によるトラブルを避けるため明示的に書いている。
	 */
	static {
		try {
			Class.forName("org.h2.Driver");
		} catch (ClassNotFoundException e) {
			// ドライバが見つからない場合はアプリ継続不能
			throw new RuntimeException(e);
		}
	}

	/* =========================================================
	 * コネクション取得
	 * ========================================================= */

	/**
	 * DB接続（Connection）を取得する。
	 *
	 * @return 新しく生成された Connection
	 * @throws SQLException DB接続に失敗した場合
	 *
	 * 使い方例:
	 * <pre>
	 * try (Connection con = DbUtil.getConnection()) {
	 *     // SQL処理
	 * }
	 * </pre>
	 *
	 * 注意:
	 * - 毎回新しい Connection を返す
	 * - 呼び出し側で必ず close()（try-with-resources 推奨）
	 */
	public static Connection getConnection() throws SQLException {
		return DriverManager.getConnection(
				JDBC_URL,
				DB_USER,
				DB_PASS);
	}

}
