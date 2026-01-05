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

/**
 * コード表示＋クイズ表示用 Servlet
 *
 * 【役割】
 * - 教材用コードブロック（CodeBlock）を一覧表示する
 * - 併せて、対応するクイズ問題（Question）と選択肢（Choice）を表示する
 *
 * 【表示構成】
 * - 上部：コードブロック一覧（CODE_BLOCKS）
 * - 下部：問題文（QUESTIONS）＋選択肢（CHOICES）
 *
 * 【前提・仕様】
 * - 現在は groupId / questionId を固定値で使用（サンプル・検証用）
 * - 将来的に URL パラメータや進捗状態から動的に切り替え可能
 *
 * 【処理の流れ】
 * 1. DAO を使ってコードブロック・問題・選択肢を取得
 * 2. JSP に渡すため request attribute に格納
 * 3. codeView.jsp へ forward
 *
 * 【補足】
 * - 表示専用のため DB 更新処理は行わない
 */
@WebServlet("/code")
public class CodeViewServlet extends HttpServlet {

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		// =========================
		// 表示対象ID（暫定）
		// =========================
		int groupId = 1; // CODE_BLOCKS 用
		int questionId = 1; // QUESTIONS / CHOICES 用

		try {
			CodeBlockDAO codeBlockDAO = new CodeBlockDAO();
			QuestionDAO questionDAO = new QuestionDAO();
			ChoiceDAO choiceDAO = new ChoiceDAO();

			// =========================
			// 上部：コードブロック取得
			// =========================
			List<CodeBlock> blocks = codeBlockDAO.findByGroupId(groupId);

			// =========================
			// 下部：問題＋選択肢取得
			// =========================
			Question question = questionDAO.findById(questionId);
			List<Choice> choices = choiceDAO.findByQuestionId(questionId);

			// =========================
			// JSP へ渡すデータをセット
			// =========================
			request.setAttribute("codeBlocks", blocks);
			request.setAttribute("question", question);
			request.setAttribute("choices", choices);

		} catch (Exception e) {
			// 取得処理失敗時は Servlet 例外として上位へ
			throw new ServletException(e);
		}

		// =========================
		// 表示画面へフォワード
		// =========================
		RequestDispatcher rd = request.getRequestDispatcher("/WEB-INF/jsp/codeView.jsp");
		rd.forward(request, response);
	}
}
