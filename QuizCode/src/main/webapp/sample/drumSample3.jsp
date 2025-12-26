<%@ page contentType="text/html; charset=UTF-8"%>
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>グループ選択サンプル</title>
<style>
body {
    font-family: sans-serif;
    padding: 20px;
}

input[type="text"] {
    width: 300px;
    padding: 6px;
    font-size: 16px;
}

#hint {
    font-size: 0.9em;
    color: #666;
    margin-top: 5px;
    display: none;
}

#selected-group {
    font-weight: bold;
    margin-top: 10px;
}
</style>
</head>
<body>

<h2>グループ選択（入力優先＋ホイール操作）</h2>

<form action="CodeFormRegisterServlet" method="post">
    <input type="text" id="group-input" name="groupTitle" placeholder="グループ名を入力">
    <div id="hint">入力が空のとき、ホイールでグループを選択できます</div>
    <div id="selected-group">選択中: -</div>

    <br><br>
    <button type="submit">登録</button>
</form>

<script>
// 既存グループの例（JSP ではサーブレットから渡すことも可能）
const groups = ["フロント", "バックエンド", "DB", "テスト", "デザイン"];
const input = document.getElementById('group-input');
const hint = document.getElementById('hint');
const display = document.getElementById('selected-group');
let index = 0;

// ヒント表示切替
function updateHint() {
    hint.style.display = input.value.trim() === "" ? "block" : "none";
    if(input.value.trim() !== "") {
        display.textContent = "選択中: " + input.value;
    }
}

// 初期表示
updateHint();

// ホイール操作
input.addEventListener('wheel', e => {
    if(input.value.trim() !== "") return; // 入力がある場合は無効
    e.preventDefault();
    index += e.deltaY > 0 ? 1 : -1;
    if(index < 0) index = groups.length - 1;
    if(index >= groups.length) index = 0;
    display.textContent = "選択中: " + groups[index];
});

// 入力イベント
input.addEventListener('input', updateHint);
input.addEventListener('focus', updateHint);
input.addEventListener('blur', updateHint);
</script>

</body>
</html>
