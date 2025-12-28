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
<title>コードスニペット管理（入力＋ホイール）</title>

<!-- 統合CSS -->
<link rel="stylesheet"
	href="${pageContext.request.contextPath}/css/layout-all.css">

<!-- JS -->
<script defer
	src="${pageContext.request.contextPath}/js/snippet-manager.js"></script>

<style>
/* ==================================================
   基本レイアウト（上下リサイザー用）
================================================== */
html, body {
	height: 100%;
	margin: 0;
	font-family: sans-serif;
}

.page {
	display: flex;
	flex-direction: column;
	height: 100vh;
}

/* グループ1 */
/* group1 の flex-basis を 0 にして JS で高さを制御しやすくします */
.group1 {
	flex: 0 0 400px;
	max-height: 100%;
	min-height: 0px;
	overflow: auto;
}

.group1 form {
	display: flex;
	max-height: 400px; /* 最大高さを追加 */
	flex-direction: column;
	flex: 1 1 auto; /* 入力エリアが伸縮 */
}

/* group2 が残りの領域を正しく奪い合うように設定 */
.group2 {
	flex: 1; /* 1 1 0% と同義 */
	min-height: 15px; /* 下側が完全に消えてリサイクルできなくなるのを防ぐ */
	overflow: auto;
}

/* リサイザー */
.vertical-resizer {
	height: 16px; /* 少し太くすると掴みやすくなります */
	margin: 8px 0 16px 0;
	cursor: row-resize;
	position: relative;
	background: transparent;
	flex-shrink: 0;
	z-index: 10;
	transition: background 0.2s;
}

/* ==================================================
   コード列スタイル
================================================== */
.code-columns {
	display: flex;
	width: 100%;
}

.code-column {
	flex: 1 1 0;
	min-width: 120px;
	padding: 6px;
	box-sizing: border-box;
	display: flex;
	flex-direction: column;
	color: #000;
}

.code-column input, .code-column textarea {
	width: 100%;
	box-sizing: border-box;
	font-family: ui-monospace, Consolas, monospace;
	font-size: 14px;
	border: 1px solid #ccc;
	padding: 6px;
	border-radius: 4px;
}

.code-column textarea {
	flex: 1;
	margin-top: 4px;
	resize: none;
}

/* ==================================================
   論理削除スタイル
================================================== */
.code-column.deleted {
	color: #999;
}

.code-column.deleted h4 {
	color: #999;
}

.code-column.deleted pre, .code-column.deleted code {
	color: #999;
	background-color: #f7f7f8;
}

.code-column.deleted span.deleted {
	color: #aaa;
	font-size: 0.9em;
}

.code-column.deleted .snippet-actions {
	opacity: 0.6;
}

.code-column.deleted .btn-restore-snippet {
	background-color: #e6f4ea;
	color: #1e7e34;
	border: 1px solid #a3d7b0;
	font-weight: bold;
	opacity: 1;
	cursor: pointer;
	pointer-events: auto;
	transition: background 0.2s, border-color 0.2s;
}

.code-column.deleted .btn-restore-snippet:hover {
	background-color: #c8f0d6;
	border-color: #7fc58f;
}

.code-column:not(.deleted), .code-column:not(.deleted) h4, .code-column:not(.deleted) pre,
	.code-column:not(.deleted) code {
	color: #000 !important;
}

.picker-container {
	display: flex;
	justify-content: space-between;
	align-items: flex-start;
	width: 100%;
	margin-bottom: 12px;
}

.group1-info {
	flex: 1 1 auto;
}

.group2-buttons {
	position: absolute;
	bottom: 0;
	left: 50%;
	transform: translateX(-50%);
	display: flex;
	flex-direction: column;
	gap: 6px;
}
</style>
</head>

<body data-context-path="${pageContext.request.contextPath}">
	<div class="page">

		<!-- =========================
         グループ1（フォーム＋登録ボタン）
         ========================= -->
		<div class="group1">
			<form action="CodeFormRegisterServlet" method="post">

				<!-- グループ名 -->
				<div class="group-title-area">
					<input type="text" name="groupTitle" placeholder="グループ名を入力"
						required>
				</div>

				<!-- コード入力エリア -->
				<div class="code-area" id="resizable-code-area">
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

				<!-- コード操作ボタン -->
				<div class="editor-actions code-controls">
					<button type="button" class="code-btn minus">
						<span>―</span> コードを削除
					</button>
					<button type="button" class="code-btn plus">
						<span>＋</span> コードを追加
					</button>
				</div>

				<div class="editor-actions code-controls">
					<button type="button" class="code-btn normalize"
						id="btn-normalize-columns">均等幅に揃える</button>
				</div>

				<!-- 登録ボタン -->
				<div class="editor-actions submit-area">
					<button type="submit">登録</button>
				</div>

			</form>
		</div>

		<!-- =========================
         リサイザー
         ========================= -->
		<div class="vertical-resizer"></div>

		<!-- =========================
         グループ2（下ブロック）
         ========================= -->
		<div class="group2">
			<!-- グループ選択と操作ボタン -->
			<div class="picker-container"
				style="display: flex; align-items: flex-start; justify-content: space-between; width: 100%; position: relative; margin-bottom: 12px;">

				<!-- 左側：グループ1（縦並び） -->
				<div class="group1-info"
					style="display: flex; flex-direction: column; gap: 4px; min-width: 180px;">
					<label for="group-picker">登録されたグループ:</label> <input type="number"
						id="group-picker" min="1" placeholder="ID入力またはホイールで選択">
					<div id="hint">入力が空のとき、ホイールでグループIDを選択できます</div>
					<div id="selected-group">
						選択中: -
						<%=request.getAttribute("allGroups") != null ? ((List<?>) request.getAttribute("allGroups")).size() : 0%>
					</div>
				</div>

				<!-- 中央：グループ2（ボタン群・下付き） -->
				<!-- 中央：グループ2（ボタン群・下付き・縦並び） -->
				<div class="group2-buttons">
					<button type="button" class="btn-delete-group">選択中グループを削除</button>
					<button type="button" id="toggle-deleted-btn">削除済スニペットを表示</button>
				</div>

			</div>

			<!-- グループ表示 -->
			<div id="group-container">
				<%
				List<SnippetGroup> allGroups = (List<SnippetGroup>) request.getAttribute("allGroups");
				Map<Integer, List<CodeSnippet>> groupedSnippets = (Map<Integer, List<CodeSnippet>>) request
						.getAttribute("groupedSnippets");

				if (allGroups != null) {
					for (SnippetGroup group : allGroups) {
						List<CodeSnippet> snippets = groupedSnippets != null ? groupedSnippets.get(group.getId()) : null;
				%>
				<div class="snippet-group" data-id="<%=group.getId()%>">
					<div class="group-title">
						<%=HtmlEscapeUtil.escapeAndNormalize(group.getTitle())%>
						<%
						if (group.isDeleted()) {
						%>
						<span class="deleted">(削除済)</span>
						<%
						}
						%>
					</div>

					<div>
						<button type="button" class="btn-normalize-columns">均等化</button>
					</div>

					<%
					if (snippets != null && !snippets.isEmpty()) {
					%>
					<div class="code-columns">
						<%
						for (int i = 0; i < snippets.size(); i++) {
							CodeSnippet s = snippets.get(i);
						%>
						<div class="code-column<%=s.isDeleted() ? " deleted" : ""%>"
							data-snippet-id="<%=s.getId()%>"
							data-group-id="<%=group.getId()%>">
							<h4>
								<%=HtmlEscapeUtil.escapeAndNormalize(s.getTitle())%>
								<%
								if (s.isDeleted()) {
								%><span class="deleted">(削除済)</span>
								<%
								}
								%>
							</h4>
							<div class="snippet-actions">
								<%
								if (!s.isDeleted()) {
								%>
								<button type="button" class="btn-edit-snippet">編集</button>
								<button type="button" class="btn-delete-snippet">削除</button>
								<%
								} else {
								%>
								<button type="button" class="btn-restore-snippet">復元</button>
								<%
								}
								%>
							</div>
							<pre class="code-box<%=s.isDeleted() ? " deleted" : ""%>">
<code><%=HtmlEscapeUtil.escapeAndNormalize(s.getCode())%></code>
                        </pre>
						</div>
						<%
						if (i < snippets.size() - 1) {
						%>
						<div class="column-resizer"></div>
						<%
						}
						%>
						<%
						}
						%>
					</div>
					<%
					} else {
					%>
					<p>このグループにはスニペットがありません</p>
					<%
					}
					%>
				</div>
				<%
				}
				}
				%>
			</div>
		</div>

	</div>

	<script>
	const resizer = document.querySelector('.vertical-resizer');
	const group1 = document.querySelector('.group1');
	const page = document.querySelector('.page');
	let isDragging = false;

	resizer.addEventListener('mousedown', (e) => {
	    isDragging = true;
	    document.body.style.cursor = 'row-resize';
	    // テキスト選択などを防止
	    e.preventDefault(); 
	});

	document.addEventListener('mouseup', () => {
	    isDragging = false;
	    document.body.style.cursor = '';
	});

	document.addEventListener('mousemove', e => {
	    if (!isDragging) return;

	    const containerHeight = window.innerHeight;
	    const resizerHeight = resizer.offsetHeight;
	    const minGroup2Height = 15; // 下のエリアを最低限残す高さ

	    let newHeight = e.clientY;

	    // 最小値：0（上端）
	    if (newHeight < 0) newHeight = 0;

	    // 最大値：画面の高さ - リサイザーの高さ - 下の最低確保分
	    const maxHeight = containerHeight - resizerHeight - minGroup2Height;
	    if (newHeight > maxHeight) newHeight = maxHeight;

	    group1.style.flexBasis = newHeight + 'px';
	});


</script>


</body>
</html>
