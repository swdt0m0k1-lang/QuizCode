<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<!doctype html>
<html lang="ja">
<head>
<meta charset="utf-8" />
<meta name="viewport" content="width=device-width,initial-scale=1" />
<title>コマンドラインとgitの練習</title>
<style>
:root {
	--bg: #f6f7f9;
	--card: #fff;
	--line: #e5e7eb;
	--text: #111827;
	--muted: #6b7280;
	--hover: #f3f4f6;
	--select: #e9f2ff;
}

body {
	margin: 0;
	height: 100vh;
	background: var(--bg);
	color: var(--text);
	font-family: system-ui, -apple-system, "Segoe UI", sans-serif;
}

/* 左=Tree / 右=Explorer+CLI（上下） */
.page {
	height: 100vh;
	display: grid;
	grid-template-columns: 360px 1fr;
	gap: 12px;
	padding: 12px;
	box-sizing: border-box;
}

.right {
	display: grid;
	grid-template-rows: 1fr 600px; /* ←220px→360px（好みで増やしてOK） */
	gap: 12px;
	min-height: 0;
}

.card {
	background: var(--card);
	border: 1px solid var(--line);
	border-radius: 14px;
	overflow: hidden;
	display: flex;
	flex-direction: column;
	min-height: 0;
}

/* 左：Tree */
.tree-head {
	padding: 10px 12px;
	border-bottom: 1px solid var(--line);
	display: flex;
	align-items: center;
	justify-content: space-between;
	background: #fff;
}

.tree-head h2 {
	margin: 0;
	font-size: 13px;
}

.tree-body {
	padding: 8px;
	overflow: auto;
	flex: 1;
}

.tree-node {
	display: flex;
	align-items: center;
	gap: 8px;
	padding: 6px 8px;
	border-radius: 10px;
	cursor: pointer;
	user-select: none;
	font-size: 13px;
}

.tree-node:hover {
	background: var(--hover);
}

.tree-node.selected {
	background: var(--select);
}

.twisty {
	width: 18px;
	text-align: center;
	color: #6b7280;
	font-size: 12px;
	flex: 0 0 18px;
}

.ticon {
	width: 18px;
	text-align: center;
}

.tname {
	white-space: nowrap;
	overflow: hidden;
	text-overflow: ellipsis;
}

.children {
	margin-left: 18px;
	padding-left: 10px;
	border-left: 1px dashed #e5e7eb;
}

/* 右上：Explorer */
.ex-path {
	display: flex;
	flex-wrap: wrap;
	gap: 6px;
	align-items: center;
	padding: 10px 10px;
	border-bottom: 1px solid var(--line);
	background: #fbfbfc;
}

.ex-path-item {
	border: 1px solid var(--line);
	background: #fff;
	border-radius: 999px;
	padding: 5px 10px;
	cursor: pointer;
	font-size: 12px;
}

.ex-path-sep {
	color: #9ca3af;
	font-size: 12px;
	user-select: none;
}

.ex-list {
	padding: 8px;
	overflow: auto;
	flex: 1;
	background: #fff;
	min-height: 0;
}

.ex-row {
	display: flex;
	gap: 10px;
	align-items: center;
	padding: 7px 10px;
	border-radius: 10px;
	user-select: none;
	cursor: default;
}

.ex-row:hover {
	background: var(--hover);
}

.ex-icon {
	width: 22px;
	text-align: center;
}

.ex-name {
	font-size: 13px;
	white-space: nowrap;
	overflow: hidden;
	text-overflow: ellipsis;
}

.ex-empty {
	color: var(--muted);
	font-size: 12px;
	padding: 10px;
}

/* Explorer 先頭ナビ行 */
.ex-nav {
	background: #fff;
	border: 1px solid var(--line);
	margin-bottom: 8px;
}

.ex-nav:hover {
	background: #fff;
}

.nav-actions {
	display: flex;
	align-items: center;
	gap: 8px;
	width: 100%;
}

.nav-btn {
	height: 26px;
	padding: 0 10px;
	border: 1px solid #d1d5db;
	background: #f9fafb;
	border-radius: 10px;
	cursor: pointer;
	font-size: 12px;
	flex: 0 0 auto;
}

.nav-btn:disabled {
	opacity: .5;
	cursor: default;
}

.nav-sep {
	width: 1px;
	height: 18px;
	background: var(--line);
	flex: 0 0 1px;
	margin: 0 2px;
}

.nav-up {
	display: flex;
	align-items: center;
	gap: 8px;
	min-width: 0;
	flex: 1 1 auto;
	padding: 6px 8px;
	border-radius: 10px;
	cursor: pointer;
	user-select: none;
}

.nav-up:hover {
	background: var(--hover);
}

/* 右下：CLI */
.cli-head {
	padding: 10px 12px;
	border-bottom: 1px solid var(--line);
	display: flex;
	align-items: center;
	justify-content: space-between;
	background: #fff;
}

.cli-head h2 {
	margin: 0;
	font-size: 13px;
}

/* CLI内を「ログ（上）＋入力（下）」にするための基本 */
.cli-body {
	display: flex;
	flex-direction: column;
	gap: 8px;
	min-height: 0;
}

/* ログ領域（スクロールするのはここ） */
.cli-log {
	flex: 1;
	overflow: auto;
	display: flex;
	flex-direction: column;
	font-size: 12px;
	gap: 6px;
	padding: 10px;
	background: #0b0f19;
}

/* 入力行（ログの最後に置く） */
.cli-inputrow {
	display: flex;
	align-items: center;
	gap: 8px;
	padding: 10px;
	border-top: 1px solid rgba(229, 231, 235, .12);
	background: #0b0f19;
}

/* ブロックカーソル風（任意） */
.cli-caret {
	width: 10px;
	display: inline-block;
	opacity: .9;
	animation: blink 1s steps(1, end) infinite;
}

@
keyframes blink { 50%{
	opacity: 0;
}

}

/* 既存の .cli-body の padding/background は cli-log/cli-inputrow に移したので、
   .cli-body 自体の padding は不要なら 0 にしてOK */
.cli-line {
	white-space: pre-wrap;
	line-height: 1.45;
}

.cli-muted {
	color: #9ca3af;
}

.cli-err {
	color: #fca5a5;
}

.cli-ok {
	color: #86efac;
}

.cli-inputbar {
	display: flex;
	align-items: center;
	gap: 8px;
	padding: 10px;
	border-top: 1px solid var(--line);
	background: #0b0f19;
}

.cli-prompt {
	color: #93c5fd;
	font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
	font-size: 12px;
	white-space: nowrap;
}

.cli-input {
	flex: 1;
	height: 26px;
	border-radius: 10px;
	border: 1px solid #374151;
	background: #111827;
	color: #e5e7eb;
	padding: 0 10px;
	outline: none;
	font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
	font-size: 12px;
}

.cli-btn {
	height: 30px;
	padding: 0 10px;
	border: 1px solid #374151;
	background: #111827;
	color: #e5e7eb;
	border-radius: 10px;
	cursor: pointer;
	font-size: 12px;
}

.hint {
	padding: 10px 12px;
	border-top: 1px solid var(--line);
	background: #fff;
	color: var(--muted);
	font-size: 12px;
	line-height: 1.6;
}

/* 左側 help パネル */
.help-panel {
	border-top: 1px solid var(--line);
	padding: 10px 12px;
	background: #fff;
}

.help-title {
	font-size: 12px;
	font-weight: 700;
	margin-bottom: 6px;
}

.help-body {
	font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
	font-size: 12px;
	color: var(--muted);
	line-height: 1.6;
	white-space: pre-wrap;
}
</style>
</head>

<body>
	<div class="page">

		<!-- 左：階層ツリー -->
		<div class="card">
			<div class="tree-head">
				<h2>フォルダ階層</h2>
				<div style="color: var(--muted); font-size: 12px;">クリックで移動</div>
			</div>
			<div id="treeRoot" class="tree-body"></div>

			<div class="help-panel" id="helpPanel">
				<div class="help-title">コマンド一覧（help）</div>
				<div class="help-body" id="helpBody"></div>
			</div>

			<div class="hint">
				ツリー側は <b>クリック</b>で移動。右側で移動しても追従。
			</div>
		</div>



		<!-- 右：上=Explorer / 下=CLI -->
		<div class="right">

			<!-- 右上：Explorer -->
			<div class="card">
				<div id="explorerPath" class="ex-path"></div>
				<div id="explorerList" class="ex-list"></div>
				<div class="hint">
					フォルダを<b>ダブルクリック</b>で移動。先頭行に「↩/↑/..」を埋め込み済み。
				</div>
			</div>

			<!-- 右下：CLI -->
			<div class="card">
				<div class="cli-head">
					<h2>コマンドライン</h2>
					<div style="display: flex; gap: 8px; align-items: center;">
						<div style="color: var(--muted); font-size: 12px;">help /
							pwd / ls / cd</div>
						<button id="cliClearBtn" class="nav-btn" type="button">🧹
							クリア</button>
					</div>
				</div>


				<div class="cli-body">
					<div id="cliLog" class="cli-log">
						<!-- ここにログ行が溜まる（入力行は別なので、常に下で安定） -->
					</div>

					<div class="cli-inputrow" id="cliInputRow">
						<div id="cliPrompt" class="cli-prompt">C:\></div>
						<input id="cliIn" class="cli-input" type="text"
							placeholder="例: ls / cd フォルダ名 / cd .. / pwd" autocomplete="off" />
						<button id="cliRun" class="cli-btn" type="button">ENTER</button>
						<span class="cli-caret">█</span>

					</div>
				</div>
			</div>


		</div>
	</div>

	<script>
/* ==================================================
   Explorer + Tree + CLI (Single File)  ※修正版（help左表示 + clearはcwd保持 + 疑似Git initで.git生成）
   - stack(現在パス)を唯一の状態として同期
   - Explorer/Tree/CLI が連動（干渉しない最小）
   - CLI: pwd / ls(dir) / cd / help / clear
   - ★help は左パネルへ（CLIログを圧迫しない）
   - ★clear はログだけ消す（現在位置＝stackはそのまま）
   - ★git --version / git init / git status（疑似）
   - ★git init で「現在フォルダ直下に .git を生成」→ Tree/Explorerに反映
================================================== */

/* ------------------------------
   1) データ（共通）
------------------------------ */
const ROOT = {
  id: "root",
  name: "C:\\",
  type: "folder",
  children: [
    {
      id: "u",
      name: "ユーザー",
      type: "folder",
      children: [
        {
          id: "me",
          name: "あなたのユーザー名",
          type: "folder",
          children: [
            { id: "appdata", name: "AppData", type: "folder", children: [] },
            { id: "fav", name: "お気に入り", type: "folder", children: [] },
            {
              id: "dev",
              name: "dev",
              type: "folder",
              children: [
                {
                  id: "tool",
                  name: "tool",
                  type: "folder",
                  children: [
                    {
                      id: "editor",
                      name: "エディタ",
                      type: "folder",
                      children: [
                        {
                          id: "eclipse",
                          name: "eclipse",
                          type: "folder",
                          children: [
                            { id: "sample", name: "SampleEclipse", type: "folder", children: [] }
                          ]
                        },
                        {
                          id: "vscode",
                          name: "vscode",
                          type: "folder",
                          children: [
                            { id: "pa", name: "ProjectA", type: "folder", children: [] },
                            { id: "pb", name: "ProjectB", type: "folder", children: [] }
                          ]
                        },
                        {
                          id: "cursor",
                          name: "cursor",
                          type: "folder",
                          children: [
                            { id: "pc", name: "ProjectC", type: "folder", children: [] }
                          ]
                        }
                      ]
                    }
                  ]
                }
              ]
            }
          ]
        }
      ]
    },
    { id: "readme", name: "README.txt", type: "file" },
    { id: "note", name: "memo.md", type: "file" }
  ]
};

/* ------------------------------
   2) DOM
   ※この修正版は「ログ内入力」想定です。
------------------------------ */
const treeRootEl = document.getElementById("treeRoot");
const elPath = document.getElementById("explorerPath");
const elList = document.getElementById("explorerList");

const helpBody = document.getElementById("helpBody");

const cliLog = document.getElementById("cliLog");
const cliIn = document.getElementById("cliIn");
const cliRun = document.getElementById("cliRun");
const cliPrompt = document.getElementById("cliPrompt");

/* ------------------------------
   3) 状態：root -> current
------------------------------ */
let stack = [ROOT];

/* ------------------------------
   4) Index（id -> node / parent）
   ★動的に .git を増やすため、buildIndex を関数として使える形にする
------------------------------ */
const byId = new Map();
const parentById = new Map();

function isFolder(n){ return n && n.type === "folder"; }
function childrenOf(n){ return isFolder(n) && Array.isArray(n.children) ? n.children : []; }

function buildIndex(node, parent){
  byId.set(node.id, node);
  if (parent) parentById.set(node.id, parent.id);
  childrenOf(node).forEach(k => buildIndex(k, node));
}

// 初回インデックス構築
buildIndex(ROOT, null);

function current(){ return stack[stack.length - 1]; }

/* ------------------------------
   5) パス文字列
------------------------------ */
function pathString(){
  // 例: C:\ユーザー\あなたのユーザー名\dev
  const names = stack.map(n => n.name);
  const head = names[0] || "C:\\";
  const rest = names.slice(1);
  return head + (rest.length ? rest.join("\\") : "");
}

/* ------------------------------
   6) 移動操作
------------------------------ */
function setCurrentById(nodeId){
  const node = byId.get(nodeId);
  if (!node || !isFolder(node)) return;

  const path = [];
  let cur = node;
  while (cur){
    path.push(cur);
    const pid = parentById.get(cur.id);
    cur = pid ? byId.get(pid) : null;
  }
  path.reverse();
  stack = path;
  render();
}

function enterFolder(node){
  if (!isFolder(node)) return;
  stack.push(node);
  render();
}

function goUp(){
  if (stack.length <= 1) return false;
  stack.pop();
  render();
  return true;
}

function goBack(){
  // 最小：戻る=上へ（必要なら履歴スタック化できる）
  return goUp();
}

/* ------------------------------
   7) Tree 描画（フォルダのみ）
------------------------------ */
function renderTree(){
  treeRootEl.innerHTML = "";
  const selectedId = current().id;

  function renderNode(node){
    const wrap = document.createElement("div");

    const row = document.createElement("div");
    row.className = "tree-node" + (node.id === selectedId ? " selected" : "");

    const twisty = document.createElement("span");
    twisty.className = "twisty";
    const hasChildren = childrenOf(node).some(x => x.type === "folder");
    twisty.textContent = hasChildren ? "▾" : " ";

    const icon = document.createElement("span");
    icon.className = "ticon";
    icon.textContent = "📁";

    const name = document.createElement("span");
    name.className = "tname";
    name.textContent = node.name;

    row.appendChild(twisty);
    row.appendChild(icon);
    row.appendChild(name);

    row.addEventListener("click", () => setCurrentById(node.id));

    wrap.appendChild(row);

    const folderKids = childrenOf(node).filter(x => x.type === "folder");
    if (folderKids.length){
      const kidsEl = document.createElement("div");
      kidsEl.className = "children";
      folderKids.forEach(k => kidsEl.appendChild(renderNode(k)));
      wrap.appendChild(kidsEl);
    }

    return wrap;
  }

  treeRootEl.appendChild(renderNode(ROOT));
}

/* ------------------------------
   8) Explorer Path 描画
------------------------------ */
function renderPath(){
  elPath.innerHTML = "";

  stack.forEach((node, idx) => {
    const btn = document.createElement("button");
    btn.type = "button";
    btn.className = "ex-path-item";
    btn.textContent = node.name;

    btn.addEventListener("click", () => {
      stack = stack.slice(0, idx + 1);
      render();
    });

    elPath.appendChild(btn);

    if (idx < stack.length - 1){
      const sep = document.createElement("span");
      sep.className = "ex-path-sep";
      sep.textContent = ">";
      elPath.appendChild(sep);
    }
  });
}

/* ------------------------------
   9) Explorer List 描画
------------------------------ */
function createRow(node){
  const row = document.createElement("div");
  row.className = "ex-row";
  row.tabIndex = 0;

  const icon = document.createElement("span");
  icon.className = "ex-icon";
  icon.textContent = node.type === "folder" ? "📁" : "📄";

  const name = document.createElement("span");
  name.className = "ex-name";
  name.textContent = node.name;

  row.appendChild(icon);
  row.appendChild(name);

  row.addEventListener("dblclick", () => {
    if (node.type === "folder") enterFolder(node);
  });

  row.addEventListener("keydown", (e) => {
    if (e.key !== "Enter") return;
    row.dispatchEvent(new MouseEvent("dblclick"));
  });

  return row;
}

function createNavRow(){
  const canGoUp = stack.length > 1;

  const row = document.createElement("div");
  row.className = "ex-row ex-nav";

  const actions = document.createElement("div");
  actions.className = "nav-actions";

  const backBtn = document.createElement("button");
  backBtn.type = "button";
  backBtn.className = "nav-btn";
  backBtn.textContent = "↩ 戻る";
  backBtn.disabled = !canGoUp;
  backBtn.addEventListener("click", goBack);

  const upBtn = document.createElement("button");
  upBtn.type = "button";
  upBtn.className = "nav-btn";
  upBtn.textContent = "↑ 上へ";
  upBtn.disabled = !canGoUp;
  upBtn.addEventListener("click", goUp);

  const sep = document.createElement("span");
  sep.className = "nav-sep";

  const upArea = document.createElement("div");
  upArea.className = "nav-up";
  upArea.style.opacity = canGoUp ? "1" : "0.5";
  upArea.style.pointerEvents = canGoUp ? "auto" : "none";
  upArea.title = "上の階層へ";
  upArea.addEventListener("click", goUp);

  const icon = document.createElement("span");
  icon.className = "ex-icon";
  icon.textContent = "📁";

  const name = document.createElement("span");
  name.className = "ex-name";
  name.textContent = "..（上へ）";

  upArea.appendChild(icon);
  upArea.appendChild(name);

  actions.appendChild(backBtn);
  actions.appendChild(upBtn);
  actions.appendChild(sep);
  actions.appendChild(upArea);

  row.appendChild(actions);
  return row;
}

function renderList(){
  elList.innerHTML = "";

  // 先頭にナビ行（rootでも出す）
  elList.appendChild(createNavRow());

  const items = childrenOf(current()).slice();
  items.sort((a,b)=>{
    if (a.type !== b.type) return a.type === "folder" ? -1 : 1;
    return String(a.name).localeCompare(String(b.name), "ja");
  });

  items.forEach(n => elList.appendChild(createRow(n)));

  if (items.length === 0){
    const empty = document.createElement("div");
    empty.className = "ex-empty";
    empty.textContent = "（空）";
    elList.appendChild(empty);
  }
}

/* ------------------------------
   9.5) Git（疑似）状態
------------------------------ */
let gitRepoRootId = null;     // git init した場所（node.id）
let gitBranch = "main";       // 固定でmain
let gitHasCommit = false;     // 今回はコミットまでは扱わない

function gitIsInitedHereOrAbove(){
  if (!gitRepoRootId) return false;
  return stack.some(n => n.id === gitRepoRootId);
}

function listUntrackedInCurrent(){
  const items = childrenOf(current()).slice().sort((a,b)=>{
    if (a.type !== b.type) return a.type === "folder" ? -1 : 1;
    return String(a.name).localeCompare(String(b.name), "ja");
  });

  // ★.git は除外（Gitが勝手に作る管理フォルダ）
  return items.filter(x => x.name !== ".git").map(x => x.name);
}

function ensureDotGitFolder(targetFolder){
  if (!targetFolder || targetFolder.type !== "folder") return;

  const exists = childrenOf(targetFolder).some(x => x.type === "folder" && x.name === ".git");
  if (exists) return;

  const uid = () => Math.random().toString(16).slice(2);

  const dotgit = {
    id: "git_" + uid(),
    name: ".git",
    type: "folder",
    children: [
      { id: "head_" + uid(), name: "HEAD", type: "file" },
      { id: "cfg_"  + uid(), name: "config", type: "file" }
    ]
  };

  targetFolder.children = targetFolder.children || [];
  targetFolder.children.push(dotgit);

  // ★動的追加なので index に登録
  buildIndex(dotgit, targetFolder);
}

/* ------------------------------
   10) CLI（ログ内入力方式）
------------------------------ */
function writeLine(text, cls=""){
  const div = document.createElement("div");
  div.className = "cli-line" + (cls ? " " + cls : "");
  div.textContent = text;
  cliLog.appendChild(div);
  cliLog.scrollTop = cliLog.scrollHeight;
}

function clearCli(){
  // ★ログだけ消す（cwd=stackは維持）
  cliLog.innerHTML = "";
  writeLine("log cleared (cwd kept): " + pathString(), "cli-muted");
}

function setPrompt(){
  cliPrompt.textContent = pathString() + ">";
}

function findFolderByName(name){
  const kids = childrenOf(current()).filter(x => x.type === "folder");
  return kids.find(f => f.name.toLowerCase() === name.toLowerCase()) || null;
}

/* ---- helpは左側へ ---- */
function renderHelpPanel(){
  if (!helpBody) return;
  helpBody.textContent =
`help        このヘルプ（左に表示）
pwd         現在パス表示
ls / dir     フォルダ内一覧
cd ..        上へ移動
cd \\         ルートへ移動
cd <name>    指定フォルダへ移動（例: cd dev）
clear        ログ消去（現在位置は保持）

--- Git導入（最短） ---
1) git --version    Gitが入ってるか確認
2) git init         このフォルダをGit管理にする（最初の1回）
3) git status       いまの状況を見る（毎回使う）

ゴール例：
cd dev
cd tool
cd エディタ
cd vscode
cd ProjectA
git init
git status`;
}

function cmdHelp(){
  renderHelpPanel();
  writeLine("help: 左側にコマンド一覧を表示しました", "cli-muted");
}

function cmdPwd(){
  writeLine(pathString(), "cli-ok");
}

function cmdLs(){
  const items = childrenOf(current()).slice().sort((a,b)=>{
    if (a.type !== b.type) return a.type === "folder" ? -1 : 1;
    return String(a.name).localeCompare(String(b.name), "ja");
  });

  if (items.length === 0){
    writeLine("(empty)", "cli-muted");
    return;
  }

  items.forEach(x => {
    const tag = x.type === "folder" ? "[DIR] " : "      ";
    writeLine(tag + x.name, "cli-muted");
  });
}

function cmdCd(arg){
  const a = (arg || "").trim();
  if (!a){
    writeLine("cd: missing operand", "cli-err");
    return;
  }

  if (a === ".."){
    const ok = goUp();
    if (!ok) writeLine("already at root", "cli-muted");
    return;
  }

  if (a === "\\" || a === "/"){
    stack = [ROOT];
    render();
    return;
  }

  const folder = findFolderByName(a);
  if (!folder){
    writeLine(`cd: no such folder: ${a}`, "cli-err");
    return;
  }
  enterFolder(folder);
}

/* --- 疑似Gitコマンド --- */
function cmdGit(argsLine){
  const args = (argsLine || "").trim();

  // git --version
  if (args === "--version"){
    writeLine("git version 2.44.0 (simulated)", "cli-ok");
    return;
  }

  // git init
  if (args === "init"){
    if (gitRepoRootId){
      if (gitIsInitedHereOrAbove()){
        writeLine("Reinitialized existing Git repository (simulated)", "cli-muted");
      } else {
        writeLine("note: another repo already exists elsewhere (simulated)", "cli-muted");
        writeLine("hint: move into that folder and run git status", "cli-muted");
      }
      return;
    }

    gitRepoRootId = current().id;

    // ★ProjectA で git init したら、ProjectA直下に .git を生成
    ensureDotGitFolder(current());

    writeLine("Initialized empty Git repository in " + pathString() + "\\.git\\ (simulated)", "cli-ok");

    render(); // ★Tree/Explorerへ反映
    return;
  }

  // git status
  if (args === "status"){
    if (!gitRepoRootId){
      writeLine("fatal: not a git repository (or any of the parent directories): .git", "cli-err");
      writeLine("hint: run 'git init' first", "cli-muted");
      return;
    }
    if (!gitIsInitedHereOrAbove()){
      writeLine("fatal: not a git repository (or any of the parent directories): .git", "cli-err");
      writeLine("hint: move into the repo folder (where you ran git init)", "cli-muted");
      return;
    }

    writeLine(`On branch ${gitBranch}`, "cli-ok");
    if (!gitHasCommit) writeLine("No commits yet", "cli-muted");
    writeLine("", "cli-muted");

    const untracked = listUntrackedInCurrent();
    if (untracked.length === 0){
      writeLine("nothing to commit, working tree clean", "cli-ok");
      return;
    }

    writeLine("Untracked files:", "cli-muted");
    untracked.forEach(n => writeLine("  " + n, "cli-muted"));
    writeLine("nothing added to commit (use \"git add\" to track)", "cli-muted");
    return;
  }

  // 未対応
  writeLine("git: supported in this page:", "cli-muted");
  writeLine("  git --version / git init / git status", "cli-muted");
}

function runCommand(raw){
  const line = (raw || "").trim();
  if (!line) return;

  writeLine(pathString() + "> " + line, "cli-muted");

  const parts = line.split(/\s+/);
  const cmd = (parts[0] || "").toLowerCase();
  const arg = parts.slice(1).join(" ");

  if (cmd === "help") return cmdHelp();
  if (cmd === "pwd") return cmdPwd();
  if (cmd === "ls" || cmd === "dir") return cmdLs();
  if (cmd === "cd") return cmdCd(arg);
  if (cmd === "clear") return clearCli();

  // ★Git追加
  if (cmd === "git") return cmdGit(arg);

  writeLine(`unknown command: ${cmd}`, "cli-err");
  writeLine("type 'help' to see commands.", "cli-muted");
}

/* ------------------------------
   11) 全同期レンダリング
------------------------------ */
function render(){
  renderTree();
  renderPath();
  renderList();
  setPrompt();
}

/* ------------------------------
   初期化
------------------------------ */
render();
renderHelpPanel(); // ★最初から左に表示
writeLine("CLI ready. type 'help'.", "cli-muted");
cliIn?.focus();

/* ------------------------------
   CLIイベント
------------------------------ */
cliRun.addEventListener("click", () => {
  runCommand(cliIn.value);
  cliIn.value = "";
  cliIn.focus();
});

cliIn.addEventListener("keydown", (e) => {
  if (e.key !== "Enter") return;
  runCommand(cliIn.value);
  cliIn.value = "";
});

/* ------------------------------
   追加：Explorer側から移動してもCLI入力に戻す（干渉しない）
------------------------------ */
document.addEventListener("dblclick", (e) => {
  if (e.target && e.target.closest && e.target.closest(".ex-row")){
    setTimeout(() => cliIn?.focus(), 0);
  }
});

document.getElementById("cliClearBtn")?.addEventListener("click", () => {
  clearCli();
  cliIn.focus();
});
</script>


</body>
</html>
