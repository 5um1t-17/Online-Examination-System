package com.example.exam.servlet;

import com.example.exam.dao.QuestionDao;
import com.example.exam.dao.ResultDao;
import com.example.exam.model.Question;
import com.example.exam.model.Result;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@WebServlet(urlPatterns = {"/student/dashboard", "/student/exam", "/student/results", "/student/result"})
public class StudentServlet extends HttpServlet {
    private static final long EXAM_DURATION_MILLIS = 30 * 60 * 1000L;
    private final QuestionDao questions = new QuestionDao();
    private final ResultDao results = new ResultDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        try {
            int userId = (int) req.getSession().getAttribute("userId");
            switch (req.getServletPath()) {
                case "/student/dashboard" -> {
                    List<Result> studentResults = results.forStudent(userId);
                    req.setAttribute("results", studentResults);
                    req.setAttribute("hasAttempted", !studentResults.isEmpty());
                    if (!studentResults.isEmpty()) req.setAttribute("latestResult", studentResults.get(0));
                    view(req, res, "student/dashboard.jsp");
                }
                case "/student/exam" -> showExam(req, res);
                case "/student/results" -> {
                    req.setAttribute("results", results.forStudent(userId));
                    view(req, res, "student/results.jsp");
                }
                case "/student/result" -> {
                    int resultId = Integer.parseInt(req.getParameter("id"));
                    var studentResults = results.forStudent(userId);
                    var result = studentResults.stream().filter(row -> row.getId() == resultId).findFirst();
                    if (result.isEmpty()) {
                        res.sendError(HttpServletResponse.SC_NOT_FOUND);
                        return;
                    }
                    req.setAttribute("answers", results.answers(resultId));
                    req.setAttribute("result", result.get());
                    view(req, res, "student/result.jsp");
                }
                default -> res.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }

    @SuppressWarnings("unchecked")
    private void showExam(HttpServletRequest req, HttpServletResponse res) throws Exception {
        HttpSession session = req.getSession();
        int userId = (int) session.getAttribute("userId");
        List<Result> previousResults = results.forStudent(userId);
        if (!previousResults.isEmpty()) {
            session.removeAttribute("activeExam");
            session.removeAttribute("activeExamStartedAt");
            req.setAttribute("alreadyAttempted", true);
            req.setAttribute("latestResult", previousResults.get(0));
            view(req, res, "student/exam.jsp");
            return;
        }

        List<Question> exam = (List<Question>) session.getAttribute("activeExam");
        if (exam == null || exam.isEmpty()) {
            exam = questions.forExam();
            if (!exam.isEmpty()) {
                session.setAttribute("activeExam", exam);
                session.setAttribute("activeExamStartedAt", System.currentTimeMillis());
            }
        }
        if (exam.isEmpty()) {
            session.removeAttribute("activeExamStartedAt");
            req.setAttribute("error", "The exam is not ready yet. Please check back later.");
        } else {
            Long startedAt = (Long) session.getAttribute("activeExamStartedAt");
            if (startedAt == null) {
                startedAt = System.currentTimeMillis();
                session.setAttribute("activeExamStartedAt", startedAt);
            }
            req.setAttribute("examDeadline", startedAt + EXAM_DURATION_MILLIS);
        }
        view(req, res, "student/exam.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        try {
            HttpSession session = req.getSession();
            int userId = (int) session.getAttribute("userId");
            if (results.hasAttempt(userId)) {
                session.removeAttribute("activeExam");
                session.removeAttribute("activeExamStartedAt");
                res.sendRedirect(req.getContextPath() + "/student/exam");
                return;
            }
            @SuppressWarnings("unchecked")
            List<Question> exam = (List<Question>) session.getAttribute("activeExam");
            if (exam == null || exam.isEmpty()) {
                res.sendRedirect(req.getContextPath() + "/student/exam");
                return;
            }

            Map<Integer, String> answers = new HashMap<>();
            int score = 0;
            int total = 0;
            for (Question question : exam) {
                String selected = req.getParameter("q" + question.getId());
                if (selected != null && !selected.matches("[ABCD]")) selected = null;
                answers.put(question.getId(), selected);
                total += question.getMarks();
                if (question.getCorrectOption().equals(selected)) score += question.getMarks();
            }

            int resultId;
            try {
                resultId = results.save(userId, score, total, answers, exam);
            } catch (java.sql.SQLException saveError) {
                if (results.hasAttempt(userId)) {
                    session.removeAttribute("activeExam");
                    session.removeAttribute("activeExamStartedAt");
                    res.sendRedirect(req.getContextPath() + "/student/exam");
                    return;
                }
                throw saveError;
            }
            session.removeAttribute("activeExam");
            session.removeAttribute("activeExamStartedAt");
            res.sendRedirect(req.getContextPath() + "/student/result?id=" + resultId);
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }

    private void view(HttpServletRequest req, HttpServletResponse res, String path) throws ServletException, IOException {
        req.getRequestDispatcher("/WEB-INF/views/" + path).forward(req, res);
    }
}
