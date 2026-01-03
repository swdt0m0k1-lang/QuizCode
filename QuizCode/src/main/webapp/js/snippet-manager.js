/* ==================================================
   /js/snippet-manager.js  （codeForm / snippetList 共通寄せ版）
   - ゴミ箱モード（is-trash）対応
   - 物理削除は codeForm では行わない（呼ばない）
================================================== */

// ===============================
// 定数
// ===============================
const MAX_COLUMNS = 6;
const MIN_COLUMN_WIDTH = 30;

const STORAGE_GROUP_KEY = "codeForm.selectedGroupId";
const STORAGE_TOGGLE_KEY = "codeForm.deletedToggleMode"; // "showDeleted" / "hideDeleted"
const STORAGE_AUTO_EDIT_SNIPPET_KEY = "codeForm.autoEditSnippetId";


// ===============================
// 上下リサイズ（height方式）
// ===============================
function initVerticalResizer() {
	const resizer = document.querySelector('.vertical-resizer');
	if (!resizer || resizer.dataset.init) return;
	resizer.dataset.init = 'true';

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
	const originalFlex = top.style.flex;

	resizer.addEventListener('mousedown', (e) => {
		isDragging = true;
		startY = e.clientY;
		startHeight = top.getBoundingClientRect().height;

		top.style.flex = '0 0 auto';

		resizer.classList.add('is-dragging');
		document.body.style.cursor = 'row-resize';
		document.body.classList.add('resizing-active');
		e.preventDefault();
	});

	document.addEventListener('mouseup', () => {
		if (!isDragging) return;
		isDragging = false;

		top.style.flex = originalFlex;

		resizer.classList.remove('is-dragging');
		document.body.style.cursor = '';
		document.body.classList.remove('resizing-active');
	});

	document.addEventListener('mousemove', (e) => {
		if (!isDragging) return;

		const deltaY = e.clientY - startY;
		let newHeight = startHeight + deltaY;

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
function initColumnResizers(container = document) {
	if (!initColumnResizers._state) {
		initColumnResizers._state = {
			isDragging: false,
			startX: 0,
			resizer: null,
			leftCol: null,
			rightCol: null,
			leftStartWidth: 0,
			fixedBeforeWidth: 0,
			parentWidth: 0
		};

		document.addEventListener('mousemove', (e) => {
			const st = initColumnResizers._state;
			if (!st.isDragging || !st.resizer || !st.leftCol || !st.rightCol) return;

			const deltaX = e.clientX - st.startX;
			let newLeft = st.leftStartWidth + deltaX;

			if (newLeft < MIN_COLUMN_WIDTH) newLeft = MIN_COLUMN_WIDTH;

			const maxLeft = st.parentWidth - st.fixedBeforeWidth - MIN_COLUMN_WIDTH;
			if (newLeft > maxLeft) newLeft = maxLeft;

			st.leftCol.style.flex = `0 0 ${newLeft}px`;
			st.rightCol.style.flex = '1 1 0';
		});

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

	container.querySelectorAll('.column-resizer').forEach((resizer) => {
		if (resizer.dataset.init) return;
		resizer.dataset.init = 'true';

		resizer.addEventListener('mousedown', (e) => {
			const leftCol = resizer.previousElementSibling;
			const rightCol = resizer.nextElementSibling;
			if (!leftCol || !rightCol) return;

			const parent = resizer.parentElement;
			if (!parent) return;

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

			const st = initColumnResizers._state;
			st.isDragging = true;
			st.startX = e.clientX;
			st.resizer = resizer;
			st.leftCol = leftCol;
			st.rightCol = rightCol;
			st.leftStartWidth = leftCol.getBoundingClientRect().width;
			st.fixedBeforeWidth = fixedBeforeWidth - st.leftStartWidth;
			st.parentWidth = parent.getBoundingClientRect().width;

			document.body.style.cursor = 'col-resize';
			document.body.classList.add('resizing-active');
			e.preventDefault();
		});
	});
}


// ===============================
// 均等幅に再配置
// ===============================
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
function addCodeBlock() {
	if (document.body.classList.contains("is-trash")) return;

	const container = document.getElementById('input-columns');
	if (!container) return;

	const columns = container.querySelectorAll('.code-column');
	if (columns.length >= MAX_COLUMNS) return;

	const resizer = document.createElement('div');
	resizer.className = 'column-resizer';
	container.appendChild(resizer);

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

	// 下（グループ操作）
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

// ゴミ箱モード中は、削除済表示を必ずONにする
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
function initSnippetGroups() {
	if (initSnippetGroups._inited) return;
	initSnippetGroups._inited = true;

	const groups = Array.from(document.querySelectorAll('.snippet-group'));
	if (!groups.length) return;

	//const maxGroups = groups.length;
	//let index = 0;

	const picker =
		document.querySelector('[data-role="groupPicker"]') ||
		document.getElementById('group-picker');

	const display =
		document.querySelector('[data-role="selectedGroup"]') ||
		document.getElementById('selected-group');

	if (!picker || !display) return;

	function getNavType() {
		const nav = performance.getEntriesByType?.("navigation")?.[0];
		return nav?.type || "navigate"; // fallback
	}

	function getFirstVisibleIndex() {
		const i = groups.findIndex(g => g.style.display !== "none");
		return (i >= 0) ? i : 0;
	}

	function normalizeIndexIfHidden() {
		if (groups[index] && groups[index].style.display === "none") {
			index = getFirstVisibleIndex();
		}
	}

	function showGroup(i) {
		// hideDeleted 等で i が隠れてたら救済
		index = i;
		normalizeIndexIfHidden();

		groups.forEach((g, n) => g.classList.toggle('active', n === index));

		const groupId = groups[index].dataset.id;
		display.textContent = '選択中: ' + groupId;

		// ★選択を保存（F5 / 削除 / 復元後に戻す用）
		localStorage.setItem(STORAGE_GROUP_KEY, String(groupId));

		const isTrash = (groups[index].dataset.deleted === "true");
		applyTrashMode(isTrash);

		initColumnResizers(groups[index]);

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

	function updateDisplay() {
		if (picker.value.trim() === '') {
			showGroup(index);
			return;
		}
		const val = parseInt(picker.value, 10);
		const i = groups.findIndex(g => parseInt(g.dataset.id, 10) === val);
		if (i >= 0) showGroup(i);
	}

	picker.addEventListener('wheel', (e) => {
		if (picker.value.trim() !== '') return;
		e.preventDefault();
		index = (index + (e.deltaY > 0 ? 1 : -1) + groups.length) % groups.length;
		updateDisplay();
	}, { passive: false });

	picker.addEventListener('input', updateDisplay);
	picker.addEventListener('focus', updateDisplay);
	picker.addEventListener('blur', updateDisplay);

	// =========================
	// ★初期表示ロジック
	// - 初期アクセス(navigate)は必ず先頭(=1)
	// - reload(F5 / location.reload) のときだけ前回選択を復元
	// =========================
	const navType = getNavType();

	if (navType === "reload") {
		const savedId = localStorage.getItem(STORAGE_GROUP_KEY);
		if (savedId) {
			const savedIndex = groups.findIndex(g => String(g.dataset.id) === String(savedId));
			if (savedIndex >= 0) index = savedIndex;
		}
	} else {
		index = 0; // 初回は必ず1から
	}

	normalizeIndexIfHidden();
	showGroup(index);
}


// ===============================
// スニペット削除（DB反映）
// ===============================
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
		location.reload();
		return;
	}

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
// ★追加/編集に入る前に：上フォームを必ず「2カラム固定」に戻す
// - 左：#edit-title を含む .code-column
// - 右：.right-column（JSPで用意済）
// - resizer は 1本だけ残す
// ===============================
function normalizeInputColumnsToTwoForCodeForm() {
	const columns = document.getElementById("input-columns");
	if (!columns) return;

	const left = document.getElementById("edit-title")?.closest(".code-column");
	if (!left) return;

	const right = columns.querySelector(".right-column");
	if (!right) return;

	// resizer は1本だけにする（なければ作る）
	let resizer = columns.querySelector(".column-resizer");
	if (!resizer) {
		resizer = document.createElement("div");
		resizer.className = "column-resizer";
		columns.insertBefore(resizer, right);
	}

	// 余計な resizer を消す
	columns.querySelectorAll(".column-resizer").forEach((r, idx) => {
		if (idx === 0) return;
		r.remove();
	});

	// 余計な .code-column を消す（left/right以外）
	Array.from(columns.querySelectorAll(":scope > .code-column")).forEach((col) => {
		if (col === left || col === right) return;
		col.remove();
	});

	// 並び順を強制：left -> resizer -> right
	if (columns.firstElementChild !== left) {
		columns.insertBefore(left, columns.firstElementChild);
	}
	if (resizer.parentElement !== columns) {
		columns.insertBefore(resizer, right);
	}
	if (resizer.nextElementSibling !== right) {
		columns.insertBefore(resizer, right);
	}

	// 幅を素直に戻す
	left.style.flex = "1 1 0";
	right.style.flex = "1 1 0";

	// resizer のイベント再付与
	if (typeof initColumnResizers === "function") initColumnResizers(columns);
}


// ===============================
// ★追加：codeForm 内「グループに1件追加」の下書き状態
// - 追加ボタンではDBに触らない
// - 上の「登録(submit)」を押した時だけ SnippetAddServlet へPOSTしてINSERT
// - キャンセルで下書きを破棄（DB未登録なので取り消し不要）
// ===============================
let __pendingAddGroupId = "";   // 追加先グループID（下書き中のみ）
let __pendingAddMode = false;   // trueの時は submit を横取りして insert


// ===============================
// ★スニペット追加 → 追加直後に編集へ（リロード後に自動クリック）
// ===============================
function getGroupSnippetCount(groupId) {
	const groupEl = document.querySelector(`.snippet-group[data-id="${groupId}"]`);
	if (!groupEl) return 0;
	return groupEl.querySelectorAll('[data-role="snippetColumn"]').length;
}

function getActiveGroupTitle() {
	const activeGroup = document.querySelector(".snippet-group.active");
	const titleEl = activeGroup?.querySelector(".group-title");
	if (!titleEl) return "";
	let t = (titleEl.textContent || "").trim();
	t = t.replace(/\(ゴミ箱\)\s*$/, "").trim();
	return t;
}

function startDraftAddToGroup(groupId) {
	if (document.body.classList.contains("is-trash")) return;

	// ★追加開始は「必ず2カラム」へ戻してから（編集と同じスタート地点）
	normalizeInputColumnsToTwoForCodeForm();


	// ★上限チェック（表示上の列数）
	const current = getGroupSnippetCount(groupId);
	if (current >= MAX_COLUMNS) {
		alert(`このグループは最大 ${MAX_COLUMNS} 件までです（現在 ${current} 件）`);
		return;
	}

	__pendingAddGroupId = String(groupId);
	__pendingAddMode = true;

	// 上フォームへ誘導
	const topPane = document.querySelector('[data-role="topPane"]') || document.querySelector(".group1");
	topPane?.scrollIntoView({ behavior: "smooth", block: "start" });

	// hidden（あれば流用）
	const editMode = document.getElementById("editMode");
	const editSnippetId = document.getElementById("editSnippetId");
	const editGroupId = document.getElementById("editGroupId");

	if (editMode) editMode.value = "0";
	if (editSnippetId) editSnippetId.value = "";
	if (editGroupId) editGroupId.value = String(groupId);

	// グループ名は固定（既存グループへ追加）
	const groupTitleInput = document.getElementById("edit-group-title");
	if (groupTitleInput) {
		groupTitleInput.value = getActiveGroupTitle() || groupTitleInput.value || "";
		groupTitleInput.disabled = true;
		groupTitleInput.required = false;
	}

	// 入力は空で開始（空文字でもOK）
	const t1 = document.querySelector('[data-role="editTitle"]') || document.getElementById("edit-title");
	const c1 = document.querySelector('[data-role="editCode"]') || document.getElementById("edit-code");
	if (t1) t1.value = "";
	if (c1) c1.value = "";

	const t2 = document.getElementById("title2");
	const c2 = document.getElementById("code2");
	if (t2) t2.value = "";
	if (c2) c2.value = "";

	// ★追加は right-normal を表示 / right-preview は隠す（状態固定）
	const rn = document.querySelector('[data-role="rightNormal"]') || document.querySelector(".right-normal");
	const rp = document.querySelector('[data-role="rightPreview"]') || document.querySelector(".right-preview");
	if (rn) rn.style.display = "flex";
	if (rp) rp.style.display = "none";



	// ★追加中は「右側」を編集不可＆送信対象外にする
	if (t2) {
		t2.readOnly = true;
		t2.removeAttribute("name"); // ★送信対象から外す
	}
	if (c2) {
		c2.readOnly = true;
		c2.removeAttribute("name");
	}

	// キャンセル表示
	const cancelBtn =
		document.querySelector('[data-action="cancelEdit"]') ||
		document.getElementById("btn-cancel-edit");
	if (cancelBtn) {
		cancelBtn.hidden = false;
		cancelBtn.removeAttribute("hidden");
		cancelBtn.style.display = "";
	}

	// ★追加下書きは editing ではなく adding
	document.body.classList.add("is-adding");
	document.body.classList.remove("is-editing");

	// ★ボタン文言も分かりやすく（任意）
	const submitBtn =
		document.querySelector('[data-action="submit"]') ||
		document.getElementById("btn-submit");
	if (submitBtn) submitBtn.textContent = "追加保存";

	syncCancelVisibility();
}


// 呼び出し側を壊さないため関数名は維持
async function addSnippetAndEdit(groupId) {
	startDraftAddToGroup(groupId);
}


// ===============================
// クリックイベント（data-action 優先 / 旧クラス互換）
// ===============================
document.addEventListener("click", (e) => {
	const actionEl = e.target.closest("[data-action]");
	const action = actionEl?.dataset?.action || "";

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

	// ★追加：編集（橋渡し）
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

		// 余計な表示（deletedラベル等）を除外して文字だけ取る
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

		const payload = {
			snippetId: col.dataset.snippetId || "",
			groupId: col.dataset.groupId || "",
			groupTitle: getTextExcluding(groupTitleEl, "span.deleted"),
			title: getTextExcluding(h4, ".drag-handle, span.deleted"),
			code
		};

		// ★ここが橋渡し：編集の実装は codeForm-edit.js に任せる
		document.dispatchEvent(new CustomEvent("codeform:enterEdit", { detail: payload }));
		return;
	}

	// ---- snippet 操作 ----
	if (action === "addSnippet") {
		e.preventDefault();
		e.stopPropagation();

		if (document.body.classList.contains("is-trash")) return;

		// ★「押したボタン」そのものを確実に取る
		const addBtn = e.target.closest('[data-action="addSnippet"]');

		const column =
			addBtn?.closest('[data-role="snippetColumn"]') ||
			addBtn?.closest(".code-column");

		// ★ボタンの data-group-id を最優先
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
function initSnippetReorder() {
	if (initSnippetReorder._inited) return;
	initSnippetReorder._inited = true;

	let draggingCol = null;
	let parentCols = null;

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

		rebuildResizers(parentCols);
		initColumnResizers(parentCols);

		const ids = Array.from(parentCols.querySelectorAll(":scope > .code-column"))
			.map(c => c.dataset.snippetId)
			.filter(Boolean);

		const groupId = parentCols.querySelector(":scope > .code-column")?.dataset.groupId;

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

		if (document.body.classList.contains("is-editing")) return;
		if (document.body.classList.contains("is-adding")) return;
		if (document.body.classList.contains("is-trash")) return;

		const col = handle.closest(".group2 .code-column");
		const cols = col?.closest(".group2 .code-columns");
		if (!col || !cols) return;

		draggingCol = col;
		parentCols = cols;

		detachResizers(parentCols);
		draggingCol.classList.add("dragging");

		try { handle.setPointerCapture(e.pointerId); } catch (_) { }

		document.addEventListener("pointermove", onPointerMove, { capture: true });
		document.addEventListener("pointerup", onPointerUp, { capture: true });
		document.addEventListener("pointercancel", onPointerUp, { capture: true });

		e.preventDefault();
	}, { passive: false });
}


// ===============================
// 削除済スニペット表示トグル（状態保持つき）
// ===============================
function initDeletedToggle() {
	const btn = document.getElementById('toggle-deleted-btn');
	if (!btn || btn.dataset.init) return;
	btn.dataset.init = 'true';

	const container = document.getElementById('group-container');
	if (!container) return;

	// ★保存済み状態を復元（ゴミ箱中は強制 showDeleted）
	const saved = localStorage.getItem(STORAGE_TOGGLE_KEY);
	btn.dataset.mode = saved || btn.dataset.mode || 'showDeleted';

	const apply = () => {
		// ゴミ箱モード中は強制 showDeleted（保存もしない）
		if (document.body.classList.contains("is-trash")) {
			btn.dataset.mode = 'showDeleted';
		}

		const hideDeleted = btn.dataset.mode === 'hideDeleted';

		const deletedCols = container.querySelectorAll('.code-column.deleted');
		deletedCols.forEach(col => {
			col.style.display = hideDeleted ? 'none' : '';
		});

		const groups = container.querySelectorAll('[data-role="snippetGroup"]');
		groups.forEach(groupEl => {
			if (!hideDeleted) {
				groupEl.style.display = '';
				return;
			}
			const hasVisibleColumn = !!groupEl.querySelector('.code-column:not(.deleted)');
			groupEl.style.display = hasVisibleColumn ? '' : 'none';
		});

		btn.textContent = hideDeleted ? '削除済スニペットを表示' : '削除済スニペットを隠す';

		// ★通常時のみ保存
		if (!document.body.classList.contains("is-trash")) {
			localStorage.setItem(STORAGE_TOGGLE_KEY, btn.dataset.mode);
		}
	};

	btn.addEventListener('click', () => {
		// ゴミ箱中はトグルさせない（迷わせない）
		if (document.body.classList.contains("is-trash")) {
			btn.dataset.mode = 'showDeleted';
			apply();
			return;
		}

		btn.dataset.mode =
			(btn.dataset.mode === 'hideDeleted') ? 'showDeleted' : 'hideDeleted';
		apply();
	});

	const mo = new MutationObserver(() => apply());
	mo.observe(container, { childList: true, subtree: true, attributes: true });

	apply();
}


// ===============================
// resizer を「列の間に必ず1本」になるように再生成
// ===============================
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
function getCancelButton() {
	return (
		document.querySelector('[data-action="cancelEdit"]') ||
		document.getElementById("btn-cancel-edit") ||
		document.querySelector('#btn-cancel-edit') ||
		document.querySelector('.btn-cancel-edit') ||
		document.querySelector('button[name="cancel"]') ||
		document.querySelector('button[type="button"].cancel') ||
		null
	);
}

function syncCancelVisibility() {
	const btns = [
		...document.querySelectorAll('[data-action="cancelEdit"]'),
		...document.querySelectorAll('#btn-cancel-edit')
	];

	// 同じ要素が重複して入るので unique 化
	const uniq = Array.from(new Set(btns));
	if (!uniq.length) return;

	const show =
		document.body.classList.contains("is-adding") ||
		document.body.classList.contains("is-editing");

	uniq.forEach((btn) => {
		// hidden 属性/プロパティ
		btn.hidden = !show;
		if (show) btn.removeAttribute("hidden");

		// ★CSSの display:none を確実に潰す（!important）
		btn.style.setProperty("display", show ? "inline-block" : "none", "important");
		btn.style.setProperty("visibility", show ? "visible" : "hidden", "important");
		btn.style.setProperty("opacity", show ? "1" : "0", "important");

		// 埋もれ対策
		btn.style.setProperty("position", "relative", "important");
		btn.style.setProperty("z-index", "9999", "important");
	});
}





// ===============================
// 初期化
// ===============================
function endDraftAddMode() {
	console.log("endDraftAddMode fired @", new Date().toISOString());

	__pendingAddGroupId = "";
	__pendingAddMode = false;

	// hidden を戻す
	const editMode = document.getElementById("editMode");
	const editSnippetId = document.getElementById("editSnippetId");
	const editGroupId = document.getElementById("editGroupId");
	if (editMode) editMode.value = "0";
	if (editSnippetId) editSnippetId.value = "";
	if (editGroupId) editGroupId.value = "";

	// グループ名：解除＆空に戻す（★追加開始で value を入れたので戻す）
	const groupTitleInput = document.getElementById("edit-group-title");
	if (groupTitleInput) {
		groupTitleInput.disabled = false;
		groupTitleInput.required = true;
		groupTitleInput.readOnly = false;
		groupTitleInput.value = ""; // ★ここが重要
	}

	// 左右入力も下書きキャンセルなので空に戻す（任意だが事故が減る）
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

	// ★追加下書きキャンセル後：右側表示を通常に戻す（後遺症対策）
	const rn =
		document.querySelector('[data-role="rightNormal"]') ||
		document.querySelector('.right-normal');

	const rp =
		document.querySelector('[data-role="rightPreview"]') ||
		document.querySelector('.right-preview');

	if (rn) rn.style.display = "flex";
	if (rp) rp.style.display = "none";



	// 送信ボタン文言を戻す（★追加保存のまま問題の修正）
	const submitBtn =
		document.querySelector('[data-action="submit"]') ||
		document.getElementById("btn-submit");
	if (submitBtn) submitBtn.textContent = "登録";

	// キャンセルは隠す
	const cancelBtn =
		document.querySelector('[data-action="cancelEdit"]') ||
		document.getElementById("btn-cancel-edit");
	if (cancelBtn) cancelBtn.hidden = true;

	// 状態クラスを戻す
	document.body.classList.remove("is-editing");
	document.body.classList.remove("is-adding");

	// 表示同期（あれば）
	if (typeof syncCancelVisibility === "function") syncCancelVisibility();
}


async function saveDraftAddToGroup() {
	const contextPath = document.body.dataset.contextPath || "";
	const groupId = __pendingAddGroupId;
	if (!groupId) return;

	// 念のため上限チェック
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

	// ★追加保存後は編集に入らない（通常モードで戻す）
	localStorage.removeItem(STORAGE_AUTO_EDIT_SNIPPET_KEY);

	endDraftAddMode();
	location.reload();
}

document.addEventListener('DOMContentLoaded', () => {
	initVerticalResizer();
	initColumnResizers();
	initSnippetGroups();
	initNormalizeButton();
	initDeletedToggle();
	initSnippetReorder();

	updateButtonStates();

	// ★下書き追加中だけ submit を横取り
	const form = document.querySelector('[data-role="snippetForm"]') || document.getElementById("snippet-form");
	if (form && !form.dataset.draftAddInit) {
		form.dataset.draftAddInit = "1";
		form.addEventListener("submit", (e) => {
			if (!__pendingAddMode || !__pendingAddGroupId) return;

			// INSERT ルートに確定したら通常送信を止める
			e.preventDefault();

			Promise.resolve(saveDraftAddToGroup()).catch((err) => {
				console.error(err);
				alert("通信に失敗しました");
			});
		});

	}

	// ★キャンセルは1本に統合（adding / editing を見て分岐）
	const cancelBtn =
		document.querySelector('[data-action="cancelEdit"]') ||
		document.getElementById("btn-cancel-edit");

	if (cancelBtn && !cancelBtn.dataset.cancelUnifiedInit) {
		cancelBtn.dataset.cancelUnifiedInit = "1";

		cancelBtn.addEventListener("click", (e) => {
			const isAdding = document.body.classList.contains("is-adding");
			const isEditing = document.body.classList.contains("is-editing");

			// 何もしない状態なら通す（リンク/ボタン想定だが安全）
			if (!isAdding && !isEditing) return;

			e.preventDefault();
			e.stopPropagation();

			// 追加下書きのキャンセル
			if (isAdding) {
				endDraftAddMode();
				syncCancelVisibility();
				return;
			}


			// 編集キャンセル（exitEditMode は後述の 3) で外に出す）
			// ここではカスタムイベントで委譲する（snippet-manager から編集実装に依存しない）
			document.dispatchEvent(new CustomEvent("codeform:cancelEdit"));
		});
	}


	//	// 既存：リロード後に自動 edit
	//	const autoId = localStorage.getItem(STORAGE_AUTO_EDIT_SNIPPET_KEY);
	//	if (autoId) {
	//		localStorage.removeItem(STORAGE_AUTO_EDIT_SNIPPET_KEY);
	//		if (document.body.classList.contains("is-trash")) return;
	//
	//		const col = document.querySelector(
	//			`[data-role="snippetColumn"][data-snippet-id="${autoId}"]`
	//		);
	//
	//		const editBtn = col?.querySelector('[data-action="editSnippet"], .btn-edit-snippet');
	//		if (editBtn) editBtn.click();
	//		else console.warn("auto edit target not found:", autoId);
	//	}


});

