package model;

import java.sql.Timestamp;

/**
 * スニペット一覧表（テーブル）表示用の 1 行分データを表すクラス。
 *
 * カテゴリ → グループ → スニペット という階層構造を
 * 1 行のレコードとして平坦化した集約 DTO。
 *
 * 一覧ページ専用の JOIN SQL の結果を受け取り、
 * 表形式表示・階層表示のために使用する。
 *
 * 保存・更新処理には使用しない。
 */
public class SnippetTableRow {

	// =========================
	// フィールド
	// =========================

	/** カテゴリID */
	private int categoryId;

	/** カテゴリタイトル */
	private String categoryTitle;

	/** グループID */
	private int groupId;

	/** グループタイトル */
	private String groupTitle;

	/** グループの論理削除フラグ */
	private boolean groupDeleted;

	/**
	 * スニペットID
	 *
	 * LEFT JOIN の結果、
	 * グループにスニペットが存在しない場合は null になる。
	 */
	private Integer snippetId;

	/** スニペットタイトル */
	private String snippetTitle;

	/** スニペットの論理削除フラグ */
	private boolean snippetDeleted;

	/** スニペット更新日時 */
	private Timestamp snippetUpdatedAt;

	// =========================
	// getter / setter
	// =========================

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

	/** @return グループが削除済みの場合 true */
	public boolean isGroupDeleted() {
		return groupDeleted;
	}

	/** @param groupDeleted グループの論理削除フラグ */
	public void setGroupDeleted(boolean groupDeleted) {
		this.groupDeleted = groupDeleted;
	}

	/** @return スニペットID（存在しない場合は null） */
	public Integer getSnippetId() {
		return snippetId;
	}

	/** @param snippetId スニペットID（null 許容） */
	public void setSnippetId(Integer snippetId) {
		this.snippetId = snippetId;
	}

	/** @return スニペットタイトル */
	public String getSnippetTitle() {
		return snippetTitle;
	}

	/** @param snippetTitle スニペットタイトル */
	public void setSnippetTitle(String snippetTitle) {
		this.snippetTitle = snippetTitle;
	}

	/** @return スニペットが削除済みの場合 true */
	public boolean isSnippetDeleted() {
		return snippetDeleted;
	}

	/** @param snippetDeleted スニペットの論理削除フラグ */
	public void setSnippetDeleted(boolean snippetDeleted) {
		this.snippetDeleted = snippetDeleted;
	}

	/** @return スニペット更新日時 */
	public Timestamp getSnippetUpdatedAt() {
		return snippetUpdatedAt;
	}

	/** @param snippetUpdatedAt スニペット更新日時 */
	public void setSnippetUpdatedAt(Timestamp snippetUpdatedAt) {
		this.snippetUpdatedAt = snippetUpdatedAt;
	}
}
