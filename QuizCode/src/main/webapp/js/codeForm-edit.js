/* ==================================================
   /js/codeForm-edit.js
   - snippet-manager からの橋渡し（enterEdit / cancelEdit）を受ける
   - ★is-adding(追加下書き)中は編集モードに入らない（状態破壊防止）
   - ★exitEditMode は is-adding を触らない（追加は snippet-manager が管理）
================================================== */

(() => {

	// ==================================================
	// 定数（散らばりやすい文字列・セレクタ・クラス名の集約）
	// ※「値を上に上げて見通し良くする」だけ。挙動は変えない。
	// ==================================================

	// --- body状態クラス（モード管理） ---
	const CLS_ADDING = "is-adding";   // 追加下書き中（snippet-managerが管理）
	const CLS_EDITING = "is-editing"; // 編集モード中（このJSが管理）

	// --- snippet-manager → codeForm 側イベント名 ---
	const EVT_ENTER_EDIT = "codeform:enterEdit";
	const EVT_CANCEL_EDIT = "codeform:cancelEdit";

	// --- フォーム検出（ID優先 / 互換セレクタ） ---
	const FORM_ID = "snippet-form";
	const FORM_FALLBACK_SEL = 'form[action*="CodeFormRegisterServlet"]';

	// --- hidden/input の互換参照（ID優先 / name 互換） ---
	const EDIT_SNIPPET_ID_SEL = "#editSnippetId, input[name='editSnippetId']";
	const EDIT_GROUP_ID_SEL = "#editGroupId, input[name='editGroupId']";

	// --- 入力（左カラム） ---
	const GROUP_TITLE_SEL = "#edit-group-title, input[name='groupTitle']";
	const LEFT_TITLE_SEL = "#edit-title, #input-columns .code-column input[type='text']";
	const LEFT_CODE_SEL = "#edit-code, #input-columns .code-column textarea";

	// --- ボタン（data-action 優先 / ID互換） ---
	const BTN_SUBMIT_SEL = '[data-action="submit"], #btn-submit';
	const BTN_CANCEL_SEL = '[data-action="cancelEdit"], #btn-cancel-edit';

	// --- 右側カラム（登録用/プレビュー用） ---
	const RIGHT_NORMAL_SEL = '[data-role="rightNormal"], .right-normal';
	const RIGHT_PREVIEW_SEL = '[data-role="rightPreview"], .right-preview';

	// --- 右側に作る input/textarea のID（右カラム組み立てと同期） ---
	const ID_TITLE2 = "title2";
	const ID_CODE2 = "code2";
	const ID_PREVIEW_TITLE = "preview-title";
	const ID_PREVIEW_CODE = "preview-code";

	// --- 2カラムの親 ---
	const INPUT_COLUMNS_ID = "input-columns";
	const RESIZER_CLASS = "column-resizer";

	// --- 右プレビュー（readonly）からフォーカスリング除去対象 ---
	const PREVIEW_FIELD_SEL =
		'[data-role="rightPreview"] #preview-title, [data-role="rightPreview"] #preview-code,' +
		".right-preview #preview-title, .right-preview #preview-code";

	// --- action名 ---
	const REGISTER_ACTION = "CodeFormRegisterServlet"; // 文字列（元コードに合わせてそのまま）
	const UPDATE_SERVLET = "SnippetUpdateServlet";     // ctx付きでURL組み立てするため分離


	// ===============================
	// snippet-manager からの橋渡しを受ける
	// ===============================
	document.addEventListener(EVT_ENTER_EDIT, (e) => {
		// 追加下書き中は編集に入らない（追加中の状態破壊を防ぐ）
		if (document.body.classList.contains(CLS_ADDING)) return;

		const data = e.detail || {};
		if (typeof window.enterEditMode === "function") {
			window.enterEditMode(data);

			// 編集突入後、タイトル欄へフォーカス（体感の使いやすさ）
			const titleInput =
				document.getElementById("edit-title") ||
				document.querySelector('#input-columns .code-column input[type="text"]');
			titleInput?.focus();
		}
	});

	document.addEventListener(EVT_CANCEL_EDIT, () => {
		// 追加下書き中は編集キャンセルを動かさない（追加は snippet-manager が管理）
		if (document.body.classList.contains(CLS_ADDING)) return;

		// 引数 true は「入力を消す」指定（元コードの意図を維持）
		if (typeof window.exitEditMode === "function") {
			window.exitEditMode(true);
		}
	});


	// ===============================
	// 要素参照（data-action 優先 / ID互換）
	// ===============================
	const form =
		document.getElementById(FORM_ID) ||
		document.querySelector(FORM_FALLBACK_SEL);
	if (!form) return;

	// contextPath（/QuizCode など）。存在しない場合は空で組み立てる
	const ctx = document.body.dataset.contextPath || "";

	// hidden（編集対象のID）
	const editSnippetId =
		document.getElementById("editSnippetId") ||
		document.querySelector("input[name='editSnippetId']");

	const editGroupId =
		document.getElementById("editGroupId") ||
		document.querySelector("input[name='editGroupId']");

	// 入力欄（左）
	const groupTitleInput =
		document.getElementById("edit-group-title") ||
		document.querySelector('input[name="groupTitle"]');

	const titleInput =
		document.getElementById("edit-title") ||
		document.querySelector('#input-columns .code-column input[type="text"]');

	const codeArea =
		document.getElementById("edit-code") ||
		document.querySelector('#input-columns .code-column textarea');

	// ボタン
	const btnSubmit =
		document.querySelector('[data-action="submit"]') ||
		document.getElementById("btn-submit");

	const btnCancel =
		document.querySelector('[data-action="cancelEdit"]') ||
		document.getElementById("btn-cancel-edit");

	// action（登録＝相対文字列 / 更新＝ctx付きURL）
	const registerAction = REGISTER_ACTION;
	const updateAction = `${ctx}/${UPDATE_SERVLET}`;

	// 右側（登録/プレビュー）表示の切替用（※現状は「存在確認＋後遺症除去」に使う）
	const rightNormal =
		document.querySelector('[data-role="rightNormal"]') ||
		document.querySelector('.right-normal');

	const rightPreview =
		document.querySelector('[data-role="rightPreview"]') ||
		document.querySelector('.right-preview');


	// ==============================
	// 右側プレビュー（readonly）フォーカスリング除去
	// - readonlyでもクリックやTabでフォーカスされると枠が出る場合がある
	// - UI上の「プレビューっぽさ」を守るため、outline等を消す
	// ==============================
	(function initNoFocusRightPreview() {

		// 対象判定：プレビュー側の readonly フィールドのみ
		function isPreviewField(el) {
			return !!el && el.matches && el.matches(PREVIEW_FIELD_SEL);
		}

		// 見た目だけリセット（機能はそのまま readonly ）
		function killFocusRing(el) {
			el.style.outline = "none";
			el.style.boxShadow = "none";
			el.style.webkitBoxShadow = "none";
			el.style.borderColor = "transparent";
			el.style.background = "transparent";
			el.style.cursor = "text";
		}

		// pointerdown と focusin の両方で潰す（ブラウザ差対策）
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

		// 初期表示時点でも適用
		document.querySelectorAll(PREVIEW_FIELD_SEL).forEach((el) => killFocusRing(el));
	})();


	// ==============================
	// 編集モードなのに対象IDがない submit は禁止（事故防止）
	// ★is-adding（追加下書き）は snippet-manager が横取りするので弾かない
	// ==============================
	form.addEventListener("submit", (e) => {
		if (document.body.classList.contains(CLS_ADDING)) return;

		if (document.body.classList.contains(CLS_EDITING)) {
			if (!editSnippetId?.value) {
				e.preventDefault();
				alert("編集対象が未選択です。下の編集ボタンから選択してください。");
				return;
			}
		}
	});


	// ==============================
	// enter / exit（編集モード切替）
	// ==============================
	function enterEditMode({ snippetId, groupId, groupTitle, title, code }) {
		if (document.body.classList.contains(CLS_ADDING)) return;

		// 入力UIを「2カラム（左＝編集、右＝登録+プレビュー）」に正規化
		normalizeInputColumnsToTwo();

		// 編集モードON
		document.body.classList.add(CLS_EDITING);

		// hiddenに編集対象を保持（更新サーブレットに渡す）
		if (editSnippetId) editSnippetId.value = snippetId;
		if (editGroupId) editGroupId.value = groupId;

		// グループタイトルは編集時のみ編集可
		if (groupTitleInput) {
			groupTitleInput.value = groupTitle;
			groupTitleInput.readOnly = false;
			groupTitleInput.disabled = false;
		}

		// 左カラム（編集入力）に値セット
		if (titleInput) titleInput.value = title;
		if (codeArea) codeArea.value = code;

		// 右カラム参照（右はDOM作り直しの可能性があるので毎回取り直す）
		const title2Now = document.getElementById(ID_TITLE2);
		const code2Now = document.getElementById(ID_CODE2);
		const previewTitleNow = document.getElementById(ID_PREVIEW_TITLE);
		const previewCodeNow = document.getElementById(ID_PREVIEW_CODE);

		// 右のプレビュー側（編集前内容）に反映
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

		// 編集中は右の「登録用name」を外す（送信対象の衝突防止）
		if (title2Now) title2Now.removeAttribute("name");
		if (code2Now) code2Now.removeAttribute("name");

		// action を更新用に切り替え
		form.action = updateAction;

		// ボタン文言を更新に
		if (btnSubmit) btnSubmit.textContent = "更新保存";

		// ★追加キャンセル由来の inline(!important) を消して、編集で必ず出す
		if (btnCancel) {
			btnCancel.hidden = false;
			btnCancel.removeAttribute("hidden");

			// inline style を強制リセット（display:none!important 等の後遺症対策）
			btnCancel.removeAttribute("style");

			// snippet-manager 側の共通同期があるなら、最終確定させる
			if (typeof syncCancelVisibility === "function") syncCancelVisibility();
		}

		// 右側の状態ログ（現状把握用）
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

		// 共通のボタン活性制御があるなら反映
		if (typeof updateButtonStates === "function") updateButtonStates();

		// リサイザーを前面に（ドラッグ不能になるのを防ぐ）
		bringResizerToFront();
	}

	function exitEditMode(clearInputs) {
		// 編集モードOFF
		document.body.classList.remove(CLS_EDITING);

		// hiddenをクリア（編集対象なし）
		if (editSnippetId) editSnippetId.value = "";
		if (editGroupId) editGroupId.value = "";

		// 右カラム参照（DOM作り直しの可能性があるので毎回取り直す）
		const title2Now = document.getElementById(ID_TITLE2);
		const code2Now = document.getElementById(ID_CODE2);
		const previewTitleNow = document.getElementById(ID_PREVIEW_TITLE);
		const previewCodeNow = document.getElementById(ID_PREVIEW_CODE);

		// 通常（登録）では右側の name を戻す
		if (title2Now) title2Now.setAttribute("name", "title");
		if (code2Now) code2Now.setAttribute("name", "code");

		// action を登録に戻す
		form.action = registerAction;

		// ボタンも登録表示に戻す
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

		// clearInputs=true のときは入力を空に戻す
		if (clearInputs) {
			if (groupTitleInput) groupTitleInput.value = "";
			if (titleInput) titleInput.value = "";
			if (codeArea) codeArea.value = "";
			if (previewTitleNow) previewTitleNow.value = "";
			if (previewCodeNow) previewCodeNow.value = "";
		}

		// 共通のボタン活性制御があるなら反映
		if (typeof updateButtonStates === "function") updateButtonStates();

		// リサイザー前面維持
		bringResizerToFront();

		// snippet-manager 側の共通同期があるなら反映
		if (typeof syncCancelVisibility === "function") syncCancelVisibility();
	}

	// snippet-manager から呼べるように window に公開
	window.enterEditMode = enterEditMode;
	window.exitEditMode = exitEditMode;


	// ==============================
	// utils
	// ==============================
	function normalizeInputColumnsToTwo() {
		const columns = document.getElementById(INPUT_COLUMNS_ID);
		if (!columns) return;

		// 左カラム（タイトル入力が入っている列）を基準に「残す列」を決める
		const left = document.getElementById("edit-title")?.closest(".code-column");
		if (!left) return;

		// 右カラム（登録+プレビュー）を確保（なければ生成）
		let right = columns.querySelector(".right-column");
		if (!right) {
			right = buildRightColumn();
			columns.appendChild(right);
		} else {
			ensureRightColumnInner(right);
		}

		// リサイザーは1本だけ残す（複数あると挙動が壊れる）
		const allResizers = Array.from(columns.querySelectorAll(`.${RESIZER_CLASS}`));
		let resizer = allResizers[0] || null;
		for (let i = 1; i < allResizers.length; i++) allResizers[i].remove();

		// なければ作る
		if (!resizer) {
			resizer = document.createElement("div");
			resizer.className = RESIZER_CLASS;
		}

		// columns直下は left / resizer / right だけにする（余分は削除）
		for (const el of Array.from(columns.children)) {
			if (el === left || el === right || el === resizer) continue;
			el.remove();
		}

		// 順序を left → resizer → right に揃える
		if (columns.firstElementChild !== left) {
			columns.insertBefore(left, columns.firstElementChild);
		}
		if (resizer.parentElement !== columns) {
			columns.insertBefore(resizer, right);
		}
		if (resizer.nextElementSibling !== right) {
			columns.insertBefore(resizer, right);
		}

		// 共通リサイザー初期化（存在する場合のみ）
		if (typeof initColumnResizers === "function") initColumnResizers(columns);

		// リサイザーを前面に（ドラッグ不能対策）
		resizer.style.position = "relative";
		resizer.style.zIndex = "50";
	}

	function buildRightColumn() {
		// 右は「登録用(right-normal)」と「編集前プレビュー(right-preview)」を内包
		const right = document.createElement("div");
		right.className = "code-column right-column";
		right.innerHTML = `
      <div class="right-normal">
        <input type="text" id="${ID_TITLE2}" name="title" placeholder="タイトル">
        <textarea id="${ID_CODE2}" name="code"></textarea>
      </div>

      <div class="right-preview">
        <input type="text" id="${ID_PREVIEW_TITLE}" placeholder="編集前タイトル" readonly>
        <textarea id="${ID_PREVIEW_CODE}" placeholder="編集前コード" readonly></textarea>
      </div>
    `;
		return right;
	}

	function ensureRightColumnInner(right) {
		// 右の中身が壊れていた/不足していた場合は作り直す
		if (!right.querySelector(".right-normal") || !right.querySelector(".right-preview")) {
			right.innerHTML = `
        <div class="right-normal">
          <input type="text" id="${ID_TITLE2}" name="title" placeholder="タイトル">
          <textarea id="${ID_CODE2}" name="code"></textarea>
        </div>

        <div class="right-preview">
          <input type="text" id="${ID_PREVIEW_TITLE}" placeholder="編集前タイトル" readonly>
          <textarea id="${ID_PREVIEW_CODE}" placeholder="編集前コード" readonly></textarea>
        </div>
      `;
			return;
		}

		// idが欠けている場合だけ補う（互換用）
		const t2 = right.querySelector(`#${ID_TITLE2}`) || right.querySelector(".right-normal input[type='text']");
		if (t2 && !t2.id) t2.id = ID_TITLE2;

		const c2 = right.querySelector(`#${ID_CODE2}`) || right.querySelector(".right-normal textarea");
		if (c2 && !c2.id) c2.id = ID_CODE2;

		const pt = right.querySelector(`#${ID_PREVIEW_TITLE}`) || right.querySelector(".right-preview input[type='text']");
		if (pt && !pt.id) pt.id = ID_PREVIEW_TITLE;

		const pc = right.querySelector(`#${ID_PREVIEW_CODE}`) || right.querySelector(".right-preview textarea");
		if (pc && !pc.id) pc.id = ID_PREVIEW_CODE;
	}

	function bringResizerToFront() {
		// リサイザーが他要素に埋もれるとドラッグ不能になることがあるため z-index を上げる
		const columns = document.getElementById(INPUT_COLUMNS_ID);
		if (!columns) return;
		const resizer = columns.querySelector(`.${RESIZER_CLASS}`);
		if (!resizer) return;
		resizer.style.position = "relative";
		resizer.style.zIndex = "50";
	}

})();
