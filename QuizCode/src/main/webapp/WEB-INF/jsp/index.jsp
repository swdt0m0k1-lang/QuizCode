<%@ page contentType="text/html; charset=UTF-8"%>
<%@ page import="jakarta.servlet.http.HttpSession"%>
<%@ page import="java.util.List"%>
<%@ page import="java.util.Map"%>

<%@ page import="model.Category"%>
<%@ page import="util.HtmlEscapeUtil"%>

<%
List<Category> categories = (List<Category>) request.getAttribute("categories");
if (categories == null)
	categories = java.util.Collections.emptyList();

Boolean includeDeleted = (Boolean) request.getAttribute("includeDeleted");
if (includeDeleted == null)
	includeDeleted = false;

// flash
HttpSession sess = request.getSession(false);
String flash = null;
if (sess != null) {
	flash = (String) sess.getAttribute("flash");
	if (flash != null)
		sess.removeAttribute("flash");
}
%>

<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>インデックス</title>

<script defer
	src="${pageContext.request.contextPath}/js/index.js?v=20260104_2"></script>

<link rel="stylesheet"
	href="${pageContext.request.contextPath}/css/layout-all.css">
<link rel="stylesheet"
	href="${pageContext.request.contextPath}/css/buttons.css">

<style>
.wrap {
	padding: 16px;
	max-width: 900px;
	margin: 0 auto;
}

.top-links {
	display: flex;
	gap: 10px;
	flex-wrap: wrap;
	margin-bottom: 16px;
}

.btn-like {
	display: inline-block;
	padding: 8px 12px;
	border: 1px solid #ccc;
	border-radius: 8px;
	text-decoration: none;
}

.section {
	border: 1px solid #eee;
	border-radius: 10px;
	padding: 12px;
	margin-bottom: 12px;
}

.section-title {
	font-size: 14px;
	font-weight: 700;
	margin-bottom: 10px;
}

.cat-grid {
	display: grid;
	gap: 8px;
}

.cat-row {
	display: flex;
	gap: 10px;
	align-items: center;
	justify-content: space-between;
	padding: 10px;
	border: 1px solid #eee;
	border-radius: 10px;
}

.cat-left {
	display: flex;
	gap: 10px;
	align-items: center;
	flex: 1;
	min-width: 0;
}

.cat-title {
	font-weight: 600;
	white-space: nowrap;
	overflow: hidden;
	text-overflow: ellipsis;
}

.cat-actions {
	display: flex;
	gap: 8px;
	flex-wrap: wrap;
	align-items: center;
}

.input {
	padding: 8px 10px;
	border: 1px solid #ccc;
	border-radius: 8px;
	min-width: 220px;
}

.mini {
	padding: 6px 10px;
	border: 1px solid #ccc;
	border-radius: 8px;
	background: transparent;
	cursor: pointer;
}

[hidden] {
	display: none !important;
}
</style>
</head>

<body>
	<div class="wrap">

		<!-- 上：リンク -->
		<div class="top-links">
			<a class="btn-like"
				href="${pageContext.request.contextPath}/snippetList">一覧ページへ</a> <a
				class="btn-like" href="${pageContext.request.contextPath}/codeForm">未分類で登録</a>
		</div>

		<!-- 削除済み表示トグル -->
		<div style="margin-bottom: 10px;">
			<%
			if (!includeDeleted) {
			%>
			<a class="btn-like"
				href="${pageContext.request.contextPath}/index?showDeleted=1">削除済みも表示</a>
			<%
			} else {
			%>
			<a class="btn-like" href="${pageContext.request.contextPath}/index">削除済みを隠す</a>
			<%
			}
			%>
		</div>

		<!-- カテゴリ作成 -->
		<div class="section">
			<div class="section-title">カテゴリ作成</div>

			<%
			if (flash != null) {
			%>
			<div
				style="margin-bottom: 8px; padding: 8px 10px; border: 1px solid #ddd; border-radius: 8px; font-size: 13px; opacity: 0.9;">
				<%=HtmlEscapeUtil.escapeAndNormalize(flash)%>
			</div>
			<%
			}
			%>

			<form method="post"
				action="${pageContext.request.contextPath}/CategoryCreateServlet"
				style="display: flex; gap: 8px; flex-wrap: wrap;">
				<input class="input" type="text" name="title" placeholder="カテゴリ名"
					maxlength="50" required>
				<button class="mini" type="submit">作成</button>
			</form>
		</div>

		<!-- カテゴリ一覧 -->
		<div class="section">
			<div class="section-title">カテゴリから登録</div>

			<div class="cat-grid">
				<%
				Map<Integer, Integer> groupCountMap = (Map<Integer, Integer>) request.getAttribute("groupCountMap");
				%>
				<%
				for (Category c : categories) {
					boolean isUncategorized = (c.getId() == 1);
					boolean isDeleted = c.isDeleted();
					String safeTitle = HtmlEscapeUtil.escapeAndNormalize(c.getTitle());
					int groupCount = (groupCountMap != null) ? groupCountMap.getOrDefault(c.getId(), 0) : 0;
				%>

				<div class="cat-row" data-cat-row
					style="<%=isDeleted ? "opacity:0.55;" : ""%>">

					<div class="cat-left">
						<%
						if (!isDeleted) {
						%>
						<a class="btn-like"
							href="${pageContext.request.contextPath}/codeForm?categoryId=<%= c.getId() %>">
							登録 </a>
						<%
						} else {
						%>
						<span class="btn-like" style="opacity: 0.6; cursor: not-allowed;">登録</span>
						<%
						}
						%>

						<div class="cat-title">
							<%=safeTitle%>
							<%
							if (isUncategorized) {
							%>
							<span style="opacity: 0.6; font-size: 12px;">（固定）</span>
							<%
							}
							%>
							<%
							if (isDeleted) {
							%>
							<span style="opacity: 0.7; font-size: 12px;">（削除済み）</span>
							<%
							}
							%>
						</div>
					</div>

					<div class="cat-actions">
						<%
						if (!isUncategorized) {
						%>

						<div data-mode="view"
							style="display: flex; gap: 8px; align-items: center;">
							<%
							if (!isDeleted) {
							%>
							<button class="mini" type="button" data-action="openEdit"
								data-title="<%=safeTitle%>">編集</button>

							<form method="post"
								action="${pageContext.request.contextPath}/CategoryDeleteServlet"
								style="margin: 0;">
								<input type="hidden" name="id" value="<%=c.getId()%>">
								<button class="mini" type="submit"
									onclick="return confirm('このカテゴリには <%=groupCount%> 件のグループがあります。\n未分類へ移動します。よろしいですか？');">
									削除</button>
							</form>
							<%
							} else {
							%>
							<form method="post"
								action="${pageContext.request.contextPath}/CategoryRestoreServlet"
								style="margin: 0;">
								<input type="hidden" name="id" value="<%=c.getId()%>">
								<button class="mini" type="submit"
									onclick="return confirm('カテゴリを復元しますか？');">復元</button>
							</form>
							<%
							}
							%>
						</div>

						<!-- 編集モード：削除済みは編集不可 -->
						<%
						if (!isDeleted) {
						%>
						<div data-mode="edit" hidden=""
							style="gap: 8px; align-items: center; flex-wrap: wrap;">
							<form method="post"
								action="${pageContext.request.contextPath}/CategoryUpdateServlet"
								style="display: flex; gap: 8px; align-items: center; flex-wrap: wrap;">
								<input type="hidden" name="id" value="<%=c.getId()%>"> <input
									class="input" type="text" name="title" value="<%=safeTitle%>"
									maxlength="50" required style="min-width: 200px;">
								<button class="mini" type="submit">更新</button>
								<button class="mini" type="button" data-action="cancelEdit">キャンセル</button>
							</form>
						</div>
						<%
						}
						%>

						<%
						}
						%>
					</div>
				</div>

				<%
				}
				%>

				<%
				if (categories.isEmpty()) {
				%>
				<div style="opacity: 0.8;">カテゴリがありません</div>
				<%
				}
				%>
			</div>
		</div>

	</div>
</body>
</html>
