package model;

/**
 * 選択肢（Choice）を表すモデルクラス。
 *
 * 1つの質問（Question）に属する選択肢を管理し、
 * 選択肢の文言と正解かどうかの情報を保持する。
 */
public class Choice {

	/** 選択肢ID（主キー） */
	private int id;

	/** 所属する質問のID */
	private int questionId;

	/** 選択肢の表示テキスト */
	private String choiceText;

	/** 正解フラグ（true: 正解 / false: 不正解） */
	private boolean isCorrect;

	// ===== コンストラクタ =====

	/**
	 * デフォルトコンストラクタ
	 * （Bean / DAO 用）
	 */
	public Choice() {
	}

	/**
	 * 全項目を指定して生成するコンストラクタ
	 *
	 * @param id 選択肢ID
	 * @param questionId 質問ID
	 * @param choiceText 選択肢のテキスト
	 * @param isCorrect 正解フラグ
	 */
	public Choice(int id, int questionId, String choiceText, boolean isCorrect) {
		this.id = id;
		this.questionId = questionId;
		this.choiceText = choiceText;
		this.isCorrect = isCorrect;
	}

	// ===== getter / setter =====

	/** @return 選択肢ID */
	public int getId() {
		return id;
	}

	/** @param id 選択肢ID */
	public void setId(int id) {
		this.id = id;
	}

	/** @return 所属する質問ID */
	public int getQuestionId() {
		return questionId;
	}

	/** @param questionId 質問ID */
	public void setQuestionId(int questionId) {
		this.questionId = questionId;
	}

	/** @return 選択肢のテキスト */
	public String getChoiceText() {
		return choiceText;
	}

	/** @param choiceText 選択肢のテキスト */
	public void setChoiceText(String choiceText) {
		this.choiceText = choiceText;
	}

	/** @return 正解の場合 true */
	public boolean isCorrect() {
		return isCorrect;
	}

	/** @param correct 正解フラグ */
	public void setCorrect(boolean correct) {
		isCorrect = correct;
	}
}
