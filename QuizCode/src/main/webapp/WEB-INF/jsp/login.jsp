<%@ page contentType="text/html; charset=UTF-8" %>
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>Login</title>
</head>
<body>

<h2>ログイン</h2>

<form action="<%= request.getContextPath() %>/login" method="post">
    <div>
        ユーザー名：
        <input type="text" name="username">
    </div>
    <div>
        パスワード：
        <input type="password" name="password">
    </div>
    <button type="submit">ログイン</button>
</form>

<% if (request.getAttribute("error") != null) { %>
    <p style="color:red;"><%= request.getAttribute("error") %></p>
<% } %>

</body>
</html>
