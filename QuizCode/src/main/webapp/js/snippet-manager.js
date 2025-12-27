// ===============================
// 左右リサイズ（汎用）
// ===============================
function initColumnResizers() {
	document.querySelectorAll('.column-resizer').forEach(resizer => {
		if (resizer.dataset.initialized) return;
		resizer.dataset.initialized = true;

		let dragging = false, prevX = 0, leftCol, rightCol;

		resizer.addEventListener('mousedown', e => {
			dragging = true;
			prevX = e.clientX;
			leftCol = resizer.previousElementSibling;
			rightCol = resizer.nextElementSibling;
			document.body.style.cursor = 'col-resize';
			document.body.style.userSelect = 'none';
		});

		document.addEventListener('mousemove', e => {
			if (!dragging) return;
			const deltaX = e.clientX - prevX;
			const leftWidth = leftCol.offsetWidth + deltaX;
			const rightWidth = rightCol.offsetWidth - deltaX;
			if (leftWidth < 80 || rightWidth < 80) return;
			leftCol.style.flex = `0 0 ${leftWidth}px`;
			rightCol.style.flex = `0 0 ${rightWidth}px`;
			prevX = e.clientX;
		});

		document.addEventListener('mouseup', () => {
			dragging = false;
			document.body.style.cursor = '';
			document.body.style.userSelect = '';
		});
	});
}

// ===============================
// 上下リサイズ
// ===============================
function initVerticalResizer() {
	const resizer = document.querySelector('.resizer');
	const codeArea = document.querySelector('.code-area');
	const page = document.querySelector('.page');
	if (!resizer || !codeArea || !page) return;

	let isDragging = false, startY = 0, startHeight = 0;

	resizer.addEventListener('mousedown', e => {
		isDragging = true;
		startY = e.clientY;
		startHeight = codeArea.offsetHeight;
		document.body.style.cursor = 'row-resize';
		document.body.style.userSelect = 'none';
	});

	document.addEventListener('mousemove', e => {
		if (!isDragging) return;
		let newHeight = startHeight + (e.clientY - startY);
		const min = page.clientHeight * 0.15;
		const max = page.clientHeight * 0.85;
		newHeight = Math.max(min, Math.min(max, newHeight));
		codeArea.style.height = newHeight + 'px';
	});

	document.addEventListener('mouseup', () => {
		isDragging = false;
		document.body.style.cursor = '';
		document.body.style.userSelect = '';
	});
}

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
// ブロック追加
// ===============================
function addCodeBlock() {
	const container = document.getElementById('input-columns');
	if (!container) return;

	const resizer = document.createElement('div');
	resizer.className = 'column-resizer';
	container.appendChild(resizer);

	const col = document.createElement('div');
	col.className = 'code-column';
	col.style.flex = '1';
	col.innerHTML = `
        <input type="text" name="title" placeholder="タイトル">
        <textarea name="code"></textarea>
    `;
	container.appendChild(col);

	normalizeColumnWidths(container);
	initColumnResizers();
}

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
