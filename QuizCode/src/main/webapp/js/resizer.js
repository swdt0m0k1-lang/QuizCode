//// ===============================
//// 左右リサイズ（汎用）
//// - .column-resizer をドラッグして、左右の列幅を変更する
//// - 対象は「resizerの直前＝左カラム」「resizerの直後＝右カラム」
//// - 初期化は複数回呼ばれてもOK（dataset.initialized で二重バインド防止）
//// ===============================
//function initColumnResizers() {
//	document.querySelectorAll('.column-resizer').forEach(resizer => {
//		// 二重にmousedown等を登録しないためのフラグ
//		if (resizer.dataset.initialized) return;
//		resizer.dataset.initialized = true;
//
//		// ドラッグ状態管理
//		let dragging = false, prevX = 0, leftCol, rightCol;
//
//		// ドラッグ開始（押下）
//		resizer.addEventListener('mousedown', e => {
//			dragging = true;
//			prevX = e.clientX;
//
//			// resizerの左右にある要素を「対象列」として掴む
//			leftCol = resizer.previousElementSibling;
//			rightCol = resizer.nextElementSibling;
//
//			// ドラッグ中の見た目（カーソルと選択禁止）
//			document.body.style.cursor = 'col-resize';
//			document.body.style.userSelect = 'none';
//		});
//
//		// ドラッグ中（移動）: documentで拾うことで、resizer外にマウスが出ても追従できる
//		document.addEventListener('mousemove', e => {
//			if (!dragging) return;
//
//			// 前回のXとの差分で幅を増減
//			const deltaX = e.clientX - prevX;
//			const leftWidth = leftCol.offsetWidth + deltaX;
//			const rightWidth = rightCol.offsetWidth - deltaX;
//
//			// 最小幅ガード（極端に潰れて操作不能になるのを防ぐ）
//			if (leftWidth < 80 || rightWidth < 80) return;
//
//			// flex-basis をpx固定にして幅を反映
//			leftCol.style.flex = `0 0 ${leftWidth}px`;
//			rightCol.style.flex = `0 0 ${rightWidth}px`;
//
//			// 次の差分計算の基準更新
//			prevX = e.clientX;
//		});
//
//		// ドラッグ終了（離したら解除）
//		document.addEventListener('mouseup', () => {
//			dragging = false;
//
//			// 見た目を元に戻す
//			document.body.style.cursor = '';
//			document.body.style.userSelect = '';
//		});
//	});
//}
//
//// ===============================
//// 上下リサイズ
//// - .resizer をドラッグして .code-area の高さを変更する
//// - 高さはページの 15%〜85% に制限して「上だけ/下だけ」にならないようにする
//// ===============================
//function initVerticalResizer() {
//	const resizer = document.querySelector('.resizer');
//	const codeArea = document.querySelector('.code-area');
//	const page = document.querySelector('.page');
//	if (!resizer || !codeArea || !page) return;
//
//	// ドラッグ状態管理
//	let isDragging = false, startY = 0, startHeight = 0;
//
//	// ドラッグ開始
//	resizer.addEventListener('mousedown', e => {
//		isDragging = true;
//		startY = e.clientY;
//		startHeight = codeArea.offsetHeight;
//
//		// ドラッグ中の見た目（カーソルと選択禁止）
//		document.body.style.cursor = 'row-resize';
//		document.body.style.userSelect = 'none';
//	});
//
//	// ドラッグ中（移動）
//	document.addEventListener('mousemove', e => {
//		if (!isDragging) return;
//
//		// 開始時の高さ + 移動量
//		let newHeight = startHeight + (e.clientY - startY);
//
//		// 最小/最大（ページ割合）でクランプ
//		const min = page.clientHeight * 0.15;
//		const max = page.clientHeight * 0.85;
//		newHeight = Math.max(min, Math.min(max, newHeight));
//
//		// pxで反映
//		codeArea.style.height = newHeight + 'px';
//	});
//
//	// ドラッグ終了
//	document.addEventListener('mouseup', () => {
//		isDragging = false;
//
//		// 見た目を元に戻す
//		document.body.style.cursor = '';
//		document.body.style.userSelect = '';
//	});
//}
//
//// ===============================
//// 均等幅に再配置
//// - container 内の .code-column を「同じ幅」に揃える
//// - 追加/削除後に、列が偏らないようにするための補助
//// ===============================
//function normalizeColumnWidths(container) {
//	const columns = container.querySelectorAll('.code-column');
//	if (!columns.length) return;
//
//	// 列数に応じて 100% を均等割り
//	const width = 100 / columns.length;
//	columns.forEach(col => col.style.flex = `0 0 ${width}%`);
//}
//
//// ===============================
//// ブロック追加
//// - #input-columns に「resizer + 新しい列(.code-column)」を追加する
//// - 追加後は均等幅にしてからリサイザー初期化
//// ===============================
//function addCodeBlock() {
//	const container = document.getElementById('input-columns');
//	if (!container) return;
//
//	// まず resizer を追加（既存の最後列と新列の間に相当）
//	const resizer = document.createElement('div');
//	resizer.className = 'column-resizer';
//	container.appendChild(resizer);
//
//	// 新しい列を追加（タイトル＋コード）
//	const col = document.createElement('div');
//	col.className = 'code-column';
//	col.innerHTML = `
//        <input type="text" name="title" placeholder="タイトル">
//        <textarea name="code"></textarea>
//    `;
//	container.appendChild(col);
//
//	// 追加直後は一旦均等に割り振る
//	normalizeColumnWidths(container);
//
//	// 追加した resizer にもイベントを付与（initは二重化しない設計）
//	initColumnResizers();
//}
//
//// ===============================
//// スニペット管理（ホイール＋表示制御）
//// - .snippet-group を「1つだけ active 表示」に切り替える
//// - #group-picker の操作で選択グループを変更
////   - 入力が空のときだけホイールで巡回（誤操作防止）
////   - input/focus/blur で updateDisplay を回して整合性を保つ
//// - グループ切替時に initColumnResizers() を再実行（表示されたDOMに効かせる）
//// ===============================
//function initSnippetGroups() {
//	const groups = Array.from(document.querySelectorAll('.snippet-group'));
//	if (groups.length === 0) return;
//
//	// DOMから全グループIDを収集
//	const groupIds = groups.map(g => parseInt(g.dataset.id, 10));
//
//	// 現在位置（ホイール巡回用）
//	let index = 0;
//
//	// 指定IDのグループだけ active にする
//	function showGroupById(gid) {
//		groups.forEach(g =>
//			g.classList.toggle('active', parseInt(g.dataset.id, 10) === gid)
//		);
//
//		// 表示されたグループ内のresizerに効かせたいので再初期化
//		if (typeof initColumnResizers === 'function') initColumnResizers();
//	}
//
//	// pickerの状態から表示を更新する（UIの中心関数）
//	function updateDisplay() {
//		const picker = document.getElementById('group-picker');
//		let gid;
//
//		// 入力が空なら「現在indexのID」を採用
//		if (picker.value.trim() === "") {
//			gid = groupIds[index];
//		} else {
//			// 入力がある場合はそのIDを採用（存在しなければ現indexにフォールバック）
//			gid = parseInt(picker.value, 10);
//			if (!groupIds.includes(gid)) gid = groupIds[index];
//
//			// indexも同期（次のホイール巡回に備える）
//			index = groupIds.indexOf(gid);
//			if (index < 0) index = 0;
//		}
//
//		// 「選択中」表示を更新
//		document.getElementById('selected-group').textContent =
//			"選択中: " + gid + " (" + groups[index].querySelector('.group-title').textContent.trim() + ")";
//
//		// 実際の表示切替
//		showGroupById(gid);
//
//		// pickerの表示も確定値に揃える
//		picker.value = gid;
//	}
//
//	const picker = document.getElementById('group-picker');
//
//	// ホイール操作（入力が空のときだけ有効）
//	// 入力中にホイールが当たって意図せず切り替わるのを防ぐ
//	picker.addEventListener('wheel', e => {
//		if (picker.value.trim() !== "") return;
//
//		// ページスクロールを止めて、グループ切替に専念
//		e.preventDefault();
//
//		// deltaYで前後移動
//		index += e.deltaY > 0 ? 1 : -1;
//
//		// 端まで行ったらループ
//		if (index < 0) index = groupIds.length - 1;
//		if (index >= groupIds.length) index = 0;
//
//		updateDisplay();
//	});
//
//	// 手入力・フォーカス・ブラーでも整合性更新
//	picker.addEventListener('input', updateDisplay);
//	picker.addEventListener('focus', updateDisplay);
//	picker.addEventListener('blur', updateDisplay);
//
//	// 初期表示（最初のactiveを決める）
//	updateDisplay();
//}
//
//// ===============================
//// 初期化
//// - DOMが揃ってから resizer / snippetGroups を初期化する
//// ===============================
//document.addEventListener('DOMContentLoaded', () => {
//	initVerticalResizer();
//	initColumnResizers();
//	initSnippetGroups();
//});
