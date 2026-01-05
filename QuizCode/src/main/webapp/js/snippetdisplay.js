//// ===============================
//// 左右リサイズ（汎用）
//// ===============================
//function initColumnResizers() {
//    document.querySelectorAll('.column-resizer').forEach(resizer => {
//        if (resizer.dataset.initialized) return;
//        resizer.dataset.initialized = true;
//
//        let dragging = false, prevX = 0, leftCol, rightCol;
//
//        resizer.addEventListener('mousedown', e => {
//            dragging = true;
//            prevX = e.clientX;
//            leftCol = resizer.previousElementSibling;
//            rightCol = resizer.nextElementSibling;
//            document.body.style.cursor = 'col-resize';
//            document.body.style.userSelect = 'none';
//        });
//
//        document.addEventListener('mousemove', e => {
//            if (!dragging) return;
//            const deltaX = e.clientX - prevX;
//            const leftWidth = leftCol.offsetWidth + deltaX;
//            const rightWidth = rightCol.offsetWidth - deltaX;
//            if (leftWidth < 80 || rightWidth < 80) return;
//            leftCol.style.flex = `0 0 ${leftWidth}px`;
//            rightCol.style.flex = `0 0 ${rightWidth}px`;
//            prevX = e.clientX;
//        });
//
//        document.addEventListener('mouseup', () => {
//            dragging = false;
//            document.body.style.cursor = '';
//            document.body.style.userSelect = '';
//        });
//    });
//}
//
//// ===============================
//// 上下リサイズ
//// ===============================
//function initVerticalResizer() {
//    const resizer = document.querySelector('.resizer');
//    const codeArea = document.querySelector('.code-area');
//    const page = document.querySelector('.page');
//    if (!resizer || !codeArea || !page) return;
//
//    let isDragging = false, startY = 0, startHeight = 0;
//
//    resizer.addEventListener('mousedown', e => {
//        isDragging = true;
//        startY = e.clientY;
//        startHeight = codeArea.offsetHeight;
//        document.body.style.cursor = 'row-resize';
//        document.body.style.userSelect = 'none';
//    });
//
//    document.addEventListener('mousemove', e => {
//        if (!isDragging) return;
//        let newHeight = startHeight + (e.clientY - startY);
//        const min = page.clientHeight * 0.15;
//        const max = page.clientHeight * 0.85;
//        newHeight = Math.max(min, Math.min(max, newHeight));
//        codeArea.style.height = newHeight + 'px';
//    });
//
//    document.addEventListener('mouseup', () => {
//        isDragging = false;
//        document.body.style.cursor = '';
//        document.body.style.userSelect = '';
//    });
//}
//
//// ===============================
//// 均等幅に再配置
//// ===============================
//function normalizeColumnWidths(container) {
//    const columns = container.querySelectorAll('.code-column');
//    if (!columns.length) return;
//    const width = 100 / columns.length;
//    columns.forEach(col => col.style.flex = `0 0 ${width}%`);
//}
//
//// ===============================
//// ブロック追加
//// ===============================
//function addCodeBlock() {
//    const container = document.getElementById('input-columns');
//    if (!container) return;
//
//    const resizer = document.createElement('div');
//    resizer.className = 'column-resizer';
//    container.appendChild(resizer);
//
//    const col = document.createElement('div');
//    col.className = 'code-column';
//    col.innerHTML = `
//        <input type="text" name="title" placeholder="タイトル">
//        <textarea name="code"></textarea>
//    `;
//    container.appendChild(col);
//
//    normalizeColumnWidths(container);
//    initColumnResizers();
//}
//
//// ===============================
//// スニペット管理（ホイール＋表示制御）
//// ===============================
//function initSnippetGroups() {
//    const groups = Array.from(document.querySelectorAll('.snippet-group'));
//    if (groups.length === 0) return;
//
//    const groupIds = groups.map(g => parseInt(g.dataset.id, 10));
//    let index = 0;
//
//    const picker = document.getElementById('group-picker');
//    const display = document.getElementById('selected-group');
//
//    function showGroupByIndex(idx) {
//        const gid = groupIds[idx];
//        groups.forEach((g, i) => {
//            const isActive = i === idx;
//            g.classList.toggle('active', isActive);
//            g.style.display = isActive ? 'flex' : 'none';
//        });
//        display.textContent = "選択中: " + gid + " (" + groups[idx].querySelector('.group-title').textContent.trim() + ")";
//        picker.value = gid;
//        if (typeof initColumnResizers === 'function') initColumnResizers();
//    }
//
//    function updateDisplayFromInput() {
//        const val = Number(picker.value);
//        const idx = groupIds.indexOf(val);
//        if (idx >= 0) index = idx;
//        showGroupByIndex(index);
//    }
//
//    // ホイール操作（入力空の場合のみ）
//    picker.addEventListener('wheel', e => {
//        if (picker.value.trim() !== "") return;
//        e.preventDefault();
//        index += e.deltaY > 0 ? 1 : -1;
//
//        // ループ処理
//        if (index < 0) index = groupIds.length - 1;
//        if (index >= groupIds.length) index = 0;
//
//        showGroupByIndex(index);
//    });
//
//    // 入力操作
//    picker.addEventListener('input', updateDisplayFromInput);
//    picker.addEventListener('focus', updateDisplayFromInput);
//    picker.addEventListener('blur', updateDisplayFromInput);
//
//    // 初期表示
//    index = 0;
//    showGroupByIndex(index);
//}
//
//// ===============================
//// 初期化
//// ===============================
//document.addEventListener('DOMContentLoaded', () => {
//    initVerticalResizer();
//    initColumnResizers();
//    initSnippetGroups();
//});
