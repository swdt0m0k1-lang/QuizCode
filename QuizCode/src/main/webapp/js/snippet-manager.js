// ===============================
// 定数
// ===============================
const MAX_COLUMNS = 6;
const MIN_COLUMN_WIDTH = 80;

// ===============================
// 上下リサイズ
// ===============================
function initVerticalResizer() {
	const resizer = document.querySelector('.vertical-resizer');
	const codeArea = document.querySelector('.code-area');
	if (!resizer || !codeArea || resizer.dataset.init) return;
	resizer.dataset.init = 'true';

	let isDragging = false;
	let startY = 0;
	let startHeight = 0;

	resizer.addEventListener('mousedown', e => {
		isDragging = true;
		startY = e.clientY;
		startHeight = codeArea.getBoundingClientRect().height;

		document.body.style.cursor = 'row-resize';
		document.body.classList.add('resizing-active');
		e.preventDefault();
	});

	document.addEventListener('mousemove', e => {
		if (!isDragging) return;
		const deltaY = e.clientY - startY;
		let newHeight = startHeight + deltaY;

		const minHeight = 0;
		const maxHeight = window.innerHeight * 0.8;
		newHeight = Math.max(minHeight, Math.min(maxHeight, newHeight));

		codeArea.style.height = `${newHeight}px`;
		codeArea.style.flex = `0 0 ${newHeight}px`;
	});

	document.addEventListener('mouseup', () => {
		if (isDragging) {
			isDragging = false;
			document.body.style.cursor = '';
			document.body.classList.remove('resizing-active');
		}
	});
}

// ===============================
// 左右リサイズ
// ===============================
function initColumnResizers(container = document) {
	container.querySelectorAll('.column-resizer').forEach(resizer => {
		if (resizer.dataset.init) return;
		resizer.dataset.init = 'true';

		let isDragging = false;
		let startX = 0;
		let leftCol, leftWidth;

		resizer.addEventListener('mousedown', e => {
			isDragging = true;
			startX = e.clientX;
			leftCol = resizer.previousElementSibling;
			if (!leftCol) return;
			leftWidth = leftCol.offsetWidth;

			document.body.style.cursor = 'col-resize';
			document.body.classList.add('resizing-active');
			e.preventDefault();
		});

		document.addEventListener('mousemove', e => {
			if (!isDragging) return;
			const deltaX = e.clientX - startX;
			const newWidth = leftWidth + deltaX;
			const parentWidth = resizer.parentElement.offsetWidth;
			if (newWidth > MIN_COLUMN_WIDTH && parentWidth - newWidth > MIN_COLUMN_WIDTH) {
				leftCol.style.flex = `0 0 ${newWidth}px`;
				const rightCol = resizer.nextElementSibling;
				if (rightCol) rightCol.style.flex = '1 1 0';
			}
		});

		document.addEventListener('mouseup', () => {
			isDragging = false;
			document.body.style.cursor = '';
			document.body.classList.remove('resizing-active');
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
	btn?.addEventListener('click', () => {
		const container = document.getElementById('input-columns');
		if (container) normalizeColumnWidths(container);
	});
}

// ===============================
// スニペット管理（ホイール＋表示制御＋個別均等化）
// ===============================
function initSnippetGroups() {
	const groups = Array.from(document.querySelectorAll('.snippet-group'));
	if (!groups.length) return;

	const maxGroups = groups.length; // 最大グループ数
	let index = 0;
	const picker = document.getElementById('group-picker');
	const display = document.getElementById('selected-group');

	function showGroup(i) {
		groups.forEach((g, n) => g.classList.toggle('active', n === i));
		index = i;

		display.textContent = '選択中: ' + groups[i].dataset.id + ' / ' + maxGroups;

		// グループ内のカラムリサイズ初期化
		initColumnResizers(groups[i]);

		// グループ内の「均等化」ボタン初期化
		const btn = groups[i].querySelector('.btn-normalize-columns');
		if (btn) {
			btn.addEventListener('click', () => normalizeColumnWidths(groups[i]));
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
// スニペット削除（論理削除）
// ===============================
document.addEventListener('click', async (e) => {

	if (!e.target.classList.contains('btn-delete-snippet')) return;

	const column = e.target.closest('.code-column');
	if (!column) return;

	const snippetId = column.dataset.snippetId;
	if (!snippetId) return;

	if (column.classList.contains('deleted')) return;
	if (!confirm('このスニペットを削除しますか？')) return;

	const contextPath = document.body.dataset.contextPath || '';

	try {
		const res = await fetch(`${contextPath}/SnippetDeleteServlet`, {
			method: 'POST',
			headers: {
				'Content-Type': 'application/x-www-form-urlencoded'
			},
			body: 'snippetId=' + encodeURIComponent(snippetId)
		});

		if (!res.ok) {
			throw new Error(`削除失敗 status=${res.status}`);
		}

		// ===== UI論理削除 =====
		column.classList.add('deleted');

		const actions = column.querySelector('.snippet-actions');
		if (actions) {
			actions.innerHTML = `
			    <button type="button" class="btn-restore-snippet">復元</button>
			`;
		}

		const title = column.querySelector('h4');
		if (title && !title.querySelector('.deleted')) {
			const span = document.createElement('span');
			span.className = 'deleted';
			span.textContent = ' (削除済)';
			title.appendChild(span);
		}

		console.log('UI + DB 論理削除 完了');

	} catch (err) {
		alert(err.message);
		console.error(err);
	}
});

// ===============================
// スニペット復元
// ===============================
document.addEventListener('click', async (e) => {

	if (!e.target.classList.contains('btn-restore-snippet')) return;

	const column = e.target.closest('.code-column');
	if (!column) return;

	const snippetId = column.dataset.snippetId;
	if (!snippetId) return;

	if (!confirm('このスニペットを復元しますか？')) return;

	const contextPath = document.body.dataset.contextPath || '';

	try {
		const res = await fetch(`${contextPath}/SnippetRestoreServlet`, {
			method: 'POST',
			headers: {
				'Content-Type': 'application/x-www-form-urlencoded'
			},
			body: 'snippetId=' + encodeURIComponent(snippetId)
		});

		if (!res.ok) throw new Error('復元に失敗しました');

		// ===== UI復元 =====
		column.classList.remove('deleted');

		// (削除済) 表示を除去
		column.querySelector('.deleted')?.remove();

		// 操作ボタン復活
		const actions = column.querySelector('.snippet-actions');
		actions.innerHTML = `
            <button type="button" class="btn-edit-snippet">編集</button>
            <button type="button" class="btn-delete-snippet">削除</button>
        `;

		console.log('UI + DB 復元 完了');

	} catch (err) {
		alert(err.message);
		console.error(err);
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

	document.querySelector('.code-btn.plus')?.addEventListener('click', addCodeBlock);
	document.querySelector('.code-btn.minus')?.addEventListener('click', removeCodeBlock);

	updateButtonStates();
});
