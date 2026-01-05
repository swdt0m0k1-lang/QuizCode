// ==================================================
// /js/index.js
// インデックス（カテゴリ一覧）用の「行内編集UI」制御
//
// できること
// - 各カテゴリ行を「表示(view) / 編集(edit)」に切り替える
// - 「編集を開く」を押したら、他の行の編集は全部閉じる（1行だけ編集）
// - 「キャンセル」でその行だけ view に戻し、入力値も元に戻す
//
// 実装方針
// - initは1回だけ（__INDEX_INITED__ で二重読み込み防止）
// - clickはデリゲーション（documentに1本だけ）
// - DOMは data-* 属性で探す（構造変更に強くする）
// ==================================================
(function() {

	// ------------------------------
	// 二重読み込み対策
	// ------------------------------
	// 同じJSが複数回読み込まれてもイベントが重複登録されないようにする
	if (window.__INDEX_INITED__) return;
	window.__INDEX_INITED__ = true;

	// ------------------------------
	// 1行だけを「view表示 / edit非表示」に戻す
	// ついでに入力値も「元のタイトル」にリセットする
	// ------------------------------
	function resetRow(row) {
		// data-mode="view" ＝通常表示パーツ
		// data-mode="edit" ＝編集フォームパーツ
		const view = row.querySelector('[data-mode="view"]');
		const edit = row.querySelector('[data-mode="edit"]');

		// hiddenプロパティで表示/非表示を切り替える
		if (view) view.hidden = false;
		if (edit) edit.hidden = true;

		// 入力値を「編集開始前の値」に戻す
		// openEditボタンに data-title を持たせておき、それを正として復元する
		const btn = row.querySelector('[data-action="openEdit"]');
		const input = row.querySelector('input[name="title"]');
		if (btn && input) input.value = btn.getAttribute("data-title") || "";
	}

	// ------------------------------
	// 全行をリセット（＝編集を全部閉じる）
	// 「今から開く行」以外は必ず閉じたいので共通化
	// ------------------------------
	function closeAll() {
		document.querySelectorAll("[data-cat-row]").forEach(resetRow);
	}

	// ------------------------------
	// clickはデリゲーションで1本化
	// - ボタンが増減してもイベント登録が増えない
	// - 動的に追加された行にも効く
	// ------------------------------
	document.addEventListener("click", (e) => {

		// ==========================
		// 「編集を開く」ボタン
		// ==========================
		const openBtn = e.target.closest('[data-action="openEdit"]');
		if (openBtn) {
			// このボタンが属する行（カテゴリ行）を取得
			const row = openBtn.closest("[data-cat-row]");

			// 他の行を全部閉じる（同時編集を許さない設計）
			closeAll();

			// この行だけ edit を開く
			row.querySelector('[data-mode="view"]').hidden = true;

			const edit = row.querySelector('[data-mode="edit"]');
			edit.hidden = false;

			// 入力欄にフォーカスして即編集できるようにする
			const input = edit.querySelector('input[name="title"]');
			if (input) {
				input.focus();
				input.select(); // 既存文字を選択してすぐ上書きしやすくする
			}
			return;
		}

		// ==========================
		// 「キャンセル」ボタン
		// ==========================
		const cancelBtn = e.target.closest('[data-action="cancelEdit"]');
		if (cancelBtn) {
			// この行だけを元に戻す（他の行には触らない）
			resetRow(cancelBtn.closest("[data-cat-row]"));
		}
	});

})();
