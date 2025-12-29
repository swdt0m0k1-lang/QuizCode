package model;

import java.sql.Timestamp;

public class CodeSnippet {

	// =========================
	// フィールド
	// =========================
	private int id; // 自動採番ID
	private int groupId; // 紐づくグループID
	private String title; // スニペットタイトル
	private String code; // コード内容
	private boolean deleted; // 論理削除フラグ
	private Timestamp createdAt; // 作成日時
	private Timestamp updatedAt; // 更新日時

	// =========================
	// コンストラクタ
	// =========================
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

	// =========================
	// getter / setter
	// =========================
	public int getId() {
		return id;
	}

	public void setId(int id) {
		this.id = id;
	}

	public int getGroupId() {
		return groupId;
	}

	public void setGroupId(int groupId) {
		this.groupId = groupId;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public String getCode() {
		return code;
	}

	public void setCode(String code) {
		this.code = code;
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

	// =========================
	// デバッグ用 toString()
	// =========================
	@Override
	public String toString() {
		return "CodeSnippet{" +
				"id=" + id +
				", groupId=" + groupId +
				", title='" + title + '\'' +
				", deleted=" + deleted +
				", createdAt=" + createdAt +
				", updatedAt=" + updatedAt +
				'}';
	}
}
