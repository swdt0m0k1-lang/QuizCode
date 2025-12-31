(() => {
	// ===============================
	// 要素参照（data-action 優先 / ID互換）
	// ===============================
	const form =
		document.getElementById("snippet-form") ||
		document.querySelector('form[action*="CodeFormRegisterServlet"]');
	if (!form) return;

	const ctx = document.body.dataset.contextPath || "";

	// hidden（更新対象）
	const editSnippetId =
		document.getElementById("editSnippetId") ||
		document.querySelector('input[name="editSnippetId"]');

	const editGroupId =
		document.getElementById("editGroupId") ||
		document.querySelector('input[name="editGroupId"]');

	// グループ名
	const groupTitleInput =
		document.getElementById("edit-group-title") ||
		document.querySelector('input[name="groupTitle"]');

	// 左（編集）
	const titleInput =
		document.getElementById("edit-title") ||
		document.querySelector('#input-columns .code-column input[type="text"]');

	const codeArea =
		document.getElementById("edit-code") ||
		document.querySelector('#input-columns .code-column textarea');

	// 送信/キャンセル（data-action優先）
	const btnSubmit =
		document.querySelector('[data-action="submit"]') ||
		document.getElementById("btn-submit");

	const btnCancel =
		document.querySelector('[data-action="cancelEdit"]') ||
		document.getElementById("btn-cancel-edit");

	const registerAction = "CodeFormRegisterServlet";
	const updateAction = `${ctx}/SnippetUpdateServlet`;


	// ==============================
	// 右側プレビュー（readonly）
	// - 選択/コピーはしやすく（フォーカスは許可）
	// - ただしフォーカスリング（黒枠）だけ確実に消す（JSで上書き）
	// ==============================
	(function initNoFocusRightPreview() {
		const PREVIEW_SEL =
			'[data-role="rightPreview"] #preview-title, [data-role="rightPreview"] #preview-code,' +
			'.right-preview #preview-title, .right-preview #preview-code';

		function isPreviewField(el) {
			return !!el && el.matches && el.matches(PREVIEW_SEL);
		}

		function killFocusRing(el) {
			// outline / shadow / borderハイライトを潰す
			el.style.outline = "none";
			el.style.boxShadow = "none";
			el.style.webkitBoxShadow = "none";

			// ブラウザが border-color を変えるケースの保険
			el.style.borderColor = "transparent";

			// 見た目は「表示専用」寄せ（必要なら）
			el.style.background = "transparent";
			el.style.cursor = "text"; // ★コピーできると分かるカーソル
		}

		// pointerdown の時点で一旦スタイルを当てる（クリック直後の見た目に効く）
		document.addEventListener(
			"pointerdown",
			(e) => {
				const el = e.target;
				if (!isPreviewField(el)) return;
				killFocusRing(el);
				// preventDefault/blur はしない（＝ドラッグ選択しやすい）
			},
			{ capture: true }
		);

		// focusin は :focus-visible が付いた「後」にリングが出ることがあるので、
		// 1フレーム遅らせて上書きする（これが確実）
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

		// 念のため：ページロード時にも適用
		document.querySelectorAll(PREVIEW_SEL).forEach((el) => killFocusRing(el));
	})();


	// -----------------------------
	// 下の「編集」→ 上へ転送
	// -----------------------------
	document.addEventListener("click", (e) => {
		// data-action を優先（互換で旧クラスも拾う）
		const btn =
			e.target.closest('[data-action="editSnippet"]') ||
			e.target.closest(".btn-edit-snippet");

		if (!btn) return;

		const col = btn.closest(".group2 .code-column");
		if (!col) return;

		const snippetId = col.dataset.snippetId || "";
		const groupId = col.dataset.groupId || "";

		const groupEl = col.closest(".snippet-group");
		const groupTitleEl = groupEl?.querySelector(".group-title");
		const groupTitle = getTextExcluding(groupTitleEl, "span.deleted");

		const h4 = col.querySelector("h4");
		const title = getTextExcluding(h4, ".drag-handle, span.deleted");

		const code = col.querySelector("pre.code-box code")?.textContent ?? "";

		enterEditMode({ snippetId, groupId, groupTitle, title, code });
		titleInput?.focus();
	});

	// -----------------------------
	// キャンセル
	// -----------------------------
	btnCancel?.addEventListener("click", () => exitEditMode(true));

	// -----------------------------
	// 編集モードなのに対象IDがない submit は禁止（事故防止）
	// -----------------------------
	form.addEventListener("submit", (e) => {
		if (document.body.classList.contains("is-editing")) {
			if (!editSnippetId?.value) {
				e.preventDefault();
				alert("編集対象が未選択です。下の編集ボタンから選択してください。");
				return;
			}
		}
	});

	function enterEditMode({ snippetId, groupId, groupTitle, title, code }) {
		// 1) 必ず上の入力エリアを2列へ整形
		normalizeInputColumnsToTwo();

		// 2) 編集モードON
		document.body.classList.add("is-editing");

		if (editSnippetId) editSnippetId.value = snippetId;
		if (editGroupId) editGroupId.value = groupId;

		// グループ名：編集可能
		if (groupTitleInput) {
			groupTitleInput.value = groupTitle;
			groupTitleInput.readOnly = false;
		}

		// 左：編集
		if (titleInput) titleInput.value = title;
		if (codeArea) codeArea.value = code;

		// 右要素は生成されている可能性があるので「今」取り直す
		const title2Now = document.getElementById("title2");
		const code2Now = document.getElementById("code2");
		const previewTitleNow = document.getElementById("preview-title");
		const previewCodeNow = document.getElementById("preview-code");

		// 右：編集前プレビュー
		if (previewTitleNow) previewTitleNow.value = title;
		if (previewCodeNow) previewCodeNow.value = code;

		// 更新中は右（登録2本目）を送信対象から外す
		if (title2Now) title2Now.removeAttribute("name");
		if (code2Now) code2Now.removeAttribute("name");

		// 更新へ
		form.action = updateAction;

		if (btnSubmit) btnSubmit.textContent = "更新保存";
		if (btnCancel) btnCancel.hidden = false;

		// 列数が変わっている可能性があるのでボタン状態も更新
		if (typeof updateButtonStates === "function") updateButtonStates();

		bringResizerToFront();
	}

	function exitEditMode(clearInputs) {
		document.body.classList.remove("is-editing");

		if (editSnippetId) editSnippetId.value = "";
		if (editGroupId) editGroupId.value = "";

		// 右要素は「今」取り直す
		const title2Now = document.getElementById("title2");
		const code2Now = document.getElementById("code2");
		const previewTitleNow = document.getElementById("preview-title");
		const previewCodeNow = document.getElementById("preview-code");

		// 右（登録2本目）のnameを戻す
		if (title2Now) title2Now.setAttribute("name", "title");
		if (code2Now) code2Now.setAttribute("name", "code");

		form.action = registerAction;

		if (btnSubmit) btnSubmit.textContent = "登録";
		if (btnCancel) btnCancel.hidden = true;

		if (clearInputs) {
			// キャンセル時：グループ名も消す
			if (groupTitleInput) groupTitleInput.value = "";

			if (titleInput) titleInput.value = "";
			if (codeArea) codeArea.value = "";

			if (previewTitleNow) previewTitleNow.value = "";
			if (previewCodeNow) previewCodeNow.value = "";
		}

		if (typeof updateButtonStates === "function") updateButtonStates();
		bringResizerToFront();
	}

	// -----------------------------
	// utils
	// -----------------------------
	function getTextExcluding(rootEl, excludeSelector) {
		if (!rootEl) return "";
		const clone = rootEl.cloneNode(true);
		clone.querySelectorAll(excludeSelector).forEach((n) => n.remove());
		return (clone.textContent || "").trim();
	}

	/**
	 * 上部 input-columns を「必ず 2列（left / resizer / right）」にする
	 * - right-column が無ければ作成
	 * - 列が増えていたら削除
	 * - resizer は既存を優先。無ければ作成
	 */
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

		// 新しくresizerを作った場合、イベントが付いてないので initColumnResizers を呼ぶ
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
