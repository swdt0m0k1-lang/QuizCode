/**
 * /js/snippet-list.js
 * 一覧ページ専用（整理版）
 * - initは1回だけ
 * - clickはデリゲーション（documentに1本）
 * - save/cancelはinitで1回だけバインド
 */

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

	function findCardBySnippetId(id) {
		return qs('.btn-edit-snippet[data-snippet-id="' + id + '"]')?.closest(".card");
	}

	function updateCardUI(id, title, code, updatedAt) {
		const card = findCardBySnippetId(id);
		if (!card) return;

		const titleEl = qs(".card-title", card);
		if (titleEl) titleEl.textContent = title || "(無題)";

		const updatedEl = qs('.snippet-updated-at[data-snippet-id="' + id + '"]');
		if (updatedEl) updatedEl.textContent = updatedAt || "-";

		const preview = qs('.snippet-preview[data-snippet-id="' + id + '"]', card);
		if (preview && !preview.hidden) {
			preview.textContent = code || "";
			preview.dataset.loaded = "1";
		}
	}

	// --------------------------------------------
	// 表示トグル（ボタン見た目も統一）
	// --------------------------------------------
	function setShowButtonOpen(btn, isOpen) {
		// 初期状態は JSPで btn--secondary を付けている想定
		// 開いたら btn--primary にして「閉じる」にする
		if (!btn) return;

		if (isOpen) {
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

		// 閉じる
		if (!box.hidden) {
			box.hidden = true;
			setShowButtonOpen(showBtn, false);
			return;
		}

		// 開く
		box.hidden = false;
		setShowButtonOpen(showBtn, true);

		// 既に読み込み済みなら終わり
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
			box.textContent = data.code || "";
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

		// 現在選択グループを埋める（JSP body dataset 由来）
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

		const els = openEditor();
		if (!els || !els.hidId || !els.t || !els.c || !els.ot || !els.oc) return;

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

			els.ot.value = data.title || "";
			els.oc.value = data.code || "";
			els.t.value = data.title || "";
			els.c.value = data.code || "";
			els.t.focus();

		} catch (err) {
			console.error(err);
			alert("通信に失敗しました");
		}
	}

	async function handleEditSave() {
		const els = getEditorEls();
		if (!els) return;

		const ctx = getCtxPath();
		const id = (els.hidId?.value || "").trim();
		if (!id) { alert("編集対象がありません"); return; }

		const gid = (els.hidGid?.value || "").trim();
		const gtitle = (els.hidGttl?.value || "").trim();
		const title = els.t?.value || "";
		const code = els.c?.value || "";

		els.btnSave.disabled = true;

		try {
			// ① まずUIを仮更新
			updateCardUI(id, title || "(無題)", code || "", nowStamp());

			// ② 更新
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

			// ③ 確定値の取得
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

			// ④ UI確定
			if (latest) {
				const updatedAt = extractUpdatedAt(latest) || nowStamp();
				updateCardUI(id, latest.title, latest.code, updatedAt);

				els.ot.value = latest.title || "";
				els.oc.value = latest.code || "";
			} else {
				els.ot.value = title;
				els.oc.value = code;
			}

			// ⑤ 閉じる
			closeEditor(true);

		} catch (err) {
			console.error(err);
			alert("通信に失敗しました");
		} finally {
			els.btnSave.disabled = false;
		}
	}

	// --------------------------------------------
	// サーブレット操作（スニペット・グループ）
	// --------------------------------------------
	async function handleSnippetHardDelete(btn) {
		const ctx = getCtxPath();
		const snippetId = btn?.dataset?.snippetId;
		if (!snippetId) return;

		if (!confirm("このスニペットを完全削除しますか？（元に戻せません）")) return;

		btn.disabled = true;
		try {
			const res = await postForm(ctx + "/SnippetHardDeleteServlet", { snippetId });
			if (!res.ok) { alert("完全削除失敗: " + res.status); return; }
			location.reload();
		} catch (e) {
			console.error(e);
			alert("通信に失敗しました");
			btn.disabled = false;
		}
	}

	async function handleSnippetRestore(btn) {
		const ctx = getCtxPath();
		const snippetId = btn?.dataset?.snippetId;
		if (!snippetId) return;

		btn.disabled = true;
		try {
			const res = await postForm(ctx + "/SnippetRestoreServlet", { snippetId });
			if (!res.ok) { alert("復元失敗: " + res.status); btn.disabled = false; return; }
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
				alert("削除失敗: " + res.status);
				btn.disabled = false;
				return;
			}

			let data = null;
			try { data = await res.json(); }
			catch { location.reload(); return; }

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
					alert("削除確定に失敗しました: " + res2.status);
					btn.disabled = false;
					return;
				}

				location.reload();
				return;
			}

			location.reload();

		} catch (e) {
			console.error(e);
			alert("通信に失敗しました");
			btn.disabled = false;
		}
	}

	async function handleGroupTrashMove(btn) {
		const ctx = getCtxPath();
		const groupId = btn?.dataset?.groupId;
		if (!groupId) return;

		if (!confirm(`グループID ${groupId} をゴミ箱へ移動しますか？`)) return;

		btn.disabled = true;

		try {
			const res = await postForm(ctx + "/SnippetGroupDeleteServlet", { groupId });
			if (!res.ok) { alert("ゴミ箱移動に失敗: " + res.status); btn.disabled = false; return; }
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
			if (!res.ok) { alert("一括復元失敗: " + res.status); btn.disabled = false; return; }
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

		if (!confirm("このグループの削除済スニペットを全て完全削除しますか？（元に戻せません）")) return;

		btn.disabled = true;

		try {
			const res = await postForm(ctx + "/SnippetHardDeleteAllServlet", { groupId });
			if (!res.ok) { alert("一括完全削除失敗: " + res.status); btn.disabled = false; return; }
			location.reload();
		} catch (e) {
			console.error(e);
			alert("通信に失敗しました");
			btn.disabled = false;
		}
	}

	// --------------------------------------------
	// クリックルーティング（ここが一覧の心臓）
	// --------------------------------------------
	async function onDocumentClick(e) {
		// クリック対象のボタンだけ拾う（closest）
		const restoreSnippetBtn = e.target.closest(".btn-restore-snippet");
		const deleteSnippetBtn = e.target.closest(".btn-delete-snippet");
		const hardSnippetBtn = e.target.closest(".btn-hard-delete-snippet");

		if (hardSnippetBtn) return handleSnippetHardDelete(hardSnippetBtn);
		if (restoreSnippetBtn) return handleSnippetRestore(restoreSnippetBtn);
		if (deleteSnippetBtn) return handleSnippetDelete(deleteSnippetBtn);

		const restoreAllBtn = e.target.closest(".btn-restore-all");
		const hardDeleteAllBtn = e.target.closest(".btn-hard-delete-all");
		if (restoreAllBtn) return handleGroupRestoreAll(restoreAllBtn);
		if (hardDeleteAllBtn) return handleGroupHardDeleteAll(hardDeleteAllBtn);

		const groupTrashMoveBtn = e.target.closest(".btn-delete-group");
		if (groupTrashMoveBtn) return handleGroupTrashMove(groupTrashMoveBtn);

		const editBtn = e.target.closest(".btn-edit-snippet");
		if (editBtn) return handleEditOpen(editBtn);

		const showBtn = e.target.closest(".btn-show-snippet");
		if (showBtn) return handleToggleSnippetShow(showBtn);
	}

	// --------------------------------------------
	// init（発火タイミングの整合性）
	// --------------------------------------------
	function init() {
		// 1) まず body classで「このページだけ」を保証
		if (!document.body?.classList?.contains("snippet-list-page")) return;

		// 2) dataset必須チェック（無いとAPI URL壊れる）
		if (!document.body.dataset.contextPath) {
			console.warn("snippet-list: data-context-path is missing");
		}

		// 3) クリックは1本だけ（デリゲーション）
		document.addEventListener("click", onDocumentClick);

		// 4) save/cancel のバインドは1回だけ
		const els = getEditorEls();
		if (els?.btnCancel) els.btnCancel.addEventListener("click", () => closeEditor(true));
		if (els?.btnSave) els.btnSave.addEventListener("click", handleEditSave);

		// 5) 表示ボタンの初期見た目の整合
		//    JSPで btn--secondary を付けている想定だが、念のため整える
		qsa(".btn-show-snippet").forEach((btn) => {
			btn.classList.add("btn--secondary");
			btn.classList.remove("btn--primary");
			// テキストが「閉じる」で残ってたら事故なので戻す
			if ((btn.textContent || "").trim() === "閉じる") btn.textContent = "表示";
		});
	}

	// deferでも動くが、保険としてDOMContentLoadedも噛ませる（どっちでも1回しかinitされない）
	if (document.readyState === "loading") {
		document.addEventListener("DOMContentLoaded", init);
	} else {
		init();
	}
})();
