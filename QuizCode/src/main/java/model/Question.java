package model;

/**
 * 問題（Question）を表すモデルクラス。
 *
 * 1つの設問を表し、問題文と難易度レベルの情報を保持する。
 * 選択肢（Choice）とは 1 対 多 の関係になる想定。
 *
 * 一覧表示・出題処理・DB とのデータ受け渡し用の
 * シンプルなエンティティとして使用する。
 */
public class Question {

	/** 問題ID（DB側で自動採番） */
	private int id;

	/**
	 * 難易度レベル
	 *
	 * 数値ではなく文字列として扱うことで、
	 * "easy" / "normal" / "hard" や
	 * "A" / "B" / "C" など柔軟な拡張を可能にする。
	 */
	private String level;

	/** 問題文 */
	private String questionText;

	// =========================
	// コンストラクタ
	// =========================

	/**
	 * 全項目を指定して生成するコンストラクタ。
	 *
	 * @param id 問題ID
	 * @param level 難易度レベル
	 * @param questionText 問題文
	 */
	public Question(int id, String level, String questionText) {
		this.id = id;
		this.level = level;
		this.questionText = questionText;
	}

	// =========================
	// getter
	// =========================

	/** @return 問題ID */
	public int getId() {
		return id;
	}

	/** @return 難易度レベル */
	public String getLevel() {
		return level;
	}

	/** @return 問題文 */
	public String getQuestionText() {
		return questionText;
	}
}
