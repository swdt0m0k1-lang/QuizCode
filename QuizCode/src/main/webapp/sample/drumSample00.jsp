<%@ page contentType="text/html; charset=UTF-8"%>
<%@ page import="java.util.List"%>
<%@ page import="java.util.Map"%>
<%@ page import="model.CodeSnippet"%>
<%@ page import="model.SnippetGroup"%>
<%@ page import="util.HtmlEscapeUtil"%>

<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>コードスニペット管理</title>

<link rel="stylesheet" href="${pageContext.request.contextPath}/css/layout-all.css">
<script src="${pageContext.request.contextPath}/js/resizer.js"></script>

</head>
<body>

<div class="page">

    <!-- 登録フォーム -->
    <form action="CodeFormRegisterServlet" method="post" style="display: contents;">
        <div class="group-title-area">
            <input type="text" name="groupTitle" placeholder="グループ名を入力" required>
        </div>
        <div class="code-area">
            <div class="code-columns" id="input-columns">
                <div class="code-column">
                    <input type="text" name="title" placeholder="タイトル">
                    <textarea name="code"></textarea>
                </div>
            </div>
        </div>
        <div class="resizer"></div>
        <div class="editor-actions">
            <button type="button" onclick="addCodeBlock()">ブロック追加</button>
            <button type="submit">登録</button>
        </div>
    </form>

    <!-- グループごとのスニペット表示 -->
    <div class="snippet-area">

    <!-- ドラム式グループ選択 -->
    <div class="picker-container">
        <div class="picker-group">
            <label for="group-picker">グループ選択</label>
            <select id="group-picker" class="drum-picker">
                <option value="">選択してください</option>
                <%
                List<SnippetGroup> allGroups = (List<SnippetGroup>) request.getAttribute("allGroups");
                if (allGroups != null) {
                    for (int i = 0; i < allGroups.size(); i++) {
                        SnippetGroup g = allGroups.get(i);
                %>
                <option value="<%=i%>"><%=HtmlEscapeUtil.escapeAndNormalize(g.getTitle())%></option>
                <% } } %>
            </select>
        </div>
    </div>

    <!-- グループ表示エリア -->
    <div id="group-container">
        <%
        Map<Integer, List<CodeSnippet>> groupedSnippets = (Map<Integer, List<CodeSnippet>>) request.getAttribute("groupedSnippets");
        if (allGroups != null) {
            for (int i = 0; i < allGroups.size(); i++) {
                SnippetGroup group = allGroups.get(i);
                List<CodeSnippet> snippets = groupedSnippets != null ? groupedSnippets.get(group.getId()) : null;
        %>
        <div class="snippet-group" data-index="<%=i%>" style="display: none;">
            <div class="group-title">
                <%=HtmlEscapeUtil.escapeAndNormalize(group.getTitle())%>
                <% if (group.isDeleted()) { %>
                    <span class="deleted">(削除済)</span>
                <% } %>
            </div>

            <% if (snippets != null && !snippets.isEmpty()) { %>
            <div class="code-columns">
                <% for (CodeSnippet s : snippets) { %>
                <div class="code-column">
                    <h4>
                        <%=HtmlEscapeUtil.escapeAndNormalize(s.getTitle())%>
                        <% if (s.isDeleted()) { %>
                            <span class="deleted">(削除済)</span>
                        <% } %>
                    </h4>
                    <pre class="code-box"><code><%=HtmlEscapeUtil.escapeAndNormalize(s.getCode())%></code></pre>
                </div>
                <div class="column-resizer"></div>
                <% } %>
            </div>
            <% } else { %>
                <p>このグループにはスニペットがありません</p>
            <% } %>
        </div>
        <% } } %>
    </div>
</div>

<script>
document.addEventListener('DOMContentLoaded', () => {
    const groupPicker = document.getElementById('group-picker');
    const groups = document.querySelectorAll('.snippet-group');

    function showGroup(index) {
        groups.forEach((g, i) => g.style.display = (i == index ? 'flex' : 'none'));
        // 左右リサイズ初期化
        if (typeof initColumnResizers === 'function') initColumnResizers();
    }

    groupPicker.addEventListener('change', (e) => {
        const index = parseInt(e.target.value);
        if (!isNaN(index)) showGroup(index);
    });

    // 初期表示
    if (groupPicker.value !== "") {
        showGroup(parseInt(groupPicker.value));
    } else if (groups.length > 0) {
        groupPicker.value = 0;
        showGroup(0);
    }
});
</script>

</body>
</html>
