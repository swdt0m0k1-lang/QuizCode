<%@ page contentType="text/html; charset=UTF-8"%>
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>コードスニペット一覧（イメージ）</title>

<style>
/* ===============================
   全体
=============================== */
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

/* ===============================
   ヘッダー
=============================== */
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

/* ===============================
   検索・操作バー
=============================== */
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

/* ===============================
   メイン
=============================== */
.main {
	flex: 1;
	min-height: 0;
	display: grid;
	grid-template-columns: 260px 1fr;
}

/* ===============================
   左：グループ
=============================== */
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

/* ===============================
   右：一覧
=============================== */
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

/* ===============================
   グループセクション
=============================== */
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

/* ===============================
   カード
=============================== */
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
	opacity: 0.75;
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

/* ===============================
   フッター
=============================== */
.footer {
	padding: 6px 12px;
	border-top: 1px solid #eee;
	font-size: 12px;
	opacity: 0.7;
}
</style>
</head>

<body>
	<div class="page">

		<!-- ヘッダー -->
		<header class="header">
			<h1>コードスニペット一覧（管理）</h1>
			<div>
				<a href="#">入力画面</a> | <a href="#">ログアウト</a>
			</div>
		</header>

		<!-- 検索・操作 -->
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

		<!-- メイン -->
		<main class="main">

			<!-- 左：グループ -->
			<aside class="sidebar">
				<div class="sidebar-header">グループ</div>
				<div class="group-list">
					<div class="group active">
						<span>全件</span><span>(24)</span>
					</div>
					<div class="group">
						<span>田中</span><span>(8)</span>
					</div>
					<div class="group">
						<span>佐藤</span><span>(6)</span>
					</div>
					<div class="group">
						<span>python</span><span>(4)</span>
					</div>
					<div class="group">
						<span>java</span><span>(6)</span>
					</div>
					<div class="group">
						<span>未分類</span><span>(0)</span>
					</div>
				</div>
			</aside>

			<!-- 右：一覧 -->
			<section class="content">
				<div class="content-header">
					<div>
						<strong>結果一覧</strong><br> <span
							style="font-size: 12px; opacity: .7;">検索: "login"</span>
					</div>
					<div>
						<button>削除済を全復元</button>
						<button>削除済を全完全削除</button>
					</div>
				</div>

				<div class="content-body">

					<!-- グループ -->
					<div class="section">
						<div class="section-title">
							<span>▼ 田中 (8)</span>
							<button>＋ このグループに追加</button>
						</div>

						<div class="cards">
							<div class="card">
								<div class="card-title">LoginServlet.java</div>
								<div class="card-meta">
									<span>ID:12</span> <span>更新: 2025-12-30</span> <span>状態:
										有効</span>
								</div>
								<div class="card-actions">
									<button>表示</button>
									<button>編集</button>
									<button>削除</button>
									<button>完全削除</button>
								</div>
							</div>

							<div class="card">
								<div class="card-title">ログインフォーム</div>
								<div class="card-meta">
									<span>ID:13</span> <span>更新: 2025-12-29</span> <span>状態:
										削除済</span>
								</div>
								<div class="card-actions">
									<button>表示</button>
									<button>復元</button>
									<button>完全削除</button>
								</div>
							</div>
						</div>
					</div>

					<!-- 別グループ -->
					<div class="section">
						<div class="section-title">
							<span>▶ java (6)</span>
						</div>
					</div>

				</div>
			</section>

		</main>

		<footer class="footer"> 表示件数: 24 / 最終更新: 2025-12-30 </footer>

	</div>
</body>
</html>
