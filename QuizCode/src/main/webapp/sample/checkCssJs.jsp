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

<!-- ★ 左右リサイズ必須CSS -->
<style>
.code-columns {
	display: flex;
	width: 100%;
}

.code-column {
	flex: 1 1 0;
	min-width: 80px;
	display: flex;
	flex-direction: column;
	box-sizing: border-box;
}

.code-column input, .code-column textarea {
	width: 100%;
	box-sizing: border-box;
}

.column-resizer {
	width: 6px;
	cursor: col-resize;
	background: #ddd;
	flex-shrink: 0;
}

.code-area .column-resizer {
	align-self: stretch;
}

.column-resizer:hover {
	background: #b0c4ff;
}
</style>

<!-- ★ 左右リサイズJS（JSP内包） -->
<script>
(() => {

	let activeResizer = null;
	let leftCol = null;
	let startX = 0;
	let startWidth = 0;

	document.addEventListener('mousedown', e => {
		const resizer = e.target.closest('.column-resizer');
		if (!resizer) return;

		const prev = resizer.previousElementSibling;
		if (!prev || !prev.classList.contains('code-column')) return;

		activeResizer = resizer;
		leftCol = prev;
		startX = e.clientX;
		startWidth = leftCol.offsetWidth;

		document.body.style.cursor = 'col-resize';
		document.body.style.userSelect = 'none';

		e.preventDefault();
	});

	document.addEventListener('mousemove', e => {
		if (!activeResizer) return;

		const dx = e.clientX - startX;
		const newWidth = startWidth + dx;

		if (newWidth < 80) return;

		leftCol.style.flexBasis = newWidth + 'px';
		leftCol.style.flexGrow = '0';
		leftCol.style.flexShrink = '0';
	});

	document.addEventListener('mouseup', () => {
		if (!activeResizer) return;

		activeResizer = null;
		leftCol = null;

		document.body.style.cursor = '';
		document.body.style.userSelect = '';
	});

})();
</script>
<script>
document.addEventListener('DOMContentLoaded', () => {

	const MIN_COLS = 1;
	const MAX_COLS = 6;

	const container = document.querySelector('.code-columns');
	const btnPlus = document.querySelector('.code-btn.plus');
	const btnMinus = document.querySelector('.code-btn.minus');

	if (!container || !btnPlus || !btnMinus) return;

	const countColumns = () =>
		container.querySelectorAll('.code-column').length;

	// ===== カラム生成 =====
	const createColumn = () => {
		const col = document.createElement('div');
		col.className = 'code-column';
		col.innerHTML = `
			<input type="text" name="title" placeholder="タイトル">
			<textarea name="code"></textarea>
		`;
		return col;
	};

	const createResizer = () => {
		const r = document.createElement('div');
		r.className = 'column-resizer';
		return r;
	};

	// ===== ＋ 追加 =====
	btnPlus.addEventListener('click', () => {
		const current = countColumns();
		if (current >= MAX_COLS) return;

		container.appendChild(createResizer());
		container.appendChild(createColumn());
	});

	// ===== − 削除 =====
	btnMinus.addEventListener('click', () => {
		const current = countColumns();
		if (current <= MIN_COLS) return;

		const cols = container.querySelectorAll('.code-column');
		const lastCol = cols[cols.length - 1];
		const lastResizer = lastCol.previousElementSibling;

		if (lastResizer && lastResizer.classList.contains('column-resizer')) {
			lastResizer.remove();
		}
		lastCol.remove();
	});
});
</script>


</head>

<body>
	<div class="page">

		<form action="CodeFormRegisterServlet" method="post">

			<!-- ===== グループ名 ===== -->
			<div class="group-title-area">
				<input type="text" name="groupTitle" placeholder="グループ名を入力" required>
			</div>

			<!-- ===== コード入力エリア ===== -->
			<div class="code-area">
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
				</div>

				<%
				if (snippets != null && !snippets.isEmpty()) {
				%>
				<div class="code-columns">
					<%
					for (CodeSnippet s : snippets) {
					%>
					<div class="code-column">
						<h4><%=HtmlEscapeUtil.escapeAndNormalize(s.getTitle())%></h4>
						<pre class="code-box">
							<code>
<%=HtmlEscapeUtil.escapeAndNormalize(s.getCode())%>
</code>
						</pre>
					</div>
					<%
					}
					%>
				</div>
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
