package model;

/**
 * コードブロック（CodeBlock）を表すモデルクラス。
 *
 * 1つのグループ（SnippetGroup など）に属する
 * タイトル付きのコード断片を管理する。
 *
 * 一覧表示・編集画面・DB とのデータ受け渡し用の
 * シンプルなデータコンテナとして使用する。
 */
public class CodeBlock {

	/** コードブロックID（DB側で自動採番） */
	private int id;

	/** 所属するグループのID */
	private int groupId;

	/** コードブロックのタイトル */
	private String title;

	/** コード本体 */
	private String code;

	// ===== コンストラクタ =====

	/**
	 * DB から取得したデータを元に生成するコンストラクタ。
	 *
	 * @param id コードブロックID
	 * @param groupId グループID
	 * @param title タイトル
	 * @param code コード内容
	 */
	public CodeBlock(int id, int groupId, String title, String code) {
		this.id = id;
		this.groupId = groupId;
		this.title = title;
		this.code = code;
	}

	// ===== getter / setter =====

	/** @return コードブロックID */
	public int getId() {
		return id;
	}

	/** @param id コードブロックID */
	public void setId(int id) {
		this.id = id;
	}

	/** @return 所属するグループID */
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

	/** @return コード内容 */
	public String getCode() {
		return code;
	}
}
