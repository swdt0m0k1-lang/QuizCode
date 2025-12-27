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

<!-- ★ JSは1回だけ読み込む -->
<script defer
	src="${pageContext.request.contextPath}/js/snippet-manager.js"></script>
</head>

<style>
/* ===== レイアウト ===== */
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
}

.code-column input, .code-column textarea {
	width: 100%;
	box-sizing: border-box;
}

/* ===== 左右リサイザー ===== */
.column-resizer {
	width: 6px;
	cursor: col-resize;
	background: #ddd;
	flex-shrink: 0;
}

.column-resizer:hover {
	background: #b0c4ff;
}

/* ===== 上下リサイザー ===== */
.vertical-resizer {
	height: 6px;
	cursor: row-resize;
	background: #ddd;
	margin: 2px 0 14px;
}

.vertical-resizer:hover {
	background: #b0c4ff;
}

/* ===== code-area ===== */
.code-area {
	display: flex;
	flex-direction: column;
	height: 25vh;
	min-height: 150px;
}

/* ===== 操作ボタン ===== */
.editor-actions.code-controls {
	margin-top: 10px;
}

/* ===== グループ表示 ===== */
.snippet-group {
	display: none;
	margin-bottom: 24px;
}

.snippet-group.active {
	display: block;
}

.code-box {
	background: #f7f7f7;
	border: 1px solid #ccc;
	padding: 8px;
	overflow: auto;
	max-height: 300px;
}
</style>

<body>

	<div class="page">

		<form action="CodeFormRegisterServlet" method="post">

			<!-- グループ名 -->
			<div class="group-title-area">
				<input type="text" name="groupTitle" placeholder="グループ名を入力" required>
			</div>

			<!-- ===== コード入力エリア ===== -->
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

			<div class="vertical-resizer"></div>

			<div class="editor-actions code-controls">
				<button type="button" class="code-btn minus" id="btn-remove-code">
					<span class="symbol">−</span> <span class="label">コードを削除</span>
				</button>
				<button type="button" class="code-btn plus" id="btn-add-code">
					<span class="symbol">＋</span> <span class="label">コードを追加</span>
				</button>
			</div>

			<!-- 登録 -->
			<div class="editor-actions submit-area">
				<button type="submit">登録</button>
			</div>

		</form>

		<!-- ===== グループ選択 ===== -->
		<div class="picker-container">
			<label for="group-picker">登録されたグループ:</label> <input type="number"
				id="group-picker" min="1" placeholder="ID入力またはホイールで選択">
			<div id="hint">入力が空のとき、ホイールでグループIDを選択できます</div>
			<div id="selected-group">選択中: -</div>
		</div>

		<!-- ===== グループ表示 ===== -->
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

				<%
				if (snippets != null && !snippets.isEmpty()) {
				%>
				<div class="code-columns">
					<%
					for (CodeSnippet s : snippets) {
					%>
					<div class="code-column">
						<h4>
							<%=HtmlEscapeUtil.escapeAndNormalize(s.getTitle())%>
							<%
							if (s.isDeleted()) {
							%>
							<span class="deleted">(削除済)</span>
							<%
							}
							%>
						</h4>
						<pre class="code-box">
							<code>
<%=HtmlEscapeUtil.escapeAndNormalize(s.getCode())%>
</code>
						</pre>
					</div>
					<div class="column-resizer"></div>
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

</body>
</html>
