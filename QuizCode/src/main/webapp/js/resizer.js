/**
 * =====================================================
 * Resizer Utilities（統一版）
 *  - 左右カラムリサイズ
 *  - 上下エリアリサイズ
 *  - 動的追加にも対応
 * =====================================================
 */

const MIN_COLUMN_WIDTH = 50;

/* ==============================
 * 左右リサイズ（column-resizer）
 * ============================== */
function initColumnResizers(root = document) {
    root.querySelectorAll('.column-resizer').forEach(resizer => {
        if (resizer.dataset.initialized) return;
        resizer.dataset.initialized = 'true';

        let dragging = false;
        let startX = 0;
        let leftCol, rightCol;

        resizer.addEventListener('mousedown', e => {
            leftCol = resizer.previousElementSibling;
            rightCol = resizer.nextElementSibling;
            if (!leftCol || !rightCol) return;

            dragging = true;
            startX = e.clientX;

            document.body.classList.add('resizing-active');
            document.body.style.cursor = 'col-resize';
        });

        document.addEventListener('mousemove', e => {
            if (!dragging) return;

            const dx = e.clientX - startX;
            const leftWidth = leftCol.offsetWidth + dx;
            const rightWidth = rightCol.offsetWidth - dx;

            if (leftWidth < MIN_COLUMN_WIDTH || rightWidth < MIN_COLUMN_WIDTH) {
                return;
            }

            leftCol.style.flex = `0 0 ${leftWidth}px`;
            rightCol.style.flex = `0 0 ${rightWidth}px`;
            startX = e.clientX;
        });

        document.addEventListener('mouseup', () => {
            if (!dragging) return;
            dragging = false;

            document.body.classList.remove('resizing-active');
            document.body.style.cursor = '';
        });
    });
}

/* ==============================
 * 上下リサイズ（resizer）
 * ============================== */
function initVerticalResizer() {
    const resizer = document.querySelector('.resizer');
    const codeArea = document.querySelector('.code-area');
    const page = document.querySelector('.page');

    if (!resizer || !codeArea || !page) return;

    let dragging = false;
    let startY = 0;
    let startHeight = 0;

    resizer.addEventListener('mousedown', e => {
        dragging = true;
        startY = e.clientY;
        startHeight = codeArea.offsetHeight;

        document.body.classList.add('resizing-active');
        document.body.style.cursor = 'row-resize';
    });

    document.addEventListener('mousemove', e => {
        if (!dragging) return;

        const dy = e.clientY - startY;
        let newHeight = startHeight + dy;

        const min = page.clientHeight * 0.15;
        const max = page.clientHeight * 0.85;

        if (newHeight < min) newHeight = min;
        if (newHeight > max) newHeight = max;

        codeArea.style.height = `${newHeight}px`;
    });

    document.addEventListener('mouseup', () => {
        if (!dragging) return;
        dragging = false;

        document.body.classList.remove('resizing-active');
        document.body.style.cursor = '';
    });
}

/* ==============================
 * ブロック追加（編集ページ用）
 * ============================== */
function addCodeBlock() {
    const container = document.getElementById('input-columns');
    if (!container) return;

    const resizer = document.createElement('div');
    resizer.className = 'column-resizer';

    const column = document.createElement('div');
    column.className = 'code-column';
    column.innerHTML = `
        <input type="text" name="title" placeholder="タイトル">
        <textarea name="code"></textarea>
    `;

    container.appendChild(resizer);
    container.appendChild(column);

    // 新規追加分のみ初期化
    initColumnResizers(container);
}

/* ==============================
 * 初期化
 * ============================== */
document.addEventListener('DOMContentLoaded', () => {
    initVerticalResizer();
    initColumnResizers();
});

window.addEventListener('resize', () => {
    initColumnResizers();
});

/* ==============================
 * グローバル公開（JSP用）
 * ============================== */
window.addCodeBlock = addCodeBlock;
