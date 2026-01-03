/* ==================================================
   /js/codeForm-edit.js
   - snippet-manager からの橋渡し（enterEdit / cancelEdit）を受ける
   - ★is-adding(追加下書き)中は編集モードに入らない（状態破壊防止）
   - ★exitEditMode は is-adding を触らない（追加は snippet-manager が管理）
================================================== */

(() => {
	// ===============================
	// snippet-manager からの橋渡しを受ける
	// ===============================
	document.addEventListener("codeform:enterEdit", (e) => {
		if (document.body.classList.contains("is-adding")) return;

		const data = e.detail || {};
		if (typeof window.enterEditMode === "function") {
			window.enterEditMode(data);

			const titleInput =
				document.getElementById("edit-title") ||
				document.querySelector('#input-columns .code-column input[type="text"]');
			titleInput?.focus();
		}
	});

	document.addEventListener("codeform:cancelEdit", () => {
		if (document.body.classList.contains("is-adding")) return;

		if (typeof window.exitEditMode === "function") {
			window.exitEditMode(true);
		}
	});

	// ===============================
	// 要素参照（data-action 優先 / ID互換）
	// ===============================
	const form =
		document.getElementById("snippet-form") ||
		document.querySelector('form[action*="CodeFormRegisterServlet"]');
	if (!form) return;

	const ctx = document.body.dataset.contextPath || "";

	const editSnippetId =
		document.getElementById("editSnippetId") ||
		document.querySelector('input[name="editSnippetId"]');

	const editGroupId =
		document.getElementById("editGroupId") ||
		document.querySelector('input[name="editGroupId"]');

	const groupTitleInput =
		document.getElementById("edit-group-title") ||
		document.querySelector('input[name="groupTitle"]');

	const titleInput =
		document.getElementById("edit-title") ||
		document.querySelector('#input-columns .code-column input[type="text"]');

	const codeArea =
		document.getElementById("edit-code") ||
		document.querySelector('#input-columns .code-column textarea');

	const btnSubmit =
		document.querySelector('[data-action="submit"]') ||
		document.getElementById("btn-submit");

	const btnCancel =
		document.querySelector('[data-action="cancelEdit"]') ||
		document.getElementById("btn-cancel-edit");

	const registerAction = "CodeFormRegisterServlet";
	const updateAction = `${ctx}/SnippetUpdateServlet`;

	// 右側（登録/プレビュー）表示の切替用
	const rightNormal =
		document.querySelector('[data-role="rightNormal"]') ||
		document.querySelector('.right-normal');

	const rightPreview =
		document.querySelector('[data-role="rightPreview"]') ||
		document.querySelector('.right-preview');


	// ==============================
	// 右側プレビュー（readonly）フォーカスリング除去
	// ==============================
	(function initNoFocusRightPreview() {
		const PREVIEW_SEL =
			'[data-role="rightPreview"] #preview-title, [data-role="rightPreview"] #preview-code,' +
			".right-preview #preview-title, .right-preview #preview-code";

		function isPreviewField(el) {
			return !!el && el.matches && el.matches(PREVIEW_SEL);
		}

		function killFocusRing(el) {
			el.style.outline = "none";
			el.style.boxShadow = "none";
			el.style.webkitBoxShadow = "none";
			el.style.borderColor = "transparent";
			el.style.background = "transparent";
			el.style.cursor = "text";
		}

		document.addEventListener(
			"pointerdown",
			(e) => {
				const el = e.target;
				if (!isPreviewField(el)) return;
				killFocusRing(el);
			},
			{ capture: true }
		);

		document.addEventListener(
			"focusin",
			(e) => {
				const el = e.target;
				if (!isPreviewField(el)) return;
				killFocusRing(el);
				requestAnimationFrame(() => killFocusRing(el));
			},
			{ capture: true }
		);

		document.querySelectorAll(PREVIEW_SEL).forEach((el) => killFocusRing(el));
	})();

	// ==============================
	// 編集モードなのに対象IDがない submit は禁止（事故防止）
	// ★is-adding（追加下書き）は snippet-manager が横取りするので弾かない
	// ==============================
	form.addEventListener("submit", (e) => {
		if (document.body.classList.contains("is-adding")) return;

		if (document.body.classList.contains("is-editing")) {
			if (!editSnippetId?.value) {
				e.preventDefault();
				alert("編集対象が未選択です。下の編集ボタンから選択してください。");
				return;
			}
		}
	});

	// ==============================
	// enter / exit
	// ==============================
	function enterEditMode({ snippetId, groupId, groupTitle, title, code }) {
		if (document.body.classList.contains("is-adding")) return;

		normalizeInputColumnsToTwo();

		document.body.classList.add("is-editing");

		if (editSnippetId) editSnippetId.value = snippetId;
		if (editGroupId) editGroupId.value = groupId;

		if (groupTitleInput) {
			groupTitleInput.value = groupTitle;
			groupTitleInput.readOnly = false;
			groupTitleInput.disabled = false;
		}

		if (titleInput) titleInput.value = title;
		if (codeArea) codeArea.value = code;

		const title2Now = document.getElementById("title2");
		const code2Now = document.getElementById("code2");
		const previewTitleNow = document.getElementById("preview-title");
		const previewCodeNow = document.getElementById("preview-code");

		if (previewTitleNow) previewTitleNow.value = title;
		if (previewCodeNow) previewCodeNow.value = code;

		// ★編集時：右は必ず「編集前プレビュー」を表示（DOM作り直し後なので毎回取り直す）
		const rn =
			document.querySelector('[data-role="rightNormal"]') ||
			document.querySelector(".right-normal");

		const rp =
			document.querySelector('[data-role="rightPreview"]') ||
			document.querySelector(".right-preview");

		// 表示はCSSに任せる。JSは後遺症( inline display )だけ消す
		if (rn) rn.style.removeProperty("display");
		if (rp) rp.style.removeProperty("display");


		if (title2Now) title2Now.removeAttribute("name");
		if (code2Now) code2Now.removeAttribute("name");

		form.action = updateAction;

		if (btnSubmit) btnSubmit.textContent = "更新保存";

		// ★ここが今回の本題：追加キャンセル由来の inline(!important) を消して、編集で必ず出す
		if (btnCancel) {
			btnCancel.hidden = false;
			btnCancel.removeAttribute("hidden");

			// inline style を強制リセット（display:none!important 等の後遺症対策）
			btnCancel.removeAttribute("style");

			// snippet-manager 側の共通同期があるなら、最終確定させる
			if (typeof syncCancelVisibility === "function") syncCancelVisibility();
		}

		console.log("preview now:", {
			rn: !!document.querySelector(".right-normal"),
			rp: !!document.querySelector(".right-preview"),
			pt: document.getElementById("preview-title")?.value,
			pc: (document.getElementById("preview-code")?.value || "").slice(0, 30)
		});

		// ===== DEBUG: 編集突入時の状態確認 =====
		(function debugEditState() {
			const rn = document.querySelector(".right-normal");
			const rp = document.querySelector(".right-preview");
			const pt = document.getElementById("preview-title");
			const pc = document.getElementById("preview-code");

			console.log("DEBUG STATE @ enterEditMode", {
				isAdding: document.body.classList.contains("is-adding"),
				isEditing: document.body.classList.contains("is-editing"),
				rnExists: !!rn,
				rpExists: !!rp,
				rnDisplay: rn ? getComputedStyle(rn).display : null,
				rpDisplay: rp ? getComputedStyle(rp).display : null,
				previewTitle: pt ? pt.value : null,
				previewCodeLen: pc ? pc.value.length : null
			});
		})();



		if (typeof updateButtonStates === "function") updateButtonStates();
		bringResizerToFront();
	}

	function exitEditMode(clearInputs) {
		document.body.classList.remove("is-editing");

		if (editSnippetId) editSnippetId.value = "";
		if (editGroupId) editGroupId.value = "";

		const title2Now = document.getElementById("title2");
		const code2Now = document.getElementById("code2");
		const previewTitleNow = document.getElementById("preview-title");
		const previewCodeNow = document.getElementById("preview-code");

		if (title2Now) title2Now.setAttribute("name", "title");
		if (code2Now) code2Now.setAttribute("name", "code");

		form.action = registerAction;

		if (btnSubmit) btnSubmit.textContent = "登録";
		if (btnCancel) btnCancel.hidden = true;

		// ★編集終了：右は通常（登録用）に戻す（DOM作り直し後なので毎回取り直す）
		const rn =
			document.querySelector('[data-role="rightNormal"]') ||
			document.querySelector(".right-normal");

		const rp =
			document.querySelector('[data-role="rightPreview"]') ||
			document.querySelector(".right-preview");

		// 表示はCSSに任せる。JSは後遺症( inline display )だけ消す
		if (rn) rn.style.removeProperty("display");
		if (rp) rp.style.removeProperty("display");


		if (clearInputs) {
			if (groupTitleInput) groupTitleInput.value = "";
			if (titleInput) titleInput.value = "";
			if (codeArea) codeArea.value = "";
			if (previewTitleNow) previewTitleNow.value = "";
			if (previewCodeNow) previewCodeNow.value = "";
		}

		if (typeof updateButtonStates === "function") updateButtonStates();
		bringResizerToFront();

		if (typeof syncCancelVisibility === "function") syncCancelVisibility();
	}

	window.enterEditMode = enterEditMode;
	window.exitEditMode = exitEditMode;

	// ==============================
	// utils
	// ==============================
	function normalizeInputColumnsToTwo() {
		const columns = document.getElementById("input-columns");
		if (!columns) return;

		const left = document.getElementById("edit-title")?.closest(".code-column");
		if (!left) return;

		let right = columns.querySelector(".right-column");
		if (!right) {
			right = buildRightColumn();
			columns.appendChild(right);
		} else {
			ensureRightColumnInner(right);
		}

		const allResizers = Array.from(columns.querySelectorAll(".column-resizer"));
		let resizer = allResizers[0] || null;
		for (let i = 1; i < allResizers.length; i++) allResizers[i].remove();

		if (!resizer) {
			resizer = document.createElement("div");
			resizer.className = "column-resizer";
		}

		for (const el of Array.from(columns.children)) {
			if (el === left || el === right || el === resizer) continue;
			el.remove();
		}

		if (columns.firstElementChild !== left) {
			columns.insertBefore(left, columns.firstElementChild);
		}
		if (resizer.parentElement !== columns) {
			columns.insertBefore(resizer, right);
		}
		if (resizer.nextElementSibling !== right) {
			columns.insertBefore(resizer, right);
		}

		if (typeof initColumnResizers === "function") initColumnResizers(columns);

		resizer.style.position = "relative";
		resizer.style.zIndex = "50";
	}

	function buildRightColumn() {
		const right = document.createElement("div");
		right.className = "code-column right-column";
		right.innerHTML = `
      <div class="right-normal">
        <input type="text" id="title2" name="title" placeholder="タイトル">
        <textarea id="code2" name="code"></textarea>
      </div>

      <div class="right-preview">
        <input type="text" id="preview-title" placeholder="編集前タイトル" readonly>
        <textarea id="preview-code" placeholder="編集前コード" readonly></textarea>
      </div>
    `;
		return right;
	}

	function ensureRightColumnInner(right) {
		if (!right.querySelector(".right-normal") || !right.querySelector(".right-preview")) {
			right.innerHTML = `
        <div class="right-normal">
          <input type="text" id="title2" name="title" placeholder="タイトル">
          <textarea id="code2" name="code"></textarea>
        </div>

        <div class="right-preview">
          <input type="text" id="preview-title" placeholder="編集前タイトル" readonly>
          <textarea id="preview-code" placeholder="編集前コード" readonly></textarea>
        </div>
      `;
			return;
		}

		const t2 = right.querySelector("#title2") || right.querySelector(".right-normal input[type='text']");
		if (t2 && !t2.id) t2.id = "title2";

		const c2 = right.querySelector("#code2") || right.querySelector(".right-normal textarea");
		if (c2 && !c2.id) c2.id = "code2";

		const pt = right.querySelector("#preview-title") || right.querySelector(".right-preview input[type='text']");
		if (pt && !pt.id) pt.id = "preview-title";

		const pc = right.querySelector("#preview-code") || right.querySelector(".right-preview textarea");
		if (pc && !pc.id) pc.id = "preview-code";
	}

	function bringResizerToFront() {
		const columns = document.getElementById("input-columns");
		if (!columns) return;
		const resizer = columns.querySelector(".column-resizer");
		if (!resizer) return;
		resizer.style.position = "relative";
		resizer.style.zIndex = "50";
	}
})();
