package model;

import java.sql.Timestamp;

/**
 * Category モデル
 *
 * カテゴリ（例: Java / Python / 未分類 など）を表すエンティティ。
 * DB の CATEGORIES テーブルと 1対1 で対応する。
 *
 * 主な用途:
 * - スニペットやグループの分類
 * - 一覧表示時の並び順制御
 * - 論理削除（deleted フラグ）管理
 */
public class Category {

	/** カテゴリID（主キー） */
	private int id;

	/** カテゴリ名（表示用タイトル） */
	private String title;

	/**
	 * 並び順
	 * 数値が小さいほど上に表示される
	 */
	private int sortOrder;

	/**
	 * 論理削除フラグ
	 * true  : 削除済み（通常表示しない）
	 * false : 有効
	 */
	private boolean deleted;

	/** 作成日時 */
	private Timestamp createdAt;

	/** 更新日時 */
	private Timestamp updatedAt;

	/**
	 * デフォルトコンストラクタ
	 * DAO やフレームワークによる生成用
	 */
	public Category() {
	}

	/**
	 * 全項目を指定するコンストラクタ
	 *
	 * @param id        カテゴリID
	 * @param title     カテゴリ名
	 * @param sortOrder 並び順
	 * @param deleted   論理削除フラグ
	 * @param createdAt 作成日時
	 * @param updatedAt 更新日時
	 */
	public Category(int id, String title, int sortOrder, boolean deleted,
			Timestamp createdAt, Timestamp updatedAt) {
		this.id = id;
		this.title = title;
		this.sortOrder = sortOrder;
		this.deleted = deleted;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
	}

	/** @return カテゴリID */
	public int getId() {
		return id;
	}

	/** @param id カテゴリID */
	public void setId(int id) {
		this.id = id;
	}

	/** @return カテゴリ名 */
	public String getTitle() {
		return title;
	}

	/** @param title カテゴリ名 */
	public void setTitle(String title) {
		this.title = title;
	}

	/** @return 並び順 */
	public int getSortOrder() {
		return sortOrder;
	}

	/** @param sortOrder 並び順 */
	public void setSortOrder(int sortOrder) {
		this.sortOrder = sortOrder;
	}

	/** @return 論理削除フラグ */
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

	/** @return 更新日時 */
	public Timestamp getUpdatedAt() {
		return updatedAt;
	}

	/** @param updatedAt 更新日時 */
	public void setUpdatedAt(Timestamp updatedAt) {
		this.updatedAt = updatedAt;
	}
}
