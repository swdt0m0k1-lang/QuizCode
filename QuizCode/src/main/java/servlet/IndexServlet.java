package servlet;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import dao.CategoryDAO;
import model.Category;

/**
 * インデックス（入口）画面
 * - 一覧ページへ
 * - 未分類で登録へ
 * - カテゴリ作成／編集／削除／復元（このページで完結）
 */
@WebServlet("/index")
public class IndexServlet extends HttpServlet {

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		String showDeleted = request.getParameter("showDeleted");
		boolean includeDeleted = "1".equals(showDeleted);

		CategoryDAO dao = new CategoryDAO();
		List<Category> categories = includeDeleted
				? dao.findAllOrderBySort() // deleted含む
				: dao.findAllNotDeletedOrderBySort(); // deleted除外

		// ★カテゴリごとの「配下グループ件数」を作る（confirm表示用）
		Map<Integer, Integer> groupCountMap = new HashMap<>();
		for (Category c : categories) {
			int cnt = dao.countGroupsByCategoryId(c.getId()); // ★DAOに追加するメソッド
			groupCountMap.put(c.getId(), cnt);
		}

		request.setAttribute("categories", categories);
		request.setAttribute("groupCountMap", groupCountMap);
		request.setAttribute("includeDeleted", includeDeleted);

		request.getRequestDispatcher("/WEB-INF/jsp/index.jsp").forward(request, response);
	}
}
