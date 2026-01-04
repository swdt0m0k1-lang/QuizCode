// /js/index.js
(function() {
	if (window.__INDEX_INITED__) return;
	window.__INDEX_INITED__ = true;

	// 特定の行だけを閉じる/リセットする関数に整理
	function resetRow(row) {
		const view = row.querySelector('[data-mode="view"]');
		const edit = row.querySelector('[data-mode="edit"]');
		if (view) view.hidden = false;
		if (edit) edit.hidden = true;

		const btn = row.querySelector('[data-action="openEdit"]');
		const input = row.querySelector('input[name="title"]');
		if (btn && input) input.value = btn.getAttribute("data-title") || "";
	}

	function closeAll() {
		document.querySelectorAll("[data-cat-row]").forEach(resetRow);
	}

	document.addEventListener("click", (e) => {
		const openBtn = e.target.closest('[data-action="openEdit"]');
		if (openBtn) {
			const row = openBtn.closest("[data-cat-row]");
			closeAll(); // 他を全部閉じる

			row.querySelector('[data-mode="view"]').hidden = true;
			const edit = row.querySelector('[data-mode="edit"]');
			edit.hidden = false;

			const input = edit.querySelector('input[name="title"]');
			if (input) {
				input.focus();
				input.select();
			}
			return;
		}

		const cancelBtn = e.target.closest('[data-action="cancelEdit"]');
		if (cancelBtn) {
			resetRow(cancelBtn.closest("[data-cat-row]"));
		}
	});
})();