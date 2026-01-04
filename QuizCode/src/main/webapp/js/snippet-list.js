/**
 * /js/snippet-list.js
 * 一覧ページ専用（カード固定 / 全体表はサーバ表示）
 *
 * - initは1回だけ
 * - clickはデリゲーション（documentに1本）
 * - save/cancelはinitで1回だけバインド
 *
 * ★要件対応:
 *  - 「追加」はDBに作らない（保存時にINSERT）
 *  - 6件上限（クライアント/サーバ両方）
 *  - title/code が空でも "" で登録
 *  - キャンセルは取り消し（＝何も作ってないので閉じるだけ）
 *
 * ★重要:
 *  - 全体表(allMode=1)は JSP(サーバ)で表示するだけ
 *    → JSで表を開閉したり、カード表示を切り替えたりしない
 */
const STORAGE_AUTO_EDIT_SNIPPET_KEY = "snippetList.autoEditSnippetId";

(function() {
	// 二重読み込み対策（超重要）
	if (window.__SNIPPET_LIST_INITED__) return;
	window.__SNIPPET_LIST_INITED__ = true;

	// --------------------------------------------
	// 基本ユーティリティ
	// --------------------------------------------
	function qs(sel, root = document) { return root.querySelector(sel); }
	function qsa(sel, root = document) { return Array.from(root.querySelectorAll(sel)); }

	function getCtxPath() {
		let p = document.body?.dataset?.contextPath || "";
		if (p === "/") p = "";
		return p;
	}

	function isAllMode() {
		return (document.body?.dataset?.allMode || "0") === "1";
	}

	function sleep(ms) { return new Promise((r) => setTimeout(r, ms)); }
	function pad2(n) { return String(n).padStart(2, "0"); }
	function nowStamp() {
		const d = new Date();
		return (
			d.getFullYear() + "-" +
			pad2(d.getMonth() + 1) + "-" +
			pad2(d.getDate()) + " " +
			pad2(d.getHours()) + ":" +
			pad2(d.getMinutes()) + ":" +
			pad2(d.getSeconds())
		);
	}

	function extractUpdatedAt(latest) {
		if (!latest) return null;
		const cand =
			latest.updatedAt ??
			latest.updated_at ??
			latest.UPDATED_AT ??
			latest.updated ??
			latest.updatedTime ??
			latest.updated_time ??
			null;
		if (!cand) return null;
		return String(cand);
	}

	async function postForm(url, bodyObj) {
		const body = Object.entries(bodyObj)
			.map(([k, v]) => `${encodeURIComponent(k)}=${encodeURIComponent(v ?? "")}`)
			.join("&");

		return fetch(url, {
			method: "POST",
			headers: { "Content-Type": "application/x-www-form-urlencoded" },
			body
		});
	}

	function isTrashMode() {
		// JSPでゴミ箱モード時だけ .mode-badge が出る想定
		return !!document.querySelector(".mode-badge");
	}

	function getSelectedGroupId() {
		return (document.body.dataset.selectedGroupId || "").trim();
	}

	// ★「実スニペットカード」だけ数える（メッセージカードを除外）
	function countRealSnippetCards() {
		return document.querySelectorAll('.cards .btn-show-snippet[data-snippet-id]').length;
	}

	// ★編集状態（新規/既存の判定）
	let __editingIsNew = false;

	// --------------------------------------------
	// グループ名：インライン変更（同じ行）
	// --------------------------------------------
	let __groupRenameOriginal = "";

	function getGroupRenameEls() {
		const txt = qs("#groupTitleText");
		const input = qs("#groupTitleInput");
		const btnEdit = qs("#btnGroupRename");
		const btnSave = qs("#btnGroupRenameSave");     // ない場合もある
		const btnCancel = qs("#btnGroupRenameCancel"); // ない場合もある
		if (!txt || !input || !btnEdit) return null;

		return { txt, input, btnEdit, btnSave, btnCancel };
	}

	function ensureGroupRenameButtons() {
		// すでにあるならOK
		if (qs("#btnGroupRenameSave") && qs("#btnGroupRenameCancel")) return;

		const editBtn = qs("#btnGroupRename");
		if (!editBtn) return;

		const gid = editBtn.dataset.groupId || getSelectedGroupId();

		const save = document.createElement("button");
		save.id = "btnGroupRenameSave";
		save.type = "button";
		save.className = "btn btn--primary btn--sm";
		save.hidden = true;
		save.textContent = "保存";
		if (gid) save.dataset.groupId = gid;

		const cancel = document.createElement("button");
		cancel.id = "btnGroupRenameCancel";
		cancel.type = "button";
		cancel.className = "btn btn--secondary btn--sm";
		cancel.hidden = true;
		cancel.textContent = "キャンセル";

		// 「グループ名を変更」の直後に差し込む（順番：保存→キャンセル）
		editBtn.insertAdjacentElement("afterend", cancel);
		editBtn.insertAdjacentElement("afterend", save);
	}



	function enterGroupRename() {
		// ★必要なら保存/キャンセル生成
		ensureGroupRenameButtons();

		// ★生成後に取り直す（btnSave/btnCancelが取れる）
		const els = getGroupRenameEls();
		if (!els) return;

		if (els.btnEdit.disabled) return;

		__groupRenameOriginal = (els.input.value ?? els.txt.textContent ?? "");

		// 表示→編集へ
		els.txt.hidden = true;
		els.input.hidden = false;

		// 「グループ名を変更」→「保存/キャンセル」
		els.btnEdit.hidden = true;
		if (els.btnSave) els.btnSave.hidden = false;
		if (els.btnCancel) els.btnCancel.hidden = false;

		els.input.focus();
		els.input.select();

		// ★追加ボタンを一時的に無効化（元状態を保存）
		const addBtn = qs(".btn-add-snippet");
		if (addBtn) {
			addBtn.dataset.prevDisabled = addBtn.disabled ? "1" : "0";
			addBtn.disabled = true;
		}
	}


	function exitGroupRename(restore) {
		const els = getGroupRenameEls();
		if (!els) return;

		if (restore) {
			els.input.value = __groupRenameOriginal;
			els.txt.textContent = __groupRenameOriginal;
		}

		// 編集→表示へ
		els.txt.hidden = false;
		els.input.hidden = true;

		// 「グループ名を変更」だけ表示
		els.btnEdit.hidden = false;

		// ★保存/キャンセルは “hidden” ではなく DOMから消す（確実に消える）
		qs("#btnGroupRenameSave")?.remove();
		qs("#btnGroupRenameCancel")?.remove();

		// ★追加ボタンを元の状態に戻す
		const addBtn = qs(".btn-add-snippet");
		if (addBtn) {
			const prev = addBtn.dataset.prevDisabled;
			addBtn.disabled = (prev === "1");
			delete addBtn.dataset.prevDisabled;
		}
	}



	function updateSidebarGroupTitle(groupId, newTitle) {
		if (!groupId) return;

		const target = String(groupId);

		// sidebar: 通常カテゴリ側 or ゴミ箱側 どちらにもあるので全部走査して「groupIdが完全一致」だけ更新
		const links = document.querySelectorAll(".sidebar a.group");
		links.forEach(a => {
			const href = a.getAttribute("href") || "";
			try {
				// 相対URLでも解析できるように base を付ける
				const u = new URL(href, location.origin);
				const gid = u.searchParams.get("groupId");
				if (gid === target) {
					const titleEl = a.querySelector(".group-title");
					if (titleEl) titleEl.textContent = newTitle;
				}
			} catch {
				// href が変でも無視
			}
		});
	}

	async function saveGroupRename(groupId) {
		const els = getGroupRenameEls();
		if (!els) return;
		if (!groupId) return;

		const ctx = getCtxPath();
		const newTitle = (els.input.value ?? ""); // 空も許可（運用に合わせる）
		// ★btnSave が無いケースに備える
		if (els.btnSave) els.btnSave.disabled = true;

		try {
			const res = await postForm(ctx + "/SnippetGroupRenameServlet", {
				groupId,
				title: newTitle
			});

			if (!res.ok) {
				const t = await res.text().catch(() => "");
				alert("グループ名の更新に失敗しました: " + res.status + (t ? ("\n" + t) : ""));
				return;
			}

			// 右側反映
			els.txt.textContent = newTitle;

			// data-selected-group-title も更新（次のUI利用のため）
			document.body.dataset.selectedGroupTitle = newTitle;

			// 左サイド反映（★完全一致で更新）
			updateSidebarGroupTitle(groupId, newTitle);

			exitGroupRename(false);

		} catch (e) {
			console.error(e);
			alert("通信に失敗しました");
		} finally {
			els.btnSave.disabled = false;
		}
	}

	function bindGroupRenameKey() {
		const txt = qs("#groupTitleText");
		const input = qs("#groupTitleInput");
		const btnEdit = qs("#btnGroupRename");
		if (!txt || !input || !btnEdit) return;

		if (input.dataset.bind === "1") return;
		input.dataset.bind = "1";

		input.addEventListener("keydown", (e) => {
			if (e.key === "Enter") {
				e.preventDefault();
				const els = getGroupRenameEls(); // その時点の要素を再取得
				const gid = els?.btnEdit?.dataset?.groupId || els?.btnSave?.dataset?.groupId || getSelectedGroupId();
				saveGroupRename(gid);
			}
			if (e.key === "Escape") {
				e.preventDefault();
				exitGroupRename(true);
			}
		});
	}


	// --------------------------------------------
	// 検索（サーバ検索へ遷移 / 解除）
	// - allModeでも動かす（遷移だけなら安全）
	// --------------------------------------------
	function initSearchFeature() {
		const searchBox = document.getElementById("searchBox");
		const btnSearch = document.getElementById("btnSearch");
		const btnClear = document.getElementById("btnClear");
		const hitEl = document.getElementById("searchHit");
		const ctx = getCtxPath();

		if (!searchBox) return;
		if (searchBox.dataset.bind === "1") return;
		searchBox.dataset.bind = "1";

		const cur = new URLSearchParams(location.search);
		const curQ = (cur.get("q") || "").trim();
		const includeDeleted = (document.body.dataset.includeDeleted === "1") ? "1" : "0";
		const all = isAllMode() ? "1" : "0";

		function goServerSearch(q) {
			const params = new URLSearchParams();
			const qq = (q || "").trim();
			if (qq !== "") params.set("q", qq);
			params.set("includeDeleted", includeDeleted);

			// ★全体表を強制OFF（サーバが allMode を保持してても確実に解除）
			params.set("all", "0");

			location.href = ctx + "/snippetList?" + params.toString();
		}

		function clearServerSearch() {
			const params = new URLSearchParams();
			params.set("includeDeleted", includeDeleted);

			// ★全体表を強制OFF
			params.set("all", "0");

			location.href = ctx + "/snippetList?" + params.toString();
		}



		function updateHit() {
			// allModeは cards が無いので件数表示は控えめに
			if (isAllMode()) {
				if (hitEl) hitEl.textContent = curQ ? "検索中" : "";
				return;
			}

			const cardsRoot = document.querySelector(".cards");
			if (!cardsRoot) return;

			// ★「実スニペットカード」を数える
			// - 通常モード: .card[data-snippet-id]
			// - 検索モード: data-snippet-id が無いので「このグループへ」ボタンで数える
			let n = cardsRoot.querySelectorAll('.card[data-snippet-id]').length;

			if (curQ) {
				// 検索結果は「このグループへ」ボタンが1カード1つある想定
				n = cardsRoot.querySelectorAll('.card .card-actions a.btn').length;
			}

			if (hitEl) {
				hitEl.textContent = curQ ? `検索結果: ${n} 件` : `表示: ${n} 件`;
			}
		}

		searchBox.addEventListener("keydown", (e) => {
			if (e.key === "Enter") {
				e.preventDefault();
				goServerSearch(searchBox.value);
			}
		});
		btnSearch?.addEventListener("click", () => goServerSearch(searchBox.value));
		btnClear?.addEventListener("click", () => clearServerSearch());

		updateHit();
	}

	function getQueryParam(name) {
		const u = new URL(location.href);
		return u.searchParams.get(name);
	}

	function removeQueryParam(name) {
		const u = new URL(location.href);
		u.searchParams.delete(name);
		history.replaceState({}, "", u.toString());
	}

	async function autoFocusSnippetFromQuery() {
		// allModeはカードが無いので何もしない
		if (isAllMode()) return;

		const autoId = getQueryParam("auto");
		if (!autoId) return;

		const card = document.querySelector(`.cards .card[data-snippet-id="${CSS.escape(autoId)}"]`);
		if (!card) {
			removeQueryParam("auto");
			return;
		}

		card.scrollIntoView({ behavior: "smooth", block: "center" });
		card.classList.add("is-auto-focus");
		setTimeout(() => card.classList.remove("is-auto-focus"), 1500);

		const showBtn = card.querySelector(`.btn-show-snippet[data-snippet-id="${CSS.escape(autoId)}"]`);
		if (showBtn) {
			try { await handleToggleSnippetShow(showBtn); } catch { }
		}

		removeQueryParam("auto");
	}

	function refreshSearch() {
		const searchBox = document.getElementById("searchBox");
		if (!searchBox) return;
		searchBox.dispatchEvent(new Event("input"));
	}

	// --------------------------------------------
	// カードUI更新（通常モードのみ）
	// --------------------------------------------
	function findCardBySnippetId(id) {
		return qs('.btn-edit-snippet[data-snippet-id="' + id + '"]')?.closest(".card");
	}

	function displayTitle(title) {
		return (title === "" ? "(無題)" : title);
	}

	function updateCardUI(id, title, code, updatedAt) {
		const card = findCardBySnippetId(id);
		if (!card) return;

		card.dataset.snippetId = String(id);
		card.dataset.title = (title ?? "");
		card.dataset.updated = (updatedAt ?? "");

		const titleEl = qs(".card-title", card);
		if (titleEl) titleEl.textContent = displayTitle(title ?? "");

		const updatedEl = qs('.snippet-updated-at[data-snippet-id="' + id + '"]', card);
		if (updatedEl) updatedEl.textContent = updatedAt || "-";

		const preview = qs('.snippet-preview[data-snippet-id="' + id + '"]', card);
		if (preview && !preview.hidden) {
			preview.textContent = code ?? "";
			preview.dataset.loaded = "1";
		}

		refreshSearch();
	}

	// --------------------------------------------
	// 並び替え（現在のsortSelectに従う）
	// --------------------------------------------
	function parseTs(s) {
		if (!s) return 0;
		const v = String(s).replace(" ", "T"); // Safari対策
		const t = Date.parse(v);
		return Number.isNaN(t) ? 0 : t;
	}

	function sortCardsByCurrentMode() {
		const wrap = qs(".cards");
		if (!wrap) return;

		// デフォルトを idAsc に変更する
		const mode = qs("#sortSelect")?.value || "idAsc";
		const cards = Array.from(wrap.querySelectorAll(".card[data-snippet-id]"));

		cards.sort((a, b) => {
			const ida = Number(a.dataset.snippetId || "0");
			const idb = Number(b.dataset.snippetId || "0");

			// ID順モードの追加
			if (mode === "idAsc") {
				return ida - idb;
			}

			if (mode === "titleAsc") {
				const ta = (a.dataset.title || "");
				const tb = (b.dataset.title || "");
				const c = ta.localeCompare(tb, "ja");
				return c !== 0 ? c : (ida - idb);
			}

			if (mode === "updatedAsc") {
				const ua = parseTs(a.dataset.updated);
				const ub = parseTs(b.dataset.updated);
				const c = ua - ub;
				return c !== 0 ? c : (ida - idb);
			}

			if (mode === "updatedDesc") {
				const ua = parseTs(a.dataset.updated);
				const ub = parseTs(b.dataset.updated);
				const c = ub - ua;
				// 更新日が同じならIDが新しい方を上にする(idb - ida)か、
				// 常にID順を守るなら(ida - idb)にするか検討してください
				return c !== 0 ? c : (idb - ida);
			}

			// fallbackも ID昇順にする
			return ida - idb;
		});

		for (const c of cards) wrap.appendChild(c);
	}

	// --------------------------------------------
	// 表示トグル（カード内）
	// --------------------------------------------
	function setShowButtonOpen(btn, open) {
		if (!btn) return;
		if (open) {
			btn.classList.remove("btn--secondary");
			btn.classList.add("btn--primary");
			btn.textContent = "閉じる";
		} else {
			btn.classList.remove("btn--primary");
			btn.classList.add("btn--secondary");
			btn.textContent = "表示";
		}
	}

	async function handleToggleSnippetShow(showBtn) {
		const ctx = getCtxPath();
		const snippetId = showBtn?.dataset?.snippetId;
		if (!snippetId) return;

		const card = showBtn.closest(".card");
		const box = card?.querySelector('.snippet-preview[data-snippet-id="' + snippetId + '"]');
		if (!box) return;

		if (!box.hidden) {
			box.hidden = true;
			setShowButtonOpen(showBtn, false);
			return;
		}

		box.hidden = false;
		setShowButtonOpen(showBtn, true);

		if (box.dataset.loaded === "1") return;

		const includeDeleted = (document.body.dataset.includeDeleted === "1") ? "1" : "0";

		try {
			const res = await fetch(
				ctx + "/snippetView?snippetId=" + encodeURIComponent(snippetId) +
				"&includeDeleted=" + includeDeleted,
				{ cache: "no-store" }
			);

			if (!res.ok) {
				box.textContent = "表示に失敗しました: " + res.status;
				return;
			}

			const data = await res.json();
			box.textContent = data.code ?? "";
			box.dataset.loaded = "1";

		} catch (err) {
			console.error(err);
			box.textContent = "通信に失敗しました";
		}
	}

	// --------------------------------------------
	// 編集パネル
	// --------------------------------------------
	function getEditorEls() {
		const panel = qs("#inline-editor");
		if (!panel) return null;

		return {
			panel,
			btnSave: qs("#btn-inline-save"),
			btnCancel: qs("#btn-inline-cancel"),
			hidId: qs("#inline-snippet-id"),
			hidGid: qs("#inline-group-id"),
			hidGttl: qs("#inline-group-title"),
			t: qs("#inline-title"),
			c: qs("#inline-code"),
			ot: qs("#inline-orig-title"),
			oc: qs("#inline-orig-code"),
		};
	}

	function openEditor() {
		const els = getEditorEls();
		if (!els) return null;

		els.panel.hidden = false;
		els.panel.scrollIntoView({ behavior: "smooth", block: "start" });

		if (els.hidGid) els.hidGid.value = document.body.dataset.selectedGroupId || "";
		if (els.hidGttl) els.hidGttl.value = document.body.dataset.selectedGroupTitle || "";

		return els;
	}

	function closeEditor(clear = true) {
		const els = getEditorEls();
		if (!els) return;

		els.panel.hidden = true;
		if (!clear) return;

		if (els.hidId) els.hidId.value = "";
		if (els.hidGid) els.hidGid.value = "";
		if (els.hidGttl) els.hidGttl.value = "";
		if (els.t) els.t.value = "";
		if (els.c) els.c.value = "";
		if (els.ot) els.ot.value = "";
		if (els.oc) els.oc.value = "";
	}

	async function handleEditOpen(editBtn) {
		const ctx = getCtxPath();
		const snippetId = editBtn?.dataset?.snippetId;
		if (!snippetId) return;

		const card = editBtn.closest(".card");
		const cardGroupId = (card?.dataset?.groupId || editBtn.dataset.groupId || "").trim();
		const selectedGroupId = (document.body.dataset.selectedGroupId || "").trim();

		if (!selectedGroupId && cardGroupId) {
			sessionStorage.setItem(STORAGE_AUTO_EDIT_SNIPPET_KEY, String(snippetId));
			const includeDeleted = (document.body.dataset.includeDeleted === "1") ? "1" : "0";

			location.href =
				ctx + "/snippetList?groupId=" + encodeURIComponent(cardGroupId) +
				"&includeDeleted=" + encodeURIComponent(includeDeleted);
			return;
		}

		const els = openEditor();
		if (!els || !els.hidId || !els.t || !els.c || !els.ot || !els.oc) return;

		__editingIsNew = false;

		try {
			const res = await fetch(
				ctx + "/snippetView?snippetId=" + encodeURIComponent(snippetId) + "&includeDeleted=1",
				{ cache: "no-store" }
			);
			if (!res.ok) {
				alert("読み込み失敗: " + res.status);
				return;
			}

			const data = await res.json();
			els.hidId.value = String(data.id || snippetId);

			els.ot.value = data.title ?? "";
			els.oc.value = data.code ?? "";
			els.t.value = data.title ?? "";
			els.c.value = data.code ?? "";
			els.t.focus();

		} catch (err) {
			console.error(err);
			alert("通信に失敗しました");
		}
	}

	function openEditorForNewSnippet() {
		const els = openEditor();
		if (!els || !els.hidId || !els.t || !els.c || !els.ot || !els.oc) return;

		els.hidId.value = "";
		els.ot.value = "";
		els.oc.value = "";
		els.t.value = "";
		els.c.value = "";
		els.t.focus();

		__editingIsNew = true;
	}

	// --------------------------------------------
	// 追加（保存時にINSERTする）
	// --------------------------------------------
	function bumpSnippetCount(delta) {
		// ★新UI: badge(#groupCountBadge) を更新する
		const badge = document.getElementById("groupCountBadge");
		if (!badge) return;

		const cur = parseInt((badge.textContent || "0").trim(), 10);
		const safeCur = Number.isNaN(cur) ? 0 : cur;
		const next = Math.max(0, safeCur + delta);

		badge.textContent = String(next);
	}


	function removeEmptyMessageCardIfExists() {
		const cards = qs(".cards");
		if (!cards) return;

		qsa(".card", cards).forEach(card => {
			const t = qs(".card-title", card)?.textContent || "";
			if (t.includes("スニペットがありません")) card.remove();
		});
	}

	function insertNewSnippetCard(snippetId, title, updatedAt) {
		const cards = qs(".cards");
		if (!cards) return null;

		const card = document.createElement("div");
		card.className = "card";
		card.dataset.snippetId = String(snippetId);
		card.dataset.title = (title ?? "");
		card.dataset.updated = (updatedAt || nowStamp());
		card.dataset.deleted = "0";

		card.innerHTML = `
			<div class="card-title">${displayTitle(title ?? "")}</div>

			<div class="card-meta">
				<span>ID:${snippetId}</span>
				<span>更新: <span class="snippet-updated-at" data-snippet-id="${snippetId}">${updatedAt || nowStamp()}</span></span>
				<span>状態:有効</span>
			</div>

			<div class="card-actions snippet-actions">
				<button class="btn btn--secondary btn--sm btn-show-snippet"
					type="button" data-snippet-id="${snippetId}">表示</button>

				<button class="btn btn--secondary btn--sm btn-edit-snippet"
					type="button" data-snippet-id="${snippetId}">編集</button>

				<button class="btn btn--danger btn--sm btn-delete-snippet"
					type="button" data-snippet-id="${snippetId}">削除</button>
			</div>

			<div class="snippet-preview" data-snippet-id="${snippetId}" hidden="hidden">
				<div class="muted">読み込み中...</div>
			</div>
		`;

		cards.appendChild(card); // いったん追加
		refreshSearch();
		return card;
	}

	async function handleSnippetAdd(btn) {
		const groupId = btn?.dataset?.groupId || getSelectedGroupId();
		if (!groupId) { alert("グループが未選択です"); return; }
		if (isTrashMode()) return;

		if (countRealSnippetCards() >= 6) {
			alert("このグループは最大6件までです");
			return;
		}

		openEditorForNewSnippet();
	}

	// --------------------------------------------
	// スニペット操作
	// --------------------------------------------
	async function handleSnippetRestore(btn) {
		const ctx = getCtxPath();
		const snippetId = btn?.dataset?.snippetId;
		if (!snippetId) return;

		btn.disabled = true;
		try {
			const res = await postForm(ctx + "/SnippetRestoreServlet", { snippetId });
			if (!res.ok) {
				const text = await res.text().catch(() => "");
				alert("復元失敗: " + res.status + (text ? ("\n" + text) : ""));
				btn.disabled = false;
				return;
			}
			location.reload();
		} catch (e) {
			console.error(e);
			alert("通信に失敗しました");
			btn.disabled = false;
		}
	}

	async function handleSnippetDelete(btn) {
		const ctx = getCtxPath();
		const snippetId = btn?.dataset?.snippetId;
		if (!snippetId) return;

		btn.disabled = true;

		try {
			const res = await postForm(ctx + "/SnippetDeleteServlet", { snippetId });

			if (!res.ok) {
				const text = await res.text().catch(() => "");
				alert("削除失敗: " + res.status + (text ? ("\n" + text) : ""));
				btn.disabled = false;
				return;
			}

			let data = null;
			try { data = await res.json(); } catch { }

			if (data && data.needsConfirm) {
				const ok = confirm(
					"このグループ内の有効スニペットが0件になります。\n" +
					"グループをゴミ箱へ移動しますか？"
				);
				if (!ok) { btn.disabled = false; return; }

				const res2 = await postForm(ctx + "/SnippetDeleteServlet", {
					snippetId,
					confirmLast: "1",
					moveGroup: "1"
				});

				if (!res2.ok) {
					const t2 = await res2.text().catch(() => "");
					alert("削除確定に失敗しました: " + res2.status + (t2 ? ("\n" + t2) : ""));
					btn.disabled = false;
					return;
				}
			}

			location.reload();

		} catch (e) {
			console.error(e);
			alert("通信に失敗しました");
			btn.disabled = false;
		}
	}

	async function handleSnippetHardDelete(btn) {
		const ctx = getCtxPath();
		const snippetId = btn?.dataset?.snippetId;
		if (!snippetId) return;

		if (!confirm("このスニペットを完全削除しますか？（元に戻せません）")) return;

		btn.disabled = true;
		try {
			const res = await postForm(ctx + "/SnippetHardDeleteServlet", { snippetId });
			if (!res.ok) {
				const text = await res.text().catch(() => "");
				alert("完全削除失敗: " + res.status + (text ? ("\n" + text) : ""));
				btn.disabled = false;
				return;
			}

			const groupId = getSelectedGroupId();
			if (isTrashMode() && groupId) {
				try {
					const r2 = await postForm(ctx + "/SnippetGroupHardDeleteServlet", { groupId });
					if (r2.status === 204) {
						location.href = ctx + "/snippetList";
						return;
					}
				} catch (e) {
					console.warn("group hard delete try failed", e);
				}
			}

			location.reload();

		} catch (e) {
			console.error(e);
			alert("通信に失敗しました");
			btn.disabled = false;
		}
	}

	// --------------------------------------------
	// 保存（新規ならINSERT / 既存ならUPDATE）
	// --------------------------------------------
	async function handleEditSave() {
		const els = getEditorEls();
		if (!els) return;

		const ctx = getCtxPath();
		const gid = (els.hidGid?.value || "").trim();
		const gtitle = (els.hidGttl?.value || "").trim();

		const title = (els.t?.value ?? "");
		const code = (els.c?.value ?? "");

		els.btnSave.disabled = true;

		try {
			if (__editingIsNew) {
				if (!gid) { alert("グループが未選択です"); return; }

				if (countRealSnippetCards() >= 6) {
					alert("このグループは最大6件までです");
					return;
				}

				const res = await postForm(ctx + "/SnippetCreateServlet", {
					groupId: gid,
					title: title,
					code: code
				});

				if (!res.ok) {
					let payload = null;
					const ct = res.headers.get("content-type") || "";
					if (ct.includes("application/json")) {
						payload = await res.json().catch(() => null);
					} else {
						const text = await res.text().catch(() => "");
						alert("登録失敗: " + res.status + (text ? ("\n" + text) : ""));
						return;
					}

					if (res.status === 409 && payload?.error === "limit") {
						alert(`このグループは最大${payload.max}件までです（現在 ${payload.current} 件）`);
						return;
					}

					alert("登録失敗: " + res.status + (payload ? ("\n" + JSON.stringify(payload)) : ""));
					return;
				}

				const data = await res.json().catch(() => null);
				const snippetId = data?.snippetId;
				if (!snippetId) {
					alert("登録はできましたが、IDが取得できませんでした");
					return;
				}

				removeEmptyMessageCardIfExists();
				insertNewSnippetCard(snippetId, title, extractUpdatedAt(data) || nowStamp());

				// ★並び選択に従って並べ直す（更新日順なら「末尾/先頭」へ動く）
				sortCardsByCurrentMode();

				bumpSnippetCount(+1);

				els.hidId.value = String(snippetId);
				els.ot.value = title;
				els.oc.value = code;
				__editingIsNew = false;

				closeEditor(true);
				return;
			}

			const id = (els.hidId?.value || "").trim();
			if (!id) { alert("編集対象がありません"); return; }

			// 先にUIだけ即時反映（体感速度）
			updateCardUI(id, title, code, nowStamp());

			const res = await fetch(ctx + "/SnippetUpdateServlet", {
				method: "POST",
				headers: {
					"Content-Type": "application/x-www-form-urlencoded",
					"X-Requested-With": "XMLHttpRequest"
				},
				body:
					"editSnippetId=" + encodeURIComponent(id) +
					"&editGroupId=" + encodeURIComponent(gid) +
					"&groupTitle=" + encodeURIComponent(gtitle) +
					"&title=" + encodeURIComponent(title) +
					"&code=" + encodeURIComponent(code)
			});

			if (!res.ok) {
				const text = await res.text().catch(() => "");
				console.error("update failed", res.status, text);
				alert("更新失敗: " + res.status);
				return;
			}

			await sleep(200);

			let latest = null;
			try {
				const r2 = await fetch(
					ctx + "/snippetView?snippetId=" + encodeURIComponent(id) + "&includeDeleted=1",
					{ cache: "no-store" }
				);
				if (r2.ok) latest = await r2.json();
			} catch (err) {
				console.warn("latest fetch failed", err);
			}

			if (latest) {
				const updatedAt = extractUpdatedAt(latest) || nowStamp();
				updateCardUI(id, latest.title ?? "", latest.code ?? "", updatedAt);
				els.ot.value = latest.title ?? "";
				els.oc.value = latest.code ?? "";
			} else {
				els.ot.value = title;
				els.oc.value = code;
			}

			// ★更新後も並び選択に従って並べ直す
			sortCardsByCurrentMode();

			closeEditor(true);

		} catch (err) {
			console.error(err);
			alert("通信に失敗しました");
		} finally {
			els.btnSave.disabled = false;
		}
	}

	// --------------------------------------------
	// グループ操作
	// --------------------------------------------
	async function handleGroupTrashMove(btn) {
		const ctx = getCtxPath();
		const groupId = btn?.dataset?.groupId;
		if (!groupId) return;

		if (!confirm(`グループID ${groupId} をゴミ箱へ移動しますか？`)) return;

		btn.disabled = true;

		try {
			const res = await postForm(ctx + "/SnippetGroupDeleteServlet", { groupId });
			if (!res.ok) {
				const text = await res.text().catch(() => "");
				alert("ゴミ箱移動に失敗: " + res.status + (text ? ("\n" + text) : ""));
				btn.disabled = false;
				return;
			}
			location.reload();
		} catch (e) {
			console.error(e);
			alert("通信に失敗しました");
			btn.disabled = false;
		}
	}

	async function handleGroupRestoreAll(btn) {
		const ctx = getCtxPath();
		const groupId = btn?.dataset?.groupId;
		if (!groupId) return;

		btn.disabled = true;

		try {
			const res = await postForm(ctx + "/SnippetRestoreAllServlet", { groupId });
			if (!res.ok) {
				const text = await res.text().catch(() => "");
				alert("一括復元失敗: " + res.status + (text ? ("\n" + text) : ""));
				btn.disabled = false;
				return;
			}
			location.reload();
		} catch (e) {
			console.error(e);
			alert("通信に失敗しました");
			btn.disabled = false;
		}
	}

	async function handleGroupHardDeleteAll(btn) {
		const ctx = getCtxPath();
		const groupId = btn?.dataset?.groupId;
		if (!groupId) return;

		if (!confirm(
			"このグループの削除済スニペットを全て完全削除し、\n" +
			"空になった場合はグループも完全削除します。\n" +
			"（元に戻せません）\n\n" +
			"続行しますか？"
		)) return;

		btn.disabled = true;

		try {
			const r1 = await postForm(ctx + "/SnippetHardDeleteAllServlet", { groupId });
			if (!r1.ok) {
				const text = await r1.text().catch(() => "");
				alert("一括完全削除に失敗しました: " + r1.status + (text ? ("\n" + text) : ""));
				btn.disabled = false;
				return;
			}

			const r2 = await postForm(ctx + "/SnippetGroupHardDeleteServlet", { groupId });

			if (r2.status === 204) {
				location.href = ctx + "/snippetList";
				return;
			}

			location.reload();

		} catch (e) {
			console.error(e);
			alert("通信に失敗しました");
			btn.disabled = false;
		}
	}

	// --------------------------------------------
	// クリックルーティング（通常モードのみ）
	// --------------------------------------------
	async function onDocumentClick(e) {
		const stop = () => { e.preventDefault(); e.stopPropagation(); };

		// --- グループ名変更（同じ行） ---
		const renameBtn = e.target.closest("#btnGroupRename");
		if (renameBtn) { stop(); enterGroupRename(); return; }

		const renameSaveBtn = e.target.closest("#btnGroupRenameSave");
		if (renameSaveBtn) {
			stop();
			const gid = renameSaveBtn.dataset.groupId || getSelectedGroupId();
			return Promise.resolve(saveGroupRename(gid)).catch(console.error);
		}

		const renameCancelBtn = e.target.closest("#btnGroupRenameCancel");
		if (renameCancelBtn) { stop(); exitGroupRename(true); return; }

		// --- スニペット操作 ---
		const addBtn = e.target.closest('[data-action="addSnippet"], .btn-add-snippet');
		if (addBtn) { stop(); return Promise.resolve(handleSnippetAdd(addBtn)).catch(console.error); }

		const hardSnippetBtn = e.target.closest(".btn-hard-delete-snippet");
		if (hardSnippetBtn) { stop(); return Promise.resolve(handleSnippetHardDelete(hardSnippetBtn)).catch(console.error); }

		const restoreSnippetBtn = e.target.closest(".btn-restore-snippet");
		if (restoreSnippetBtn) { stop(); return Promise.resolve(handleSnippetRestore(restoreSnippetBtn)).catch(console.error); }

		const deleteSnippetBtn = e.target.closest(".btn-delete-snippet");
		if (deleteSnippetBtn) { stop(); return Promise.resolve(handleSnippetDelete(deleteSnippetBtn)).catch(console.error); }

		const restoreAllBtn = e.target.closest(".btn-restore-all");
		if (restoreAllBtn) { stop(); return Promise.resolve(handleGroupRestoreAll(restoreAllBtn)).catch(console.error); }

		const hardDeleteAllBtn = e.target.closest(".btn-hard-delete-all");
		if (hardDeleteAllBtn) { stop(); return Promise.resolve(handleGroupHardDeleteAll(hardDeleteAllBtn)).catch(console.error); }

		const groupTrashMoveBtn = e.target.closest(".btn-delete-group");
		if (groupTrashMoveBtn) { stop(); return Promise.resolve(handleGroupTrashMove(groupTrashMoveBtn)).catch(console.error); }

		const editBtn = e.target.closest(".btn-edit-snippet");
		if (editBtn) { stop(); return Promise.resolve(handleEditOpen(editBtn)).catch(console.error); }

		const showBtn = e.target.closest(".btn-show-snippet");
		if (showBtn) { stop(); return Promise.resolve(handleToggleSnippetShow(showBtn)).catch(console.error); }
	}

	// --------------------------------------------
	// init
	// --------------------------------------------
	function init() {
		if (!document.body?.classList?.contains("snippet-list-page")) return;

		// 検索は allMode でも使う（遷移だけ）
		initSearchFeature();

		// グループ名変更の Enter/Esc（存在しない画面ではno-op）
		bindGroupRenameKey();

		// ★全体表モードは「表はサーバ表示のみ」なので、ここで終了
		if (isAllMode()) return;

		document.addEventListener("click", onDocumentClick);

		const els = getEditorEls();

		if (els?.btnCancel) els.btnCancel.addEventListener("click", () => {
			__editingIsNew = false;
			closeEditor(true);
		});

		if (els?.btnSave) els.btnSave.addEventListener("click", handleEditSave);

		// 表示ボタン初期状態
		qsa(".btn-show-snippet").forEach((btn) => {
			btn.classList.add("btn--secondary");
			btn.classList.remove("btn--primary");
			if ((btn.textContent || "").trim() === "閉じる") btn.textContent = "表示";
		});

		// ★並び替えの変更を即反映（カードだけ）
		const sortSel = qs("#sortSelect");
		if (sortSel && !sortSel.dataset.bind) {
			sortSel.dataset.bind = "1";
			sortSel.addEventListener("change", () => sortCardsByCurrentMode());
		}

		sortCardsByCurrentMode();

		const autoId = sessionStorage.getItem(STORAGE_AUTO_EDIT_SNIPPET_KEY);
		if (autoId) {
			sessionStorage.removeItem(STORAGE_AUTO_EDIT_SNIPPET_KEY);
			const btn = document.querySelector('.btn-edit-snippet[data-snippet-id="' + autoId + '"]');
			if (btn) btn.click();
		}
	}

	if (document.readyState === "loading") {
		document.addEventListener("DOMContentLoaded", init);
	} else {
		init();
	}

	// ★autoジャンプ（通常モードのみ）
	autoFocusSnippetFromQuery();

})();
