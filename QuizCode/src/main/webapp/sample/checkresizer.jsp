<%@ page contentType="text/html; charset=UTF-8"%>
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>左右リサイズ対応 JSP</title>

<style>
/* ===== 全体 ===== */
html, body {
	height: 100%;
	margin: 0;
}

.page {
	height: 100vh;
	display: flex;
	overflow: hidden;
}

/* ===== 左ペイン ===== */
.left-pane {
	flex-basis: 40%;
	min-width: 150px;
	background: #f4f6f8;
	overflow: auto;
	padding: 10px;
}

/* ===== リサイザー ===== */
.resizer {
	width: 6px;
	cursor: col-resize;
	background: #ccc;
}

/* ===== 右ペイン ===== */
.right-pane {
	flex: 1;
	min-width: 200px;
	background: #ffffff;
	overflow: auto;
	padding: 10px;
}

/* ===== 見た目調整 ===== */
h3 {
	margin-top: 0;
}

pre {
	background: #272822;
	color: #f8f8f2;
	padding: 10px;
	overflow-x: auto;
}
</style>
</head>

<body>
	<div class="page">

		<!-- 左 -->
		<div class="left-pane" id="leftPane">
			<h3>コード一覧</h3>
			<ul>
				<li>LoginServlet.java</li>
				<li>login.jsp</li>
				<li>DbUtil.java</li>
				<li>HtmlEscapeUtil.java</li>
			</ul>
		</div>

		<!-- リサイザー -->
		<div class="resizer" id="resizer"></div>

		<!-- 右 -->
		<div class="right-pane">
			<h3>コード表示</h3>
			<pre>
public class LoginServlet extends HttpServlet {
    protected void doPost(HttpServletRequest req, HttpServletResponse res) {
        // sample
    }
}
        </pre>
		</div>

	</div>

	<script>
(() => {
    const resizer = document.getElementById("resizer");
    const left = document.getElementById("leftPane");

    let isDragging = false;

    resizer.addEventListener("mousedown", (e) => {
        isDragging = true;
        document.body.style.cursor = "col-resize";
        document.body.style.userSelect = "none";
    });

    document.addEventListener("mousemove", (e) => {
        if (!isDragging) return;

        const newWidth = e.clientX;
        if (newWidth < 150) return;

        left.style.flexBasis = newWidth + "px";
    });

    document.addEventListener("mouseup", () => {
        isDragging = false;
        document.body.style.cursor = "";
        document.body.style.userSelect = "";
    });
})();
</script>
</body>
</html>
