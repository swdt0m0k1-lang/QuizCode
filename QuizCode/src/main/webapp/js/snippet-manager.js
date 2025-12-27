// ===============================
// 上下リサイズ（修正版）
// ===============================
function initVerticalResizer() {
	const resizer = document.querySelector('.vertical-resizer');
	const codeArea = document.querySelector('.code-area');

	if (!resizer || !codeArea) return;
	if (resizer.dataset.initialized) return;
	resizer.dataset.initialized = 'true';

	let isDragging = false;
	let startY = 0;
	let startHeight = 0;

	resizer.addEventListener('mousedown', (e) => {
		isDragging = true;
		startY = e.clientY;
		startHeight = codeArea.getBoundingClientRect().height;

		document.body.style.cursor = 'row-resize';
		document.body.classList.add('resizing-active'); // 全体の選択解除用
		e.preventDefault();
	});

	document.addEventListener('mousemove', (e) => {
		if (!isDragging) return;

		const deltaY = e.clientY - startY;
		let newHeight = startHeight + deltaY;

		// 制限値の設定
		const minHeight = 150;
		const maxHeight = window.innerHeight * 0.8;
		newHeight = Math.max(minHeight, Math.min(maxHeight, newHeight));

		// heightとflex-basis両方に適用することで、flexレイアウト崩れを防ぐ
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
// 左右リサイズ（修正版）
// ===============================
function initColumnResizers() {
	document.querySelectorAll('.column-resizer').forEach(resizer => {
		if (resizer.dataset.initialized) return;
		resizer.dataset.initialized = 'true';

		let isDragging = false;
		let startX = 0;
		let leftWidth = 0;
		let leftCol, rightCol;

		resizer.addEventListener('mousedown', (e) => {
			isDragging = true;
			startX = e.clientX;
			leftCol = resizer.previousElementSibling;
			rightCol = resizer.nextElementSibling;
			leftWidth = leftCol.offsetWidth;

			document.body.style.cursor = 'col-resize';
			document.body.classList.add('resizing-active');
			e.preventDefault();
		});

		document.addEventListener('mousemove', (e) => {
			if (!isDragging) return;

			const deltaX = e.clientX - startX;
			const newLeftWidth = leftWidth + deltaX;

			// 最小幅の制限
			if (newLeftWidth > 80 && (resizer.parentElement.offsetWidth - newLeftWidth) > 80) {
				leftCol.style.flex = `0 0 ${newLeftWidth}px`;
				rightCol.style.flex = `1 1 0`; // 右側は残りを埋める
			}
		});

		document.addEventListener('mouseup', () => {
			isDragging = false;
			document.body.style.cursor = '';
			document.body.classList.remove('resizing-active');
		});
	});
}

// 初期化実行
document.addEventListener('DOMContentLoaded', () => {
	initVerticalResizer();
	initColumnResizers();
	// 他の初期化（initSnippetGroups等）もここに
});
// ===============================
// 左右リサイズ（汎用）
// ===============================
//function initColumnResizers() {
//	document.querySelectorAll('.column-resizer').forEach(resizer => {
//		if (resizer.dataset.initialized) return;
//		resizer.dataset.initialized = true;
//
//		let dragging = false, prevX = 0, leftCol, rightCol;
//
//		resizer.addEventListener('mousedown', e => {
//			dragging = true;
//			prevX = e.clientX;
//			leftCol = resizer.previousElementSibling;
//			rightCol = resizer.nextElementSibling;
//			document.body.style.cursor = 'col-resize';
//			document.body.style.userSelect = 'none';
//		});
//
//		document.addEventListener('mousemove', e => {
//			if (!dragging) return;
//			const deltaX = e.clientX - prevX;
//			const leftWidth = leftCol.offsetWidth + deltaX;
//			const rightWidth = rightCol.offsetWidth - deltaX;
//			if (leftWidth < 80 || rightWidth < 80) return;
//			leftCol.style.flex = `0 0 ${leftWidth}px`;
//			rightCol.style.flex = `0 0 ${rightWidth}px`;
//			prevX = e.clientX;
//		});
//
//		document.addEventListener('mouseup', () => {
//			dragging = false;
//			document.body.style.cursor = '';
//			document.body.style.userSelect = '';
//		});
//	});
//}
// ===============================
// 上下リサイズ（確定版）
// ===============================
//function initVerticalResizer() {
//
//	const resizer = document.querySelector('.vertical-resizer');
//	const codeArea = document.querySelector('.code-area');
//
//	if (!resizer || !codeArea) return;
//
//	// 二重初期化防止
//	if (resizer.dataset.initialized) return;
//	resizer.dataset.initialized = 'true';
//
//	let dragging = false;
//	let startY = 0;
//	let startHeight = 0;
//
//	const MIN_HEIGHT = 150;
//
//	resizer.addEventListener('mousedown', e => {
//		dragging = true;
//		startY = e.clientY;
//		startHeight = codeArea.offsetHeight;
//
//		document.body.style.cursor = 'row-resize';
//		document.body.style.userSelect = 'none';
//		e.preventDefault();
//	});
//
//	document.addEventListener('mousemove', e => {
//		if (!dragging) return;
//
//		const maxHeight = window.innerHeight * 0.8;
//		let newHeight = startHeight + (e.clientY - startY);
//		newHeight = Math.max(MIN_HEIGHT, Math.min(maxHeight, newHeight));
//
//		codeArea.style.height = newHeight + 'px';
//	});
//
//	document.addEventListener('mouseup', () => {
//		if (!dragging) return;
//
//		dragging = false;
//		document.body.style.cursor = '';
//		document.body.style.userSelect = '';
//	});
//}
// ===============================
// 上下リサイズ
// ===============================
//function initVerticalResizer() {
//	const resizer = document.querySelector('.resizer');
//	const codeArea = document.querySelector('.code-area');
//	const page = document.querySelector('.page');
//	if (!resizer || !codeArea || !page) return;
//
//	let isDragging = false, startY = 0, startHeight = 0;
//
//	resizer.addEventListener('mousedown', e => {
//		isDragging = true;
//		startY = e.clientY;
//		startHeight = codeArea.offsetHeight;
//		document.body.style.cursor = 'row-resize';
//		document.body.style.userSelect = 'none';
//	});
//
//	document.addEventListener('mousemove', e => {
//		if (!isDragging) return;
//		let newHeight = startHeight + (e.clientY - startY);
//		const min = page.clientHeight * 0.15;
//		const max = page.clientHeight * 0.85;
//		newHeight = Math.max(min, Math.min(max, newHeight));
//		codeArea.style.height = newHeight + 'px';
//	});
//
//	document.addEventListener('mouseup', () => {
//		isDragging = false;
//		document.body.style.cursor = '';
//		document.body.style.userSelect = '';
//	});
//}
//
//
//document.addEventListener('DOMContentLoaded', () => {
//
//	const resizer = document.querySelector('.vertical-resizer');
//	const codeArea = document.querySelector('.code-area');
//
//	if (!resizer || !codeArea) return;
//
//	let dragging = false;
//	let startY = 0;
//	let startHeight = 0;
//
//	const MIN_HEIGHT = 150;
//	const MAX_HEIGHT = window.innerHeight * 0.8;
//
//	resizer.addEventListener('mousedown', e => {
//		dragging = true;
//		startY = e.clientY;
//		startHeight = codeArea.offsetHeight;
//
//		document.body.style.cursor = 'row-resize';
//		document.body.style.userSelect = 'none';
//		e.preventDefault();
//	//});
//
//	document.addEventListener('mousemove', e => {
//	//	if (!dragging) return;
//
//		let newHeight = startHeight + (e.clientY - startY);
//	//	newHeight = Math.max(MIN_HEIGHT, Math.min(MAX_HEIGHT, newHeight));
//
//		codeArea.style.height = newHeight + 'px';
//	});
//
//	document.addEventListener('mouseup', () => {
//		if (!dragging) return;
//
//		dragging = false;
//		document.body.style.cursor = '';
//		document.body.style.userSelect = '';
//	});
//});


// ===============================
// 均等幅に再配置
// ===============================
function normalizeColumnWidths(container) {
	const columns = container.querySelectorAll('.code-column');
	if (!columns.length) return;
	const width = 100 / columns.length;
	columns.forEach(col => col.style.flex = `0 0 ${width}%`);
}

// ===============================
// ブロック追加（最大6までに制限）
// ===============================
function addCodeBlock() {
	const container = document.getElementById('input-columns');
	if (!container) return;

	const columns = container.querySelectorAll('.code-column');
	const MAX_COLUMNS = 6;

	// 現在のカラム数が6以上の場合は追加処理を行わない
	if (columns.length >= MAX_COLUMNS) {
		return;
	}

	// リサイザーを作成
	const resizer = document.createElement('div');
	resizer.className = 'column-resizer';
	container.appendChild(resizer);

	// 新しい入力カラムを作成
	const col = document.createElement('div');
	col.className = 'code-column';
	col.innerHTML = `
        <input type="text" name="title" placeholder="タイトル">
        <textarea name="code"></textarea>
    `;
	container.appendChild(col);

	// レイアウトの更新
	normalizeColumnWidths(container);
	initColumnResizers();
	updateButtonStates(); // ボタンの状態を更新
}

// ===============================
// ブロック削除
// ===============================
function removeCodeBlock() {
	const container = document.getElementById('input-columns');
	if (!container) return;

	const columns = container.querySelectorAll('.code-column');
	// 最低1つは残す
	if (columns.length <= 1) return;

	const lastCol = columns[columns.length - 1];
	const prevResizer = lastCol.previousElementSibling;

	// 最後のカラムとその手前のリサイザーを削除
	if (prevResizer && prevResizer.classList.contains('column-resizer')) {
		container.removeChild(prevResizer);
	}
	container.removeChild(lastCol);

	normalizeColumnWidths(container);
	updateButtonStates(); // ボタンの状態を更新
}

// ===============================
// ボタンの有効/無効状態を更新（グレーアウトのみ）
// ===============================
function updateButtonStates() {
    const columns = document.querySelectorAll('#input-columns .code-column');
    const addBtn = document.querySelector('.code-btn.plus');
    const removeBtn = document.querySelector('.code-btn.minus');
    
    const MAX_COLUMNS = 6;

    if (addBtn) {
        const isFull = columns.length >= MAX_COLUMNS;
        addBtn.disabled = isFull;
        // グレーアウト（透明度）の設定。カーソル指定は削除しました。
        addBtn.style.opacity = isFull ? "0.3" : "1";
    }

    if (removeBtn) {
        const isMin = columns.length <= 1;
        removeBtn.disabled = isMin;
        // グレーアウト（透明度）の設定
        removeBtn.style.opacity = isMin ? "0.3" : "1";
    }
}

// ===============================
// 均等幅に再配置
// ===============================
function normalizeColumnWidths(container) {
	const columns = container.querySelectorAll('.code-column');
	if (!columns.length) return;

	columns.forEach(col => {
		col.style.flex = `1 1 0`;
		col.style.width = `auto`;
	});
}

// ===============================
// 初期化
// ===============================
document.addEventListener('DOMContentLoaded', () => {
	initVerticalResizer();
	initColumnResizers();
	initSnippetGroups();

	// ボタンのイベント設定
	const addBtn = document.querySelector('.code-btn.plus');
	const removeBtn = document.querySelector('.code-btn.minus');

	if (addBtn) addBtn.addEventListener('click', addCodeBlock);
	if (removeBtn) removeBtn.addEventListener('click', removeCodeBlock);

	// 初回のボタン状態チェック
	updateButtonStates();
});

// ===============================
// スニペット管理（ホイール＋表示制御）
// ===============================
function initSnippetGroups() {
	const groups = Array.from(document.querySelectorAll('.snippet-group'));
	if (!groups.length) return;

	const groupIds = groups.map(g => parseInt(g.dataset.id, 10));
	const groupNames = groups.map(g => g.querySelector('.group-title').textContent.trim());
	let index = 0;

	const picker = document.getElementById('group-picker');
	const display = document.getElementById('selected-group');

	function showGroupById(gid) {
		groups.forEach((g, i) => {
			const active = parseInt(g.dataset.id, 10) === gid;
			g.classList.toggle('active', active);
			if (active) index = i;
		});
		display.textContent = "選択中: " + gid;
		if (typeof initColumnResizers === 'function') initColumnResizers();
	}

	function updateDisplay() {
		let gid;
		if (picker.value.trim() === "") {
			gid = groupIds[index];
		} else {
			const val = parseInt(picker.value, 10);
			if (!groupIds.includes(val)) return;
			gid = val;
		}
		showGroupById(gid);
	}

	// ホイール操作
	picker.addEventListener('wheel', e => {
		if (picker.value.trim() !== "") return;
		e.preventDefault();
		index += e.deltaY > 0 ? 1 : -1;
		index = (index + groupIds.length) % groupIds.length;
		updateDisplay();
	});

	// 入力操作
	picker.addEventListener('input', updateDisplay);
	picker.addEventListener('focus', updateDisplay);
	picker.addEventListener('blur', updateDisplay);

	// 初期表示
	picker.value = "";
	index = 0;
	updateDisplay();
}

// ===============================
// 初期化
// ===============================
document.addEventListener('DOMContentLoaded', () => {
	initVerticalResizer();
	initColumnResizers();
	initSnippetGroups();
});
