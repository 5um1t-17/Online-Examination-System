package com.example.exam.servlet;

import com.example.exam.dao.ExamDao;
import com.example.exam.dao.QuestionDao;
import com.example.exam.dao.ResultDao;
import com.example.exam.model.Exam;
import com.example.exam.model.Question;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@WebServlet(urlPatterns = {
        "/admin/dashboard", "/admin/questions", "/admin/question/save", "/admin/question/delete",
        "/admin/exams", "/admin/exam/save", "/admin/exam/delete", "/admin/results", "/admin/result", "/admin/result/delete"
})
public class AdminServlet extends HttpServlet {
    private final QuestionDao questions = new QuestionDao();
    private final ExamDao exams = new ExamDao();
    private final ResultDao results = new ResultDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        try {
            switch (req.getServletPath()) {
                case "/admin/dashboard" -> {
                    consumeAdminMessage(req);
                    req.setAttribute("questionCount", questions.all().size());
                    req.setAttribute("examCount", exams.all().size());
                    req.setAttribute("results", results.all());
                    view(req, res, "admin/dashboard.jsp");
                }
                case "/admin/questions" -> {
                    consumeAdminMessage(req);
                    req.setAttribute("questions", questions.all());
                    String id = req.getParameter("edit");
                    if (id != null) req.setAttribute("question", questions.find(Integer.parseInt(id)));
                    view(req, res, "admin/questions.jsp");
                }
                case "/admin/exams" -> showExams(req, res);
                case "/admin/results" -> {
                    consumeAdminMessage(req);
                    req.setAttribute("results", results.all());
                    view(req, res, "admin/results.jsp");
                }
                case "/admin/result" -> {
                    int resultId = Integer.parseInt(req.getParameter("id"));
                    req.setAttribute("result", results.find(resultId));
                    req.setAttribute("answers", results.answers(resultId));
                    view(req, res, "admin/result.jsp");
                }
                default -> res.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }

    private void showExams(HttpServletRequest req, HttpServletResponse res) throws Exception {
        req.setAttribute("exams", exams.all());
        req.setAttribute("questions", questions.all());
        String editId = req.getParameter("edit");
        if (editId != null && !editId.isBlank()) {
            int id = Integer.parseInt(editId);
            req.setAttribute("exam", exams.find(id));
            req.setAttribute("selectedQuestionIds", exams.questionIds(id));
        } else {
            req.setAttribute("selectedQuestionIds", List.of());
        }
        consumeAdminMessage(req);
        view(req, res, "admin/exams.jsp");
    }

    private void consumeAdminMessage(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session != null) {
            req.setAttribute("adminMessage", session.getAttribute("adminMessage"));
            session.removeAttribute("adminMessage");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        String path = req.getServletPath();
        try {
            switch (path) {
                case "/admin/question/delete" -> questions.delete(Integer.parseInt(req.getParameter("id")));
                case "/admin/question/save" -> {
                    try {
                        saveQuestion(req);
                        req.getSession().setAttribute("adminMessage", "Question saved.");
                    } catch (IllegalArgumentException e) {
                        req.getSession().setAttribute("adminMessage", e.getMessage());
                    } catch (SQLException e) {
                        req.getSession().setAttribute("adminMessage", "The question could not be saved. Check the database and try again.");
                    }
                    res.sendRedirect(req.getContextPath() + "/admin/questions");
                    return;
                }
                case "/admin/exam/save" -> {
                    try {
                        boolean savedAsDraft = saveExam(req);
                        req.getSession().setAttribute("adminMessage", savedAsDraft
                                ? "Draft created. Add questions and edit this exam before making it visible to students."
                                : "Exam saved.");
                    } catch (IllegalArgumentException e) {
                        req.getSession().setAttribute("adminMessage", e.getMessage());
                    } catch (SQLException e) {
                        req.getSession().setAttribute("adminMessage", "The exam could not be saved. Check the database and try again.");
                    }
                    res.sendRedirect(req.getContextPath() + "/admin/exams");
                    return;
                }
                case "/admin/exam/delete" -> {
                    try {
                        exams.delete(Integer.parseInt(req.getParameter("id")));
                        req.getSession().setAttribute("adminMessage", "Exam deleted. Student result records are preserved and labeled as deleted by admin.");
                    } catch (SQLException e) {
                        req.getSession().setAttribute("adminMessage", e.getMessage());
                    }
                    res.sendRedirect(req.getContextPath() + "/admin/exams");
                    return;
                }
                case "/admin/result/delete" -> {
                    try {
                        results.deleteByAdmin(Integer.parseInt(req.getParameter("id")));
                        req.getSession().setAttribute("adminMessage", "Attempt deleted. The student will see Deleted by admin in its place.");
                    } catch (SQLException e) {
                        req.getSession().setAttribute("adminMessage", e.getMessage());
                    }
                    String returnTo = "dashboard".equals(req.getParameter("returnTo")) ? "/admin/dashboard" : "/admin/results";
                    res.sendRedirect(req.getContextPath() + returnTo);
                    return;
                }
                default -> {
                    res.sendError(HttpServletResponse.SC_NOT_FOUND);
                    return;
                }
            }
            String destination = path.startsWith("/admin/exam/") ? "/admin/exams" : "/admin/questions";
            res.sendRedirect(req.getContextPath() + destination);
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }

    private void saveQuestion(HttpServletRequest req) throws SQLException {
        Question question = new Question();
        String id = req.getParameter("id");
        if (id != null && !id.isBlank()) question.setId(Integer.parseInt(id));
        question.setText(value(req, "text"));
        question.setOptionA(value(req, "a"));
        question.setOptionB(value(req, "b"));
        question.setOptionC(value(req, "c"));
        question.setOptionD(value(req, "d"));
        question.setCorrectOption(value(req, "correct"));
        question.setMarks(Math.max(1, Integer.parseInt(req.getParameter("marks"))));
        if (question.getText().isBlank() || question.getOptionA().isBlank() || question.getOptionB().isBlank()
                || question.getOptionC().isBlank() || question.getOptionD().isBlank()
                || !question.getCorrectOption().matches("[ABCD]")) {
            throw new IllegalArgumentException("Complete all question fields.");
        }
        questions.save(question);
    }

    private boolean saveExam(HttpServletRequest req) throws SQLException {
        String title = value(req, "title");
        String description = value(req, "description");
        int duration = Integer.parseInt(req.getParameter("durationMinutes"));
        if (title.isBlank() || title.length() > 160 || description.length() > 1000 || duration < 1 || duration > 240) {
            throw new IllegalArgumentException("Enter an exam title, a description under 1000 characters, and a duration from 1 to 240 minutes.");
        }
        Set<Integer> questionIds = new LinkedHashSet<>();
        String[] values = req.getParameterValues("questionIds");
        if (values != null) for (String value : values) questionIds.add(Integer.parseInt(value));
        boolean active = req.getParameter("active") != null;
        if (active && questionIds.isEmpty()) {
            throw new IllegalArgumentException("Select at least one question before making the exam visible to students.");
        }

        String idValue = req.getParameter("id");
        int id = idValue == null || idValue.isBlank() ? 0 : Integer.parseInt(idValue);
        Exam exam = new Exam(id, title, description, duration, active, 0, 0);
        exams.save(exam, new ArrayList<>(questionIds));
        return questionIds.isEmpty();
    }

    private String value(HttpServletRequest req, String name) {
        String value = req.getParameter(name);
        return value == null ? "" : value.trim();
    }

    private void view(HttpServletRequest req, HttpServletResponse res, String path) throws ServletException, IOException {
        req.getRequestDispatcher("/WEB-INF/views/" + path).forward(req, res);
    }
}
