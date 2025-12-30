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

String selectedGroupId = (String) request.getAttribute("selectedGroupId");
if (selectedGroupId == null)
	selectedGroupId = "";

SnippetGroup selectedGroup = (SnippetGroup) request.getAttribute("selectedGroup");
List<CodeSnippet> snippets = (List<CodeSnippet>) request.getAttribute("snippets");
Boolean includeDeleted = (Boolean) request.getAttribute("includeDeleted");
if (includeDeleted == null)
	includeDeleted = false;
%>

<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>コードスニペット一覧</title>

<!-- 後で外部CSSに差し替えやすいように、ページ専用のclassで囲う -->
<style>
/* ===============================
   ページ専用フック（最重要）
   後で snippet-list.css に移すときはこのままコピペでOK
=============================== */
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

/* header */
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

/* toolbar */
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

/* main layout */
.snippet-list-page .main {
	flex: 1;
	min-height: 0;
	display: grid;
	grid-template-columns: 260px 1fr;
}

/* sidebar */
.snippet-list-page .sidebar {
	border-right: 1px solid #eee;
	display: flex;
	flex-direction: column;
}

.snippet-list-page .sidebar-header {
	padding: 10px 12px;
	border-bottom: 1px solid #eee;
	font-weight: 700;
}

.snippet-list-page .group-list {
	padding: 8px;
	overflow: auto;
}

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

/* content */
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

/* section */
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

/* cards */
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

/* footer */
.snippet-list-page .footer {
	padding: 6px 12px;
	border-top: 1px solid #eee;
	font-size: 12px;
	opacity: .7;
}

/* ちょい補助 */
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
</style>
</head>

<!-- ★ contextPath を data 属性で埋める -->
<body class="snippet-list-page"
	data-context-path="<%=request.getContextPath()%>">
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
					type="radio"> 隠すモード</label> <label style="margin-left: 12px;">
					<input type="checkbox"> 削除済みも表示
				</label> 並び: <select>
					<option>更新日（新→古）</option>
					<option>更新日（古→新）</option>
					<option>タイトル順</option>
				</select>
			</div>
		</section>

		<main class="main">

			<!-- 左：カテゴリ→グループ -->
			<aside class="sidebar">
				<div class="sidebar-header">グループ</div>

				<div class="group-list">
					<div class="cat-title">カテゴリ</div>

					<%
					if (categories != null) {
					%>
					<%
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
					%>
					<%
					}
					%>
					<%
					}
					%>
				</div>
			</aside>

			<!-- 右：一覧 -->
			<section class="content">
				<div class="content-header">
					<div>
						<strong>結果一覧</strong><br> <span class="muted">左からグループを選択</span>
					</div>
					<div class="content-actions">
						<button class="btn btn--ghost btn--sm" type="button">削除済を全復元</button>
						<button class="btn btn--danger btn--sm" type="button">削除済を全完全削除</button>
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
								<%=(selectedGroup == null ? "disabled" : "")%>>＋
								このグループに追加</button>
						</div>

						<div class="section-sub">
							<%
							String base = request.getContextPath() + "/snippetList";
							String gid = selectedGroupId.isEmpty() ? "" : ("?groupId=" + selectedGroupId);
							String on = selectedGroupId.isEmpty() ? "" : ("?groupId=" + selectedGroupId + "&includeDeleted=1");
							%>

							<a class="link" href="<%=base + gid%>">削除済みを含めない</a>
							&nbsp;|&nbsp; <a class="link" href="<%=base + on%>">削除済みも含める</a>
							<%=includeDeleted ? "（ON）" : "（OFF）"%>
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
							%>

							<%
							for (CodeSnippet s : snippets) {
							%>
							<div class="card">
								<div class="card-title"><%=HtmlEscapeUtil.escapeAndNormalize(s.getTitle())%></div>

								<div class="card-meta">
									<span>ID:<%=s.getId()%></span> <span>更新:<%=(s.getUpdatedAt() == null ? "-" : s.getUpdatedAt())%></span>
									<span>状態:<%=s.isDeleted() ? "削除済" : "有効"%></span>
								</div>

								<div class="card-actions snippet-actions">
									<button class="btn btn--secondary btn--sm" type="button">表示</button>
									<button class="btn btn--secondary btn--sm" type="button">編集</button>

									<%
									if (s.isDeleted()) {
									%>
									<!-- ★復元：snippetId を data 属性で埋める -->
									<button class="btn btn--ghost btn--sm btn-restore-snippet"
										type="button" data-snippet-id="<%=s.getId()%>">復元</button>

									<button class="btn btn--danger btn--sm" type="button">完全削除</button>
									<%
									} else {
									%>
									<%
									if (!s.isDeleted()) {
									%>
									<button class="btn btn--danger btn--sm btn-delete-snippet"
										type="button" data-snippet-id="<%=s.getId()%>">削除</button>

									<%
									}
									%>

									<button class="btn btn--danger btn--sm" type="button">完全削除</button>
									<%
									}
									%>
								</div>
							</div>
							<%
							}
							%>

							<%
							}
							%>
						</div>
					</div>

				</div>
			</section>

		</main>

		<footer class="footer"> 表示件数: - / 最終更新: - </footer>
	</div>

	<!-- ===============================
	     復元（論理削除→復元）
	     POST /SnippetRestoreServlet へ snippetId を送る
	=============================== -->
	<script>
document.addEventListener("click", async (e) => {
  const restoreBtn = e.target.closest(".btn-restore-snippet");
  const deleteBtn  = e.target.closest(".btn-delete-snippet");
  if (!restoreBtn && !deleteBtn) return;

  const btn = restoreBtn || deleteBtn;
  const snippetId = btn.dataset.snippetId;
  if (!snippetId) return;

  // contextPath を安全に組み立て
  let contextPath = document.body.dataset.contextPath || "";
  if (contextPath === "/") contextPath = "";

  // 復元 / 削除 でURL切替
  const url = restoreBtn
    ? (contextPath + "/SnippetRestoreServlet")
    : (contextPath + "/SnippetDeleteServlet");

  btn.disabled = true;

  try {
    const res = await fetch(url, {
      method: "POST",
      headers: { "Content-Type": "application/x-www-form-urlencoded" },
      body: "snippetId=" + encodeURIComponent(snippetId)
    });

    // 失敗時は中身もログへ（TomcatのHTMLが返ってきてもOK）
    if (!res.ok) {
      const text = await res.text().catch(() => "");
      console.error("request failed", { url, status: res.status, text });
      alert(`${restoreBtn ? "復元" : "削除"}失敗: ${res.status}`);
      btn.disabled = false;
      return;
    }

    // 成功：復元(200) / 削除(204) どっちでもOK
    location.reload();

  } catch (err) {
    console.error("Fetch error:", err);
    alert("通信に失敗しました");
    btn.disabled = false;
  }
});
</script>

</body>
</html>
