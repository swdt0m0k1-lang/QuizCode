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
   codeForm.jsp 専用（上下分割・この画面の配置だけ）
================================================== */

/* この画面は上下リサイズ前提なので、全体スクロールは閉じる */
html, body {
	overflow: hidden;
}

/* 上：入力エリア（JSで高さを変える） */
.group1 {
	flex: 0 0 400px;
	max-height: 100%;
	min-height: 0;
	overflow: auto;
}

.group1 form {
	display: flex;
	flex-direction: column;
	height: 100%;
	min-height: 0;
}

/* 下：表示エリア */
.group2 {
	flex: 1;
	min-height: 15px; /* 下が消えない保険 */
	overflow: auto;
}

/* ピッカー行（直書きstyleをクラス化） */
.picker-container--row {
	display: flex;
	align-items: flex-start;
	justify-content: space-between;
	width: 100%;
	position: relative;
	margin-bottom: 12px;
}

.group1-info--stack {
	display: flex;
	flex-direction: column;
	gap: 4px;
	min-width: 180px;
}

/* 中央下に固定するボタン群（この画面固有） */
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
			<div class="picker-container picker-container--row">

				<!-- 左側：グループ情報 -->
				<div class="group1-info group1-info--stack">
					<label for="group-picker">登録されたグループ:</label> <input type="number"
						id="group-picker" min="1" placeholder="ID入力またはホイールで選択">
					<div id="hint">入力が空のとき、ホイールでグループIDを選択できます</div>
					<div id="selected-group">
						選択中: -
						<%=request.getAttribute("allGroups") != null ? ((List<?>) request.getAttribute("allGroups")).size() : 0%>
					</div>
				</div>

				<!-- 中央：ボタン群（固定） -->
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
	let isDragging = false;

	resizer.addEventListener('mousedown', (e) => {
	    isDragging = true;
	    document.body.style.cursor = 'row-resize';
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
	    const minGroup2Height = 15;

	    let newHeight = e.clientY;

	    if (newHeight < 0) newHeight = 0;

	    const maxHeight = containerHeight - resizerHeight - minGroup2Height;
	    if (newHeight > maxHeight) newHeight = maxHeight;

	    group1.style.flexBasis = newHeight + 'px';
	});
	</script>

</body>
</html>
