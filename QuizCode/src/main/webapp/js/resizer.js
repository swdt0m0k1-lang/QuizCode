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

        const deltaY = e.clientY - startY;
        let newHeight = startHeight + deltaY;

        const min = page.clientHeight * 0.15;
        const max = page.clientHeight * 0.85;

        if (newHeight < min) newHeight = min;
        if (newHeight > max) newHeight = max;

        codeArea.style.height = newHeight + 'px';
    });

    document.addEventListener('mouseup', () => {
        isDragging = false;
        document.body.style.cursor = '';
        document.body.style.userSelect = '';
    });
}

// ===============================
// 均等幅に再配置（重要）
// ===============================
function normalizeColumnWidths(container) {
    const columns = container.querySelectorAll('.code-column');
    const width = 100 / columns.length;

    columns.forEach(col => {
        col.style.flex = `0 0 ${width}%`;
    });
}

// ===============================
// ブロック追加
// ===============================
function addCodeBlock() {
    const container = document.getElementById('input-columns');

    // resizer
    const resizer = document.createElement('div');
    resizer.className = 'column-resizer';
    container.appendChild(resizer);

    // column
    const col = document.createElement('div');
    col.className = 'code-column';
    col.innerHTML = `
        <input type="text" name="title" placeholder="タイトル">
        <textarea name="code"></textarea>
    `;
    container.appendChild(col);

    // ★追加後に均等化
    normalizeColumnWidths(container);

    initColumnResizers();
}

// ===============================
// 初期化
// ===============================
document.addEventListener('DOMContentLoaded', () => {
    initVerticalResizer();
    initColumnResizers();
});
