// ===============================
// 定数
// ===============================
const MAX_COLUMNS = 6;
const MIN_COLUMN_WIDTH = 30;

// ===============================
// 上下リサイズ（height方式）
// resizer: .vertical-resizer
// top: data-target で指定（例 ".group1" / ".code-area"）
// ===============================
function initVerticalResizer() {
	const resizer = document.querySelector('.vertical-resizer');
	if (!resizer || resizer.dataset.init) return;
	resizer.dataset.init = 'true';

	const page = document.querySelector('.page');
	if (!page) return;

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

	// ★元のflexを退避（あとで戻せるように）
	const originalFlex = top.style.flex;

	resizer.addEventListener('mousedown', (e) => {
		isDragging = true;

		startY = e.clientY;
		startHeight = top.getBoundingClientRect().height;

		// ★flex:1 が効いてズレるのを防ぐ
		top.style.flex = '0 0 auto';

		resizer.classList.add('is-dragging');
		document.body.style.cursor = 'row-resize';
		document.body.classList.add('resizing-active');
		e.preventDefault();
	});

	document.addEventListener('mouseup', () => {
		if (!isDragging) return;
		isDragging = false;

		// ★必要なら戻す（戻したくないならこの2行は消してOK）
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

		// ★上限は viewport 基準の方がブレない（pageが伸びる可能性を排除）
		const maxHeight = window.innerHeight - resizerH - minBottom;

		if (newHeight < 0) newHeight = 0;
		if (newHeight > maxHeight) newHeight = maxHeight;

		top.style.height = newHeight + 'px';
	});
}


// ===============================
// 左右リサイズ（左側のリサイザー位置を動かさない版）
// - 掴んだresizerより左の列は「その時点のpx幅」に固定
// - 影響は「掴んだ境界の左右2列」だけ
// ===============================
function initColumnResizers(container = document) {
	// documentリスナーは1回だけ
	if (!initColumnResizers._state) {
		initColumnResizers._state = {
			isDragging: false,
			startX: 0,
			resizer: null,
			leftCol: null,
			rightCol: null,
			leftStartWidth: 0,
			fixedBeforeWidth: 0, // 左側（leftColより前）の合計固定幅
			parentWidth: 0
		};

		document.addEventListener('mousemove', (e) => {
			const st = initColumnResizers._state;
			if (!st.isDragging || !st.resizer || !st.leftCol || !st.rightCol) return;

			const deltaX = e.clientX - st.startX;

			// leftCol の新しい幅（px）
			let newLeft = st.leftStartWidth + deltaX;

			// 制約：leftCol 最小幅
			if (newLeft < MIN_COLUMN_WIDTH) newLeft = MIN_COLUMN_WIDTH;

			// 制約：rightCol に最低 MIN_COLUMN_WIDTH を残す
			// parentWidth から「左側固定分 + newLeft」を引いた残りが rightCol の最大可用
			const maxLeft = st.parentWidth - st.fixedBeforeWidth - MIN_COLUMN_WIDTH;
			if (newLeft > maxLeft) newLeft = maxLeft;

			// leftCol を固定幅で反映（右は残りを取らせる）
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

	// resizerごとの mousedown だけ付ける
	container.querySelectorAll('.column-resizer').forEach((resizer) => {
		if (resizer.dataset.init) return;
		resizer.dataset.init = 'true';

		resizer.addEventListener('mousedown', (e) => {
			const leftCol = resizer.previousElementSibling;
			const rightCol = resizer.nextElementSibling;
			if (!leftCol || !rightCol) return;

			const parent = resizer.parentElement;
			if (!parent) return;

			// ★ここがポイント：
			// resizer より左側の「すべての code-column」を現在幅(px)で固定して、
			// 左側のリサイザーが動かないようにする
			let fixedBeforeWidth = 0;
			const children = Array.from(parent.children);
			for (const el of children) {
				if (el === resizer) break;
				if (el.classList && el.classList.contains('code-column')) {
					const w = el.getBoundingClientRect().width;
					el.style.flex = `0 0 ${w}px`; // 固定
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
			st.fixedBeforeWidth = fixedBeforeWidth - st.leftStartWidth; // leftCol“より前”の合計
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
	const cols = container.querySelectorAll('.code-column');
	if (!cols.length) return;
	cols.forEach(col => {
		col.style.flex = '1 1 0';
		col.style.width = 'auto';
	});
}

// ===============================
// ブロック追加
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

// ===============================
// ブロック削除
// ===============================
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

// ===============================
// ボタン状態更新
// ===============================
function updateButtonStates() {
	const cols = document.querySelectorAll('#input-columns .code-column');
	const addBtn = document.querySelector('.code-btn.plus');
	const removeBtn = document.querySelector('.code-btn.minus');

	if (addBtn) {
		addBtn.disabled = cols.length >= MAX_COLUMNS;
		addBtn.style.opacity = addBtn.disabled ? '0.3' : '1';
	}
	if (removeBtn) {
		removeBtn.disabled = cols.length <= 1;
		removeBtn.style.opacity = removeBtn.disabled ? '0.3' : '1';
	}
}

// ===============================
// メイン入力エリアの均等化ボタン
// ===============================
function initNormalizeButton() {
	const btn = document.getElementById('btn-normalize-columns');
	if (!btn || btn.dataset.init) return;
	btn.dataset.init = 'true';

	btn.addEventListener('click', () => {
		const container = document.getElementById('input-columns');
		if (container) normalizeColumnWidths(container);
	});
}


// ===============================
// スニペット管理（ホイール＋表示制御＋個別均等化）
// ===============================
function initSnippetGroups() {
	if (initSnippetGroups._inited) return; // ★追加
	initSnippetGroups._inited = true;      // ★追加

	const groups = Array.from(document.querySelectorAll('.snippet-group'));
	if (!groups.length) return;

	const maxGroups = groups.length;
	let index = 0;
	const picker = document.getElementById('group-picker');
	const display = document.getElementById('selected-group');

	function showGroup(i) {
		groups.forEach((g, n) => g.classList.toggle('active', n === i));
		index = i;
		display.textContent = '選択中: ' + groups[i].dataset.id + ' / ' + maxGroups;

		initColumnResizers(groups[i]);

		const btn = groups[i].querySelector('.btn-normalize-columns');
		if (btn) {
			// ★上書きにして多重登録を防ぐ（showGroupが何回呼ばれても1つだけ）
			btn.onclick = () => normalizeColumnWidths(groups[i]);
		}
	}

	function updateDisplay() {
		if (picker.value.trim() === '') {
			showGroup(index);
		} else {
			const val = parseInt(picker.value, 10);
			const i = groups.findIndex(g => parseInt(g.dataset.id) === val);
			if (i >= 0) showGroup(i);
		}
	}

	picker.addEventListener('wheel', e => {
		if (picker.value.trim() !== '') return;
		e.preventDefault();
		index = (index + (e.deltaY > 0 ? 1 : -1) + groups.length) % groups.length;
		updateDisplay();
	});

	picker.addEventListener('input', updateDisplay);
	picker.addEventListener('focus', updateDisplay);
	picker.addEventListener('blur', updateDisplay);

	showGroup(index);
}

// ===============================
// 個別スニペット削除（論理削除）
// ===============================
async function deleteSnippet(column) {
	if (!column) return;
	const snippetId = column.dataset.snippetId;
	if (!snippetId || column.classList.contains('deleted')) return;
	if (!confirm('このスニペットを削除しますか？')) return;

	const contextPath = document.body.dataset.contextPath || '';
	const res = await fetch(`${contextPath}/SnippetDeleteServlet`, {
		method: 'POST',
		headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
		body: 'snippetId=' + encodeURIComponent(snippetId)
	});
	if (!res.ok) throw new Error(`削除失敗 status=${res.status}`);

	column.classList.add('deleted');
	const actions = column.querySelector('.snippet-actions');
	if (actions) actions.innerHTML = `<button type="button" class="btn-restore-snippet">復元</button>`;
	const title = column.querySelector('h4');
	if (title && !title.querySelector('.deleted')) {
		const span = document.createElement('span');
		span.className = 'deleted';
		span.textContent = ' (削除済)';
		title.appendChild(span);
	}
}

// ===============================
// 選択中グループを削除（修正版：二重バインド防止付き）
// ===============================
document.addEventListener('DOMContentLoaded', () => {
	const deleteGroupBtn = document.querySelector('.btn-delete-group');
	const groupPicker = document.getElementById('group-picker');
	const selectedGroupDisplay = document.getElementById('selected-group');

	// ★追加：二重バインド防止
	if (!deleteGroupBtn || deleteGroupBtn.dataset.init) return;
	deleteGroupBtn.dataset.init = 'true';

	deleteGroupBtn.addEventListener('click', async () => {
		let groupId;

		// ① 入力値がある場合は優先
		if (groupPicker?.value.trim() !== '') {
			groupId = parseInt(groupPicker.value, 10);
		}

		// ② 入力値がない場合は「選択中: ○」から抽出
		if (!groupId || isNaN(groupId)) {
			const match = selectedGroupDisplay.textContent.match(/選択中:\s*(\d+)/);
			if (match) groupId = parseInt(match[1], 10);
		}

		if (!groupId || isNaN(groupId)) {
			alert('削除するグループIDが選択されていません');
			return;
		}

		if (!confirm(`グループID ${groupId} のスニペットをすべて削除しますか？`)) return;

		const contextPath = document.body.dataset.contextPath || '';
		try {
			const res = await fetch(`${contextPath}/SnippetGroupDeleteServlet`, {
				method: 'POST',
				headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
				body: 'groupId=' + encodeURIComponent(groupId)
			});

			if (!res.ok) throw new Error(`削除失敗 status=${res.status}`);

			// UI 側も論理削除
			const columns = document.querySelectorAll(`.code-column[data-group-id='${groupId}']`);
			columns.forEach(col => {
				if (!col.classList.contains('deleted')) {
					col.classList.add('deleted');

					const actions = col.querySelector('.snippet-actions');
					if (actions) {
						actions.innerHTML = `<button type="button" class="btn-restore-snippet">復元</button>`;
					}

					const title = col.querySelector('h4');
					if (title && !title.querySelector('.deleted')) {
						const span = document.createElement('span');
						span.className = 'deleted';
						span.textContent = ' (削除済)';
						title.appendChild(span);
					}
				}
			});

			alert(`グループID ${groupId} のスニペットをすべて削除しました`);
		} catch (err) {
			alert(err.message);
			console.error(err);
		}
	});
});



// ===============================
// 個別スニペット復元
// ===============================
async function restoreSnippet(column) {
	if (!column) return;
	const snippetId = column.dataset.snippetId;
	if (!snippetId) return;
	if (!confirm('このスニペットを復元しますか？')) return;

	const contextPath = document.body.dataset.contextPath || '';
	const res = await fetch(`${contextPath}/SnippetRestoreServlet`, {
		method: 'POST',
		headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
		body: 'snippetId=' + encodeURIComponent(snippetId)
	});
	if (!res.ok) throw new Error('復元に失敗しました');

	column.classList.remove('deleted');
	column.querySelector('.deleted')?.remove();
	const actions = column.querySelector('.snippet-actions');
	actions.innerHTML = `
        <button type="button" class="btn-edit-snippet">編集</button>
        <button type="button" class="btn-delete-snippet">削除</button>
    `;
}

// ===============================
// 論理削除スニペット表示/非表示切替
// ===============================
function initDeletedToggle() {
	const toggleDeletedBtn = document.getElementById('toggle-deleted-btn');
	if (!toggleDeletedBtn || toggleDeletedBtn.dataset.init) return;
	toggleDeletedBtn.dataset.init = 'true';

	let showDeleted = true; // 初期は表示状態

	// 初期表示状態を反映
	document.querySelectorAll('.code-column.deleted').forEach(col => {
		col.style.display = showDeleted ? 'flex' : 'none';
	});
	toggleDeletedBtn.textContent = showDeleted ? '削除済スニペットを隠す' : '削除済スニペットを表示';

	toggleDeletedBtn.addEventListener('click', () => {
		showDeleted = !showDeleted;
		document.querySelectorAll('.code-column.deleted').forEach(col => {
			col.style.display = showDeleted ? 'flex' : 'none';
		});
		// ボタンラベルも切り替え
		toggleDeletedBtn.textContent = showDeleted ? '削除済スニペットを隠す' : '削除済スニペットを表示';
	});
}


// ===============================
// クリックイベント集約
// ===============================
document.addEventListener('click', e => {
	const column = e.target.closest('.code-column');

	if (e.target.classList.contains('btn-delete-snippet')) {
		deleteSnippet(column).catch(console.error);
		return;
	}

	if (e.target.classList.contains('btn-restore-snippet')) {
		restoreSnippet(column).catch(console.error);
		return;
	}

});

// ===============================
// 初期化
// ===============================
document.addEventListener('DOMContentLoaded', () => {
	initVerticalResizer();
	initColumnResizers();
	initSnippetGroups();
	initNormalizeButton();
	initDeletedToggle();

	document.querySelector('.code-btn.plus')?.addEventListener('click', addCodeBlock);
	document.querySelector('.code-btn.minus')?.addEventListener('click', removeCodeBlock);

	updateButtonStates();
});
