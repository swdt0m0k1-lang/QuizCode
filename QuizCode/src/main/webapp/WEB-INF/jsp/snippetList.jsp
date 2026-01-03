<%@ page contentType="text/html; charset=UTF-8"%>
<%@ page import="java.util.List"%>
<%@ page import="java.util.Map"%>
<%@ page import="model.Category"%>
<%@ page import="model.SnippetGroup"%>
<%@ page import="util.HtmlEscapeUtil"%>
<%@ page import="model.CodeSnippet"%>

<%
Boolean searchMode = (Boolean) request.getAttribute("searchMode");
if (searchMode == null)
	searchMode = false;

String q = (String) request.getAttribute("q");
if (q == null)
	q = "";

List<model.SnippetSearchRow> searchResults = (List<model.SnippetSearchRow>) request.getAttribute("searchResults");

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

//★ゴミ箱モード判定（検索結果表示中はOFF扱いにする）
boolean trashMode = (!searchMode && selectedGroup != null && selectedGroup.isDeleted());

%>

<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>コードスニペット一覧</title>

<script defer
	src="${pageContext.request.contextPath}/js/snippet-list.js"></script>


<link rel="stylesheet"
	href="${pageContext.request.contextPath}/css/layout-all.css">
<link rel="stylesheet"
	href="${pageContext.request.contextPath}/css/buttons.css">
<link rel="stylesheet"
	href="${pageContext.request.contextPath}/css/snippet-list.css">

<style>
.group .group-id {
	display: inline-block;
	min-width: 48px; /* 桁が揃う */
	font-size: 14px;
	opacity: .75;
}

.group .group-title {
	flex: 1;
	min-width: 0;
}

.badge {
	display: inline-block;
	padding: 2px 8px;
	border: 1px solid rgba(0, 0, 0, .15);
	border-radius: 999px;
	font-size: 12px;
	opacity: .9;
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
				<input id="searchBox" type="text"
					placeholder="title / code / group などで検索"
					value="<%=HtmlEscapeUtil.escapeAndNormalize(q)%>">

				<button id="btnSearch" class="btn btn--secondary btn--sm"
					type="button">検索</button>
				<button id="btnClear" class="btn btn--secondary btn--sm"
					type="button">クリア</button>
				<span id="searchHit" class="muted" style="margin-left: 8px;"></span>
			</div>

			<div class="row">
				並び: <select id="sortSelect">
					<option value="updatedDesc">更新日（新→古）</option>
					<option value="updatedAsc">更新日（古→新）</option>
					<option value="titleAsc">タイトル順</option>
				</select>
			</div>
		</section>


		<main class="main">

			<aside class="sidebar">
				<div class="sidebar-header">
					<a href="codeForm">登録ページへ</a><br> グループ
				</div>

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
							<span class="group-id">#<%=g.getId()%></span> <span
							class="group-title"><%=HtmlEscapeUtil.escapeAndNormalize(g.getTitle())%></span>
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
								<span class="group-id">#<%=g.getId()%></span> <span
								class="group-title"><%=HtmlEscapeUtil.escapeAndNormalize(g.getTitle())%></span>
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
						<strong>結果一覧</strong>
						<%
						if (searchMode) {
						%>
						<div class="muted" style="margin-top: 4px;">
							検索ワード: <span class="badge"><%=HtmlEscapeUtil.escapeAndNormalize(q)%></span>
						</div>
						<%
						} else {
						%>
						<br> <span class="muted">左からグループを選択</span>
						<%
						}
						%>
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

							<button class="btn btn--primary btn--sm btn-add-snippet"
								type="button" data-action="addSnippet"
								data-group-id="<%=selectedGroupId%>"
								<%=((searchMode || selectedGroup == null || trashMode) ? "disabled" : "")%>>
								コードを追加</button>

						</div>

						<div class="section-sub">
							<%
							String base = request.getContextPath() + "/snippetList";

							String offActive = includeDeleted ? "" : "is-active";
							String onActive = includeDeleted ? "is-active" : "";

							String urlOn;
							String urlOff;

							if (searchMode) {
								// ★検索中は q を維持
								String eq = java.net.URLEncoder.encode(q, "UTF-8");
								urlOn = base + "?q=" + eq + "&includeDeleted=1";
								urlOff = base + "?q=" + eq + "&includeDeleted=0";
							} else {
								urlOff = base + (selectedGroupId.isEmpty() ? "" : ("?groupId=" + selectedGroupId + "&includeDeleted=0"));
								urlOn = base + (selectedGroupId.isEmpty() ? ("?includeDeleted=1")
								: ("?groupId=" + selectedGroupId + "&includeDeleted=1"));
							}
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
							if (searchMode) {
								// ==========================
								// ★サーバー検索結果表示
								// ==========================
								if (searchResults == null || searchResults.isEmpty()) {
							%>
							<div class="card">
								<div class="card-title">検索結果はありません</div>
								<div class="card-meta">
									<span>q: <%=HtmlEscapeUtil.escapeAndNormalize(q)%></span>
								</div>
							</div>
							<%
							} else {
							for (model.SnippetSearchRow r : searchResults) {
								// r は "snippetId / groupId / groupTitle / title / updatedAt / deleted" を持っている想定
								String cardCls = "card" + (r.isDeleted() ? " is-deleted" : "");
							%>
							<div class="<%=cardCls%>" data-snippet-id="<%=r.getSnippetId()%>"
								data-group-id="<%=r.getGroupId()%>"
								data-title="<%=HtmlEscapeUtil.escapeAndNormalize(r.getTitle())%>"
								data-updated="<%=(r.getUpdatedAt() == null ? "" : r.getUpdatedAt())%>"
								data-deleted="<%=r.isDeleted() ? "1" : "0"%>">

								<div class="card-title">
									<%=HtmlEscapeUtil.escapeAndNormalize(r.getTitle())%>
									<span class="muted" style="margin-left: 8px;"> (#<%=r.getGroupId()%>
										<%=HtmlEscapeUtil.escapeAndNormalize(r.getGroupTitle())%>)
									</span>
								</div>

								<div class="card-meta">
									<span>ID:<%=r.getSnippetId()%></span> <span>更新: <span
										class="snippet-updated-at"
										data-snippet-id="<%=r.getSnippetId()%>"> <%=(r.getUpdatedAt() == null ? "-" : r.getUpdatedAt())%>
									</span>
									</span> <span>状態:<%=r.isDeleted() ? "削除済" : "有効"%></span>
								</div>

								<div class="card-actions snippet-actions">
									<button class="btn btn--secondary btn--sm btn-show-snippet"
										type="button" data-snippet-id="<%=r.getSnippetId()%>">表示</button>

									<button class="btn btn--secondary btn--sm btn-edit-snippet"
										type="button" data-snippet-id="<%=r.getSnippetId()%>"
										data-group-id="<%=r.getGroupId()%>">編集</button>

									<%-- 検索結果では基本「削除/復元」はややこしいので、まずは編集と表示だけ推奨 --%>
								</div>

								<div class="snippet-preview"
									data-snippet-id="<%=r.getSnippetId()%>" hidden="hidden">
									<div class="muted">読み込み中...</div>
								</div>

							</div>
							<%
							}
							}
							} else {
							// ==========================
							// ★従来：グループ内表示
							// ==========================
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
							<div class="<%=cardCls%>" data-snippet-id="<%=s.getId()%>"
								data-title="<%=HtmlEscapeUtil.escapeAndNormalize(s.getTitle())%>"
								data-updated="<%=(s.getUpdatedAt() == null ? "" : s.getUpdatedAt())%>"
								data-deleted="<%=s.isDeleted() ? "1" : "0"%>">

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

								<div class="snippet-preview" data-snippet-id="<%=s.getId()%>"
									hidden="hidden">
									<div class="muted">読み込み中...</div>
								</div>

							</div>
							<%
							}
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



</body>
</html>
