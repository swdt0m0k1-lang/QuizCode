package model;

public class Choice {

	private int id;
	private int questionId;
	private String choiceText;
	private boolean isCorrect;

	// ===== コンストラクタ =====

	public Choice() {
	}

	public Choice(int id, int questionId, String choiceText, boolean isCorrect) {
		this.id = id;
		this.questionId = questionId;
		this.choiceText = choiceText;
		this.isCorrect = isCorrect;
	}

	// ===== getter / setter =====

	public int getId() {
		return id;
	}

	public void setId(int id) {
		this.id = id;
	}

	public int getQuestionId() {
		return questionId;
	}

	public void setQuestionId(int questionId) {
		this.questionId = questionId;
	}

	public String getChoiceText() {
		return choiceText;
	}

	public void setChoiceText(String choiceText) {
		this.choiceText = choiceText;
	}

	public boolean isCorrect() {
		return isCorrect;
	}

	public void setCorrect(boolean correct) {
		isCorrect = correct;
	}
}
