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
<!-- codeForm 編集モード用（新規） -->
<link rel="stylesheet"
	href="${pageContext.request.contextPath}/css/codeForm-edit.css">

<!-- JS -->
<script defer
	src="${pageContext.request.contextPath}/js/snippet-manager.js"></script>
<!-- codeForm 編集モード用（新規） -->
<script defer
	src="${pageContext.request.contextPath}/js/codeForm-edit.js"></script>


<style>
/* ==================================================
   codeForm.jsp 専用（上下分割・この画面の配置だけ）
================================================== */

/* この画面は上下リサイズ前提なので、全体スクロールは閉じる */
/* ページ全体：上下flex */
.page {
	display: flex;
	flex-direction: column;
	height: 100vh;
}
/* タイトル行を安定させる */
.group2 .code-column h4 {
	display: flex;
	align-items: center;
	gap: 8px;
	margin: 0;
}

/* 上：JSがheightを変える前提 */
.group1 {
	height: 350px; /* 初期値 */
	min-height: 0; /* 0まで潰せる */
	overflow: hidden; /* サンプルと同じ。スクロールさせたいなら auto */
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
/* ハンドルは幅固定でズレにくくする */
.group2 .drag-handle {
	flex: 0 0 auto;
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
/* group2 の code-columns は横並びで並べ替えが見えるようにする */
.group2 .code-columns {
	display: flex;
	flex-wrap: nowrap;
	gap: 0; /* resizerがあるならgapは0推奨 */
}

/* group2 の code-column は横方向に縮められる必要がある */
.group2 .code-column {
	min-width: 0;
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

/* 並び替えハンドル（リサイザーと衝突させない：ここからのみドラッグ開始） */
.drag-handle {
	display: inline-block;
	margin-right: 8px;
	padding: 2px 6px;
	border: 1px solid #ccc;
	border-radius: 6px;
	cursor: grab;
	user-select: none;
	background: #f4f4f4;
	touch-action: none;
	position: relative;
	z-index: 1000;
	pointer-events: auto;
}

.code-column.dragging {
	opacity: 0.55;
}

body.resizing-active .drag-handle {
	cursor: grabbing;
}
</style>
</head>

<body class="code-form-page"
	data-context-path="${pageContext.request.contextPath}">
	<div class="page">

		<!-- =========================
         グループ1（フォーム＋登録ボタン）
         ========================= -->
		<div class="group1">
			<form id="snippet-form" action="CodeFormRegisterServlet"
				method="post">

				<!-- ★編集状態（更新対象） -->
				<input type="hidden" id="editMode" name="editMode" value="0">
				<input type="hidden" id="editSnippetId" name="editSnippetId"
					value=""> <input type="hidden" id="editGroupId"
					name="editGroupId" value="">

				<!-- グループ名 -->
				<div class="group-title-area">
					<input type="text" id="edit-group-title" name="groupTitle"
						placeholder="グループ名を入力" required>
				</div>

				<!-- コード入力エリア -->
				<div class="code-area" id="resizable-code-area">
					<div class="code-columns" id="input-columns">

						<!-- ★左：編集 -->
						<div class="code-column">
							<input type="text" id="edit-title" name="title"
								placeholder="タイトル">
							<textarea id="edit-code" name="code"></textarea>
						</div>

						<div class="column-resizer"></div>

						<!-- ★右カラム：通常は登録用 / 編集時は編集前プレビューに切替 -->
						<div class="code-column right-column">

							<!-- 通常（登録用の2本目） -->
							<div class="right-normal">
								<input type="text" id="title2" name="title" placeholder="タイトル">
								<textarea id="code2" name="code"></textarea>
							</div>

							<!-- 編集モード（編集前プレビュー） -->
							<div class="right-preview">
								<input type="text" id="preview-title" placeholder="編集前タイトル"
									readonly>
								<textarea id="preview-code" placeholder="編集前コード" readonly></textarea>
							</div>

						</div>


					</div>
				</div>

				<!-- コード操作ボタン -->
				<div class="editor-actions code-controls">
					<button type="button" class="code-btn minus" id="btn-minus">
						<span>―</span> コードを削除
					</button>
					<button type="button" class="code-btn plus" id="btn-plus">
						<span>＋</span> コードを追加
					</button>
				</div>

				<div class="editor-actions code-controls">
					<button type="button" class="code-btn normalize"
						id="btn-normalize-columns">均等幅に揃える</button>
				</div>

				<!-- ★登録ボタン（編集モードで切替） -->
				<div class="editor-actions submit-area">
					<button type="submit" id="btn-submit">登録</button>
					<button type="button" id="btn-cancel-edit" hidden="hidden">キャンセル</button>
				</div>

			</form>

		</div>

		<!-- =========================
         リサイザー
         ========================= -->
		<div class="vertical-resizer" data-target=".group1"
			data-min-bottom="15"></div>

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
								<span class="drag-handle" title="左右にドラッグして並び替え">≡</span>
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


</body>
</html>
