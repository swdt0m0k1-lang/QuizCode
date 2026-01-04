package model;

import java.sql.Timestamp;

public class SnippetTableRow {
	private int categoryId;
	private String categoryTitle;

	private int groupId;
	private String groupTitle;
	private boolean groupDeleted;

	private Integer snippetId; // ★nullあり（0件グループ）
	private String snippetTitle;
	private boolean snippetDeleted;
	private Timestamp snippetUpdatedAt;

	public int getCategoryId() {
		return categoryId;
	}

	public void setCategoryId(int categoryId) {
		this.categoryId = categoryId;
	}

	public String getCategoryTitle() {
		return categoryTitle;
	}

	public void setCategoryTitle(String categoryTitle) {
		this.categoryTitle = categoryTitle;
	}

	public int getGroupId() {
		return groupId;
	}

	public void setGroupId(int groupId) {
		this.groupId = groupId;
	}

	public String getGroupTitle() {
		return groupTitle;
	}

	public void setGroupTitle(String groupTitle) {
		this.groupTitle = groupTitle;
	}

	public boolean isGroupDeleted() {
		return groupDeleted;
	}

	public void setGroupDeleted(boolean groupDeleted) {
		this.groupDeleted = groupDeleted;
	}

	public Integer getSnippetId() {
		return snippetId;
	}

	public void setSnippetId(Integer snippetId) {
		this.snippetId = snippetId;
	}

	public String getSnippetTitle() {
		return snippetTitle;
	}

	public void setSnippetTitle(String snippetTitle) {
		this.snippetTitle = snippetTitle;
	}

	public boolean isSnippetDeleted() {
		return snippetDeleted;
	}

	public void setSnippetDeleted(boolean snippetDeleted) {
		this.snippetDeleted = snippetDeleted;
	}

	public Timestamp getSnippetUpdatedAt() {
		return snippetUpdatedAt;
	}

	public void setSnippetUpdatedAt(Timestamp snippetUpdatedAt) {
		this.snippetUpdatedAt = snippetUpdatedAt;
	}

	// getter/setter 省略（いつもの形でOK）
}
