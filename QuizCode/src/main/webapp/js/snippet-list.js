/**
 * /js/snippet-list.js
 * 一覧ページ専用（整理版）
 * - initは1回だけ
 * - clickはデリゲーション（documentに1本）
 * - save/cancelはinitで1回だけバインド
 *
 * ★要件対応:
 *  - 「追加」はDBに作らない（保存時にINSERT）
 *  - 6件上限（クライアント/サーバ両方）
 *  - title/code が空でも "" で登録
 *  - キャンセルは取り消し（＝何も作ってないので閉じるだけ）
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
	// 検索
	// - input: クライアント絞り込み（今表示中の .cards 内だけ）
	// - Enter / 検索ボタン: サーバー検索へ遷移（全体検索）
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

		// 現在のURLパラメータを読む
		const cur = new URLSearchParams(location.search);
		const curQ = (cur.get("q") || "").trim();
		const includeDeleted = (document.body.dataset.includeDeleted === "1") ? "1" : "0";

		// ★サーバー検索へ遷移（全体検索：groupIdは付けない）
		function goServerSearch(q) {
			const params = new URLSearchParams();
			if ((q || "").trim() !== "") params.set("q", (q || "").trim());
			params.set("includeDeleted", includeDeleted);

			location.href = ctx + "/snippetList?" + params.toString();
		}

		// ★サーバー検索を解除（qを外して再読込）
		function clearServerSearch() {
			const params = new URLSearchParams();

			// クリア後は「全体検索解除」＝ groupId無しに戻す（必要なら groupId維持に変更OK）
			params.set("includeDeleted", includeDeleted);

			location.href = ctx + "/snippetList?" + params.toString();
		}

		// 表示件数（表示中の.card数）を出すだけ（見た目の安心用）
		function updateHit() {
			const cardsRoot = document.querySelector(".cards");
			if (!cardsRoot) return;

			const cards = Array.from(cardsRoot.querySelectorAll(".card[data-snippet-id]"));
			const n = cards.length;

			if (hitEl) {
				hitEl.textContent = curQ ? `検索結果: ${n} 件` : `表示: ${n} 件`;
			}
		}

		// Enter / 検索ボタン = サーバー検索
		searchBox.addEventListener("keydown", (e) => {
			if (e.key === "Enter") {
				e.preventDefault();
				goServerSearch(searchBox.value);
			}
		});
		btnSearch?.addEventListener("click", () => goServerSearch(searchBox.value));

		// クリア = サーバー検索解除（確実に戻る）
		btnClear?.addEventListener("click", () => clearServerSearch());

		// 初期表示の件数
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
		const autoId = getQueryParam("auto");
		if (!autoId) return;

		const card = document.querySelector(`.cards .card[data-snippet-id="${CSS.escape(autoId)}"]`);
		if (!card) {
			// グループは開けたが、includeDeletedなど条件で表示されてない可能性
			removeQueryParam("auto");
			return;
		}

		// スクロール＆強調
		card.scrollIntoView({ behavior: "smooth", block: "center" });
		card.classList.add("is-auto-focus");
		setTimeout(() => card.classList.remove("is-auto-focus"), 1500);

		// できれば「表示」も開く（コード確認まで一気に行ける）
		const showBtn = card.querySelector(`.btn-show-snippet[data-snippet-id="${CSS.escape(autoId)}"]`);
		if (showBtn) {
			try { await handleToggleSnippetShow(showBtn); } catch (e) { /* ignore */ }
		}

		// autoは1回使ったら消す（更新/コピーで再発動しない）
		removeQueryParam("auto");
	}


	// ★他の処理からも使えるようにexport的に保持（任意）
	function refreshSearch() {
		const searchBox = document.getElementById("searchBox");
		if (!searchBox) return;
		// inputイベントを起こして再計算
		searchBox.dispatchEvent(new Event("input"));
	}


	// --------------------------------------------
	// カードUI更新
	// --------------------------------------------
	function findCardBySnippetId(id) {
		return qs('.btn-edit-snippet[data-snippet-id="' + id + '"]')?.closest(".card");
	}

	// ★表示上だけ (無題) にする。DBには "" を送ってOK
	function displayTitle(title) {
		return (title === "" ? "(無題)" : title);
	}

	function updateCardUI(id, title, code, updatedAt) {
		const card = findCardBySnippetId(id);
		if (!card) return;

		// ★検索用datasetも更新（超重要）
		card.dataset.snippetId = String(id);
		card.dataset.title = (title ?? "");
		card.dataset.updated = (updatedAt ?? "");
		// deletedはここでは触らない（削除/復元はリロード運用なら不要）

		const titleEl = qs(".card-title", card);
		if (titleEl) titleEl.textContent = displayTitle(title ?? "");

		const updatedEl = qs('.snippet-updated-at[data-snippet-id="' + id + '"]', card);
		if (updatedEl) updatedEl.textContent = updatedAt || "-";

		const preview = qs('.snippet-preview[data-snippet-id="' + id + '"]', card);
		if (preview && !preview.hidden) {
			preview.textContent = code ?? "";
			preview.dataset.loaded = "1";
		}

		// ★フィルタ中でも表示が追従するように再計算
		refreshSearch();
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

		// ①カード内にあればそれを使う
		let box = card?.querySelector('.snippet-preview[data-snippet-id="' + snippetId + '"]');

		// ②なければ（表ビュー）表のプレビュー行を使う
		if (!box) {
			const row = showBtn.closest("tr");
			const previewRow = row?.nextElementSibling;
			const okRow = previewRow && previewRow.classList.contains("preview-row")
				&& previewRow.dataset.snippetId === snippetId;

			if (okRow) {
				previewRow.hidden = false; // 行を出す
				box = previewRow.querySelector('.snippet-preview[data-snippet-id="' + snippetId + '"]');
			}
		}

		if (!box) return;

		// 閉じる
		if (!box.hidden) {
			box.hidden = true;

			// 表ビューなら行も閉じる
			const pr = box.closest("tr.preview-row");
			if (pr) pr.hidden = true;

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

		// ★検索結果（全体検索）からの編集：groupIdが必要
		//  - カード側に data-group-id が入っている想定（JSP側）
		const card = editBtn.closest(".card");
		const cardGroupId = (card?.dataset?.groupId || editBtn.dataset.groupId || "").trim();

		const selectedGroupId = (document.body.dataset.selectedGroupId || "").trim();

		// ★いまグループ未選択なのに groupId が取れる → グループへ移動してから自動で開く
		if (!selectedGroupId && cardGroupId) {
			sessionStorage.setItem("snippetList.autoEditSnippetId", String(snippetId));
			const includeDeleted = (document.body.dataset.includeDeleted === "1") ? "1" : "0";

			location.href =
				ctx + "/snippetList?groupId=" + encodeURIComponent(cardGroupId) +
				"&includeDeleted=" + encodeURIComponent(includeDeleted);
			return;
		}

		const els = openEditor();
		if (!els || !els.hidId || !els.t || !els.c || !els.ot || !els.oc) return;

		// ★既存編集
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

	// ★新規モードで開く（この時点ではDBに何も作らない）
	function openEditorForNewSnippet() {
		const els = openEditor();
		if (!els || !els.hidId || !els.t || !els.c || !els.ot || !els.oc) return;

		// ★新規は id を空にする（保存時にINSERT）
		els.hidId.value = "";

		// 元コード（右）は空
		els.ot.value = "";
		els.oc.value = "";

		// 編集欄も空で開始
		els.t.value = "";
		els.c.value = "";
		els.t.focus();

		__editingIsNew = true;
	}

	// --------------------------------------------
	// 追加（保存時にINSERTする）
	// --------------------------------------------
	function bumpSnippetCount(delta) {
		const titleSpan = qs(".section-title span");
		if (!titleSpan) return;

		const txt = titleSpan.textContent || "";
		const m = txt.match(/\((\d+)\)\s*$/);
		if (!m) return;

		const n = parseInt(m[1], 10);
		if (Number.isNaN(n)) return;

		const next = Math.max(0, n + delta);
		titleSpan.textContent = txt.replace(/\(\d+\)\s*$/, `(${next})`);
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

		// ★検索/並び替え用 dataset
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

		cards.insertBefore(card, cards.firstChild);

		// ★検索反映
		refreshSearch();

		return card;
	}

	async function handleSnippetAdd(btn) {
		const groupId = btn?.dataset?.groupId || getSelectedGroupId();
		if (!groupId) { alert("グループが未選択です"); return; }
		if (isTrashMode()) return;

		// ★追加時点で6件なら編集パネルすら開かない
		if (countRealSnippetCards() >= 6) {
			alert("このグループは最大6件までです");
			return;
		}

		openEditorForNewSnippet();
	}

	// --------------------------------------------
	// スニペット操作（既存）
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

		const title = (els.t?.value ?? "");   // ★未入力は "" のまま
		const code = (els.c?.value ?? "");

		els.btnSave.disabled = true;

		try {
			// ======================================
			// ★新規：INSERT（保存ボタンで初めて登録）
			// ======================================
			if (__editingIsNew) {
				if (!gid) { alert("グループが未選択です"); return; }

				// ★保存直前にも上限チェック（多重操作対策）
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
					// 409 limit を想定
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

				// カードを増やす（ここで初めて件数が増える）
				removeEmptyMessageCardIfExists();
				insertNewSnippetCard(snippetId, title, extractUpdatedAt(data) || nowStamp());
				bumpSnippetCount(+1);

				// 新規 → 既存編集モードに切替（idを入れる）
				els.hidId.value = String(snippetId);
				els.ot.value = title;
				els.oc.value = code;
				__editingIsNew = false;

				closeEditor(true);
				return;
			}

			// ======================================
			// ★既存：UPDATE
			// ======================================
			const id = (els.hidId?.value || "").trim();
			if (!id) { alert("編集対象がありません"); return; }

			// 楽観的にUI反映（画面は空なら(無題)表示、DBは""送信）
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

			// 最新を取り直して確定反映（updated_at整合用）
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

			closeEditor(true);

		} catch (err) {
			console.error(err);
			alert("通信に失敗しました");
		} finally {
			els.btnSave.disabled = false;
		}
	}

	// --------------------------------------------
	// グループ操作（既存）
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
	// クリックルーティング（ここが一覧の心臓）
	// --------------------------------------------
	async function onDocumentClick(e) {
		const stop = () => { e.preventDefault(); e.stopPropagation(); };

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

		document.addEventListener("click", onDocumentClick);

		const els = getEditorEls();

		// ★キャンセル：新規なら何も作ってないので閉じるだけ
		if (els?.btnCancel) els.btnCancel.addEventListener("click", () => {
			__editingIsNew = false;
			closeEditor(true);
		});

		// 保存：新規ならINSERT、既存ならUPDATE
		if (els?.btnSave) els.btnSave.addEventListener("click", handleEditSave);

		// 表示ボタン初期化（見た目だけ）
		qsa(".btn-show-snippet").forEach((btn) => {
			btn.classList.add("btn--secondary");
			btn.classList.remove("btn--primary");
			if ((btn.textContent || "").trim() === "閉じる") btn.textContent = "表示";
		});

		// ★検索
		initSearchFeature();

		// ★検索結果 → グループへ移動後に、自動で編集を開く
		const autoId = sessionStorage.getItem("snippetList.autoEditSnippetId");
		if (autoId) {
			sessionStorage.removeItem("snippetList.autoEditSnippetId");
			const btn = document.querySelector('.btn-edit-snippet[data-snippet-id="' + autoId + '"]');
			if (btn) btn.click();
		}
	}

	if (document.readyState === "loading") {
		document.addEventListener("DOMContentLoaded", init);
	} else {
		init();
	}

	// ★autoジャンプ（検索結果→グループ→該当スニペット）
	autoFocusSnippetFromQuery();

})();
