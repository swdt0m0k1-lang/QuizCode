package servlet;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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

@WebServlet("/codeForm")
public class CodeFormServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        List<SnippetGroup> allGroups = List.of(); // 空リスト初期化
        Map<Integer, List<CodeSnippet>> groupedSnippets = Map.of();
        SnippetGroup selectedGroup = null;
        CodeSnippet selectedSnippet = null;
        int selectedIndex = 0;

        try {
            SnippetGroupDAO groupDAO = new SnippetGroupDAO();
            CodeSnippetDAO snippetDAO = new CodeSnippetDAO();

            // ===== 全グループ取得（削除済含む） =====
            allGroups = groupDAO.findAllGroups();

            // ===== グループごとのスニペットを Map<groupId, List<CodeSnippet>> に整理 =====
            groupedSnippets = new LinkedHashMap<>();
            for (SnippetGroup group : allGroups) {
                List<CodeSnippet> snippets = snippetDAO.findByGroupIdAll(group.getId());
                groupedSnippets.put(group.getId(), snippets);
            }

            // ===== 選択中グループ・スニペット決定 =====
            String groupIdParam = request.getParameter("groupId");
            String indexParam = request.getParameter("index");

            if (!allGroups.isEmpty()) {
                // groupId が指定されていれば選択
                if (groupIdParam != null) {
                    try {
                        int gid = Integer.parseInt(groupIdParam);
                        for (SnippetGroup g : allGroups) {
                            if (g.getId() == gid) {
                                selectedGroup = g;
                                break;
                            }
                        }
                    } catch (NumberFormatException ignored) {}
                }

                // 指定なしは最新グループを選択
                if (selectedGroup == null) {
                    selectedGroup = allGroups.get(allGroups.size() - 1);
                }

                List<CodeSnippet> snippets = groupedSnippets.getOrDefault(selectedGroup.getId(), List.of());
                if (!snippets.isEmpty()) {
                    if (indexParam != null) {
                        try {
                            selectedIndex = Integer.parseInt(indexParam);
                        } catch (NumberFormatException ignored) {}
                    }
                    int size = snippets.size();
                    selectedIndex = ((selectedIndex % size) + size) % size;
                    selectedSnippet = snippets.get(selectedIndex);
                }
            }

        } catch (Exception e) {
            throw new ServletException("コードフォーム取得中にエラーが発生しました", e);
        }

        // ===== JSP に渡す =====
        request.setAttribute("allGroups", allGroups);
        request.setAttribute("groupedSnippets", groupedSnippets);
        request.setAttribute("selectedGroup", selectedGroup);
        request.setAttribute("selectedSnippet", selectedSnippet);
        request.setAttribute("selectedIndex", selectedIndex);

        // 選択中グループID（空リスト時は0）
        int selectedGroupId = (selectedGroup != null) ? selectedGroup.getId() : 0;
        request.setAttribute("selectedGroupId", selectedGroupId);

        RequestDispatcher rd = request.getRequestDispatcher("/WEB-INF/jsp/codeForm.jsp");
        rd.forward(request, response);
    }
}
