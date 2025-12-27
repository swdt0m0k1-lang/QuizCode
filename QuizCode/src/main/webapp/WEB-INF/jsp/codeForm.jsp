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

<!-- 統合JS -->
<script src="${pageContext.request.contextPath}/js/snippet-manager.js"></script>

</head>
<body>

	<div class="page">

		<!-- 登録フォーム -->
		<form action="CodeFormRegisterServlet" method="post">
			<div class="group-title-area">
				<input type="text" name="groupTitle" placeholder="グループ名を入力" required>
			</div>

			<div class="code-area">
				<div class="code-columns" id="input-columns">
					<!-- 初期コードカラム -->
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

			<!-- 下部 + / - ボタン（中央寄せ） -->
			<div class="editor-actions code-controls">
				<button type="button" id="remove-block-btn">-</button>
				<button type="button" id="add-block-btn" onclick="addCodeBlock()">+
					ブロック追加</button>
			</div>

			<!-- リサイザー下の登録ボタン -->
			<div class="resizer"></div>
			<div class="editor-actions submit-area">
				<button type="submit">登録</button>
			</div>
		</form>

		<!-- グループ選択（入力＋ホイール） -->
		<div class="picker-container">
			<label for="group-picker">グループ:</label> <input type="number"
				id="group-picker" min="1" placeholder="ID入力またはホイールで選択" value="">
			<div id="hint">入力が空のとき、ホイールでグループIDを選択できます</div>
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
