<%@ page contentType="text/html; charset=UTF-8"%>
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>入力優先＋ホイール選択サンプル</title>
<style>
body {
	font-family: sans-serif;
	padding: 20px;
}

textarea {
	width: 200px;
	height: 80px;
	font-size: 16px;
	padding: 6px;
}

#hint {
	font-size: 0.9em;
	color: #666;
	margin-top: 5px;
	display: none;
}

#selected-number {
	font-weight: bold;
	margin-top: 10px;
}
</style>
</head>
<body>

	<h2>入力優先＋ホイール選択</h2>

	<textarea id="input-area" placeholder="ここに入力してください"></textarea>
	<div id="hint">入力が空のとき、ホイールで数字を選択できます</div>
	<div id="selected-number">選択中: -</div>

	<script>
const input = document.getElementById('input-area');
const hint = document.getElementById('hint');
const display = document.getElementById('selected-number');
const numbers = Array.from({length: 10}, (_, i) => i+1);
let index = 0;

// 入力が空かどうかを判定してヒント表示
function updateHint() {
    if(input.value.trim() === "") {
        hint.style.display = "block";
    } else {
        hint.style.display = "none";
    }
}

// 初期表示
updateHint();

// ホイール操作
input.addEventListener('wheel', e => {
    if(input.value.trim() !== "") return; // 入力がある場合はホイール無効
    e.preventDefault();
    index += e.deltaY > 0 ? 1 : -1;
    if(index < 0) index = numbers.length - 1;
    if(index >= numbers.length) index = 0;
    display.textContent = "選択中: " + numbers[index];
});

// 入力時の処理
input.addEventListener('input', () => {
    updateHint();
    if(input.value.trim() !== "") {
        display.textContent = "選択中: " + input.value;
    }
});

// フォーカス時のヒント更新
input.addEventListener('focus', updateHint);
input.addEventListener('blur', updateHint);

</script>

</body>
</html>
