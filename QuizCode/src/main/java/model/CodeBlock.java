package model;

public class CodeBlock {

    private int id;         // DB 側で自動採番
    private int groupId;    // グループID（ログイン・お問い合わせなど）
    private String title;   // コードブロックのタイトル
    private String code;    // コード内容

    // コンストラクタ（DB から取得時に使用）
    public CodeBlock(int id, int groupId, String title, String code) {
        this.id = id;
        this.groupId = groupId;
        this.title = title;
        this.code = code;
    }

    // getter / setter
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

    public String getCode() {
        return code;
    }
}
