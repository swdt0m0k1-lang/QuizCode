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

.pill {
	display: inline-flex;
	gap: 8px;
	align-items: center;
	padding: 6px 10px;
	border: 1px solid #ddd;
	border-radius: 999px;
	background: #fafafa;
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
	display: flex;
	justify-content: space-between;
	align-items: center;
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
	gap: 10px;
	flex-wrap: wrap;
}

.content-body {
	padding: 12px;
	overflow: auto;
}

/* ===============================
   グループセクション（カード表示用）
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
	gap: 10px;
}

.section-title .left {
	display: inline-flex;
	align-items: center;
	gap: 8px;
}

/* ===============================
   カード（カード表示用）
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
	flex-wrap: wrap;
}

.card-actions {
	margin-top: 8px;
	display: flex;
	gap: 8px;
	flex-wrap: wrap;
}

.card-actions button {
	font-size: 12px;
	padding: 4px 8px;
}

/* ===============================
   DB表（テーブル表示用）
=============================== */
.table-wrap {
	border: 1px solid #ddd;
	border-radius: 12px;
	overflow: hidden;
}

.db-table {
	width: 100%;
	border-collapse: collapse;
	font-size: 13px;
}

.db-table thead {
	background: #f3f3f3;
}

.db-table th, .db-table td {
	padding: 10px 10px;
	border-bottom: 1px solid #eee;
	vertical-align: top;
	white-space: nowrap;
}

.db-table td.title, .db-table td.code {
	white-space: normal;
}

.badge {
	display: inline-block;
	padding: 2px 8px;
	border-radius: 999px;
	border: 1px solid #ddd;
	font-size: 12px;
	background: #fafafa;
}

.badge.ok {
	
}

.badge.deleted {
	background: #fff3f3;
	border-color: #f1c7c7;
}

.row-actions {
	display: inline-flex;
	gap: 6px;
	flex-wrap: wrap;
}

.row-actions button {
	font-size: 12px;
	padding: 4px 8px;
}

/* ===============================
   表示切替
=============================== */
.view {
	display: none;
}

.view.is-active {
	display: block;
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

/* ===============================
   説明ボックス（親属性 / タグ）
=============================== */
.note {
	margin: 0 16px;
	margin-top: 10px;
	border: 1px solid #e6e6e6;
	background: #fcfcfc;
	border-radius: 12px;
	padding: 12px 14px;
	font-size: 13px;
	line-height: 1.6;
}

.note h2 {
	margin: 0 0 6px;
	font-size: 13px;
}

.note .grid {
	display: grid;
	grid-template-columns: 1fr 1fr;
	gap: 10px;
	margin-top: 8px;
}

.note .box {
	border: 1px solid #eee;
	border-radius: 10px;
	padding: 10px 12px;
	background: #fff;
}

.note .label {
	display: inline-block;
	font-weight: 700;
	font-size: 12px;
	padding: 2px 8px;
	border-radius: 999px;
	border: 1px solid #ddd;
	background: #fafafa;
	margin-bottom: 6px;
}

.note code {
	font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
	font-size: 12px;
	background: #f5f5f5;
	padding: 1px 6px;
	border-radius: 6px;
}

.note ul {
	margin: 6px 0 0;
	padding-left: 18px;
}

.note .ex {
	margin-top: 8px;
	padding: 10px 12px;
	border-radius: 10px;
	background: #f7f7f7;
	border: 1px dashed #ddd;
	font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
	font-size: 12px;
	white-space: pre-wrap;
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

				<!-- 表示切替（ここが追加） -->
				<span class="pill" role="group" aria-label="表示切替"> 表示: <label><input
						type="radio" name="viewMode" value="cards" checked> カード</label> <label><input
						type="radio" name="viewMode" value="table"> DB表</label>
				</span>
			</div>

			<div class="row">
				表示条件: <label><input type="radio" name="mode" checked>
					通常</label> <label><input type="radio" name="mode"> 隠すモード</label> <label
					style="margin-left: 12px;"> <input type="checkbox">
					削除済みも表示
				</label> 並び: <select>
					<option>更新日（新→古）</option>
					<option>更新日（古→新）</option>
					<option>タイトル順</option>
				</select>
			</div>

			<!-- 親属性 / タグの説明（イメージ用） -->
			<section class="note" aria-label="分類の考え方の説明">
				<h2>分類の考え方（親属性 / タグ）</h2>

				<div class="grid">
					<div class="box">
						<div class="label">親属性（フォルダ型 / 1対1）</div>
						<div>
							グループに「親」を1つだけ持たせて階層（ツリー）を作る考え方です。<br> 例：
							<code>java</code>
							（親）→
							<code>ログイン系</code>
							（子）→ スニペット
						</div>
						<ul>
							<li>メリット：表示が分かりやすい（フォルダ階層）</li>
							<li>注意：子は基本「親を1つ」しか持てない</li>
						</ul>
					</div>

					<div class="box">
						<div class="label">タグ（付箋型 / 多対多）</div>
						<div>
							スニペット（またはグループ）にラベルを複数付けて横断検索する考え方です。<br> 例：
							<code>java</code>
							/
							<code>田中</code>
							/
							<code>login</code>
							を同時に付ける
						</div>
						<ul>
							<li>メリット：二軸以上の分類に強い（田中×java など）</li>
							<li>注意：DBでは中間テーブルが必要になりやすい</li>
						</ul>
					</div>
				</div>

				<div class="ex">【このページの表示イメージに当てはめると…】 親属性の場合： 左の「グループ一覧」を
					“親→子” の階層にする 例：未分類（親） ├─ 田中（子） ├─ 佐藤（子） ├─ java（子） └─ python（子）

					タグの場合： 「田中」「java」「login」などをスニペットに複数付けて、
					上の検索欄やフィルタで横断的に絞り込む（階層ではなくラベル集合）</div>
			</section>

		</section>

		<!-- メイン -->
		<main class="main">

			<!-- 左：グループ -->
			<aside class="sidebar">
				<div class="sidebar-header">
					<span>グループ</span>
					<button title="新規グループ">＋</button>
				</div>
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

					<!-- =========================================================
				     カード表示（view-cards）
				========================================================= -->
					<section id="view-cards" class="view is-active" aria-label="カード表示">

						<!-- グループ -->
						<div class="section">
							<div class="section-title">
								<div class="left">
									<span>▼</span> <span>田中</span> <span
										style="opacity: .7; font-size: 12px;">(8)</span>
								</div>
								<button>＋ このグループに追加</button>
							</div>

							<div class="cards">
								<div class="card">
									<div class="card-title">LoginServlet.java</div>
									<div class="card-meta">
										<span>ID:12</span> <span>GROUP: 田中</span> <span>更新:
											2025-12-30</span> <span>状態: <span class="badge ok">有効</span></span>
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
										<span>ID:13</span> <span>GROUP: 田中</span> <span>更新:
											2025-12-29</span> <span>状態: <span class="badge deleted">削除済</span></span>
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
								<div class="left">
									<span>▶</span> <span>java</span> <span
										style="opacity: .7; font-size: 12px;">(6)</span>
								</div>
								<button>＋ このグループに追加</button>
							</div>
						</div>

					</section>

					<!-- =========================================================
				     DB表表示（view-table）
				========================================================= -->
					<section id="view-table" class="view" aria-label="DB表表示">
						<div style="margin-bottom: 10px; font-size: 12px; opacity: .75;">
							表示例: CODE_SNIPPETS をフラットに並べる（GROUP名も列として表示）</div>

						<div class="table-wrap">
							<table class="db-table">
								<thead>
									<tr>
										<th>ID</th>
										<th>GROUP</th>
										<th class="title">TITLE</th>
										<th>SORT</th>
										<th>DELETED</th>
										<th>UPDATED_AT</th>
										<th>ACTIONS</th>
									</tr>
								</thead>
								<tbody>
									<tr>
										<td>12</td>
										<td><span class="badge">田中</span></td>
										<td class="title">LoginServlet.java</td>
										<td>3</td>
										<td><span class="badge ok">FALSE</span></td>
										<td>2025-12-30 00:40</td>
										<td>
											<div class="row-actions">
												<button>表示</button>
												<button>編集</button>
												<button>削除</button>
												<button>完全削除</button>
											</div>
										</td>
									</tr>

									<tr>
										<td>13</td>
										<td><span class="badge">田中</span></td>
										<td class="title">ログインフォーム</td>
										<td>4</td>
										<td><span class="badge deleted">TRUE</span></td>
										<td>2025-12-29 19:10</td>
										<td>
											<div class="row-actions">
												<button>表示</button>
												<button>復元</button>
												<button>完全削除</button>
											</div>
										</td>
									</tr>

									<tr>
										<td>21</td>
										<td><span class="badge">java</span></td>
										<td class="title">例外処理メモ</td>
										<td>1</td>
										<td><span class="badge ok">FALSE</span></td>
										<td>2025-12-28 09:15</td>
										<td>
											<div class="row-actions">
												<button>表示</button>
												<button>編集</button>
												<button>削除</button>
												<button>完全削除</button>
											</div>
										</td>
									</tr>

									<tr>
										<td>22</td>
										<td><span class="badge">python</span></td>
										<td class="title">requests の基本</td>
										<td>2</td>
										<td><span class="badge deleted">TRUE</span></td>
										<td>2025-12-27 22:01</td>
										<td>
											<div class="row-actions">
												<button>表示</button>
												<button>復元</button>
												<button>完全削除</button>
											</div>
										</td>
									</tr>

								</tbody>
							</table>
						</div>
					</section>

				</div>
			</section>

		</main>

		<footer class="footer"> 表示件数: 24 / 最終更新: 2025-12-30 </footer>

	</div>

	<script>
/* ===============================
   表示切替（カード ⇔ DB表）
   ※動作は見た目だけ
=============================== */
(function () {
	const radios = document.querySelectorAll('input[name="viewMode"]');
	const cards = document.getElementById('view-cards');
	const table = document.getElementById('view-table');

	function setMode(mode) {
		if (mode === 'table') {
			cards.classList.remove('is-active');
			table.classList.add('is-active');
		} else {
			table.classList.remove('is-active');
			cards.classList.add('is-active');
		}
	}

	radios.forEach(r => {
		r.addEventListener('change', () => setMode(r.value));
	});

	// 初期
	setMode(document.querySelector('input[name="viewMode"]:checked')?.value || 'cards');
})();
</script>

</body>
</html>
