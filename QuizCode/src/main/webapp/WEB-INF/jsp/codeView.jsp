<%@ page contentType="text/html; charset=UTF-8"%>
<%@ page import="java.util.List"%>
<%@ page import="model.CodeBlock"%>
<%@ page import="util.HtmlEscapeUtil"%>
<%@ page import="model.Question"%>
<%@ page import="model.Choice"%>

<%
List<CodeBlock> blocks = (List<CodeBlock>) request.getAttribute("codeBlocks");
Question question = (Question) request.getAttribute("question");
List<Choice> choices = (List<Choice>) request.getAttribute("choices");
%>

<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>教材コード</title>

<!-- 統一CSS -->
<link rel="stylesheet"
	href="${pageContext.request.contextPath}/css/layout-all.css">

<!-- JS -->
<script defer
	src="${pageContext.request.contextPath}/js/snippet-manager.js"></script>


<style>
/* このページは上下リサイズ前提で固定高 */
.page {
	height: 100vh;
	min-height: 0;
}

/* 上（code-area）は height で制御するので flex と min-height を殺す */
.page>.code-area {
	flex: 0 0 auto !important;
	min-height: 0 !important;
}

.quiz-area {
	flex: 1;
	min-height: 0;
	overflow: auto;
}
</style>
</head>

<body>

	<div class="page">

		<!-- 上：コード表示 -->
		<div class="code-area">
			<div class="code-columns">

				<%
				if (blocks != null && !blocks.isEmpty()) {
				%>

				<%
				for (int i = 0; i < blocks.size(); i++) {
					CodeBlock block = blocks.get(i);
				%>

				<div class="code-column">
					<h3><%=block.getTitle() != null ? block.getTitle() : ""%></h3>
					<pre class="code-box">
						<code>
<%=HtmlEscapeUtil.escapeAndNormalize(
		block.getCode() != null ? block.getCode() : "")%>
                </code>
					</pre>
				</div>

				<%
				if (i < blocks.size() - 1) {
				%>
				<div class="column-resizer"></div>
				<%
				}
				%>

				<%
				}
				%>

				<%
				} else {
				%>
				<p>コードブロックが存在しません</p>
				<%
				}
				%>

			</div>
		</div>

		<!-- 上下リサイザー -->
		<div class="vertical-resizer" data-target=".code-area"
			data-min-bottom="120"></div>

		<!-- 下：問題 -->
		<div class="quiz-area">

			<%
			if (question != null) {
			%>
			<pre class="code-box">
				<code>
<%=HtmlEscapeUtil.escapeAndNormalize(question.getQuestionText())%>
        </code>
			</pre>
			<%
			} else {
			%>
			<p>問題データが取得できませんでした</p>
			<%
			}
			%>

			<hr>

			<%
			if (choices != null && !choices.isEmpty()) {
			%>
			<%
			for (Choice c : choices) {
			%>
			<label> <input type="radio" name="answer"
				value="<%=c.getId()%>"> <%=HtmlEscapeUtil.escapeAndNormalize(c.getChoiceText())%>
			</label><br>
			<%
			}
			%>
			<%
			} else {
			%>
			<p>選択肢がありません</p>
			<%
			}
			%>

		</div>

	</div>

</body>
</html>
