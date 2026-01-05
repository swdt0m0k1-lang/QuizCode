/* ==================================================
   /js/snippet-manager.js（codeForm / snippetList 共通寄せ版）
   役割まとめ
   - 上部入力（2カラム）… 追加/編集/列操作/リサイズ
   - 下部一覧（group2）… グループ切替（ホイール）、ゴミ箱モード、削除/復元、並び替え
   - codeForm-edit.js とは CustomEvent で連携（enterEdit / cancelEdit）
   - ★物理削除は codeForm では行わない（呼ばない）＝論理削除/復元中心
================================================== */


// ===============================
// 定数
// ===============================
// - 上部入力の「追加列数」の上限
// - リサイズの「最低幅」ガード
const MAX_COLUMNS = 6;
const MIN_COLUMN_WIDTH = 30;

// localStorageキー
// ★カテゴリ別にするため「ベース名」に変更（キー本体は getStorageGroupKey で生成）
const STORAGE_GROUP_KEY_BASE = "codeForm.selectedGroupId"; // 例: "codeForm.selectedGroupId:3"
const STORAGE_TOGGLE_KEY = "codeForm.deletedToggleMode";   // "showDeleted" / "hideDeleted"
const STORAGE_AUTO_EDIT_SNIPPET_KEY = "codeForm.autoEditSnippetId"; // 将来用（今はremoveのみ）


/**
 * 現在選択中カテゴリIDを取得
 * - JSP側で <input type="hidden" name="categoryId"> を入れている前提
 * - 取得できない/不正なら 0 にフォールバック
 */
function getSelectedCategoryId() {
	const el = document.querySelector('input[name="categoryId"]');
	const v = el?.value?.trim();
	const n = parseInt(v || "0", 10);
	return Number.isFinite(n) ? n : 0;
}

/**
 * 「グループ選択の復元」をカテゴリごとに分けるためのキーを生成
 * - カテゴリを跨いでも前回の groupId が混ざらない
 */
function getStorageGroupKey() {
	const cid = getSelectedCategoryId();
	return `${STORAGE_GROUP_KEY_BASE}:${cid}`;
}


// ===============================
// 上下リサイズ（height方式）
// ===============================
/**
 * 上下分割のドラッグリサイズ
 * - .vertical-resizer を掴んで、上パネル（group1/code-areaなど）の height を変更する
 * - 対象パネルは
 *    1) resizer.dataset.target があればそれを最優先
 *    2) .group1 があれば .group1
 *    3) .code-area があれば .code-area
 * - initは一度だけ（dataset.initで二重バインド防止）
 */
function initVerticalResizer() {
	const resizer = document.querySelector('.vertical-resizer');
	if (!resizer || resizer.dataset.init) return;
	resizer.dataset.init = 'true';

	// どの要素の高さを変えるか（画面差分への互換）
	const selector =
		resizer.dataset.target ||
		(document.querySelector('.group1') ? '.group1' : null) ||
		(document.querySelector('.code-area') ? '.code-area' : null);

	if (!selector) return;

	const top = document.querySelector(selector);
	if (!top) return;

	let isDragging = false;
	let startY = 0;
	let startHeight = 0;

	// ドラッグ開始前のflex設定を退避（終了時に戻す）
	const originalFlex = top.style.flex;

	resizer.addEventListener('mousedown', (e) => {
		isDragging = true;
		startY = e.clientY;
		startHeight = top.getBoundingClientRect().height;

		// リサイズ中だけ「高さ固定」を優先させる（flexの伸縮を止める）
		top.style.flex = '0 0 auto';

		// 体感改善：ドラッグ中見た目
		resizer.classList.add('is-dragging');
		document.body.style.cursor = 'row-resize';
		document.body.classList.add('resizing-active');

		e.preventDefault();
	});

	document.addEventListener('mouseup', () => {
		if (!isDragging) return;
		isDragging = false;

		// 終了時に元のflexへ戻す
		top.style.flex = originalFlex;

		resizer.classList.remove('is-dragging');
		document.body.style.cursor = '';
		document.body.classList.remove('resizing-active');
	});

	document.addEventListener('mousemove', (e) => {
		if (!isDragging) return;

		const deltaY = e.clientY - startY;
		let newHeight = startHeight + deltaY;

		// 下側の最小残り高さ（minBottom）を確保して、下が潰れないようにする
		const resizerH = resizer.offsetHeight;
		const minBottom = parseInt(resizer.dataset.minBottom || '50', 10);
		const maxHeight = window.innerHeight - resizerH - minBottom;

		if (newHeight < 0) newHeight = 0;
		if (newHeight > maxHeight) newHeight = maxHeight;

		top.style.height = newHeight + 'px';
	});
}


// ===============================
// 左右リサイズ（左側のリサイザー位置を動かさない版）
// ===============================
/**
 * .column-resizer をドラッグして列幅を変更
 * - 「左列をpx固定」「右列は残りをflexで吸う」方式
 * - 左側のリサイザー位置（前段の列幅）を固定するため、
 *   resizerより前にある .code-column は全部 px固定化して合計幅を算出する
 *
 * 仕組み
 * - initColumnResizers._state に「ドラッグ中の状態」を1つだけ保持
 *   → mousemove/mouseup は document に1本だけ登録（効率＋安定）
 * - container 引数により、表示中グループだけを対象に初期化できる
 */
function initColumnResizers(container = document) {
	// 1回だけグローバルなドラッグ管理を登録
	if (!initColumnResizers._state) {
		initColumnResizers._state = {
			isDragging: false,
			startX: 0,
			resizer: null,
			leftCol: null,
			rightCol: null,
			leftStartWidth: 0,

			// 「resizerより前の固定列の合計幅」
			// ここを考慮しないと、左幅を増やした時に前段が動いて見える
			fixedBeforeWidth: 0,
			parentWidth: 0
		};

		// ドラッグ中：左列の幅を更新（右列は残りを吸う）
		document.addEventListener('mousemove', (e) => {
			const st = initColumnResizers._state;
			if (!st.isDragging || !st.resizer || !st.leftCol || !st.rightCol) return;

			const deltaX = e.clientX - st.startX;
			let newLeft = st.leftStartWidth + deltaX;

			// 最小幅ガード
			if (newLeft < MIN_COLUMN_WIDTH) newLeft = MIN_COLUMN_WIDTH;

			// 最大幅ガード（親幅 - 既固定幅 - 右列最小幅）
			const maxLeft = st.parentWidth - st.fixedBeforeWidth - MIN_COLUMN_WIDTH;
			if (newLeft > maxLeft) newLeft = maxLeft;

			st.leftCol.style.flex = `0 0 ${newLeft}px`;
			st.rightCol.style.flex = '1 1 0';
		});

		// ドラッグ終了：状態クリア＋見た目復元
		document.addEventListener('mouseup', () => {
			const st = initColumnResizers._state;
			if (!st.isDragging) return;

			st.isDragging = false;
			st.startX = 0;
			st.resizer = null;
			st.leftCol = null;
			st.rightCol = null;
			st.leftStartWidth = 0;
			st.fixedBeforeWidth = 0;
			st.parentWidth = 0;

			document.body.style.cursor = '';
			document.body.classList.remove('resizing-active');
		});
	}

	// container配下のresizerにだけmousedownを付与（個別に1回だけ）
	container.querySelectorAll('.column-resizer').forEach((resizer) => {
		if (resizer.dataset.init) return;
		resizer.dataset.init = 'true';

		resizer.addEventListener('mousedown', (e) => {
			const leftCol = resizer.previousElementSibling;
			const rightCol = resizer.nextElementSibling;
			if (!leftCol || !rightCol) return;

			const parent = resizer.parentElement;
			if (!parent) return;

			// resizerより前の列をpx固定化し、合計幅を計算
			// → 「前段が動かない」見え方になる
			let fixedBeforeWidth = 0;
			const children = Array.from(parent.children);
			for (const el of children) {
				if (el === resizer) break;
				if (el.classList && el.classList.contains('code-column')) {
					const w = el.getBoundingClientRect().width;
					el.style.flex = `0 0 ${w}px`;
					fixedBeforeWidth += w;
				}
			}

			// ドラッグ状態をセット
			const st = initColumnResizers._state;
			st.isDragging = true;
			st.startX = e.clientX;
			st.resizer = resizer;
			st.leftCol = leftCol;
			st.rightCol = rightCol;
			st.leftStartWidth = leftCol.getBoundingClientRect().width;

			// fixedBeforeWidth には left自身の幅も入ってるので差し引く
			st.fixedBeforeWidth = fixedBeforeWidth - st.leftStartWidth;

			st.parentWidth = parent.getBoundingClientRect().width;

			// 見た目
			document.body.style.cursor = 'col-resize';
			document.body.classList.add('resizing-active');
			e.preventDefault();
		});
	});
}


// ===============================
// 均等幅に再配置
// ===============================
/**
 * .code-column を全部「均等扱い（1 1 0）」に戻す
 * - 手動リサイズでpx固定になっている状態をリセットする目的
 */
function normalizeColumnWidths(container) {
	const cols = container.querySelectorAll(':scope > .code-column');
	if (!cols.length) return;

	cols.forEach(col => {
		col.style.flex = '1 1 0';
		col.style.width = 'auto';
	});
}


// ===============================
// ブロック追加 / 削除
// ===============================
/**
 * 上部入力に列を追加
 * - ゴミ箱モード中は追加禁止
 * - MAX_COLUMNS を超えない
 * - 追加後は均等幅に戻して、resizer初期化＆ボタン状態更新
 */
function addCodeBlock() {
	if (document.body.classList.contains("is-trash")) return;

	const container = document.getElementById('input-columns');
	if (!container) return;

	const columns = container.querySelectorAll('.code-column');
	if (columns.length >= MAX_COLUMNS) return;

	// 列の前にresizerを追加（最後の列との間）
	const resizer = document.createElement('div');
	resizer.className = 'column-resizer';
	container.appendChild(resizer);

	// 新しい列を追加（タイトル＋コード）
	const col = document.createElement('div');
	col.className = 'code-column';
	col.innerHTML = `
    <input type="text" name="title" placeholder="タイトル">
    <textarea name="code"></textarea>
  `;
	container.appendChild(col);

	normalizeColumnWidths(container);
	initColumnResizers(container);
	updateButtonStates();
}

/**
 * 上部入力の列を削除（末尾）
 * - ゴミ箱モード中は削除禁止
 * - 最低1列は残す
 * - 「末尾列の直前にあるresizer」も一緒に削除する
 */
function removeCodeBlock() {
	if (document.body.classList.contains("is-trash")) return;

	const container = document.getElementById('input-columns');
	if (!container) return;

	const columns = container.querySelectorAll('.code-column');
	if (columns.length <= 1) return;

	const lastCol = columns[columns.length - 1];
	const prevResizer = lastCol.previousElementSibling;
	if (prevResizer && prevResizer.classList.contains('column-resizer')) {
		container.removeChild(prevResizer);
	}
	container.removeChild(lastCol);

	normalizeColumnWidths(container);
	updateButtonStates();
}

/**
 * 追加/削除ボタンの有効・無効を更新
 * - ゴミ箱モードでは操作させない
 * - 上限/下限でdisable制御
 * - 見た目としてopacityも落とす（迷い防止）
 */
function updateButtonStates() {
	const cols = document.querySelectorAll('#input-columns .code-column');
	const addBtn =
		document.querySelector('[data-action="addColumn"]') ||
		document.querySelector('.code-btn.plus');
	const removeBtn =
		document.querySelector('[data-action="removeColumn"]') ||
		document.querySelector('.code-btn.minus');

	const isTrash = document.body.classList.contains("is-trash");

	if (addBtn) {
		addBtn.disabled = isTrash || cols.length >= MAX_COLUMNS;
		addBtn.style.opacity = addBtn.disabled ? '0.3' : '1';
	}
	if (removeBtn) {
		removeBtn.disabled = isTrash || cols.length <= 1;
		removeBtn.style.opacity = removeBtn.disabled ? '0.3' : '1';
	}
}

/**
 * 「均等にする」ボタンを初期化
 * - クリックで上部入力の列幅をリセット
 * - initは1回だけ（dataset.init）
 */
function initNormalizeButton() {
	const btn =
		document.querySelector('[data-action="normalizeColumns"]') ||
		document.getElementById('btn-normalize-columns');

	if (!btn || btn.dataset.init) return;
	btn.dataset.init = 'true';

	btn.addEventListener('click', () => {
		if (document.body.classList.contains("is-trash")) return;
		const container = document.getElementById('input-columns');
		if (container) normalizeColumnWidths(container);
	});
}


// ===============================
// ゴミ箱モード適用
// ===============================
/**
 * ゴミ箱モード（is-trash）のON/OFFをUIへ反映
 * - 「削除済表示」はゴミ箱中は強制ON（迷わせない）
 * - 上フォーム（入力/列操作/保存/キャンセル）をロック
 * - 下のグループ操作（削除）もロック
 * - スニペット側の編集/削除もロック
 */
function applyTrashMode(isTrash) {
	document.body.classList.toggle("is-trash", !!isTrash);

	const form = document.querySelector('[data-role="snippetForm"]');
	if (!form) return;

	// 迷わせない：ゴミ箱では「削除済表示」を強制ON
	forceShowDeletedInTrash(!!isTrash);

	// 上フォーム：入力/追加/保存をロック
	const lockSelectors = [
		'#edit-group-title',
		'[data-role="editTitle"]',
		'[data-role="editCode"]',
		'#title2', '#code2',
		'[data-action="addColumn"]',
		'[data-action="removeColumn"]',
		'[data-action="normalizeColumns"]',
		'[data-action="submit"]',
		'[data-action="cancelEdit"]',
	];

	lockSelectors.forEach(sel => {
		const el = document.querySelector(sel);
		if (!el) return;
		el.disabled = !!isTrash;
		if ("readOnly" in el) el.readOnly = !!isTrash;
	});

	// 下（グループ操作）：削除ボタン無効化
	const deleteGroupBtn = document.querySelector('[data-action="deleteGroup"]');
	if (deleteGroupBtn) deleteGroupBtn.disabled = !!isTrash;

	// ゴミ箱モード用：全復元ボタンの表示切替
	const restoreAllBtn = document.querySelector('[data-role="restoreGroupAllBtn"]');
	if (restoreAllBtn) restoreAllBtn.hidden = !isTrash;

	// スニペット側：ゴミ箱では「編集/削除（論理）」禁止
	document.querySelectorAll('[data-action="editSnippet"], [data-action="deleteSnippet"]').forEach(btn => {
		btn.disabled = !!isTrash;
	});

	updateButtonStates();
}

/**
 * ゴミ箱中は「削除済表示トグル」を必ず showDeleted に固定
 * - 画面上の矛盾（ゴミ箱なのに見えない）を防ぐ
 */
function forceShowDeletedInTrash(isTrash) {
	const btn = document.getElementById('toggle-deleted-btn');
	if (!btn) return;

	if (isTrash) {
		btn.dataset.mode = 'showDeleted';
		btn.textContent = '削除済スニペットを隠す';
	}
}


// ===============================
// グループ表示（ホイール選択）
// ===============================
/**
 * グループ切替UI（ホイール＋入力）
 * - .snippet-group を1つだけ active にする
 * - #group-picker が空のときだけホイールで巡回
 * - reload(F5) のときだけ localStorage から前回選択を復元（カテゴリ別）
 * - グループが削除済ならゴミ箱モードをON
 */
function initSnippetGroups() {
	if (initSnippetGroups._inited) return;
	initSnippetGroups._inited = true;

	const groups = Array.from(document.querySelectorAll('.snippet-group'));
	if (!groups.length) return;

	// ★ここ重要：index が無いと落ちるので必ず宣言
	let index = 0;

	const picker =
		document.querySelector('[data-role="groupPicker"]') ||
		document.getElementById('group-picker');

	const display =
		document.querySelector('[data-role="selectedGroup"]') ||
		document.getElementById('selected-group');

	if (!picker || !display) return;

	// reload判定（Performance API）
	function getNavType() {
		const nav = performance.getEntriesByType?.("navigation")?.[0];
		return nav?.type || "navigate"; // fallback
	}

	// 表示がnoneのグループ（フィルタで隠れた等）を避けて最初の見えるindexへ
	function getFirstVisibleIndex() {
		const i = groups.findIndex(g => g.style.display !== "none");
		return (i >= 0) ? i : 0;
	}

	function normalizeIndexIfHidden() {
		if (groups[index] && groups[index].style.display === "none") {
			index = getFirstVisibleIndex();
		}
	}

	/**
	 * indexで表示切替の本体
	 * - active切替
	 * - 選択表示更新
	 * - localStorage保存（カテゴリ別）
	 * - ゴミ箱モード反映
	 * - そのグループ配下のresizerを初期化
	 * - グループ内「均等化ボタン」のクリック先を差し替え
	 */
	function showGroup(i) {
		index = i;
		normalizeIndexIfHidden();

		groups.forEach((g, n) => g.classList.toggle('active', n === index));

		const groupId = groups[index].dataset.id;
		display.textContent = '選択中: ' + groupId;

		// ★カテゴリ別キーで保存（カテゴリ切替のズレを防ぐ）
		localStorage.setItem(getStorageGroupKey(), String(groupId));

		// グループ自体が削除済ならゴミ箱モード
		const isTrash = (groups[index].dataset.deleted === "true");
		applyTrashMode(isTrash);

		// 表示中グループのresizer初期化
		initColumnResizers(groups[index]);

		// グループ内の「均等化」ボタン（個別）を配線
		const normalizeBtn =
			groups[index].querySelector('[data-action="normalizeGroupColumns"]') ||
			groups[index].querySelector('.btn-normalize-columns');

		const colsContainer =
			groups[index].querySelector('[data-role="groupColumns"]') ||
			groups[index].querySelector('.code-columns');

		if (normalizeBtn && colsContainer) {
			normalizeBtn.onclick = () => normalizeColumnWidths(colsContainer);
		}
	}

	/**
	 * pickerの入力状態に合わせて表示更新
	 * - 空なら現在indexを表示
	 * - 値ありなら該当IDのグループにジャンプ
	 */
	function updateDisplay() {
		if (picker.value.trim() === '') {
			showGroup(index);
			return;
		}
		const val = parseInt(picker.value, 10);
		const i = groups.findIndex(g => parseInt(g.dataset.id, 10) === val);
		if (i >= 0) showGroup(i);
	}

	// ホイールは「入力が空のときだけ」巡回
	picker.addEventListener('wheel', (e) => {
		if (picker.value.trim() !== '') return;
		e.preventDefault();
		index = (index + (e.deltaY > 0 ? 1 : -1) + groups.length) % groups.length;
		updateDisplay();
	}, { passive: false });

	// 入力/フォーカス/ブラーでも整合性更新
	picker.addEventListener('input', updateDisplay);
	picker.addEventListener('focus', updateDisplay);
	picker.addEventListener('blur', updateDisplay);

	// =========================
	// 初期表示ロジック
	// - reload(F5) のときだけ前回選択を復元（カテゴリ別）
	// - navigate（通常遷移）は先頭固定（わかりやすさ優先）
	// =========================
	const navType = getNavType();

	if (navType === "reload") {
		const savedId = localStorage.getItem(getStorageGroupKey());
		if (savedId) {
			const savedIndex = groups.findIndex(g => String(g.dataset.id) === String(savedId));
			if (savedIndex >= 0) index = savedIndex;
		}
	} else {
		index = 0; // 初回は先頭
	}

	normalizeIndexIfHidden();
	showGroup(index);
}


// ===============================
// スニペット削除（DB反映）
// ===============================
/**
 * スニペットを論理削除する
 * - ゴミ箱モード中は操作禁止
 * - SnippetDeleteServlet にPOST
 * - 0件になる場合、サーバが needsConfirm を返し、confirm後に「グループもゴミ箱へ」を確定
 * - 最後は reload（サーバ側が正の状態）
 */
async function deleteSnippet(column) {
	if (document.body.classList.contains("is-trash")) return;

	const contextPath = document.body.dataset.contextPath || "";
	const snippetId = column?.dataset?.snippetId;
	if (!snippetId) throw new Error("deleteSnippet: snippetId not found");

	const res = await fetch(`${contextPath}/SnippetDeleteServlet`, {
		method: "POST",
		headers: { "Content-Type": "application/x-www-form-urlencoded" },
		body: "snippetId=" + encodeURIComponent(snippetId)
	});

	if (!res.ok) throw new Error("SnippetDeleteServlet failed: " + res.status);

	let data = null;
	try {
		data = await res.json();
	} catch (_) {
		// JSONで返らない場合は単純リロードで吸収
		location.reload();
		return;
	}

	// 「有効スニペット0件」になったときの二段階確認
	if (data && data.needsConfirm) {
		const ok = confirm(
			"このグループ内の有効スニペットが0件になります。\n" +
			"グループをゴミ箱へ移動しますか？"
		);

		if (!ok) return;

		const res2 = await fetch(`${contextPath}/SnippetDeleteServlet`, {
			method: "POST",
			headers: { "Content-Type": "application/x-www-form-urlencoded" },
			body:
				"snippetId=" + encodeURIComponent(snippetId) +
				"&confirmLast=1&moveGroup=1"
		});

		if (!res2.ok) throw new Error("SnippetDeleteServlet(confirm) failed: " + res2.status);
	}

	location.reload();
}


// ===============================
// スニペット復元（DB反映）
// ===============================
/**
 * スニペットを復元する（論理削除→復元）
 * - SnippetRestoreServlet にPOST
 * - 結果は reload
 */
async function restoreSnippet(column) {
	const contextPath = document.body.dataset.contextPath || "";
	const snippetId = column?.dataset?.snippetId;
	if (!snippetId) throw new Error("restoreSnippet: snippetId not found");

	const res = await fetch(`${contextPath}/SnippetRestoreServlet`, {
		method: "POST",
		headers: { "Content-Type": "application/x-www-form-urlencoded" },
		body: "snippetId=" + encodeURIComponent(snippetId)
	});

	if (!res.ok) throw new Error("SnippetRestoreServlet failed: " + res.status);

	location.reload();
}


// ===============================
// グループ削除（選択中）＝ゴミ箱へ移動（論理）
// ===============================
/**
 * 選択中グループを「ゴミ箱へ移動（論理削除）」する
 * - activeグループがあればそこから、無ければpickerの値から取得
 * - SnippetGroupDeleteServlet にPOST
 * - 成功後reload
 */
async function deleteSelectedGroup() {
	if (document.body.classList.contains("is-trash")) return;

	const contextPath = document.body.dataset.contextPath || "";

	const activeGroup = document.querySelector(".snippet-group.active");
	let groupId = activeGroup?.dataset?.id;

	if (!groupId) {
		const picker = document.getElementById("group-picker");
		groupId = picker?.value?.trim();
	}

	if (!groupId) {
		alert("削除するグループが選択されていません");
		return;
	}

	if (!confirm(`グループID ${groupId} をゴミ箱へ移動しますか？\n（配下のスニペットも全て削除済になります）`)) return;

	const res = await fetch(`${contextPath}/SnippetGroupDeleteServlet`, {
		method: "POST",
		headers: { "Content-Type": "application/x-www-form-urlencoded" },
		body: "groupId=" + encodeURIComponent(groupId)
	});

	if (!res.ok) throw new Error("SnippetGroupDeleteServlet failed: " + res.status);

	location.reload();
}


// ===============================
// グループ全復元（ゴミ箱モード用）
// ===============================
/**
 * ゴミ箱モード中の「グループ内 全復元」
 * - SnippetRestoreAllServlet にPOST
 * - 成功後reload
 */
async function restoreSelectedGroupAll() {
	const contextPath = document.body.dataset.contextPath || "";

	const activeGroup = document.querySelector(".snippet-group.active");
	let groupId = activeGroup?.dataset?.id;

	if (!groupId) {
		const picker = document.getElementById("group-picker");
		groupId = picker?.value?.trim();
	}

	if (!groupId) {
		alert("復元するグループが選択されていません");
		return;
	}

	if (!confirm(`グループID ${groupId} を復元しますか？`)) return;

	const res = await fetch(`${contextPath}/SnippetRestoreAllServlet`, {
		method: "POST",
		headers: { "Content-Type": "application/x-www-form-urlencoded" },
		body: "groupId=" + encodeURIComponent(groupId)
	});

	if (!res.ok) throw new Error("SnippetRestoreAllServlet failed: " + res.status);

	location.reload();
}


// ===============================
// ★追加/編集に入る前に：上フォームを必ず「2カラム固定」に戻す（強化版）
// ===============================
/**
 * codeForm 上部入力の「列構成」を必ず 2カラムに戻す
 * - 追加/編集中に列が増減しても、開始時点で整える（状態破壊防止）
 * - 左: #edit-title を含む .code-column
 * - 右: #title2 から辿れる列（無ければ生成）
 * - resizer: 1本だけに整理し、並びを [left, resizer, right] に強制
 */
function normalizeInputColumnsToTwoForCodeForm() {
	const columns = document.getElementById("input-columns");
	if (!columns) return;

	// 左：#edit-title を含む .code-column（必須）
	const left = document.getElementById("edit-title")?.closest(".code-column");
	if (!left) return;

	// 右：#title2 から辿る（.right-columnが消えてても拾える）
	let right =
		document.getElementById("title2")?.closest(".code-column") ||
		columns.querySelector(".right-column");

	// 右が無いなら生成（最小構成）
	if (!right) {
		right = document.createElement("div");
		right.className = "code-column right-column";
		right.innerHTML = `
			<input type="text" id="title2" name="title" placeholder="タイトル">
			<textarea id="code2" name="code"></textarea>
		`;
		columns.appendChild(right);
	}

	// resizer を1本だけにする（無ければ作る）
	let resizer = columns.querySelector(".column-resizer");
	if (!resizer) {
		resizer = document.createElement("div");
		resizer.className = "column-resizer";
	}

	// 余計な resizer は削除
	columns.querySelectorAll(".column-resizer").forEach((r) => {
		if (r === resizer) return;
		r.remove();
	});

	// 余計な列は削除（左・右以外は消す）
	Array.from(columns.querySelectorAll(":scope > .code-column")).forEach((col) => {
		if (col === left || col === right) return;
		col.remove();
	});

	// 並びを [left, resizer, right] に強制
	if (columns.firstElementChild !== left) {
		columns.insertBefore(left, columns.firstElementChild);
	}
	if (resizer.parentElement !== columns) {
		columns.insertBefore(resizer, right);
	}
	if (resizer.nextElementSibling !== right) {
		columns.insertBefore(resizer, right);
	}
	// right がズレていたら末尾へ
	if (right.parentElement !== columns) {
		columns.appendChild(right);
	}

	// 幅をリセット（均等へ）
	left.style.flex = "1 1 0";
	right.style.flex = "1 1 0";

	// resizer 再初期化
	if (typeof initColumnResizers === "function") initColumnResizers(columns);
}


// ===============================
// ★追加：codeForm 内「グループに1件追加」の下書き状態
// ===============================
// - 追加ボタンを押した時点ではDBにINSERTしない
// - 上フォームを「追加下書きモード」に切り替えて入力させ、submitで初めてINSERTする
let __pendingAddGroupId = "";
let __pendingAddMode = false;


// ===============================
// ★スニペット追加 → 追加直後に編集へ（リロード後に自動クリック）
// ===============================
/**
 * 指定groupIdの現在スニペット数を数える
 * - 列追加の上限判定に使う
 */
function getGroupSnippetCount(groupId) {
	const groupEl = document.querySelector(`.snippet-group[data-id="${groupId}"]`);
	if (!groupEl) return 0;
	return groupEl.querySelectorAll('[data-role="snippetColumn"]').length;
}

/**
 * activeグループのタイトル文字列を取得
 * - "(ゴミ箱)" 表記がついていたら除去して返す
 */
function getActiveGroupTitle() {
	const activeGroup = document.querySelector(".snippet-group.active");
	const titleEl = activeGroup?.querySelector(".group-title");
	if (!titleEl) return "";
	let t = (titleEl.textContent || "").trim();
	t = t.replace(/\(ゴミ箱\)\s*$/, "").trim();
	return t;
}

/**
 * 追加下書きモードへ突入
 * - 上フォームを2カラムに整形
 * - 追加対象groupIdをセットし、入力欄を初期化
 * - 右側は「登録用のみ」表示し、右側入力は readonly + name削除（submit対象から外す）
 * - body に is-adding を付与（他処理が入り込まないようにする）
 */
function startDraftAddToGroup(groupId) {
	if (document.body.classList.contains("is-trash")) return;

	normalizeInputColumnsToTwoForCodeForm();

	// 上限チェック（グループ側の既存数）
	const current = getGroupSnippetCount(groupId);
	if (current >= MAX_COLUMNS) {
		alert(`このグループは最大 ${MAX_COLUMNS} 件までです（現在 ${current} 件）`);
		return;
	}

	__pendingAddGroupId = String(groupId);
	__pendingAddMode = true;

	// 上フォームへスクロール（操作導線）
	const topPane = document.querySelector('[data-role="topPane"]') || document.querySelector(".group1");
	topPane?.scrollIntoView({ behavior: "smooth", block: "start" });

	// hidden類（編集ではなく追加であることを明示）
	const editMode = document.getElementById("editMode");
	const editSnippetId = document.getElementById("editSnippetId");
	const editGroupId = document.getElementById("editGroupId");

	if (editMode) editMode.value = "0";
	if (editSnippetId) editSnippetId.value = "";
	if (editGroupId) editGroupId.value = String(groupId);

	// グループタイトルは「対象グループ固定」なので入力ロック
	const groupTitleInput = document.getElementById("edit-group-title");
	if (groupTitleInput) {
		groupTitleInput.value = getActiveGroupTitle() || groupTitleInput.value || "";
		groupTitleInput.disabled = true;
		groupTitleInput.required = false;
	}

	// 左入力を空に
	const t1 = document.querySelector('[data-role="editTitle"]') || document.getElementById("edit-title");
	const c1 = document.querySelector('[data-role="editCode"]') || document.getElementById("edit-code");
	if (t1) t1.value = "";
	if (c1) c1.value = "";

	// 右入力も空に（表示はするが入力は不可）
	const t2 = document.getElementById("title2");
	const c2 = document.getElementById("code2");
	if (t2) t2.value = "";
	if (c2) c2.value = "";

	// 右側表示：登録用のみ（編集前プレビューは不要）
	const rn = document.querySelector('[data-role="rightNormal"]') || document.querySelector(".right-normal");
	const rp = document.querySelector('[data-role="rightPreview"]') || document.querySelector(".right-preview");
	if (rn) rn.style.display = "flex";
	if (rp) rp.style.display = "none";

	// 右は送信対象から外す（name削除）＋入力禁止
	if (t2) {
		t2.readOnly = true;
		t2.removeAttribute("name");
	}
	if (c2) {
		c2.readOnly = true;
		c2.removeAttribute("name");
	}

	// キャンセルボタンを必ず出す（追加下書きを戻れるように）
	const cancelBtn =
		document.querySelector('[data-action="cancelEdit"]') ||
		document.getElementById("btn-cancel-edit");
	if (cancelBtn) {
		cancelBtn.hidden = false;
		cancelBtn.removeAttribute("hidden");
		cancelBtn.style.display = "";
	}

	// 状態フラグ（編集はOFF、追加下書きON）
	document.body.classList.add("is-adding");
	document.body.classList.remove("is-editing");

	// submitボタン文言を「追加保存」に変更
	const submitBtn =
		document.querySelector('[data-action="submit"]') ||
		document.getElementById("btn-submit");
	if (submitBtn) submitBtn.textContent = "追加保存";

	// キャンセル表示の強制同期（後遺症対策）
	syncCancelVisibility();
}

/**
 * 追加開始（現状は startDraftAddToGroup のラッパー）
 * - 将来的に「追加直後に編集へ」等の拡張点として分けている
 */
async function addSnippetAndEdit(groupId) {
	startDraftAddToGroup(groupId);
}


// ===============================
// クリックイベント（data-action 優先 / 旧クラス互換）
// ===============================
/**
 * クリックはデリゲーションで1本
 * - data-action を基本としつつ、旧クラス(.btn-xxx)も互換対応
 * - DB操作系は Promise.resolve(...).catch(console.error) で握ってUI崩れを防ぐ
 */
document.addEventListener("click", (e) => {
	const actionEl = e.target.closest("[data-action]");
	const action = actionEl?.dataset?.action || "";

	// 旧クラス互換（JSP側が混在しても動く）
	const isDeleteGroup = !!e.target.closest(".btn-delete-group");
	const isDeleteSnippet = !!e.target.closest(".btn-delete-snippet");
	const isRestoreSnippet = !!e.target.closest(".btn-restore-snippet");

	// ---- group 操作 ----
	if (action === "deleteGroup" || isDeleteGroup) {
		Promise.resolve(deleteSelectedGroup()).catch(console.error);
		return;
	}

	if (action === "restoreGroupAll") {
		Promise.resolve(restoreSelectedGroupAll()).catch(console.error);
		return;
	}

	// ---- snippet 操作 ----
	if (action === "deleteSnippet" || isDeleteSnippet) {
		const column = e.target.closest('[data-role="snippetColumn"]') || e.target.closest(".code-column");
		if (!column) return;
		Promise.resolve(deleteSnippet(column)).catch(console.error);
		return;
	}

	if (action === "restoreSnippet" || isRestoreSnippet) {
		const column = e.target.closest('[data-role="snippetColumn"]') || e.target.closest(".code-column");
		if (!column) return;
		Promise.resolve(restoreSnippet(column)).catch(console.error);
		return;
	}

	// ---- 編集 ----
	// スニペットの「編集」押下 → codeForm-edit.js にイベントで橋渡し
	const isEditSnippet = !!e.target.closest(".btn-edit-snippet");
	if (action === "editSnippet" || isEditSnippet) {
		if (document.body.classList.contains("is-trash")) return;
		if (document.body.classList.contains("is-adding")) return;

		const btn =
			e.target.closest('[data-action="editSnippet"]') ||
			e.target.closest(".btn-edit-snippet");

		const col =
			btn?.closest('[data-role="snippetColumn"]') ||
			btn?.closest(".code-column");

		if (!col) return;

		// 補助：ボタンや(削除済)表示などを除いてテキストだけを取る
		const getTextExcluding = (rootEl, excludeSelector) => {
			if (!rootEl) return "";
			const clone = rootEl.cloneNode(true);
			clone.querySelectorAll(excludeSelector).forEach(n => n.remove());
			return (clone.textContent || "").trim();
		};

		const groupEl = col.closest(".snippet-group");
		const groupTitleEl = groupEl?.querySelector(".group-title");

		const h4 = col.querySelector("h4");
		const code = col.querySelector("pre.code-box code")?.textContent ?? "";

		// codeForm-edit.js が期待する payload
		const payload = {
			snippetId: col.dataset.snippetId || "",
			groupId: col.dataset.groupId || "",
			groupTitle: getTextExcluding(groupTitleEl, "span.deleted"),
			title: getTextExcluding(h4, ".drag-handle, span.deleted"),
			code
		};

		// 連携イベント（codeForm-edit.js が受け取って enterEditMode する）
		document.dispatchEvent(new CustomEvent("codeform:enterEdit", { detail: payload }));
		return;
	}

	// ---- 追加 ----
	// 「グループに追加」押下 → 追加下書きモードへ
	if (action === "addSnippet") {
		e.preventDefault();
		e.stopPropagation();

		if (document.body.classList.contains("is-trash")) return;

		const addBtn = e.target.closest('[data-action="addSnippet"]');

		const column =
			addBtn?.closest('[data-role="snippetColumn"]') ||
			addBtn?.closest(".code-column");

		const groupId =
			addBtn?.dataset?.groupId ||
			column?.dataset?.groupId;

		if (!groupId) {
			console.warn("addSnippet: groupId not found", { addBtn, column });
			return;
		}

		Promise.resolve(addSnippetAndEdit(groupId)).catch(console.error);
		return;
	}

	// ---- 上部入力の列操作 ----
	if (action === "addColumn") {
		addCodeBlock();
		return;
	}
	if (action === "removeColumn") {
		removeCodeBlock();
		return;
	}
});


// ===============================
// スニペット並び替え（group2）
// ===============================
/**
 * group2（一覧側）のドラッグ並び替え
 * - ハンドル(.drag-handle)を pointerdown で掴み、pointermove でDOM順を入れ替える
 * - 並び替え中は resizer を一旦外し、終了時に rebuildResizers で復元
 * - 終了時に SnippetReorderServlet へ「並び順」を保存
 * - 編集/追加/ゴミ箱中は並び替え禁止（状態衝突防止）
 */
function initSnippetReorder() {
	if (initSnippetReorder._inited) return;
	initSnippetReorder._inited = true;

	let draggingCol = null;
	let parentCols = null;

	// group2のcolumnsは折返し禁止（ドラッグの整合性維持）
	document.querySelectorAll(".group2 .code-columns").forEach(cols => {
		const cs = window.getComputedStyle(cols);
		if (cs.display !== "flex") cols.style.display = "flex";
		if (cs.flexWrap === "wrap") cols.style.flexWrap = "nowrap";
	});

	function detachResizers(colsContainer) {
		colsContainer.querySelectorAll(":scope > .column-resizer").forEach(r => r.remove());
	}

	function getTargetColumnFromPoint(x, y) {
		const el = document.elementFromPoint(x, y);
		return el?.closest(".group2 .code-columns .code-column") || null;
	}

	function onPointerMove(e) {
		if (!draggingCol || !parentCols) return;

		const targetCol = getTargetColumnFromPoint(e.clientX, e.clientY);
		if (!targetCol) return;
		if (targetCol === draggingCol) return;
		if (targetCol.parentElement !== parentCols) return;

		const rect = targetCol.getBoundingClientRect();
		const before = e.clientX < rect.left + rect.width / 2;

		if (before) parentCols.insertBefore(draggingCol, targetCol);
		else parentCols.insertBefore(draggingCol, targetCol.nextElementSibling);
	}

	function cleanupPointer() {
		document.removeEventListener("pointermove", onPointerMove, { capture: true });
		document.removeEventListener("pointerup", onPointerUp, { capture: true });
		document.removeEventListener("pointercancel", onPointerUp, { capture: true });
	}

	async function onPointerUp() {
		if (!draggingCol || !parentCols) return;

		draggingCol.classList.remove("dragging");

		// 並び替え後にresizerを作り直して再初期化
		rebuildResizers(parentCols);
		initColumnResizers(parentCols);

		// DOM順 → snippetId の配列へ
		const ids = Array.from(parentCols.querySelectorAll(":scope > .code-column"))
			.map(c => c.dataset.snippetId)
			.filter(Boolean);

		const groupId = parentCols.querySelector(":scope > .code-column")?.dataset.groupId;

		// サーバへ並び順保存
		if (groupId && ids.length) {
			saveSnippetOrder(groupId, ids).catch(err => {
				console.error(err);
				alert("並び順の保存に失敗しました（表示上の並びは変わっています）");
			});
		}

		draggingCol = null;
		parentCols = null;

		cleanupPointer();
	}

	document.addEventListener("pointerdown", (e) => {
		const handle = e.target.closest(".drag-handle");
		if (!handle) return;

		// 状態衝突防止：編集/追加/ゴミ箱中は禁止
		if (document.body.classList.contains("is-editing")) return;
		if (document.body.classList.contains("is-adding")) return;
		if (document.body.classList.contains("is-trash")) return;

		const col = handle.closest(".group2 .code-column");
		const cols = col?.closest(".group2 .code-columns");
		if (!col || !cols) return;

		draggingCol = col;
		parentCols = cols;

		// リサイザーは一旦外す（途中で壊れやすい）
		detachResizers(parentCols);

		draggingCol.classList.add("dragging");

		// pointer capture（取れない環境もあるのでtry）
		try { handle.setPointerCapture(e.pointerId); } catch (_) { }

		// move/upはdocumentで拾う（ドラッグ中に外へ出ても追従）
		document.addEventListener("pointermove", onPointerMove, { capture: true });
		document.addEventListener("pointerup", onPointerUp, { capture: true });
		document.addEventListener("pointercancel", onPointerUp, { capture: true });

		e.preventDefault();
	}, { passive: false });
}


// ===============================
// 削除済スニペット表示トグル（状態保持つき）
// ===============================
/**
 * 「削除済を表示/隠す」トグル
 * - 状態は localStorage(STORAGE_TOGGLE_KEY) へ保存（ゴミ箱中は保存しない）
 * - hideDeleted の場合
 *    - .code-column.deleted を display:none
 *    - グループも「有効スニペットが無いなら」丸ごと非表示
 * - DOM変化に追従するため MutationObserver で apply を再実行
 */
function initDeletedToggle() {
	const btn = document.getElementById('toggle-deleted-btn');
	if (!btn || btn.dataset.init) return;
	btn.dataset.init = 'true';

	const container = document.getElementById('group-container');
	if (!container) return;

	const saved = localStorage.getItem(STORAGE_TOGGLE_KEY);
	btn.dataset.mode = saved || btn.dataset.mode || 'showDeleted';

	const apply = () => {
		// ゴミ箱中は強制 showDeleted
		if (document.body.classList.contains("is-trash")) {
			btn.dataset.mode = 'showDeleted';
		}

		const hideDeleted = btn.dataset.mode === 'hideDeleted';

		// deleted列の表示切替
		const deletedCols = container.querySelectorAll('.code-column.deleted');
		deletedCols.forEach(col => {
			col.style.display = hideDeleted ? 'none' : '';
		});

		// グループも「有効列があるか」で表示切替
		const groups = container.querySelectorAll('[data-role="snippetGroup"]');
		groups.forEach(groupEl => {
			if (!hideDeleted) {
				groupEl.style.display = '';
				return;
			}
			const hasVisibleColumn = !!groupEl.querySelector('.code-column:not(.deleted)');
			groupEl.style.display = hasVisibleColumn ? '' : 'none';
		});

		// ボタン文言
		btn.textContent = hideDeleted ? '削除済スニペットを表示' : '削除済スニペットを隠す';

		// ゴミ箱中は保存しない（固定化のため）
		if (!document.body.classList.contains("is-trash")) {
			localStorage.setItem(STORAGE_TOGGLE_KEY, btn.dataset.mode);
		}
	};

	btn.addEventListener('click', () => {
		// ゴミ箱中は強制 showDeleted のまま
		if (document.body.classList.contains("is-trash")) {
			btn.dataset.mode = 'showDeleted';
			apply();
			return;
		}

		btn.dataset.mode =
			(btn.dataset.mode === 'hideDeleted') ? 'showDeleted' : 'hideDeleted';
		apply();
	});

	// DOMが差し替わっても反映を保つ
	const mo = new MutationObserver(() => apply());
	mo.observe(container, { childList: true, subtree: true, attributes: true });

	apply();
}


// ===============================
// resizer を「列の間に必ず1本」になるように再生成
// ===============================
/**
 * code-columns 内のresizerを作り直す
 * - 並び替え後などでresizerが崩れるのを防ぐ
 * - すべて削除 → 列の数-1 本を差し込む
 * - 最後に normalizeColumnWidths で見た目も整える
 */
function rebuildResizers(colsContainer) {
	if (!colsContainer) return;

	colsContainer.querySelectorAll(":scope > .column-resizer").forEach(r => r.remove());

	const cols = Array.from(colsContainer.querySelectorAll(":scope > .code-column"));
	for (let i = 0; i < cols.length - 1; i++) {
		const resizer = document.createElement("div");
		resizer.className = "column-resizer";
		colsContainer.insertBefore(resizer, cols[i + 1]);
	}

	normalizeColumnWidths(colsContainer);
}


// ===============================
// DB保存（並び替え）
// ===============================
/**
 * 並び替え結果をサーバへ保存
 * - groupId と order（snippetIdのCSV）をPOST
 */
async function saveSnippetOrder(groupId, ids) {
	const contextPath = document.body.dataset.contextPath || "";
	const res = await fetch(`${contextPath}/SnippetReorderServlet`, {
		method: "POST",
		headers: { "Content-Type": "application/x-www-form-urlencoded" },
		body: "groupId=" + encodeURIComponent(groupId)
			+ "&order=" + encodeURIComponent(ids.join(","))
	});
	if (!res.ok) throw new Error("saveSnippetOrder failed: " + res.status);
}


// ===============================
// キャンセル表示同期（共通）
// ===============================
/**
 * 「キャンセル」ボタンの表示を body状態に同期
 * - is-adding または is-editing のときだけ表示
 * - hidden属性とinline style(important)で「後遺症（display:none!important）」を上書きする
 * - z-indexも上げて、他要素に埋もれないようにする
 */
function syncCancelVisibility() {
	const btns = [
		...document.querySelectorAll('[data-action="cancelEdit"]'),
		...document.querySelectorAll('#btn-cancel-edit')
	];

	const uniq = Array.from(new Set(btns));
	if (!uniq.length) return;

	const show =
		document.body.classList.contains("is-adding") ||
		document.body.classList.contains("is-editing");

	uniq.forEach((btn) => {
		btn.hidden = !show;
		if (show) btn.removeAttribute("hidden");

		btn.style.setProperty("display", show ? "inline-block" : "none", "important");
		btn.style.setProperty("visibility", show ? "visible" : "hidden", "important");
		btn.style.setProperty("opacity", show ? "1" : "0", "important");

		btn.style.setProperty("position", "relative", "important");
		btn.style.setProperty("z-index", "9999", "important");
	});
}


// ===============================
// 追加下書き：終了
// ===============================
/**
 * 追加下書きモードを終了し、上フォームを通常（登録）状態へ戻す
 * - hidden類を初期化
 * - グループタイトル入力を戻す（ロック解除）
 * - 右側入力の readonly/name を戻す（登録として送信対象に戻す）
 * - プレビュー入力を空に
 * - body状態（is-editing / is-adding）を解除
 */
function endDraftAddMode() {
	__pendingAddGroupId = "";
	__pendingAddMode = false;

	const editMode = document.getElementById("editMode");
	const editSnippetId = document.getElementById("editSnippetId");
	const editGroupId = document.getElementById("editGroupId");
	if (editMode) editMode.value = "0";
	if (editSnippetId) editSnippetId.value = "";
	if (editGroupId) editGroupId.value = "";

	const groupTitleInput = document.getElementById("edit-group-title");
	if (groupTitleInput) {
		groupTitleInput.disabled = false;
		groupTitleInput.required = true;
		groupTitleInput.readOnly = false;
		groupTitleInput.value = "";
	}

	const t1 = document.querySelector('[data-role="editTitle"]') || document.getElementById("edit-title");
	const c1 = document.querySelector('[data-role="editCode"]') || document.getElementById("edit-code");
	if (t1) t1.value = "";
	if (c1) c1.value = "";

	const t2 = document.getElementById("title2");
	const c2 = document.getElementById("code2");

	if (t2) {
		t2.readOnly = false;
		t2.setAttribute("name", "title");
	}
	if (c2) {
		c2.readOnly = false;
		c2.setAttribute("name", "code");
	}

	const pt = document.getElementById("preview-title");
	const pc = document.getElementById("preview-code");
	if (pt) pt.value = "";
	if (pc) pc.value = "";

	const rn = document.querySelector('[data-role="rightNormal"]') || document.querySelector('.right-normal');
	const rp = document.querySelector('[data-role="rightPreview"]') || document.querySelector('.right-preview');
	if (rn) rn.style.display = "flex";
	if (rp) rp.style.display = "none";

	const submitBtn =
		document.querySelector('[data-action="submit"]') ||
		document.getElementById("btn-submit");
	if (submitBtn) submitBtn.textContent = "登録";

	const cancelBtn =
		document.querySelector('[data-action="cancelEdit"]') ||
		document.getElementById("btn-cancel-edit");
	if (cancelBtn) cancelBtn.hidden = true;

	document.body.classList.remove("is-editing");
	document.body.classList.remove("is-adding");

	if (typeof syncCancelVisibility === "function") syncCancelVisibility();
}


/**
 * 追加下書きの内容をDBへ保存（SnippetAddServlet）
 * - __pendingAddGroupId が対象
 * - 上限チェック（サーバ409にも対応）
 * - 成功後に draft終了 → reload
 */
async function saveDraftAddToGroup() {
	const contextPath = document.body.dataset.contextPath || "";
	const groupId = __pendingAddGroupId;
	if (!groupId) return;

	const current = getGroupSnippetCount(groupId);
	if (current >= MAX_COLUMNS) {
		alert(`このグループは最大 ${MAX_COLUMNS} 件までです（現在 ${current} 件）`);
		return;
	}

	const titleEl = document.querySelector('[data-role="editTitle"]') || document.getElementById("edit-title");
	const codeEl = document.querySelector('[data-role="editCode"]') || document.getElementById("edit-code");

	const title = titleEl?.value ?? "";
	const code = codeEl?.value ?? "";

	const res = await fetch(`${contextPath}/SnippetAddServlet`, {
		method: "POST",
		headers: { "Content-Type": "application/x-www-form-urlencoded" },
		body:
			"groupId=" + encodeURIComponent(groupId) +
			"&title=" + encodeURIComponent(title) +
			"&code=" + encodeURIComponent(code)
	});

	// サーバ側上限（409 + JSON）を丁寧に表示
	if (!res.ok) {
		const ct = res.headers.get("content-type") || "";
		if (ct.includes("application/json")) {
			const data = await res.json().catch(() => null);
			if (res.status === 409 && data?.error === "limit") {
				alert(`このグループは最大 ${data.max} 件までです（現在 ${data.current} 件）`);
				return;
			}
		}
		const txt = await res.text().catch(() => "");
		console.error("SnippetAddServlet failed:", res.status, txt);
		alert("保存に失敗しました（" + res.status + "）");
		return;
	}

	const data = await res.json().catch(() => null);
	const snippetId = data?.snippetId;
	if (!snippetId) {
		alert("保存はできましたが、IDが取得できませんでした");
		location.reload();
		return;
	}

	// 互換：自動編集用キーは使用しない方針（残ってても消す）
	localStorage.removeItem(STORAGE_AUTO_EDIT_SNIPPET_KEY);

	endDraftAddMode();
	location.reload();
}


// ===============================
// 初期化
// ===============================
/**
 * DOMContentLoadedで各機能を起動
 * - 画面に必要な要素が揃ってから初期化する
 * - form.submit は「追加下書き中」だけ横取りしてSnippetAddServletへ送る
 * - cancelBtn は「追加下書き or 編集」時だけ動く共通処理に寄せる
 */
document.addEventListener('DOMContentLoaded', () => {
	initVerticalResizer();
	initColumnResizers();
	initSnippetGroups();
	initNormalizeButton();
	initDeletedToggle();
	initSnippetReorder();

	updateButtonStates();

	// 追加下書き中のsubmitだけ横取り（通常はサーバフォームのsubmit）
	const form = document.querySelector('[data-role="snippetForm"]') || document.getElementById("snippet-form");
	if (form && !form.dataset.draftAddInit) {
		form.dataset.draftAddInit = "1";
		form.addEventListener("submit", (e) => {
			if (!__pendingAddMode || !__pendingAddGroupId) return;

			e.preventDefault();

			Promise.resolve(saveDraftAddToGroup()).catch((err) => {
				console.error(err);
				alert("通信に失敗しました");
			});
		});
	}

	// キャンセル（追加下書き or 編集）を1つに統合
	const cancelBtn =
		document.querySelector('[data-action="cancelEdit"]') ||
		document.getElementById("btn-cancel-edit");

	if (cancelBtn && !cancelBtn.dataset.cancelUnifiedInit) {
		cancelBtn.dataset.cancelUnifiedInit = "1";

		cancelBtn.addEventListener("click", (e) => {
			const isAdding = document.body.classList.contains("is-adding");
			const isEditing = document.body.classList.contains("is-editing");

			if (!isAdding && !isEditing) return;

			e.preventDefault();
			e.stopPropagation();

			// 追加下書き中は「下書き解除」
			if (isAdding) {
				endDraftAddMode();
				syncCancelVisibility();
				return;
			}

			// 編集中は codeForm-edit.js 側にキャンセル依頼
			document.dispatchEvent(new CustomEvent("codeform:cancelEdit"));
		});
	}
});
