package model;

import java.sql.Timestamp;

/**
 * コードスニペット（CodeSnippet）を表すモデルクラス。
 *
 * 1つのスニペットグループに属するコード断片を管理し、
 * タイトル・コード内容・並び順・論理削除状態などの
 * メタ情報を保持する。
 *
 * 一覧表示・編集画面・検索結果表示・DB との
 * データ受け渡し用のエンティティとして使用する。
 */
public class CodeSnippet {

	// =========================
	// フィールド
	// =========================

	/** スニペットID（DB側で自動採番） */
	private int id;

	/** 紐づくスニペットグループのID */
	private int groupId;

	/** スニペットのタイトル */
	private String title;

	/** コード内容 */
	private String code;

	/** 論理削除フラグ（true: 削除済 / false: 有効） */
	private boolean deleted;

	/** 作成日時 */
	private Timestamp createdAt;

	/** 更新日時 */
	private Timestamp updatedAt;

	/**
	 * 並び順
	 * null の場合は DB / 表示側のデフォルト順に従う
	 */
	private Integer sortOrder;

	// =========================
	// コンストラクタ
	// =========================

	/**
	 * sortOrder 未対応時代との互換用コンストラクタ。
	 *
	 * 既存 DAO / 処理を壊さずに拡張するために残している。
	 *
	 * @param id スニペットID
	 * @param groupId グループID
	 * @param title タイトル
	 * @param code コード内容
	 * @param deleted 論理削除フラグ
	 * @param createdAt 作成日時
	 * @param updatedAt 更新日時
	 */
	public CodeSnippet(
			int id,
			int groupId,
			String title,
			String code,
			boolean deleted,
			Timestamp createdAt,
			Timestamp updatedAt) {
		this(id, groupId, title, code, deleted, createdAt, updatedAt, null);
	}

	/**
	 * sortOrder に対応した正式なコンストラクタ。
	 *
	 * 一覧表示時の並び替えや、ユーザー操作による
	 * 並び順制御に対応するために使用する。
	 *
	 * @param id スニペットID
	 * @param groupId グループID
	 * @param title タイトル
	 * @param code コード内容
	 * @param deleted 論理削除フラグ
	 * @param createdAt 作成日時
	 * @param updatedAt 更新日時
	 * @param sortOrder 並び順（null 許容）
	 */
	public CodeSnippet(
			int id,
			int groupId,
			String title,
			String code,
			boolean deleted,
			Timestamp createdAt,
			Timestamp updatedAt,
			Integer sortOrder) {
		this.id = id;
		this.groupId = groupId;
		this.title = title;
		this.code = code;
		this.deleted = deleted;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
		this.sortOrder = sortOrder;
	}

	// =========================
	// getter / setter
	// =========================

	/** @return スニペットID */
	public int getId() {
		return id;
	}

	/** @param id スニペットID */
	public void setId(int id) {
		this.id = id;
	}

	/** @return グループID */
	public int getGroupId() {
		return groupId;
	}

	/** @param groupId グループID */
	public void setGroupId(int groupId) {
		this.groupId = groupId;
	}

	/** @return タイトル */
	public String getTitle() {
		return title;
	}

	/** @param title タイトル */
	public void setTitle(String title) {
		this.title = title;
	}

	/** @return コード内容 */
	public String getCode() {
		return code;
	}

	/** @param code コード内容 */
	public void setCode(String code) {
		this.code = code;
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

	/** @return 更新日時 */
	public Timestamp getUpdatedAt() {
		return updatedAt;
	}

	/** @param updatedAt 更新日時 */
	public void setUpdatedAt(Timestamp updatedAt) {
		this.updatedAt = updatedAt;
	}

	/** @return 並び順 */
	public Integer getSortOrder() {
		return sortOrder;
	}

	/** @param sortOrder 並び順（null 許容） */
	public void setSortOrder(Integer sortOrder) {
		this.sortOrder = sortOrder;
	}

	// =========================
	// デバッグ用
	// =========================

	/**
	 * デバッグ用の文字列表現。
	 *
	 * 一覧ログ出力やトラブルシュート時に
	 * 状態を素早く確認するために使用する。
	 */
	@Override
	public String toString() {
		return "CodeSnippet{" +
				"id=" + id +
				", groupId=" + groupId +
				", title='" + title + '\'' +
				", deleted=" + deleted +
				", sortOrder=" + sortOrder +
				", createdAt=" + createdAt +
				", updatedAt=" + updatedAt +
				'}';
	}
}
