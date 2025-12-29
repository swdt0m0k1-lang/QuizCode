// ===============================
// 定数
// ===============================
const MAX_COLUMNS = 6;
const MIN_COLUMN_WIDTH = 30;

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

	if (addBtn) {
		addBtn.disabled = cols.length >= MAX_COLUMNS;
		addBtn.style.opacity = addBtn.disabled ? '0.3' : '1';
	}
	if (removeBtn) {
		removeBtn.disabled = cols.length <= 1;
		removeBtn.style.opacity = removeBtn.disabled ? '0.3' : '1';
	}
}

function initNormalizeButton() {
	// 旧: id="btn-normalize-columns" 依存をやめる
	// 新: data-action="normalizeColumns" を優先（id/クラスは互換で残す）
	const btn =
		document.querySelector('[data-action="normalizeColumns"]') ||
		document.getElementById('btn-normalize-columns');

	if (!btn || btn.dataset.init) return;
	btn.dataset.init = 'true';

	btn.addEventListener('click', () => {
		const container = document.getElementById('input-columns');
		if (container) normalizeColumnWidths(container);
	});
}


// WebContent/js/snippet-manager.js
// ===============================
// グループ表示（既存）
// ===============================
function initSnippetGroups() {
	if (initSnippetGroups._inited) return;
	initSnippetGroups._inited = true;

	const groups = Array.from(document.querySelectorAll('.snippet-group'));
	if (!groups.length) return;

	const maxGroups = groups.length;
	let index = 0;

	const picker =
		document.querySelector('[data-role="groupPicker"]') ||
		document.getElementById('group-picker');

	const display =
		document.querySelector('[data-role="selectedGroup"]') ||
		document.getElementById('selected-group');

	if (!picker || !display) return;

	function showGroup(i) {
		groups.forEach((g, n) => g.classList.toggle('active', n === i));
		index = i;

		const groupId = groups[i].dataset.id;
		display.textContent = '選択中: ' + groupId + ' / ' + maxGroups;

		// このグループ内だけに左右リサイザーを付与
		initColumnResizers(groups[i]);

		// ★ここが修正点：
		// 「このグループ内の均等化ボタン」だけ拾う（data-action優先、互換で旧classも見る）
		const normalizeBtn =
			groups[i].querySelector('[data-action="normalizeGroupColumns"]') ||
			groups[i].querySelector('.btn-normalize-columns');

		// ★作用対象も「このグループの columns」だけに限定する
		const colsContainer =
			groups[i].querySelector('[data-role="groupColumns"]') ||
			groups[i].querySelector('.code-columns');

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

	showGroup(index);
}


// ===============================
// スニペット削除 / 復元（DB反映）
// ※ Servletはパラメータ名 "snippetId" を要求
// ===============================
async function deleteSnippet(column) {
	const contextPath = document.body.dataset.contextPath || "";
	const snippetId = column?.dataset?.snippetId;
	if (!snippetId) throw new Error("deleteSnippet: snippetId not found");

	const res = await fetch(`${contextPath}/SnippetDeleteServlet`, {
		method: "POST",
		headers: { "Content-Type": "application/x-www-form-urlencoded" },
		body: "snippetId=" + encodeURIComponent(snippetId)
	});

	// DeleteServletは 204 を返す設計
	if (!res.ok) throw new Error("SnippetDeleteServlet failed: " + res.status);

	location.reload();
}

async function restoreSnippet(column) {
	const contextPath = document.body.dataset.contextPath || "";
	const snippetId = column?.dataset?.snippetId;
	if (!snippetId) throw new Error("restoreSnippet: snippetId not found");

	const res = await fetch(`${contextPath}/SnippetRestoreServlet`, {
		method: "POST",
		headers: { "Content-Type": "application/x-www-form-urlencoded" },
		body: "snippetId=" + encodeURIComponent(snippetId)
	});

	// RestoreServletは 200 を返す設計
	if (!res.ok) throw new Error("SnippetRestoreServlet failed: " + res.status);

	location.reload();
}


// ===============================
// グループ削除（選択中）
// ===============================
async function deleteSelectedGroup() {
	const contextPath = document.body.dataset.contextPath || "";

	// 表示中（active）のグループを優先
	const activeGroup = document.querySelector(".snippet-group.active");
	let groupId = activeGroup?.dataset?.id;

	// active がなければ picker の値
	if (!groupId) {
		const picker = document.getElementById("group-picker");
		groupId = picker?.value?.trim();
	}

	if (!groupId) {
		alert("削除するグループが選択されていません");
		return;
	}

	if (!confirm(`グループID ${groupId} を削除しますか？`)) return;

	const res = await fetch(`${contextPath}/SnippetGroupDeleteServlet`, {
		method: "POST",
		headers: { "Content-Type": "application/x-www-form-urlencoded" },
		body: "groupId=" + encodeURIComponent(groupId)
	});

	// 成功は 204 No Content
	if (!res.ok) {
		throw new Error("SnippetGroupDeleteServlet failed: " + res.status);
	}

	location.reload();
}


// ===============================
// クリックイベント（data-action 優先 / 旧クラス互換）
// ===============================
document.addEventListener("click", (e) => {
	// 1) data-action を最優先
	const actionEl = e.target.closest("[data-action]");
	const action = actionEl?.dataset?.action || "";

	// 2) 旧クラス互換（data-action が付いてない場合でも動く）
	const isDeleteGroup = !!e.target.closest(".btn-delete-group");
	const isDeleteSnippet = !!e.target.closest(".btn-delete-snippet");
	const isRestoreSnippet = !!e.target.closest(".btn-restore-snippet");

	// ---- group 操作 ----
	if (action === "deleteGroup" || isDeleteGroup) {
		Promise.resolve(deleteSelectedGroup()).catch(console.error);
		return;
	}

	// ---- snippet 操作 ----
	if (action === "deleteSnippet" || isDeleteSnippet) {
		const column = e.target.closest(".code-column");
		if (!column) return;
		Promise.resolve(deleteSnippet(column)).catch(console.error);
		return;
	}

	if (action === "restoreSnippet" || isRestoreSnippet) {
		const column = e.target.closest(".code-column");
		if (!column) return;
		Promise.resolve(restoreSnippet(column)).catch(console.error);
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
	// normalizeColumns は initNormalizeButton() が click を張るのでここでは不要
});


// ===============================
// スニペット並び替え（group2）【修正版】
// - Pointer Events で「掴み」を安定
// - ドラッグ中は resizer を外す（並び替え対象を code-column のみに）
// - ドロップ時：UI復元 → 保存（保存失敗でもUIは維持）
// - 見た目が動かない場合の保険：code-columns を横並び化
// ===============================
function initSnippetReorder() {
	if (initSnippetReorder._inited) return;
	initSnippetReorder._inited = true;

	let draggingCol = null;
	let parentCols = null;

	// ★保険：group2 の .code-columns が横並びでないと「入れ替えても見えない」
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

		if (before) {
			parentCols.insertBefore(draggingCol, targetCol);
		} else {
			parentCols.insertBefore(draggingCol, targetCol.nextElementSibling);
		}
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

		// 編集モード中は並び替え禁止
		if (document.body.classList.contains("is-editing")) return;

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
// 削除済スニペット表示トグル（既存）＋ グループ自動スキップ（追加）
//  - 表示モード：今まで通り（削除済も含めて全部表示）
//  - 隠すモード：削除済（TRUE）を隠す ＋ 結果0本のグループは非表示
//      * 全TRUEグループ → 非表示
//      * 登録0件グループ → 非表示
// ===============================
function initDeletedToggle() {
	const btn = document.getElementById('toggle-deleted-btn');
	if (!btn || btn.dataset.init) return;
	btn.dataset.init = 'true';

	const container = document.getElementById('group-container');
	if (!container) return;

	// mode: "showDeleted" | "hideDeleted"
	btn.dataset.mode = btn.dataset.mode || 'showDeleted';

	const apply = () => {
		const hideDeleted = btn.dataset.mode === 'hideDeleted';

		// 1) まず「削除済スニペット（TRUE）を隠す/表示する」＝今までの機能
		const deletedCols = container.querySelectorAll('.code-column.deleted');
		deletedCols.forEach(col => {
			col.style.display = hideDeleted ? 'none' : '';
		});

		// 2) 追加：隠すモードのときだけ、表示できる列が0本のグループを丸ごと非表示
		const groups = container.querySelectorAll('[data-role="snippetGroup"]');
		groups.forEach(groupEl => {
			if (!hideDeleted) {
				// 表示モード：今まで通り（グループも必ず表示）
				groupEl.style.display = '';
				return;
			}

			// 隠すモード：
			// 表示対象 = 「削除済ではない code-column」が1つでもあるグループ
			// ・全TRUE → 0本 → 非表示
			// ・0件   → 0本 → 非表示
			const hasVisibleColumn = !!groupEl.querySelector('.code-column:not(.deleted)');
			groupEl.style.display = hasVisibleColumn ? '' : 'none';
		});

		// ボタン文言（好きに変えてOK）
		btn.textContent = hideDeleted ? '削除済スニペットを表示' : '削除済スニペットを隠す';
	};

	btn.addEventListener('click', () => {
		btn.dataset.mode =
			(btn.dataset.mode === 'hideDeleted') ? 'showDeleted' : 'hideDeleted';
		apply();
	});

	// 削除/復元/追加でDOMが変わっても追従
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
// DB保存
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
// 初期化
// ===============================
document.addEventListener('DOMContentLoaded', () => {
	initVerticalResizer();
	initColumnResizers();
	initSnippetGroups();
	initNormalizeButton();
	initDeletedToggle();
	initSnippetReorder();

	updateButtonStates();
});
