package model;

import java.sql.Timestamp;

/**
 * スニペットグループ（SnippetGroup）を表すモデルクラス。
 *
 * 複数のコードスニペット（CodeSnippet）をまとめるための
 * 論理的なグループ単位を表す。
 *
 * カテゴリ（Category）に所属し、
 * 一覧表示・編集画面・DB とのデータ受け渡し用の
 * エンティティとして使用する。
 */
public class SnippetGroup {

	// =========================
	// フィールド
	// =========================

	/** グループID（DB側で自動採番） */
	private int id;

	/** グループの表示タイトル */
	private String title;

	/** 論理削除フラグ（true: 削除済 / false: 有効） */
	private boolean deleted;

	/** 作成日時 */
	private Timestamp createdAt;

	/** 所属するカテゴリのID */
	private int categoryId;

	// =========================
	// コンストラクタ
	// =========================

	/**
	 * デフォルトコンストラクタ。
	 *
	 * Bean / DAO 用。
	 */
	public SnippetGroup() {
	}

	/**
	 * 主な項目を指定して生成するコンストラクタ。
	 *
	 * @param id グループID
	 * @param title グループタイトル
	 * @param deleted 論理削除フラグ
	 * @param createdAt 作成日時
	 */
	public SnippetGroup(int id, String title, boolean deleted, Timestamp createdAt) {
		this.id = id;
		this.title = title;
		this.deleted = deleted;
		this.createdAt = createdAt;
	}

	// =========================
	// getter / setter
	// =========================

	/** @return グループID */
	public int getId() {
		return id;
	}

	/** @param id グループID */
	public void setId(int id) {
		this.id = id;
	}

	/** @return グループタイトル */
	public String getTitle() {
		return title;
	}

	/** @param title グループタイトル */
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

	/** @return 作成日時 */
	public Timestamp getCreatedAt() {
		return createdAt;
	}

	/** @param createdAt 作成日時 */
	public void setCreatedAt(Timestamp createdAt) {
		this.createdAt = createdAt;
	}

	/** @return カテゴリID */
	public int getCategoryId() {
		return categoryId;
	}

	/** @param categoryId カテゴリID */
	public void setCategoryId(int categoryId) {
		this.categoryId = categoryId;
	}
}
