package model;

import java.sql.Timestamp;

public class SnippetGroup {
	private int id; // 自動採番ID
	private String title; // グループタイトル
	private boolean deleted; // 論理削除フラグ
	private Timestamp createdAt; // 作成日時
	private int categoryId; //カテゴリID

	public SnippetGroup() {
	}

	public SnippetGroup(int id, String title, boolean deleted, Timestamp createdAt) {
		this.id = id;
		this.title = title;
		this.deleted = deleted;
		this.createdAt = createdAt;
	}

	public int getId() {
		return id;
	}

	public void setId(int id) {
		this.id = id;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public boolean isDeleted() {
		return deleted;
	}

	public void setDeleted(boolean deleted) {
		this.deleted = deleted;
	}

	public Timestamp getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(Timestamp createdAt) {
		this.createdAt = createdAt;
	}

	public int getCategoryId() {
		return categoryId;
	}

	public void setCategoryId(int categoryId) {
		this.categoryId = categoryId;
	}
}
