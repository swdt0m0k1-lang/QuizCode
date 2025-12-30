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
%>
<%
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

<style>
html, body {
	margin: 0;
	height: 100%;
	font-family: system-ui, sans-serif;
}

.page {
	height: 100vh;
	display: flex;
	flex-direction: column;
}

.header {
	padding: 10px 16px;
	border-bottom: 1px solid #ddd;
	display: flex;
	justify-content: space-between;
	align-items: center;
}

.header h1 {
	margin: 0;
	font-size: 16px;
}

.toolbar {
	padding: 10px 16px;
	border-bottom: 1px solid #eee;
	display: grid;
	gap: 8px;
}

.toolbar .row {
	display: flex;
	gap: 10px;
	align-items: center;
	flex-wrap: wrap;
}

.toolbar input[type="text"] {
	width: 420px;
	padding: 4px 6px;
}

.main {
	flex: 1;
	min-height: 0;
	display: grid;
	grid-template-columns: 260px 1fr;
}

.sidebar {
	border-right: 1px solid #eee;
	display: flex;
	flex-direction: column;
}

.sidebar-header {
	padding: 10px 12px;
	border-bottom: 1px solid #eee;
	font-weight: 700;
}

.group-list {
	padding: 8px;
	overflow: auto;
}

.cat-title {
	margin: 10px 6px 6px;
	font-size: 12px;
	opacity: .75;
	font-weight: 700;
}

.group {
	padding: 8px 10px;
	border-radius: 8px;
	display: flex;
	justify-content: space-between;
	cursor: pointer;
}

.group:hover {
	background: #f4f4f4;
}

.group.active {
	background: #eaeaea;
	font-weight: 700;
}

.content {
	display: flex;
	flex-direction: column;
	min-height: 0;
}

.content-header {
	padding: 10px 12px;
	border-bottom: 1px solid #eee;
	display: flex;
	justify-content: space-between;
}

.content-body {
	padding: 12px;
	overflow: auto;
}

.section {
	margin-bottom: 18px;
}

.section-title {
	background: #f3f3f3;
	padding: 8px 10px;
	border-radius: 10px;
	font-weight: 700;
	display: flex;
	justify-content: space-between;
	align-items: center;
}

.cards {
	margin-top: 10px;
	display: grid;
	gap: 10px;
}

.card {
	border: 1px solid #ddd;
	border-radius: 12px;
	padding: 10px 12px;
}

.card-title {
	font-weight: 700;
	margin-bottom: 6px;
}

.card-meta {
	font-size: 12px;
	opacity: .75;
	display: flex;
	gap: 12px;
}

.card-actions {
	margin-top: 8px;
	display: flex;
	gap: 8px;
}

.card-actions button {
	font-size: 12px;
}

.footer {
	padding: 6px 12px;
	border-top: 1px solid #eee;
	font-size: 12px;
	opacity: .7;
}
</style>
</head>

<body>
	<div class="page">

		<header class="header">
			<h1>コードスニペット一覧（管理）</h1>
			<div>
				<a href="#">入力画面</a> | <a href="#">ログアウト</a>
			</div>
		</header>

		<section class="toolbar">
			<div class="row">
				🔍 <input type="text" placeholder="title / code / group などで検索">
				<button>検索</button>
				<button>クリア</button>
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
					<!-- ここは後で「全件」リンクにします（今回は表示だけ） -->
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
					<!-- クリックで groupId を渡す（Step2で右側が動く） -->
					<a class="group <%=active%>"
						style="text-decoration: none; color: inherit;"
						href="<%=request.getContextPath()%>/snippetList?groupId=<%=g.getId()%>">
						<span><%=HtmlEscapeUtil.escapeAndNormalize(g.getTitle())%></span>
						<span>(-)</span>
					</a>
					<%
					}
					} else {
					%>
					<div class="group" style="opacity: .5; cursor: default;">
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

			<!-- 右：今はプレースホルダ（Step2で groupId のスニペット表示にする） -->
			<section class="content">
				<div class="content-header">
					<div>
						<strong>結果一覧</strong><br> <span
							style="font-size: 12px; opacity: .7;">左からグループを選択（Step2で実データ表示）</span>
					</div>
					<div>
						<button>削除済を全復元</button>
						<button>削除済を全完全削除</button>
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
 %>
								グループ未選択 <%
 }
 %>
							</span>

							<button <%=(selectedGroup == null ? "disabled" : "")%>>＋
								このグループに追加</button>
						</div>

						<div style="margin-top: 10px; font-size: 12px; opacity: .75;">
							<%
							String base = request.getContextPath() + "/snippetList";
							String gid = selectedGroupId.isEmpty() ? "" : ("?groupId=" + selectedGroupId);
							String on = selectedGroupId.isEmpty() ? "" : ("?groupId=" + selectedGroupId + "&includeDeleted=1");
							%>

							<a style="color: inherit;" href="<%=base + gid%>">削除済みを含めない</a>
							&nbsp;|&nbsp; <a style="color: inherit;" href="<%=base + on%>">削除済みも含める</a>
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

								<div class="card-actions">
									<button>表示</button>
									<button>編集</button>

									<%
									if (s.isDeleted()) {
									%>
									<button>復元</button>
									<button>完全削除</button>
									<%
									} else {
									%>
									<button>削除</button>
									<button>完全削除</button>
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
</body>
</html>
