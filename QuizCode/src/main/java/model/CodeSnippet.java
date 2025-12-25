package model;

import java.sql.Timestamp;

public class CodeSnippet {
	private int id; // 自動採番ID
	private int groupId; // 紐づくグループID
	private String title; // スニペットタイトル
	private String code; // コード内容
	private boolean deleted; // 論理削除フラグ
	private Timestamp createdAt; // 作成日時
	private Timestamp updatedAt; // 更新日時

	public CodeSnippet(int id, int groupId, String title, String code, boolean deleted,
			Timestamp createdAt, Timestamp updatedAt) {
		this.id = id;
		this.groupId = groupId;
		this.title = title;
		this.code = code;
		this.deleted = deleted;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
	}

	// ID getter/setter
	public int getId() {
		return id;
	}

	public void setId(int id) {
		this.id = id;
	}

	// GroupID getter
	public int getGroupId() {
		return groupId;
	}

	// Title getter/setter
	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	// Code getter/setter
	public String getCode() {
		return code;
	}

	public void setCode(String code) {
		this.code = code;
	}

	// Deleted getter/setter
	public boolean isDeleted() {
		return deleted;
	}

	public void setDeleted(boolean deleted) {
		this.deleted = deleted;
	}

	// CreatedAt getter/setter
	public Timestamp getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(Timestamp createdAt) {
		this.createdAt = createdAt;
	}

	// UpdatedAt getter/setter
	public Timestamp getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(Timestamp updatedAt) {
		this.updatedAt = updatedAt;
	}
}
