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

	function isTrashMode() {
		// JSPでゴミ箱モード時だけ .mode-badge が出る想定
		return !!document.querySelector(".mode-badge");
	}

	function getSelectedGroupId() {
		return (document.body.dataset.selectedGroupId || "").trim();
	}

	// --------------------------------------------
	// カードUI更新
	// --------------------------------------------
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
			updateCardUI(id, title || "(無題)", code || "", nowStamp());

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
				updateCardUI(id, latest.title, latest.code, updatedAt);
				els.ot.value = latest.title || "";
				els.oc.value = latest.code || "";
			} else {
				els.ot.value = title;
				els.oc.value = code;
			}

			closeEditor(true);

		} catch (err) {
			console.error(err);
			alert("通信に失敗しました");
		} finally {
			els.btnSave.disabled = false;
		}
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

			// needsConfirm が来る設計ならここで対応（来なければ普通にreload）
			let data = null;
			try { data = await res.json(); } catch { /* ignore */ }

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
			// ① 個別スニペットを完全削除
			const res = await postForm(ctx + "/SnippetHardDeleteServlet", { snippetId });
			if (!res.ok) {
				const text = await res.text().catch(() => "");
				alert("完全削除失敗: " + res.status + (text ? ("\n" + text) : ""));
				btn.disabled = false;
				return;
			}

			// ② ゴミ箱モードなら「空ならグループも消す」を試す
			//    ※ここで呼ぶ /SnippetGroupHardDeleteServlet は「グループだけ消す」安全版が前提
			const groupId = getSelectedGroupId();
			if (isTrashMode() && groupId) {
				try {
					const r2 = await postForm(ctx + "/SnippetGroupHardDeleteServlet", { groupId });
					if (r2.status === 204) {
						location.href = ctx + "/snippetList"; // groupIdを落とす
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
			// ① まず「削除済みを全削除」(本来の役割)
			const r1 = await postForm(ctx + "/SnippetHardDeleteAllServlet", { groupId });
			if (!r1.ok) {
				const text = await r1.text().catch(() => "");
				alert("一括完全削除に失敗しました: " + r1.status + (text ? ("\n" + text) : ""));
				btn.disabled = false;
				return;
			}

			// ② 次に「0件ならグループ削除」
			const r2 = await postForm(ctx + "/SnippetGroupHardDeleteServlet", { groupId });

			if (r2.status === 204) {
				location.href = ctx + "/snippetList";
				return;
			}

			// 409(まだ残ってる)等 → グループは残す。表示更新だけ。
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
		const hardSnippetBtn = e.target.closest(".btn-hard-delete-snippet");
		if (hardSnippetBtn) return handleSnippetHardDelete(hardSnippetBtn);

		const restoreSnippetBtn = e.target.closest(".btn-restore-snippet");
		if (restoreSnippetBtn) return handleSnippetRestore(restoreSnippetBtn);

		const deleteSnippetBtn = e.target.closest(".btn-delete-snippet");
		if (deleteSnippetBtn) return handleSnippetDelete(deleteSnippetBtn);

		const restoreAllBtn = e.target.closest(".btn-restore-all");
		if (restoreAllBtn) return handleGroupRestoreAll(restoreAllBtn);

		const hardDeleteAllBtn = e.target.closest(".btn-hard-delete-all");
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
		if (!document.body?.classList?.contains("snippet-list-page")) return;

		if (!document.body.dataset.contextPath) {
			console.warn("snippet-list: data-context-path is missing");
		}

		document.addEventListener("click", onDocumentClick);

		const els = getEditorEls();
		if (els?.btnCancel) els.btnCancel.addEventListener("click", () => closeEditor(true));
		if (els?.btnSave) els.btnSave.addEventListener("click", handleEditSave);

		qsa(".btn-show-snippet").forEach((btn) => {
			btn.classList.add("btn--secondary");
			btn.classList.remove("btn--primary");
			if ((btn.textContent || "").trim() === "閉じる") btn.textContent = "表示";
		});
	}

	if (document.readyState === "loading") {
		document.addEventListener("DOMContentLoaded", init);
	} else {
		init();
	}
})();
