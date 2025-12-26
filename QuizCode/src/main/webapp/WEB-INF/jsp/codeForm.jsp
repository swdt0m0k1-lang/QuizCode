<%@ page contentType="text/html; charset=UTF-8"%>
<%@ page import="java.util.List"%>
<%@ page import="model.CodeSnippet"%>
<%@ page import="util.HtmlEscapeUtil"%>

<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>コードスニペット登録ページ</title>

<!-- 統一CSS -->
<link rel="stylesheet"
	href="${pageContext.request.contextPath}/css/layout-all.css">

<!-- JS（左右・上下リサイズ＋追加） -->
<script src="${pageContext.request.contextPath}/js/resizer.js"></script>

</head>

<body>

	<div class="page">

		<form action="CodeFormRegisterServlet" method="post"
			style="display: contents;">

			<!-- ★ グループ名 -->
			<div class="group-title-area">
				<input type="text" name="groupTitle" placeholder="グループ名を入力" required>
			</div>

			<!-- 上：入力エリア -->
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

			<div class="editor-actions">
				<button type="button" onclick="addCodeBlock()">ブロック追加</button>
				<button type="submit">登録</button>
			</div>

		</form>



		<!-- 表示エリア -->
		<div class="snippet-area">

			<%
			List<CodeSnippet> snippets = (List<CodeSnippet>) request.getAttribute("codeSnippets");

			if (snippets != null && !snippets.isEmpty()) {

				int currentGroupId = -1;
				boolean firstInGroup = true;

				for (CodeSnippet snippet : snippets) {

					if (currentGroupId != snippet.getGroupId()) {

				if (currentGroupId != -1) {
			%>
		</div>
	</div>
	<%
	}

	currentGroupId = snippet.getGroupId();
	firstInGroup = true;
	%>
	<div class="snippet-group">
		<h3>
			グループ
			<%=snippet.getGroupId()%></h3>
		<div class="code-columns">
			<%
			}

			if (!firstInGroup) {
			%>
			<div class="column-resizer"></div>
			<%
			}
			%>
			<div class="code-column">
				<strong> <%=HtmlEscapeUtil.escapeAndNormalize(snippet.getTitle())%>
				</strong>
				<pre class="code-box">
					<code>
<%=HtmlEscapeUtil.escapeAndNormalize(snippet.getCode())%>
                    </code>
				</pre>
			</div>
			<%
			firstInGroup = false;
			}
			%>
		</div>
	</div>
	<%
} else {
%>
	<p>データがありません</p>
	<%
}
%>

	</div>

	</div>

</body>
</html>
