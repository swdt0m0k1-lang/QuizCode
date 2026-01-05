package model;

/**
 * スニペット検索結果 1 行分を表すモデルクラス。
 *
 * 検索結果一覧表示用に、
 * スニペット・グループ・カテゴリの情報を
 * 1 行にまとめた読み取り専用の集約データ。
 *
 * 主に JOIN を含む検索 SQL の結果を
 * そのまま受け取る DTO（表示用モデル）として使用する。
 */
public class SnippetSearchRow {

	// =========================
	// フィールド
	// =========================

	/** スニペットID */
	private int snippetId;

	/** 所属グループID */
	private int groupId;

	/** グループタイトル */
	private String groupTitle;

	/** 所属カテゴリID */
	private int categoryId;

	/** カテゴリタイトル */
	private String categoryTitle;

	/** スニペットタイトル */
	private String title;

	/** 論理削除フラグ（true: 削除済 / false: 有効） */
	private boolean deleted;

	/**
	 * 更新日時（表示用）
	 *
	 * DB の Timestamp を画面表示用に
	 * 文字列へ整形した値を保持する。
	 */
	private String updatedAt;

	// =========================
	// getter / setter
	// =========================

	/** @return スニペットID */
	public int getSnippetId() {
		return snippetId;
	}

	/** @param snippetId スニペットID */
	public void setSnippetId(int snippetId) {
		this.snippetId = snippetId;
	}

	/** @return グループID */
	public int getGroupId() {
		return groupId;
	}

	/** @param groupId グループID */
	public void setGroupId(int groupId) {
		this.groupId = groupId;
	}

	/** @return グループタイトル */
	public String getGroupTitle() {
		return groupTitle;
	}

	/** @param groupTitle グループタイトル */
	public void setGroupTitle(String groupTitle) {
		this.groupTitle = groupTitle;
	}

	/** @return カテゴリID */
	public int getCategoryId() {
		return categoryId;
	}

	/** @param categoryId カテゴリID */
	public void setCategoryId(int categoryId) {
		this.categoryId = categoryId;
	}

	/** @return カテゴリタイトル */
	public String getCategoryTitle() {
		return categoryTitle;
	}

	/** @param categoryTitle カテゴリタイトル */
	public void setCategoryTitle(String categoryTitle) {
		this.categoryTitle = categoryTitle;
	}

	/** @return スニペットタイトル */
	public String getTitle() {
		return title;
	}

	/** @param title スニペットタイトル */
	public void setTitle(String title) {
		this.title = title;
	}

	/** @return 削除済みの場合 true */
	public boolean isDeleted() {
		return deleted;
	}

	/** @param deleted 論理削除フラグ */
	public void setDeleted(boolean deleted) {
		this.deleted = deleted;
	}

	/** @return 表示用の更新日時 */
	public String getUpdatedAt() {
		return updatedAt;
	}

	/** @param updatedAt 表示用の更新日時 */
	public void setUpdatedAt(String updatedAt) {
		this.updatedAt = updatedAt;
	}
}
