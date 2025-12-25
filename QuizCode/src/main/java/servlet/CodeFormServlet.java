package servlet;

import java.io.IOException;
import java.util.List;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import dao.CodeSnippetDAO;
import dao.SnippetGroupDAO;
import model.CodeSnippet;
import model.SnippetGroup;

@WebServlet("/codeForm") // ブラウザアクセスURL
public class CodeFormServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        try {
            SnippetGroupDAO groupDAO = new SnippetGroupDAO();
            CodeSnippetDAO snippetDAO = new CodeSnippetDAO();

            // 論理削除されていない最新グループを取得
            SnippetGroup latestGroup = groupDAO.findLatestGroupNotDeleted();
            int groupId;

            if (latestGroup != null) {
                groupId = latestGroup.getId();
            } else {
                // データがない場合は新規グループIDを生成
                groupId = groupDAO.insertGroup("新規グループ");
                latestGroup = groupDAO.findById(groupId);
            }

            // 論理削除されていないスニペットのみ取得
            List<CodeSnippet> snippets = snippetDAO.findByGroupIdNotDeleted(groupId);

            // JSP に属性として渡す
            request.setAttribute("snippetGroup", latestGroup);
            request.setAttribute("codeSnippets", snippets);

        } catch (Exception e) {
            throw new ServletException("コードフォーム取得中にエラーが発生しました", e);
        }

        // JSP へフォワード
        RequestDispatcher rd = request.getRequestDispatcher("/WEB-INF/jsp/codeForm.jsp");
        rd.forward(request, response);
    }
}
