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
<title>コードスニペット管理（+/-ボタン2行）</title>
<style>
html, body {
	height: 100%;
	margin: 0;
	font-family: Arial, sans-serif;
	background: #f9f9f9;
}

.page {
	display: flex;
	flex-direction: column;
	height: 100%;
	padding: 10px;
	box-sizing: border-box;
}

/* ------------------------------
   上：グループ名＋コード入力
------------------------------- */
.group-title-area input[type="text"] {
	width: 250px;
	height: 36px;
	font-size: 16px;
	padding: 4px 8px;
	margin-bottom: 10px;
}

.code-area {
	display: flex;
	flex-direction: column;
	margin-bottom: 8px;
}

.code-columns {
	display: flex;
	gap: 0;
}

.code-column {
	flex: 1;
	display: flex;
	flex-direction: column;
	border: 1px solid #ccc;
	padding: 4px;
}

.code-column input {
	height: 28px;
	margin-bottom: 4px;
}

.code-column textarea {
	flex: 1;
	resize: none;
	height: 100px;
}

/* 左右リサイザー */
.column-resizer {
	width: 6px;
	cursor: col-resize;
	background: #ddd;
}

/* 上下リサイザー */
.resizer {
	height: 6px;
	cursor: row-resize;
	background: #ddd;
	margin: 6px 0;
}

/* ------------------------------
   中：+/-ボタンを中央に配置、2行表示、文字大きめ
------------------------------- */
.editor-actions.code-controls {
	display: flex;
	justify-content: center;
	gap: 12px;
	margin-bottom: 8px;
}

.editor-actions.code-controls button {
	width: 120px;
	height: 50px; /* 高さ少し拡張して2行収まる */
	font-weight: bold;
	display: flex;
	flex-direction: column; /* 上下に文字を並べる */
	justify-content: center; /* 上下中央揃え */
	align-items: center; /* 横中央揃え */
	line-height: 1.2em;
	font-size: 14px; /* 文字少し大きめ */
	border-radius: 6px;
	border: 1px solid #ccc;
	background: #f0f0f0;
	cursor: pointer;
}

.editor-actions.code-controls button:hover {
	background: #e0e0ff;
}

/* ------------------------------
   下：登録ボタン
------------------------------- */
.editor-actions.submit-area {
	margin-bottom: 10px;
}

.editor-actions.submit-area button {
	width: 100px;
	height: 36px;
}

/* ------------------------------
   グループ選択
------------------------------- */
.picker-container {
	margin-top: 10px;
	margin-bottom: 10px;
}

#group-picker {
	width: 200px;
	height: 28px;
}

/* ------------------------------
   グループ表示
------------------------------- */
.snippet-group {
	border: 1px solid #ccc;
	padding: 8px;
	margin-bottom: 10px;
}

.snippet-group .group-title {
	font-weight: bold;
	margin-bottom: 6px;
}

.code-box {
	background: #f7f7f8;
	border: 1px solid #eee;
	padding: 6px;
	font-family: monospace;
	white-space: pre;
}
</style>
</head>
<body>

	<div class="page">

		<!-- 登録フォーム -->
		<form action="CodeFormRegisterServlet" method="post">
			<div class="group-title-area">
				<input type="text" name="groupTitle" placeholder="グループ名を入力" required>
			</div>

			<div class="code-area" id="input-columns">
				<div class="code-columns">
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

				<div class="resizer"></div>
			</div>

			<!-- + / - ボタン -->
			<div class="editor-actions code-controls">
				<button type="button">
					-<br>コードを削除
				</button>
				<button type="button">
					+<br>コードを追加
				</button>
			</div>

			<div class="editor-actions submit-area">
				<button type="submit">登録</button>
			</div>
		</form>

		<!-- グループ選択 -->
		<div class="picker-container">
			<label for="group-picker">グループ:</label> <input type="number"
				id="group-picker" min="1" placeholder="ID入力またはホイールで選択" value="">
			<div id="selected-group">選択中: -</div>
		</div>

		<!-- グループ表示エリア -->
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
							<code><%=HtmlEscapeUtil.escapeAndNormalize(s.getCode())%></code>
						</pre>
					</div>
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
