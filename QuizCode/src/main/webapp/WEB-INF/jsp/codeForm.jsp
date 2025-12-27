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
/* ===== JSP内のレイアウト調整（競合回避版） ===== */

/* 外部CSSで定義した column-resizer, vertical-resizer のスタイルを活かすため、
   ここではレイアウト上の最小限の設定のみ記述します */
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

/* code-area の高さはJSで制御されるため、初期値のみ設定 */
.code-area {
	display: flex;
	flex-direction: column;
	height: 300px;
	min-height: 10px;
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

			<div class="editor-actions code-controls">
				<button type="button" class="code-btn normalize"
					id="btn-normalize-columns">均等幅に揃える</button>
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
			<!-- 最大グループ数も表示 -->
			<div id="selected-group">
				選択中: - /
				<%=request.getAttribute("allGroups") != null
		? ((java.util.List) request.getAttribute("allGroups")).size()
		: 0%>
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
					<!-- 均等化ボタン追加 -->
					<div>
						<button type="button" class="btn-normalize-columns">均等化</button>
					</div>

					<%
					if (snippets != null && !snippets.isEmpty()) {
					%>
					<div class="code-columns">
						<%
						for (CodeSnippet s : snippets) {
						%>
						<div class="code-column" data-snippet-id="<%=s.getId()%>">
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

							<!-- 編集・削除ボタン -->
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
</body>
</html>
