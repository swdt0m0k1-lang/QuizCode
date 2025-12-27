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

<!-- 共通CSS -->
<link rel="stylesheet"
	href="${pageContext.request.contextPath}/css/layout-all.css">
</head>

<body>
	<div class="page">

		<form action="CodeFormRegisterServlet" method="post">

			<!-- ===== グループ名 ===== -->
			<div class="group-title-area">
				<input type="text" name="groupTitle" placeholder="グループ名を入力" required>
			</div>

			<!-- ===== コード入力エリア ===== -->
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

			<!-- ===== +/- 操作 ===== -->
			<div class="editor-actions code-controls">
				<button type="button" class="code-btn minus">
					<span class="symbol">−</span> <span class="label">コードを削除</span>
				</button>

				<button type="button" class="code-btn plus">
					<span class="symbol">＋</span> <span class="label">コードを追加</span>
				</button>
			</div>

			<!-- ===== 登録 ===== -->
			<div class="editor-actions submit-area">
				<button type="submit">登録</button>
			</div>

		</form>

		<!-- ===== グループ選択エリア（表示のみ） ===== -->
		<div class="picker-container">

			<div class="picker-group">
				<label for="group-picker">表示するグループ</label> <input type="number"
					id="group-picker" class="drum-picker" min="1"
					placeholder="ID入力 / ホイール選択" readonly>
			</div>

			<div id="hint">※ 今は表示専用です（後でホイール操作・JSを有効化します）</div>

			<div id="selected-group">選択中: -</div>

		</div>


		<!-- ===== スニペット表示 ===== -->
		<div class="snippet-area">

			<%
			List<SnippetGroup> allGroups = (List<SnippetGroup>) request.getAttribute("allGroups");
			Map<Integer, List<CodeSnippet>> groupedSnippets = (Map<Integer, List<CodeSnippet>>) request
					.getAttribute("groupedSnippets");

			if (allGroups != null) {
				for (SnippetGroup group : allGroups) {
					List<CodeSnippet> snippets = groupedSnippets != null ? groupedSnippets.get(group.getId()) : null;
			%>
			<div class="snippet-group active">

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
