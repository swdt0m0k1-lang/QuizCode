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
</head>

<style>
/* ===== JSP内のレイアウト調整（競合回避版） ===== */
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

.code-area {
	display: flex;
	flex-direction: column;
	height: 300px;
	min-height: 10px;
}
/* ===== 論理削除されたスニペット（薄いグレー） ===== */
.code-column.deleted {
	background-color: #f6f6f6; /* かなり薄め */
	color: #999;
	border: 1px solid #e0e0e0;
}

/* タイトル */
.code-column.deleted h4 {
	color: #888;
}

/* 削除済ラベル */
.code-column.deleted .deleted {
	color: #aaa;
	font-size: 0.9em;
}

/* コード表示 */
.code-column.deleted pre, .code-column.deleted code {
	background-color: #f8f8f8;
	color: #aaa;
}

/* 操作エリア */
.code-column.deleted .snippet-actions {
	opacity: 0.5;
}

/* 念のためボタン無効 */
.code-column.deleted button {
	pointer-events: none;
}
</style>

<!-- ★ contextPath を JS に渡すための修正点 -->
<body data-context-path="${pageContext.request.contextPath}">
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
				<button type="button" class="code-btn minus">
					<span class="symbol">−</span> <span class="label">コードを削除</span>
				</button>
				<button type="button" class="code-btn plus">
					<span class="symbol">＋</span> <span class="label">コードを追加</span>
				</button>
			</div>

			<div class="editor-actions code-controls">
				<button type="button" class="code-btn normalize"
					id="btn-normalize-columns">均等幅に揃える</button>
			</div>

			<div class="editor-actions submit-area">
				<button type="submit">登録</button>
			</div>
		</form>

		<!-- ===== グループ選択 ===== -->
		<div class="picker-container">
			<label for="group-picker">登録されたグループ:</label> <input type="number"
				id="group-picker" min="1" placeholder="ID入力またはホイールで選択">

			<div id="hint">入力が空のとき、ホイールでグループIDを選択できます</div>

			<div id="selected-group">
				選択中: - /
				<%=request.getAttribute("allGroups") != null ? ((List<?>) request.getAttribute("allGroups")).size() : 0%>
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
							data-snippet-id="<%=s.getId()%>">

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

							<div class="snippet-actions">
								<%
								if (!s.isDeleted()) {
								%>
								<button type="button" class="btn-edit-snippet">編集</button>
								<button type="button" class="btn-delete-snippet">削除</button>
								<%
								} else {
								%>
								<span>削除済のため操作不可</span>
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


</body>
</html>
