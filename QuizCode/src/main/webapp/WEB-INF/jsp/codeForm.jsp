<%@ page contentType="text/html; charset=UTF-8"%>
<%@ page import="java.util.List"%>
<%@ page import="java.util.Map"%>
<%@ page import="model.CodeSnippet"%>
<%@ page import="model.SnippetGroup"%>
<%@ page import="model.Category"%>

<%@ page import="util.HtmlEscapeUtil"%>

<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>コードスニペット管理（入力＋ホイール）</title>

<!-- 統合CSS -->
<link rel="stylesheet"
	href="${pageContext.request.contextPath}/css/layout-all.css">
<link rel="stylesheet"
	href="${pageContext.request.contextPath}/css/buttons.css">

<!-- codeForm 編集モード用 -->
<link rel="stylesheet"
	href="${pageContext.request.contextPath}/css/codeForm-edit.css?v=20260103_2">

<!-- JS -->
<script defer
	src="${pageContext.request.contextPath}/js/snippet-manager.js?v=20260103_1"></script>

<script defer
	src="${pageContext.request.contextPath}/js/codeForm-edit.js"></script>

<style>
/* ==================================================
   codeForm.jsp 専用（上下分割・この画面の配置だけ）
================================================== */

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
	overflow: hidden; /* スクロールさせたいなら auto */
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
/* ==================================================
   上部：＋ － 均等化ボタンを中央寄せ
================================================== */

/* codeForm 上部の操作ボタン行を中央寄せ */
.code-form-page .editor-actions.code-controls {
	display: flex;
	justify-content: center; /* 横中央 */
	align-items: center;
	gap: 12px;
}

/* 均等化ボタン単体の行も中央寄せ */
.code-form-page
  .editor-actions.code-controls
  [data-action="normalizeColumns"] {
	margin-inline: auto;
}
/* =========================
   ピッカー行：中央揃えを安定させる（grid版）
   - 左：グループ情報
   - 中：ボタン群（常に中央）
   - 右：将来用の空き（左右バランス用）
========================= */
.picker-container--row {
	display: grid;
	grid-template-columns: 220px 1fr 220px; /* 左/中央/右 */
	align-items: start;
	column-gap: 12px;
	width: 100%;
	margin-bottom: 12px;
	/* 旧 absolute 中央固定に使っていたものは不要 */
	position: static;
	justify-content: initial;
}

/* 左側：グループ情報 */
.group1-info--stack {
	grid-column: 1;
	display: flex;
	flex-direction: column;
	gap: 4px;
	min-width: 0; /* grid内で潰せるように */
}

/* 中央：ボタン群（常に中央） */
.group2-buttons {
	grid-column: 2;
	justify-self: center;
	align-self: end;
	/* 旧 absolute を殺す */
	position: static;
	left: auto;
	bottom: auto;
	transform: none;
	display: flex;
	flex-direction: column;
	gap: 6px;
}

/* 右カラムは現状何も置かない（将来用） */

/* group2 の code-columns は横並びで並び替えが見えるようにする */
.group2 .code-columns {
	display: flex;
	flex-wrap: nowrap;
	gap: 0;
}

/* group2 の code-column は横方向に縮められる必要がある */
.group2 .code-column {
	min-width: 0;
}

.group-tools {
	display: flex;
	gap: 8px;
	align-items: center;
}

/* 並び替えハンドル */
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

/* インデックスと同じ簡易リンク見た目（codeForm側にも用意） */
.btn-like {
	display: inline-block;
	padding: 8px 12px;
	border: 1px solid #ccc;
	border-radius: 8px;
	text-decoration: none;
	color: inherit;
}

.btn-like:hover {
	background: rgba(0, 0, 0, 0.03);
}
</style>

</head>

<body class="code-form-page"
	data-context-path="${pageContext.request.contextPath}">

	<%
	List<Category> categories = (List<Category>) request.getAttribute("categories");
	if (categories == null)
		categories = java.util.Collections.emptyList();

	Integer selectedCategoryId = (Integer) request.getAttribute("selectedCategoryId");
	if (selectedCategoryId == null)
		selectedCategoryId = 0; // 念のため
	%>


	<div class="page">
		<!-- =========================
     カテゴリバー（選択式）
     ========================= -->
		<div class="category-bar"
			style="padding: 12px 16px; border-bottom: 1px solid #eee; display: flex; gap: 8px; flex-wrap: wrap; align-items: center;">

			<a class="btn-like" href="${pageContext.request.contextPath}/index">トップページへ</a>

			<a class="btn-like"
				href="${pageContext.request.contextPath}/snippetList?categoryId=<%=selectedCategoryId%>">
				一覧ページへ </a> <span style="opacity: .7; margin-left: 8px;">カテゴリ：</span> <select
				class="cat-select" id="cat-select"
				style="padding: 8px 10px; border: 1px solid #ccc; border-radius: 8px; min-width: 220px;"
				onchange="if(this.value) location.href=this.value;">
				<%
				for (Category c : categories) {
				%>
				<option
					value="${pageContext.request.contextPath}/codeForm?categoryId=<%=c.getId()%>"
					<%= (c.getId()==selectedCategoryId ? "selected" : "") %>>
					<%=HtmlEscapeUtil.escapeAndNormalize(c.getTitle())%>
				</option>
				<%
				}
				%>
			</select>

		</div>



		<!-- =========================
         グループ1（フォーム）
         ========================= -->
		<div class="group1" data-role="topPane">
			<form id="snippet-form" data-role="snippetForm"
				action="CodeFormRegisterServlet" method="post">

				<!-- 編集状態（更新対象） -->
				<input type="hidden" name="categoryId"
					value="<%=selectedCategoryId%>"> <input type="hidden"
					id="editMode" name="editMode" value="0"> <input
					type="hidden" id="editSnippetId" name="editSnippetId" value="">
				<input type="hidden" id="editGroupId" name="editGroupId" value="">

				<!-- グループ名 -->
				<div class="group-title-area">
					<input type="text" id="edit-group-title" name="groupTitle"
						data-role="groupTitle" placeholder="グループ名を入力" required>
				</div>

				<!-- コード入力エリア -->
				<div class="code-area" id="resizable-code-area"
					data-role="resizableCodeArea">
					<div class="code-columns" id="input-columns"
						data-role="inputColumns">

						<!-- 左：編集 -->
						<div class="code-column" data-role="editColumn">
							<input type="text" id="edit-title" name="title"
								data-role="editTitle" placeholder="タイトル">
							<textarea id="edit-code" name="code" data-role="editCode"></textarea>
						</div>

						<div class="column-resizer" data-role="columnResizer"></div>

						<!-- 右：登録2本目 / 編集時は編集前プレビュー -->
						<div class="code-column right-column" data-role="rightColumn">

							<!-- 通常（登録用の2本目） -->
							<div class="right-normal" data-role="rightNormal">
								<input type="text" id="title2" name="title" placeholder="タイトル">
								<textarea id="code2" name="code"></textarea>
							</div>

							<!-- 編集モード（編集前プレビュー） -->
							<div class="right-preview" data-role="rightPreview">
								<input type="text" id="preview-title" placeholder="編集前タイトル"
									readonly>
								<textarea id="preview-code" placeholder="編集前コード" readonly></textarea>
							</div>

						</div>
					</div>
				</div>

				<!-- コード操作ボタン -->
				<div class="editor-actions code-controls" data-role="columnControls">
					<button type="button" class="btn btn--danger code-btn minus"
						id="btn-minus" data-action="removeColumn">
						<span>―</span> コードを削除
					</button>

					<button type="button" class="btn btn--secondary code-btn plus"
						id="btn-plus" data-action="addColumn">
						<span>＋</span> コードを追加
					</button>
				</div>

				<div class="editor-actions code-controls"
					data-role="normalizeControls">
					<button type="button" class="btn btn--secondary code-btn normalize"
						id="btn-normalize-columns" data-action="normalizeColumns">
						均等幅に揃える</button>
				</div>

				<!-- 登録/キャンセル（編集モードで切替） -->
				<div class="editor-actions submit-area" data-role="submitControls">
					<button type="submit" class="btn btn--primary" id="btn-submit"
						data-action="submit">登録</button>

					<button type="button" class="btn btn--secondary"
						id="btn-cancel-edit" data-action="cancelEdit" hidden="hidden">
						キャンセル</button>
				</div>

			</form>
		</div>

		<!-- =========================
         リサイザー
         ========================= -->
		<div class="vertical-resizer" data-target=".group1"
			data-min-bottom="15" data-role="verticalResizer"></div>

		<!-- =========================
         グループ2（下ブロック）
         ========================= -->
		<div class="group2" data-role="bottomPane">
			<!-- グループ選択と操作ボタン -->
			<div class="picker-container picker-container--row"
				data-role="groupPickerRow">

				<!-- 左側：グループ情報 -->
				<div class="group1-info group1-info--stack"
					data-role="groupPickerInfo">
					<a
						href="${pageContext.request.contextPath}/snippetList?categoryId=<%=selectedCategoryId%>">一覧ページへ</a>
					<label for="group-picker">登録されたグループ:</label> <input type="number"
						id="group-picker" data-role="groupPicker" min="1"
						placeholder="ID入力またはホイールで選択">

					<div id="hint" data-role="groupPickerHint">
						入力が空のとき、ホイールで<br> グループIDを選択できます
					</div>


					<div id="selected-group" data-role="selectedGroup">選択中: -</div>

				</div>

				<!-- 中央：ボタン群（固定） -->
				<div class="group2-buttons" data-role="groupActions">
					<button type="button" class="btn btn--danger btn-delete-group"
						data-action="deleteGroup">選択中グループをゴミ箱へ</button>

					<!-- ★追加：ゴミ箱モード用（グループ全復元） -->
					<button type="button" class="btn btn--secondary"
						data-action="restoreGroupAll" data-role="restoreGroupAllBtn"
						hidden="hidden">選択中グループを復元</button>

					<button type="button" class="btn btn--secondary"
						id="toggle-deleted-btn" data-action="toggleDeleted">
						削除済スニペットを表示</button>
				</div>


			</div>

			<!-- グループ表示 -->
			<div id="group-container" data-role="groupContainer">
				<%
				List<SnippetGroup> allGroups = (List<SnippetGroup>) request.getAttribute("allGroups");
				Map<Integer, List<CodeSnippet>> groupedSnippets = (Map<Integer, List<CodeSnippet>>) request
						.getAttribute("groupedSnippets");

				if (allGroups != null) {
					for (SnippetGroup group : allGroups) {
						List<CodeSnippet> snippets = groupedSnippets != null ? groupedSnippets.get(group.getId()) : null;
				%>
				<div class="snippet-group" data-id="<%=group.getId()%>"
					data-deleted="<%=group.isDeleted()%>" data-role="snippetGroup">
					<div class="group-title" data-role="groupTitle">
						<%=HtmlEscapeUtil.escapeAndNormalize(group.getTitle())%>
						<%
						if (group.isDeleted()) {
						%>
						<span class="deleted">(ゴミ箱)</span>
						<%
						}
						%>
					</div>

					<div data-role="groupNormalizeArea" class="group-tools">
						<button type="button"
							class="btn btn--secondary btn--sm btn-normalize-columns"
							data-action="normalizeGroupColumns">均等化</button>

						<button type="button" class="btn btn--secondary btn--sm"
							data-action="addSnippet" data-group-id="<%=group.getId()%>">追加</button>
					</div>



					<%
					if (snippets != null && !snippets.isEmpty()) {
					%>
					<div class="code-columns" data-role="groupColumns">
						<%
						for (int i = 0; i < snippets.size(); i++) {
							CodeSnippet s = snippets.get(i);
						%>
						<div class="code-column<%=s.isDeleted() ? " deleted" : ""%>"
							data-snippet-id="<%=s.getId()%>"
							data-group-id="<%=group.getId()%>" data-role="snippetColumn">

							<h4 data-role="snippetHeader">
								<span class="drag-handle" title="左右にドラッグして並び替え">≡</span>
								<%=HtmlEscapeUtil.escapeAndNormalize(s.getTitle())%>
								<%
								if (s.isDeleted()) {
								%>
								<span class="deleted">(削除済)</span>
								<%
								}
								%>
							</h4>

							<div class="snippet-actions" data-role="snippetActions">
								<%
								if (!s.isDeleted()) {
								%>
								<div class="snippet-actions" data-role="snippetActions">
									<button type="button"
										class="btn btn--secondary btn--sm btn-edit-snippet"
										data-action="editSnippet">編集</button>

									<button type="button"
										class="btn btn--danger btn--sm btn-delete-snippet"
										data-action="deleteSnippet">削除</button>
								</div>

								<%
								} else {
								%>
								<button type="button"
									class="btn btn--ghost btn--sm btn-restore-snippet"
									data-action="restoreSnippet">復元</button>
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
						<div class="column-resizer" data-role="columnResizer"></div>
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
					<div class="empty-group" data-role="emptyGroup">
						<p>このグループにはスニペットがありません</p>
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

	</div>
</body>
</html>
