package model;

import java.sql.Timestamp;

public class Category {
	private int id;
	private String title;
	private int sortOrder;
	private boolean deleted;
	private Timestamp createdAt;
	private Timestamp updatedAt;

	public Category() {
	}

	public Category(int id, String title, int sortOrder, boolean deleted, Timestamp createdAt, Timestamp updatedAt) {
		this.id = id;
		this.title = title;
		this.sortOrder = sortOrder;
		this.deleted = deleted;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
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

	public int getSortOrder() {
		return sortOrder;
	}

	public void setSortOrder(int sortOrder) {
		this.sortOrder = sortOrder;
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

	public Timestamp getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(Timestamp updatedAt) {
		this.updatedAt = updatedAt;
	}
}
