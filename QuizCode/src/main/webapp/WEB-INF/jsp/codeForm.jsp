<%@ page contentType="text/html; charset=UTF-8"%>
<%@ page import="java.util.List"%>
<%@ page import="model.CodeSnippet"%>
<%@ page import="util.HtmlEscapeUtil"%>

<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>コードスニペット登録ページ</title>

<style>
html, body {
    height: 100%;
    margin: 0;
    overflow: hidden;
}

.page {
    height: 100vh;
    display: flex;
    flex-direction: column;
}

/* 上：コード入力エリア */
.code-area {
    height: 55%; 
    display: flex;
    flex-direction: column;
    background: #fafafa;
    overflow: hidden;
}

.code-columns {
    display: flex;
    flex: 1;
    padding: 16px;
    gap: 0;
    overflow: hidden;
}

.code-column {
    flex: 1;
    display: flex;
    flex-direction: column;
    min-width: 50px;
}

.code-column input, .code-column textarea {
    font-family: Consolas, monospace;
    font-size: 14px;
    border: 1px solid #ccc;
    padding: 6px;
}

.code-column textarea {
    flex: 1;
    margin-top: 4px;
    resize: none;
}

/* --- リサイズバー（共通デザイン） --- */
/* バーの見た目を少し繊細にし、ホバー時の反応を良くします */
.resizer, .column-resizer {
    background: #eee;
    background-image: linear-gradient(to right, transparent, rgba(0,0,0,0.05), transparent); /* 控えめな立体感 */
    transition: background 0.1s; /* 反応を速く */
    flex-shrink: 0;
}

.resizer {
    height: 6px; /* 少し細くしてシャープに */
    cursor: row-resize;
    border-top: 1px solid #ddd;
    border-bottom: 1px solid #ddd;
}

.column-resizer {
    width: 6px; /* 少し細くしてシャープに */
    cursor: col-resize;
    border-left: 1px solid #ddd;
    border-right: 1px solid #ddd;
}

/* ホバー時は少しだけ強調。青すぎない落ち着いた色に */
.resizer:hover, .column-resizer:hover {
    background: #cbdcf0 !important;
}

/* ドラッグ中の「遊び」を無くし、カーソルを固定 */
.resizing-active {
    user-select: none !important;
    -webkit-user-select: none;
    cursor: grabbing !important;
}
.snippet-row {
    display: flex;
    gap: 0; /* リサイザーを使うためgapは0 */
    margin-bottom: 30px;
    min-height: 100px;
}

.code-box {
    flex: 1;
    background: #f7f7f8;
    border-radius: 8px;
    padding: 14px;
    font-family: Consolas, monospace;
    font-size: 13px;
    overflow: auto;
    white-space: pre;
    border: 1px solid #eee;
}

button {
    margin-top: 8px;
    padding: 6px 12px;
    cursor: pointer;
}
</style>

<script>
// --- 左右リサイズ（汎用版：上でも下でも動作） ---
function initColumnResizers() {
    document.querySelectorAll('.column-resizer').forEach(resizer => {
        if (resizer.dataset.initialized) return;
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

// --- 上下リサイズ ---
function initVerticalResizer() {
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
        let newHeight = startHeight + deltaY;

        const minHeight = page.clientHeight * 0.15;
        const maxHeight = page.clientHeight * 0.85;
        if (newHeight < minHeight) newHeight = minHeight;
        if (newHeight > maxHeight) newHeight = maxHeight;

        codeArea.style.height = newHeight + 'px';
    });

    document.addEventListener('mouseup', () => {
        isDragging = false;
        document.body.style.cursor = '';
        document.body.style.userSelect = '';
    });
}

// --- ブロック追加 ---
function addCodeBlock() {
    const container = document.getElementById('input-columns');
    const resizer = document.createElement('div');
    resizer.className = 'column-resizer';
    container.appendChild(resizer);

    const col = document.createElement('div');
    col.className = 'code-column';
    col.innerHTML = `
        <input type="text" name="title" placeholder="タイトル">
        <textarea name="code" rows="10"></textarea>
    `;
    container.appendChild(col);
    initColumnResizers();
}

document.addEventListener('DOMContentLoaded', () => {
    initVerticalResizer();
    initColumnResizers();
});

window.addEventListener('resize', () => {
    initColumnResizers();
});
</script>
</head>

<body>
<div class="page">
    <form action="CodeSnippetRegisterServlet" method="post" style="display:contents;">
        <div class="code-area">
            <div class="code-columns" id="input-columns">
                <div class="code-column">
                    <input type="text" name="title" placeholder="タイトル">
                    <textarea name="code"></textarea>
                </div>
                <div class="column-resizer"></div>
                <div class="code-column">
                    <input type="text" name="title" placeholder="タイトル">
                    <textarea name="code"></textarea>
                </div>
            </div>
        </div>

        <div class="resizer"></div>

        <div style="padding:10px; background:#f4f4f4;">
            <button type="button" onclick="addCodeBlock()">ブロック追加</button>
            <button type="submit">登録</button>
        </div>
    </form>

    <div class="snippet-area">
        <%
        List<CodeSnippet> snippets = (List<CodeSnippet>) request.getAttribute("codeSnippets");
        if (snippets != null && !snippets.isEmpty()) {
            int currentGroupId = -1;
            boolean firstInGroup = true;

            for (CodeSnippet snippet : snippets) {
                // グループが変わった時の処理
                if (currentGroupId != snippet.getGroupId()) {
                    if (currentGroupId != -1) { %> </div> <% } // 前のグループのsnippet-rowを閉じる
                    
                    currentGroupId = snippet.getGroupId();
                    firstInGroup = true;
                    %>
                    <div class="snippet-group">
                        <h3>グループ <%= snippet.getGroupId() %></h3>
                        <div class="snippet-row">
                <% } 

                // 同じグループ内での2つ目以降のスニペットの前にリサイザーを置く
                if (!firstInGroup) { %>
                    <div class="column-resizer"></div>
                <% } %>
                
                <div class="code-column">
                    <strong><%= HtmlEscapeUtil.escapeAndNormalize(snippet.getTitle()) %></strong>
                    <pre class="code-box"><code><%= HtmlEscapeUtil.escapeAndNormalize(snippet.getCode()) %></code></pre>
                </div>
                
                <% 
                firstInGroup = false;
            } %>
            </div></div> <% } else { %>
            <p>データがありません</p>
        <% } %>
    </div>
</div>
</body>
</html>