package servlet;

import java.io.IOException;
import java.util.List;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import dao.ChoiceDAO;
import dao.CodeBlockDAO;
import dao.QuestionDAO;
import model.Choice;
import model.CodeBlock;
import model.Question;

@WebServlet("/code")
public class CodeViewServlet extends HttpServlet {

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		int groupId = 1; // CODE_BLOCKS 用
		int questionId = 1; // QUESTIONS / CHOICE 用

		try {
			CodeBlockDAO codeBlockDAO = new CodeBlockDAO();
			QuestionDAO questionDAO = new QuestionDAO();
			ChoiceDAO choiceDAO = new ChoiceDAO();

			// 上：コードブロック
			List<CodeBlock> blocks = codeBlockDAO.findByGroupId(groupId);

			// 下：問題
			Question question = questionDAO.findById(questionId);
			List<Choice> choices = choiceDAO.findByQuestionId(questionId);

			request.setAttribute("codeBlocks", blocks);
			request.setAttribute("question", question);
			request.setAttribute("choices", choices);

		} catch (Exception e) {
			throw new ServletException(e);
		}

		RequestDispatcher rd = request.getRequestDispatcher("/WEB-INF/jsp/codeView.jsp");
		rd.forward(request, response);
	}
}
