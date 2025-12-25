<%@ page contentType="text/html; charset=UTF-8"%>
<%@ page import="java.util.List"%>
<%@ page import="model.CodeBlock"%>
<%@ page import="util.HtmlEscapeUtil"%>
<%@ page import="model.Question"%>
<%@ page import="model.Choice"%>

<%
List<CodeBlock> blocks = (List<CodeBlock>) request.getAttribute("codeBlocks");
Question question = (Question) request.getAttribute("question");
List<Choice> choices = (List<Choice>) request.getAttribute("choices");
%>

<!DOCTYPE html>
<html>
<head>
<title>教材コード</title>

<style>
<style>
html, body {
    height: 100%;
    margin: 0;
}
.page {
    height: 100vh;
    display: flex;
    flex-direction: column;
}
/* 上：コード */
.code-area {
    height: 55%;
    overflow: hidden;
    background: #fafafa;
}
.code-columns {
    display: flex;
    gap: 0;
    height: 100%;
    padding: 16px;
}
.code-column {
    flex: 1;
    display: flex;
    flex-direction: column;
    min-width: 50px;
}
.code-box {
    flex: 1;
    background: #f7f7f8;
    border-radius: 8px;
    padding: 14px 18px;
    font-family: ui-monospace, Consolas, monospace;
    font-size: 14px;
    line-height: 1.6;
    overflow: auto;
    white-space: pre;
}
/* 上下リサイズ */
.resizer {
    height: 8px;
    cursor: row-resize;
    background: linear-gradient(to bottom, #ddd, #bbb, #ddd);
}
/* 列間リサイズ */
.column-resizer {
    width: 8px;
    min-width: 8px;
    cursor: col-resize;
    background: linear-gradient(to right, #ddd, #bbb, #ddd);
    flex: 0 0 auto;
    position: relative;
    z-index: 10;
}
/* 下：問題 */
.quiz-area {
    flex: 1;
    overflow: auto;
    padding: 16px;
    background: #ffffff;
}
</style>

<script>
function initColumnResizers() {
    document.querySelectorAll('.column-resizer').forEach(resizer => {
        if (resizer.dataset.initialized) return; // すでに初期化済みならスキップ
        resizer.dataset.initialized = true;

        let dragging = false, prevX = 0, leftCol, rightCol;

        resizer.addEventListener('mousedown', e => {
            dragging = true;
            prevX = e.clientX;
            leftCol = resizer.previousElementSibling;
            rightCol = resizer.nextElementSibling;
            document.body.style.cursor = 'col-resize';
            document.body.style.userSelect = 'none';
        });

        document.addEventListener('mousemove', e => {
            if (!dragging) return;
            const deltaX = e.clientX - prevX;
            const leftWidth = leftCol.offsetWidth + deltaX;
            const rightWidth = rightCol.offsetWidth - deltaX;
            if (leftWidth < 50 || rightWidth < 50) return;
            leftCol.style.flex = '0 0 ' + leftWidth + 'px';
            rightCol.style.flex = '0 0 ' + rightWidth + 'px';
            prevX = e.clientX;
        });

        document.addEventListener('mouseup', () => {
            dragging = false;
            document.body.style.cursor = '';
            document.body.style.userSelect = '';
        });
    });
}

document.addEventListener('DOMContentLoaded', () => {
    // 上下リサイズ
    const resizer = document.querySelector('.resizer');
    const codeArea = document.querySelector('.code-area');
    const page = document.querySelector('.page');
    let isDragging = false, startY = 0, startHeight = 0;

    resizer.addEventListener('mousedown', e => {
        isDragging = true;
        startY = e.clientY;
        startHeight = codeArea.offsetHeight;
        document.body.style.cursor = 'row-resize';
        document.body.style.userSelect = 'none';
    });

    document.addEventListener('mousemove', e => {
        if (!isDragging) return;
        const deltaY = e.clientY - startY;
        const newHeight = ((startHeight + deltaY) / page.offsetHeight) * 100;
        if (newHeight < 20 || newHeight > 80) return;
        codeArea.style.height = newHeight + '%';
    });

    document.addEventListener('mouseup', () => {
        isDragging = false;
        document.body.style.cursor = '';
        document.body.style.userSelect = '';
    });

    // 左右リサイズ初期化
    initColumnResizers();
});

// ウィンドウリサイズ時も再初期化
window.addEventListener('resize', () => {
    initColumnResizers();
});
</script>
</head>

<body>
<div class="page">

<!-- 上：コード -->
<div class="code-area">
<div class="code-columns">

<% if (blocks != null && !blocks.isEmpty()) { %>

    <% for (int i = 0; i < blocks.size(); i++) {
        CodeBlock block = blocks.get(i);
    %>

    <div class="code-column">
        <h3><%= block.getTitle() != null ? block.getTitle() : "" %></h3>
        <pre class="code-box"><code>
<%= HtmlEscapeUtil.escapeAndNormalize(
        block.getCode() != null ? block.getCode() : ""
) %>
        </code></pre>
    </div>

    <% if (i < blocks.size() - 1) { %>
        <div class="column-resizer"></div>
    <% } %>

    <% } %>

<% } else { %>

    <p>コードブロックが存在しません</p>

<% } %>

</div>
</div>

<div class="resizer"></div>

<!-- 下：問題 -->
<div class="quiz-area">

<% if (question != null) { %>
    <pre class="code-box"><code>
<%= HtmlEscapeUtil.escapeAndNormalize(question.getQuestionText()) %>
    </code></pre>
<% } else { %>
    <p>問題データが取得できませんでした</p>
<% } %>

<hr>

<% if (choices != null && !choices.isEmpty()) { %>
    <% for (Choice c : choices) { %>
        <label>
            <input type="radio" name="answer" value="<%= c.getId() %>">
            <%= HtmlEscapeUtil.escapeAndNormalize(c.getChoiceText()) %>
        </label><br>
    <% } %>
<% } else { %>
    <p>選択肢がありません</p>
<% } %>

</div>

</div>
</body>

</html>
