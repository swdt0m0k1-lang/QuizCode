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
/* ==================================================
   レイアウト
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
	color: #000; /* 通常は黒 */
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

.code-area {
	display: flex;
	flex-direction: column;
	height: 300px;
	min-height: 10px;
}

/* ==================================================
   論理削除スタイル（最小限・JSP用）
================================================== */

/* 削除中のカラム：文字色だけ薄く、背景・枠は通常のまま */
.code-column.deleted {
	color: #999; /* カラム内文字色 */
}

/* タイトル・コード部分も薄く */
.code-column.deleted h4 {
	color: #999;
	background: #f0f2f5;
}

.code-column.deleted pre, .code-column.deleted code {
	color: #999;
	background-color: #f7f7f8; /* コードボックスは薄いグレー */
}

/* 削除済ラベルだけ少し薄め */
.code-column.deleted span.deleted {
	color: #aaa;
	font-size: 0.9em;
}

/* 操作エリア（削除中は少し薄く） */
.code-column.deleted .snippet-actions {
	opacity: 0.6;
}

/* 復元ボタンを目立たせる */
.code-column.deleted .btn-restore-snippet {
	background-color: #e6f4ea; /* 薄いグリーン */
	color: #1e7e34; /* 濃いグリーン文字 */
	border: 1px solid #a3d7b0;
	font-weight: bold;
	opacity: 1;
	cursor: pointer;
	pointer-events: auto;
	transition: background 0.2s, border-color 0.2s;
}

/* 復元ボタンホバー */
.code-column.deleted .btn-restore-snippet:hover {
	background-color: #c8f0d6; /* 少し濃い緑 */
	border-color: #7fc58f; /* 枠色も少し濃く */
}

/* 復元後（deleted クラスが外れた状態） */
.code-column:not(.deleted), .code-column:not(.deleted) h4, .code-column:not(.deleted) pre,
	.code-column:not(.deleted) code {
	color: #000 !important; /* フォント色を黒に戻す */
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
				選択中: -
				<%=request.getAttribute("allGroups") != null ? ((List<?>) request.getAttribute("allGroups")).size() : 0%>
			</div>

			<div style="margin-top: 6px;">
				<button type="button" class="btn-delete-group">選択中グループを削除</button>
			</div>

			<!-- ★ 論理削除スニペット表示切替ボタン -->
			<div style="margin: 6px 0;">
				<button type="button" id="toggle-deleted-btn">削除済スニペットを表示</button>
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
							data-snippet-id="<%=s.getId()%>"
							data-group-id="<%=group.getId()%>">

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
</body>
</html>
