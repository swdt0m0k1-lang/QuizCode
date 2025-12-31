<%-- ファイル名: /WEB-INF/jsp/snippetList.jsp --%>
<%@ page contentType="text/html; charset=UTF-8"%>
<%@ page import="java.util.List"%>
<%@ page import="java.util.Map"%>
<%@ page import="model.Category"%>
<%@ page import="model.SnippetGroup"%>
<%@ page import="util.HtmlEscapeUtil"%>
<%@ page import="model.CodeSnippet"%>

<%
List<Category> categories = (List<Category>) request.getAttribute("categories");
Map<Integer, List<SnippetGroup>> groupsByCategory = (Map<Integer, List<SnippetGroup>>) request
		.getAttribute("groupsByCategory");

// ★ゴミ箱は “1つ” に集約（deleted=true のグループ一覧）
List<SnippetGroup> deletedGroups = (List<SnippetGroup>) request.getAttribute("deletedGroups");

String selectedGroupId = (String) request.getAttribute("selectedGroupId");
if (selectedGroupId == null)
	selectedGroupId = "";

SnippetGroup selectedGroup = (SnippetGroup) request.getAttribute("selectedGroup");
List<CodeSnippet> snippets = (List<CodeSnippet>) request.getAttribute("snippets");

// ★初期は「削除済も含める」を ON にする
Boolean includeDeleted = (Boolean) request.getAttribute("includeDeleted");
if (includeDeleted == null)
	includeDeleted = true;

// ★ゴミ箱モード判定（グループ自体が deleted=true のとき）
boolean trashMode = (selectedGroup != null && selectedGroup.isDeleted());
%>

<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>コードスニペット一覧</title>

<style>
body.snippet-list-page {
	margin: 0;
	height: 100%;
	font-family: system-ui, sans-serif;
}

.snippet-list-page .page {
	height: 100vh;
	display: flex;
	flex-direction: column;
}

.snippet-list-page .header {
	padding: 10px 16px;
	border-bottom: 1px solid #ddd;
	display: flex;
	justify-content: space-between;
	align-items: center;
}

.snippet-list-page .header h1 {
	margin: 0;
	font-size: 16px;
}

.snippet-list-page .toolbar {
	padding: 10px 16px;
	border-bottom: 1px solid #eee;
	display: grid;
	gap: 8px;
}

.snippet-list-page .toolbar .row {
	display: flex;
	gap: 10px;
	align-items: center;
	flex-wrap: wrap;
}

.snippet-list-page .toolbar input[type="text"] {
	width: 420px;
	padding: 4px 6px;
}

.snippet-list-page .main {
	flex: 1;
	min-height: 0;
	display: grid;
	grid-template-columns: 260px 1fr;
}

.snippet-list-page .sidebar {
	border-right: 1px solid #eee;
	display: flex;
	flex-direction: column;
	min-height: 0;
}

/* --- 左ペイン：上（通常リスト）＋下（固定ゴミ箱） --- */
.snippet-list-page .sidebar-header {
	padding: 10px 12px;
	border-bottom: 1px solid #eee;
	font-weight: 700;
	flex: 0 0 auto;
}

.snippet-list-page .sidebar-body {
	flex: 1;
	min-height: 0;
	display: flex;
	flex-direction: column;
}

.snippet-list-page .group-list {
	padding: 8px;
	overflow: auto;
	flex: 1;
	min-height: 0;
}

.snippet-list-page .trash {
	flex: 0 0 200px;
	border-top: 1px solid #eee;
	padding: 8px;
	background: #fafafa;
	display: flex;
	flex-direction: column;
	min-height: 0;
}

.snippet-list-page .trash-title {
	margin: 6px 6px 6px;
	font-size: 12px;
	opacity: .85;
	font-weight: 800;
	display: flex;
	align-items: center;
	justify-content: space-between;
	gap: 8px;
}

.snippet-list-page .trash-list {
	overflow: auto;
	min-height: 0;
	display: grid;
	gap: 6px;
}

/* --- 共通見た目 --- */
.snippet-list-page .cat-title {
	margin: 10px 6px 6px;
	font-size: 12px;
	opacity: .75;
	font-weight: 700;
}

.snippet-list-page .group {
	padding: 8px 10px;
	border-radius: 8px;
	display: flex;
	justify-content: space-between;
	cursor: pointer;
	text-decoration: none;
	color: inherit;
}

.snippet-list-page .group:hover {
	background: #f4f4f4;
}

.snippet-list-page .group.active {
	background: #eaeaea;
	font-weight: 700;
}

.snippet-list-page .group.is-empty {
	opacity: .5;
	cursor: default;
}

/* ゴミ箱内のアイテムは少し薄く */
.snippet-list-page .trash .group {
	background: #fff;
	border: 1px solid #eee;
}

.snippet-list-page .trash .group:hover {
	background: #f2f2f2;
}

.snippet-list-page .content {
	display: flex;
	flex-direction: column;
	min-height: 0;
}

.snippet-list-page .content-header {
	padding: 10px 12px;
	border-bottom: 1px solid #eee;
	display: flex;
	justify-content: space-between;
	gap: 10px;
	flex-wrap: wrap;
}

.snippet-list-page .content-body {
	padding: 12px;
	overflow: auto;
}

.snippet-list-page .section {
	margin-bottom: 18px;
}

.snippet-list-page .section-title {
	background: #f3f3f3;
	padding: 8px 10px;
	border-radius: 10px;
	font-weight: 700;
	display: flex;
	justify-content: space-between;
	align-items: center;
	gap: 10px;
}

.snippet-list-page .section-sub {
	margin-top: 10px;
	font-size: 12px;
	opacity: .75;
}

.snippet-list-page .cards {
	margin-top: 10px;
	display: grid;
	gap: 10px;
}

.snippet-list-page .card {
	border: 1px solid #ddd;
	border-radius: 12px;
	padding: 10px 12px;
}

.snippet-list-page .card-title {
	font-weight: 700;
	margin-bottom: 6px;
}

.snippet-list-page .card-meta {
	font-size: 12px;
	opacity: .75;
	display: flex;
	gap: 12px;
	flex-wrap: wrap;
}

.snippet-list-page .card-actions {
	margin-top: 8px;
	display: flex;
	gap: 8px;
	flex-wrap: wrap;
}

.snippet-list-page .footer {
	padding: 6px 12px;
	border-top: 1px solid #eee;
	font-size: 12px;
	opacity: .7;
}

.snippet-list-page .muted {
	font-size: 12px;
	opacity: .7;
}

.snippet-list-page .link {
	color: inherit;
	text-decoration: none;
}

.snippet-list-page .link:hover {
	text-decoration: underline;
}

/* =========================
   ★ボタン表示を整える
========================= */
.snippet-list-page .content-actions {
	display: flex;
	align-items: center;
	justify-content: flex-end;
	gap: 8px;
	flex-wrap: wrap;
}

.snippet-list-page .content-actions .mode-badge {
	font-size: 12px;
	opacity: .75;
	padding: 4px 8px;
	border: 1px solid #eee;
	border-radius: 999px;
	background: #fafafa;
}

.snippet-list-page .btn {
	padding: 6px 10px;
	border-radius: 10px;
	border: 1px solid #ddd;
	background: #fff;
	cursor: pointer;
	font-size: 12px;
	line-height: 1.2;
	white-space: nowrap;
}

.snippet-list-page .btn:disabled {
	opacity: .45;
	cursor: not-allowed;
}

.snippet-list-page .btn--ghost {
	background: #fff;
}

.snippet-list-page .btn--secondary {
	background: #f7f7f7;
}

.snippet-list-page .btn--primary {
	background: #111;
	color: #fff;
	border-color: #111;
}

.snippet-list-page .btn--danger {
	background: #fff;
	border-color: #f2b8b5;
}

.snippet-list-page .btn--sm {
	padding: 6px 10px;
	font-size: 12px;
}

.snippet-list-page .btn-group {
	display: flex;
	align-items: center;
	gap: 8px;
	flex-wrap: wrap;
}

.snippet-list-page .btn-sep {
	width: 1px;
	height: 22px;
	background: #eee;
	margin: 0 2px;
}

@media ( max-width : 780px) {
	.snippet-list-page .toolbar input[type="text"] {
		width: 100%;
	}
	.snippet-list-page .content-header {
		flex-direction: column;
		align-items: flex-start;
	}
	.snippet-list-page .content-actions {
		justify-content: flex-start;
	}
}

/* =========================
   codeForm 風：削除済み表示トグル
========================= */
.snippet-list-page .toggle-bar {
	display: inline-flex;
	gap: 8px;
	flex-wrap: wrap;
	align-items: center;
}

.snippet-list-page .toggle-label {
	font-size: 12px;
	opacity: .75;
	margin-right: 4px;
}

.snippet-list-page .toggle-btn {
	display: inline-flex;
	align-items: center;
	justify-content: center;
	padding: 6px 10px;
	border-radius: 10px;
	border: 1px solid #ddd;
	background: #fff;
	cursor: pointer;
	font-size: 12px;
	line-height: 1.2;
	text-decoration: none;
	color: inherit;
	white-space: nowrap;
}

.snippet-list-page .toggle-btn:hover {
	background: #f7f7f7;
}

.snippet-list-page .toggle-btn.is-active {
	background: #111;
	color: #fff;
	border-color: #111;
}

.snippet-list-page .toggle-help {
	font-size: 12px;
	opacity: .7;
}

/* =========================
   削除済スニペットの視覚区別（opacityを使わない）
   - カード背景だけ薄グレー
   - 通常要素は薄く
   - 復元/完全削除ボタンはクリアに
========================= */
.snippet-list-page .card.is-deleted {
	background: #f3f3f3; /* もっと「削除済」感 */
	border-color: #e2e2e2;
}

/* タイトルは取り消し線＋少し薄く */
.snippet-list-page .card.is-deleted .card-title {
	text-decoration: none;
	opacity: .5;
}

/* メタ情報も少し薄く */
.snippet-list-page .card.is-deleted .card-meta {
	opacity: .5;
}

/* 削除済カード内の「通常ボタン（表示/編集など）」は薄グレーに */
.snippet-list-page .card.is-deleted .card-actions .btn--secondary {
	opacity: .45;
	filter: grayscale(1);
}

/* ✅復元・完全削除はクリアに（薄グレーに負けない） */
.snippet-list-page .card.is-deleted .card-actions .btn-restore-snippet,
	.snippet-list-page .card.is-deleted .card-actions .btn-hard-delete-snippet
	{
	opacity: 1;
	filter: none;
}

/* hover も通常どおり */
.snippet-list-page .card.is-deleted .card-actions .btn-restore-snippet:hover,
	.snippet-list-page .card.is-deleted .card-actions .btn-hard-delete-snippet:hover
	{
	background: #f7f7f7;
}

.snippet-list-page .snippet-preview {
	margin-top: 10px;
	padding: 10px;
	border: 1px solid #e6e6e6;
	border-radius: 10px;
	background: #fafafa;
	white-space: pre;
	overflow: auto;
	font-family: ui-monospace, SFMono-Regular, Menlo, Consolas,
		"Liberation Mono", monospace;
	font-size: 12px;
	line-height: 1.4;
}

.snippet-list-page .btn-show-snippet.is-open {
	background: #111;
	color: #fff;
	border-color: #111;
}

.snippet-list-page .snippet-preview {
	margin-top: 10px; /* ボタン列の下に余白 */
	padding: 10px;
	border: 1px solid #e6e6e6;
	border-radius: 10px;
	background: #fafafa;
	width: 100%; /* ✅ 横いっぱい */
	box-sizing: border-box;
	white-space: pre; /* ✅ コードをそのまま */
	overflow: auto; /* ✅ 長い行は横スクロール */
	max-height: 320px; /* ✅ 長文でも暴れない（好みで調整） */
	font-family: ui-monospace, SFMono-Regular, Menlo, Consolas,
		"Liberation Mono", monospace;
	font-size: 12px;
	line-height: 1.4;
}
/* ===== 一覧内インライン編集 ===== */
.snippet-list-page .inline-editor {
	border: 1px solid #eee;
	border-radius: 12px;
	padding: 10px 12px;
	background: #fff;
	margin-bottom: 12px;
}

.snippet-list-page .inline-editor__head {
	display: flex;
	justify-content: space-between;
	align-items: center;
	gap: 10px;
	margin-bottom: 10px;
}

.snippet-list-page .inline-editor__actions {
	display: flex;
	gap: 8px;
	flex-wrap: wrap;
}

.snippet-list-page .inline-editor__grid {
	display: grid;
	grid-template-columns: 1fr 1fr;
	gap: 10px;
	min-height: 0;
}

.snippet-list-page .inline-editor__col input[type="text"] {
	width: 100%;
	padding: 6px 8px;
	border: 1px solid #ddd;
	border-radius: 10px;
	box-sizing: border-box;
	margin-bottom: 8px;
}

.snippet-list-page .inline-editor__col textarea {
	width: 100%;
	height: 260px;
	padding: 8px;
	border: 1px solid #ddd;
	border-radius: 10px;
	box-sizing: border-box;
	font-family: ui-monospace, SFMono-Regular, Menlo, Consolas,
		"Liberation Mono", monospace;
	font-size: 12px;
	line-height: 1.4;
	resize: vertical;
}

@media ( max-width : 780px) {
	.snippet-list-page .inline-editor__grid {
		grid-template-columns: 1fr;
	}
}
</style>
</head>

<body class="snippet-list-page"
	data-context-path="<%=request.getContextPath()%>"
	data-include-deleted="<%=includeDeleted ? "1" : "0"%>"
	data-selected-group-id="<%=HtmlEscapeUtil.escapeAndNormalize(selectedGroupId)%>"
	data-selected-group-title="<%=selectedGroup == null ? "" : HtmlEscapeUtil.escapeAndNormalize(selectedGroup.getTitle())%>">

	<div class="page">

		<header class="header">
			<h1>コードスニペット一覧（管理）</h1>
			<div class="header-actions">
				<a class="link" href="#">入力画面</a> | <a class="link" href="#">ログアウト</a>
			</div>
		</header>

		<section class="toolbar">
			<div class="row">
				🔍 <input type="text" placeholder="title / code / group などで検索">
				<button class="btn btn--secondary btn--sm" type="button">検索</button>
				<button class="btn btn--secondary btn--sm" type="button">クリア</button>
			</div>

			<div class="row">
				表示: <label><input type="radio" checked> 通常</label> <label><input
					type="radio"> 隠すモード</label> <label style="margin-left: 12px;"><input
					type="checkbox"> 削除済みも表示</label> 並び: <select>
					<option>更新日（新→古）</option>
					<option>更新日（古→新）</option>
					<option>タイトル順</option>
				</select>
			</div>
		</section>

		<main class="main">

			<aside class="sidebar">
				<div class="sidebar-header">グループ</div>

				<div class="sidebar-body">

					<div class="group-list">
						<div class="cat-title">カテゴリ</div>

						<%
						if (categories != null) {
							for (Category c : categories) {
						%>
						<div class="cat-title"><%=HtmlEscapeUtil.escapeAndNormalize(c.getTitle())%></div>

						<%
						List<SnippetGroup> gs = (groupsByCategory == null) ? null : groupsByCategory.get(c.getId());
						if (gs != null && !gs.isEmpty()) {
							for (SnippetGroup g : gs) {
								String active = String.valueOf(g.getId()).equals(selectedGroupId) ? "active" : "";
						%>
						<a class="group <%=active%>"
							href="<%=request.getContextPath()%>/snippetList?groupId=<%=g.getId()%>">
							<span><%=HtmlEscapeUtil.escapeAndNormalize(g.getTitle())%></span>
							<span>(-)</span>
						</a>
						<%
						}
						} else {
						%>
						<div class="group is-empty">
							<span>（グループなし）</span><span></span>
						</div>
						<%
						}
						} // for category
						} // if categories
						%>
					</div>

					<div class="trash">
						<div class="trash-title">
							<span>🗑 ゴミ箱（削除済みグループ）</span> <span class="muted"><%=(deletedGroups == null ? 0 : deletedGroups.size())%></span>
						</div>

						<div class="trash-list">
							<%
							if (deletedGroups != null && !deletedGroups.isEmpty()) {
								for (SnippetGroup g : deletedGroups) {
									String active = String.valueOf(g.getId()).equals(selectedGroupId) ? "active" : "";
							%>
							<a class="group <%=active%>"
								href="<%=request.getContextPath()%>/snippetList?groupId=<%=g.getId()%>">
								<span><%=HtmlEscapeUtil.escapeAndNormalize(g.getTitle())%></span>
								<span>(T)</span>
							</a>
							<%
							}
							} else {
							%>
							<div class="group is-empty">
								<span>（ゴミ箱は空です）</span><span></span>
							</div>
							<%
							}
							%>
						</div>
					</div>

				</div>
			</aside>

			<section class="content">
				<div class="content-header">
					<!-- ===== 編集パネル（初期は非表示） ===== -->
					<section id="inline-editor" class="inline-editor" hidden="hidden">
						<div class="inline-editor__head">
							<strong>編集</strong>
							<div class="inline-editor__actions">
								<button type="button" class="btn btn--secondary btn--sm"
									id="btn-inline-cancel">キャンセル</button>
								<button type="button" class="btn btn--primary btn--sm"
									id="btn-inline-save">更新保存</button>
							</div>
						</div>

						<!-- 更新対象 -->
						<input type="hidden" id="inline-snippet-id" value=""> <input
							type="hidden" id="inline-group-id" value=""> <input
							type="hidden" id="inline-group-title" value="">


						<div class="inline-editor__grid">
							<!-- 左：編集 -->
							<div class="inline-editor__col">
								<div class="muted" style="margin-bottom: 6px;">編集（左）</div>
								<input type="text" id="inline-title" placeholder="タイトル">
								<textarea id="inline-code" placeholder="コード"></textarea>
							</div>

							<!-- 右：元コード（readonly） -->
							<div class="inline-editor__col">
								<div class="muted" style="margin-bottom: 6px;">元のコード（右）</div>
								<input type="text" id="inline-orig-title" readonly>
								<textarea id="inline-orig-code" readonly></textarea>
							</div>
						</div>
					</section>

					<div>
						<strong>結果一覧</strong><br> <span class="muted">左からグループを選択</span>
					</div>

					<div class="content-actions">
						<%
						if (trashMode) {
						%>
						<span class="mode-badge">🗑 ゴミ箱モード</span>
						<div class="btn-group">
							<button class="btn btn--ghost btn--sm btn-restore-all"
								type="button" data-group-id="<%=selectedGroupId%>"
								<%=((selectedGroup == null) ? "disabled" : "")%>>
								グループをもとに戻す</button>

							<span class="btn-sep" aria-hidden="true"></span>

							<button class="btn btn--danger btn--sm btn-hard-delete-all"
								type="button" data-group-id="<%=selectedGroupId%>"
								<%=((selectedGroup == null) ? "disabled" : "")%>>
								削除済を全完全削除</button>
						</div>
						<%
						} else {
						%>
						<div class="btn-group">
							<button class="btn btn--danger btn--sm btn-delete-group"
								type="button" <%=((selectedGroup == null) ? "disabled" : "")%>
								data-group-id="<%=selectedGroupId%>">ゴミ箱へ移動</button>
						</div>
						<%
						}
						%>
					</div>
				</div>

				<div class="content-body">
					<div class="section">
						<div class="section-title">
							<span> ▼ <%
							if (selectedGroup != null) {
							%> <%=HtmlEscapeUtil.escapeAndNormalize(selectedGroup.getTitle())%>
								(<%=(snippets == null ? 0 : snippets.size())%>) <%
 } else {
 %> グループ未選択 <%
 }
 %>
							</span>

							<button class="btn btn--primary btn--sm" type="button"
								<%=((selectedGroup == null || trashMode) ? "disabled" : "")%>>
								＋ このグループに追加</button>
						</div>

						<div class="section-sub">
							<%
							String base = request.getContextPath() + "/snippetList";

							String urlOff = base + (selectedGroupId.isEmpty() ? "" : ("?groupId=" + selectedGroupId + "&includeDeleted=0"));

							String urlOn = base
									+ (selectedGroupId.isEmpty() ? ("?includeDeleted=1") : ("?groupId=" + selectedGroupId + "&includeDeleted=1"));

							String offActive = includeDeleted ? "" : "is-active";
							String onActive = includeDeleted ? "is-active" : "";
							%>

							<div class="toggle-bar">
								<span class="toggle-label">表示:</span> <a
									class="toggle-btn <%=onActive%>" href="<%=urlOn%>">削除済みも含める</a>
								<a class="toggle-btn <%=offActive%>" href="<%=urlOff%>">削除済みを隠す</a>

								<span class="toggle-help"><%=includeDeleted ? "（ON）" : "（OFF）"%></span>
								<%
								if (trashMode) {
								%>
								<span class="toggle-help">※ゴミ箱モード</span>
								<%
								}
								%>
							</div>
						</div>

						<div class="cards">
							<%
							if (selectedGroup == null) {
							%>
							<div class="card">
								<div class="card-title">左からグループを選択してください</div>
								<div class="card-meta">
									<span>選択すると右側にスニペットが表示されます</span>
								</div>
							</div>
							<%
							} else if (snippets == null || snippets.isEmpty()) {
							%>
							<div class="card">
								<div class="card-title">このグループにはスニペットがありません</div>
								<div class="card-meta">
									<span>状態: 空</span>
								</div>
							</div>
							<%
							} else {
							for (CodeSnippet s : snippets) {
								String cardCls = "card" + (s.isDeleted() ? " is-deleted" : "");
							%>
							<div class="<%=cardCls%>">
								<div class="card-title"><%=HtmlEscapeUtil.escapeAndNormalize(s.getTitle())%></div>

								<div class="card-meta">
									<span>ID:<%=s.getId()%></span> <span>更新: <span
										class="snippet-updated-at" data-snippet-id="<%=s.getId()%>">
											<%=(s.getUpdatedAt() == null ? "-" : s.getUpdatedAt())%>
									</span>
									</span> <span>状態:<%=s.isDeleted() ? "削除済" : "有効"%></span>
								</div>

								<div class="card-actions snippet-actions">
									<button class="btn btn--secondary btn--sm btn-show-snippet"
										type="button" data-snippet-id="<%=s.getId()%>">表示</button>

									<button class="btn btn--secondary btn--sm btn-edit-snippet"
										type="button" data-snippet-id="<%=s.getId()%>"
										<%=(trashMode ? "disabled" : "")%>>編集</button>

									<%
									if (trashMode) {
										// ゴミ箱内：個別は「完全削除」だけ
										if (s.isDeleted()) {
									%>
									<button class="btn btn--danger btn--sm btn-hard-delete-snippet"
										type="button" data-snippet-id="<%=s.getId()%>">個別完全削除</button>
									<%
									} else {
									%>
									<div class="muted">※このスニペットは削除済みではありません</div>
									<%
									}
									} else {
									// 通常：従来どおり
									if (s.isDeleted()) {
									%>
									<button class="btn btn--ghost btn--sm btn-restore-snippet"
										type="button" data-snippet-id="<%=s.getId()%>">復元</button>

									<button class="btn btn--danger btn--sm btn-hard-delete-snippet"
										type="button" data-snippet-id="<%=s.getId()%>">完全削除</button>
									<%
									} else {
									%>
									<button class="btn btn--danger btn--sm btn-delete-snippet"
										type="button" data-snippet-id="<%=s.getId()%>">削除</button>
									<%
									}
									}
									%>
								</div>

								<!-- ✅ 表示用の展開エリア：ボタン列の“下”に置く -->
								<div class="snippet-preview" data-snippet-id="<%=s.getId()%>"
									hidden="hidden">
									<div class="muted">読み込み中...</div>
								</div>

							</div>
							<%
							}
							}
							%>
						</div>

					</div>
				</div>
			</section>

		</main>

		<footer class="footer"> 表示件数: - / 最終更新: - </footer>
	</div>

	<script>
// ==================================================
// 0) 小物
// ==================================================
function getCtxPath() {
  let p = document.body.dataset.contextPath || "";
  if (p === "/") p = "";
  return p;
}
function sleep(ms) {
  return new Promise((r) => setTimeout(r, ms));
}
function pad2(n){ return String(n).padStart(2, "0"); }
function nowStamp() {
  const d = new Date();
  return (
    d.getFullYear() + "-" +
    pad2(d.getMonth() + 1) + "-" +
    pad2(d.getDate()) + " " +
    pad2(d.getHours()) + ":" +
    pad2(d.getMinutes()) + ":" +
    pad2(d.getSeconds())
  );
}
function extractUpdatedAt(latest) {
  if (!latest) return null;
  const cand =
    latest.updatedAt ??
    latest.updated_at ??
    latest.UPDATED_AT ??
    latest.updated ??
    latest.updatedTime ??
    latest.updated_time ??
    null;

  if (!cand) return null;
  return String(cand);
}
function findCardBySnippetId(id) {
  return document
    .querySelector('.btn-edit-snippet[data-snippet-id="' + id + '"]')
    ?.closest(".card");
}
function updateCardUI(id, title, code, updatedAt) {
  const card = findCardBySnippetId(id);
  if (!card) return;

  const titleEl = card.querySelector(".card-title");
  if (titleEl) titleEl.textContent = title || "(無題)";

  const updatedEl = document.querySelector(
    '.snippet-updated-at[data-snippet-id="' + id + '"]'
  );
  if (updatedEl) updatedEl.textContent = updatedAt || "-";

  const preview = card.querySelector('.snippet-preview[data-snippet-id="' + id + '"]');
  if (preview && !preview.hidden) {
    preview.textContent = code || "";
    preview.dataset.loaded = "1";
  }
}

// ==================================================
// 1) クリックイベント（削除/復元/完全削除/グループ操作/表示/編集起動）
// ==================================================
document.addEventListener("click", async (e) => {
  const contextPath = getCtxPath();

  // 1) スニペット個別（復元 / 論理削除 / 完全削除）
  const restoreSnippetBtn = e.target.closest(".btn-restore-snippet");
  const deleteSnippetBtn  = e.target.closest(".btn-delete-snippet");
  const hardSnippetBtn    = e.target.closest(".btn-hard-delete-snippet");

  if (restoreSnippetBtn || deleteSnippetBtn || hardSnippetBtn) {
    const btn = restoreSnippetBtn || deleteSnippetBtn || hardSnippetBtn;
    const snippetId = btn.dataset.snippetId;
    if (!snippetId) return;

    btn.disabled = true;

    try {
      // A) 完全削除
      if (hardSnippetBtn) {
        if (!confirm("このスニペットを完全削除しますか？（元に戻せません）")) {
          btn.disabled = false;
          return;
        }
        const res = await fetch(contextPath + "/SnippetHardDeleteServlet", {
          method: "POST",
          headers: { "Content-Type": "application/x-www-form-urlencoded" },
          body: "snippetId=" + encodeURIComponent(snippetId)
        });
        if (!res.ok) {
          alert(`完全削除失敗: ${res.status}`);
          btn.disabled = false;
          return;
        }
        location.reload();
        return;
      }

      // B) 復元
      if (restoreSnippetBtn) {
        const res = await fetch(contextPath + "/SnippetRestoreServlet", {
          method: "POST",
          headers: { "Content-Type": "application/x-www-form-urlencoded" },
          body: "snippetId=" + encodeURIComponent(snippetId)
        });
        if (!res.ok) {
          alert(`復元失敗: ${res.status}`);
          btn.disabled = false;
          return;
        }
        location.reload();
        return;
      }

      // C) 論理削除（2段階）
      if (deleteSnippetBtn) {
        const res = await fetch(contextPath + "/SnippetDeleteServlet", {
          method: "POST",
          headers: { "Content-Type": "application/x-www-form-urlencoded" },
          body: "snippetId=" + encodeURIComponent(snippetId)
        });

        if (!res.ok) {
          alert(`削除失敗: ${res.status}`);
          btn.disabled = false;
          return;
        }

        let data = null;
        try { data = await res.json(); }
        catch { location.reload(); return; }

        if (data && data.needsConfirm) {
          const ok = confirm(
            "このグループ内の有効スニペットが0件になります。\n" +
            "グループをゴミ箱へ移動しますか？"
          );
          if (!ok) { btn.disabled = false; return; }

          const res2 = await fetch(contextPath + "/SnippetDeleteServlet", {
            method: "POST",
            headers: { "Content-Type": "application/x-www-form-urlencoded" },
            body:
              "snippetId=" + encodeURIComponent(snippetId) +
              "&confirmLast=1&moveGroup=1"
          });

          if (!res2.ok) {
            alert("削除確定に失敗しました: " + res2.status);
            btn.disabled = false;
            return;
          }
          location.reload();
          return;
        }

        location.reload();
        return;
      }

    } catch (err) {
      console.error(err);
      alert("通信に失敗しました");
      btn.disabled = false;
      return;
    }
  }

  // 2) グループ：もとに戻す / 全完全削除
  const restoreAllBtn = e.target.closest(".btn-restore-all");
  const hardDeleteAllBtn = e.target.closest(".btn-hard-delete-all");
  if (restoreAllBtn || hardDeleteAllBtn) {
    const btn = restoreAllBtn || hardDeleteAllBtn;
    const groupId = btn.dataset.groupId;
    if (!groupId) return;

    const url = restoreAllBtn
      ? (contextPath + "/SnippetRestoreAllServlet")
      : (contextPath + "/SnippetHardDeleteAllServlet");

    if (hardDeleteAllBtn) {
      if (!confirm("このグループの削除済スニペットを全て完全削除しますか？（元に戻せません）")) return;
    }

    btn.disabled = true;

    try {
      const res = await fetch(url, {
        method: "POST",
        headers: { "Content-Type": "application/x-www-form-urlencoded" },
        body: "groupId=" + encodeURIComponent(groupId)
      });
      if (!res.ok) {
        alert(`一括処理失敗: ${res.status}`);
        btn.disabled = false;
        return;
      }
      location.reload();
      return;
    } catch (err) {
      console.error(err);
      alert("通信に失敗しました");
      btn.disabled = false;
      return;
    }
  }

  // 3) グループ：ゴミ箱へ移動
  const groupTrashMoveBtn = e.target.closest(".btn-delete-group");
  if (groupTrashMoveBtn) {
    const groupId = groupTrashMoveBtn.dataset.groupId;
    if (!groupId) return;
    if (!confirm(`グループID ${groupId} をゴミ箱へ移動しますか？`)) return;

    groupTrashMoveBtn.disabled = true;
    try {
      const res = await fetch(contextPath + "/SnippetGroupDeleteServlet", {
        method: "POST",
        headers: { "Content-Type": "application/x-www-form-urlencoded" },
        body: "groupId=" + encodeURIComponent(groupId)
      });
      if (!res.ok) {
        alert(`ゴミ箱移動に失敗: ${res.status}`);
        groupTrashMoveBtn.disabled = false;
        return;
      }
      location.reload();
      return;
    } catch (err) {
      console.error(err);
      alert("通信に失敗しました");
      groupTrashMoveBtn.disabled = false;
      return;
    }
  }

  // 4) 編集起動 / 表示
  const showBtn = e.target.closest(".btn-show-snippet");
  const editBtn = e.target.closest(".btn-edit-snippet");

  // A) 編集起動
  if (editBtn) {
    const snippetId = editBtn.dataset.snippetId;
    if (!snippetId) return;

    const panel   = document.getElementById("inline-editor");
    const hidId   = document.getElementById("inline-snippet-id");
    const hidGid  = document.getElementById("inline-group-id");
    const hidGttl = document.getElementById("inline-group-title");

    const t  = document.getElementById("inline-title");
    const c  = document.getElementById("inline-code");
    const ot = document.getElementById("inline-orig-title");
    const oc = document.getElementById("inline-orig-code");
    if (!panel || !hidId || !t || !c || !ot || !oc) return;

    if (hidGid)  hidGid.value  = document.body.dataset.selectedGroupId || "";
    if (hidGttl) hidGttl.value = document.body.dataset.selectedGroupTitle || "";

    panel.hidden = false;
    panel.scrollIntoView({ behavior: "smooth", block: "start" });

    try {
      const res = await fetch(
        contextPath + "/snippetView?snippetId=" + encodeURIComponent(snippetId) + "&includeDeleted=1",
        { cache: "no-store" }
      );
      if (!res.ok) { alert("読み込み失敗: " + res.status); return; }

      const data = await res.json();
      hidId.value = String(data.id || snippetId);

      ot.value = data.title || "";
      oc.value = data.code || "";
      t.value  = data.title || "";
      c.value  = data.code || "";
      t.focus();
    } catch (err) {
      console.error(err);
      alert("通信に失敗しました");
    }
    return;
  }

  // B) 表示
  if (showBtn) {
    const snippetId = showBtn.dataset.snippetId;
    if (!snippetId) return;

    const card = showBtn.closest(".card");
    const box = card?.querySelector('.snippet-preview[data-snippet-id="' + snippetId + '"]');
    if (!box) return;

    if (!box.hidden) {
      box.hidden = true;
      showBtn.classList.remove("is-open");
      showBtn.textContent = "表示";
      return;
    }

    box.hidden = false;
    showBtn.classList.add("is-open");
    showBtn.textContent = "閉じる";

    if (box.dataset.loaded === "1") return;

    const includeDeleted = (document.body.dataset.includeDeleted === "1") ? "1" : "0";

    try {
      const res = await fetch(
        contextPath + "/snippetView?snippetId=" + encodeURIComponent(snippetId)
        + "&includeDeleted=" + includeDeleted,
        { cache: "no-store" }
      );
      if (!res.ok) { box.textContent = "表示に失敗しました: " + res.status; return; }
      const data = await res.json();
      box.textContent = data.code || "";
      box.dataset.loaded = "1";
    } catch (err) {
      console.error(err);
      box.textContent = "通信に失敗しました";
    }
    return;
  }
});

// ==================================================
// 5) インライン編集：保存/キャンセル
// ==================================================
(() => {
  const panel = document.getElementById("inline-editor");
  if (!panel) return;

  const ctx = getCtxPath();

  const btnSave   = document.getElementById("btn-inline-save");
  const btnCancel = document.getElementById("btn-inline-cancel");

  const hidId   = document.getElementById("inline-snippet-id");
  const hidGid  = document.getElementById("inline-group-id");
  const hidGttl = document.getElementById("inline-group-title");

  const t  = document.getElementById("inline-title");
  const c  = document.getElementById("inline-code");
  const ot = document.getElementById("inline-orig-title");
  const oc = document.getElementById("inline-orig-code");

  if (!btnSave || !btnCancel || !hidId || !t || !c || !ot || !oc) return;

  function closePanel(clear = true) {
    panel.hidden = true;
    if (clear) {
      hidId.value = "";
      if (hidGid)  hidGid.value = "";
      if (hidGttl) hidGttl.value = "";
      t.value = "";
      c.value = "";
      ot.value = "";
      oc.value = "";
    }
  }

  btnCancel.addEventListener("click", () => closePanel(true));

  btnSave.addEventListener("click", async () => {
    const id = (hidId.value || "").trim();
    if (!id) { alert("編集対象がありません"); return; }

    const gid    = (hidGid?.value || "").trim();
    const gtitle = (hidGttl?.value || "").trim();

    btnSave.disabled = true;

    try {
      // ① まずUIを“仮で”更新（気持ちよさ優先）
      updateCardUI(id, t.value || "(無題)", c.value || "", nowStamp());

      // ② 更新（redirectでもOK）
      const res = await fetch(ctx + "/SnippetUpdateServlet", {
        method: "POST",
        headers: {
          "Content-Type": "application/x-www-form-urlencoded",
          "X-Requested-With": "XMLHttpRequest"
        },
        body:
          "editSnippetId=" + encodeURIComponent(id) +
          "&editGroupId=" + encodeURIComponent(gid) +
          "&groupTitle=" + encodeURIComponent(gtitle) +
          "&title=" + encodeURIComponent(t.value || "") +
          "&code=" + encodeURIComponent(c.value || "")
      });

      if (!res.ok) {
        const text = await res.text().catch(() => "");
        console.error("update failed", res.status, text);
        alert("更新失敗: " + res.status);
        return;
      }

      // ③ DBの値を取りに行く（updatedAt が返る前提）
      await sleep(200);

      const url = ctx + "/snippetView?snippetId=" + encodeURIComponent(id) + "&includeDeleted=1";
      let latest = null;

      try {
        const r2 = await fetch(url, { cache: "no-store" });
        if (r2.ok) latest = await r2.json();
      } catch (err) {
        console.warn("latest fetch failed", err);
      }

      // ④ 確定反映（取れたらDBで確定、取れなければ仮のまま）
      if (latest) {
        const updatedAt = extractUpdatedAt(latest) || nowStamp();
        updateCardUI(id, latest.title, latest.code, updatedAt);
        ot.value = latest.title || "";
        oc.value = latest.code || "";
      } else {
        // フォールバック：入力値で右側だけは揃える
        ot.value = t.value || "";
        oc.value = c.value || "";
      }

      // ⑤ 成功したら閉じる（ここが気持ちいい）
      closePanel(true);

    } catch (err) {
      console.error(err);
      alert("通信に失敗しました");
    } finally {
      btnSave.disabled = false;
    }
  });
})();
</script>

</body>
</html>
