package com.example.exam.servlet;

import com.example.exam.dao.ExamDao;
import com.example.exam.dao.QuestionDao;
import com.example.exam.dao.ResultDao;
import com.example.exam.model.Exam;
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
import java.util.UUID;

@WebServlet(urlPatterns = {"/student/dashboard", "/student/exam", "/student/results", "/student/result"})
public class StudentServlet extends HttpServlet {
    private final ExamDao exams = new ExamDao();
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
                    req.setAttribute("exams", exams.activeForStudent(userId));
                    view(req, res, "student/dashboard.jsp");
                }
                case "/student/exam" -> showExam(req, res);
                case "/student/results" -> {
                    req.setAttribute("results", results.forStudent(userId));
                    view(req, res, "student/results.jsp");
                }
                case "/student/result" -> {
                    int resultId = Integer.parseInt(req.getParameter("id"));
                    List<Result> studentResults = results.forStudent(userId);
                    var result = studentResults.stream().filter(row -> row.getId() == resultId).findFirst();
                    if (result.isEmpty()) {
                        res.sendError(HttpServletResponse.SC_NOT_FOUND);
                        return;
                    }
                    req.setAttribute("answers", result.get().isDeletedByAdmin() ? List.of() : results.answers(resultId));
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
        Object currentExamId = session.getAttribute("activeExamId");
        String requested = req.getParameter("examId");
        int examId;
        if (currentExamId instanceof Integer currentId) {
            examId = currentId;
            if (requested != null && !requested.isBlank() && Integer.parseInt(requested) != currentId) {
                res.sendRedirect(req.getContextPath() + "/student/exam?examId=" + currentId);
                return;
            }
        } else {
            if (requested == null || requested.isBlank()) {
                res.sendRedirect(req.getContextPath() + "/student/dashboard");
                return;
            }
            examId = Integer.parseInt(requested);
        }

        List<Question> activeExam = (List<Question>) session.getAttribute("activeExam");
        Exam exam = exams.find(examId);
        if (exam == null && activeExam != null && !activeExam.isEmpty()) {
            String savedTitle = (String) session.getAttribute("activeExamTitle");
            Long savedDuration = (Long) session.getAttribute("activeExamDurationMillis");
            int durationMinutes = savedDuration == null ? 30 : (int) Math.max(1, (savedDuration + 59_999L) / 60_000L);
            exam = new Exam(examId, savedTitle == null ? "Deleted by admin" : savedTitle,
                    "", durationMinutes, false, activeExam.size(), 0);
        }
        if (exam == null) {
            req.setAttribute("examError", "This exam is no longer available.");
            view(req, res, "student/exam.jsp");
            return;
        }

        if (activeExam == null || activeExam.isEmpty()) {
            if (!exam.isActive()) {
                req.setAttribute("examError", "This exam is not currently open.");
                view(req, res, "student/exam.jsp");
                return;
            }
            activeExam = questions.forExam(examId);
            if (activeExam.isEmpty()) {
                req.setAttribute("examError", "This exam does not have any questions yet. Please contact your administrator.");
                view(req, res, "student/exam.jsp");
                return;
            }
            session.setAttribute("activeExam", activeExam);
            session.setAttribute("activeExamId", examId);
            session.setAttribute("activeExamTitle", exam.getTitle());
            session.setAttribute("activeExamStartedAt", System.currentTimeMillis());
            session.setAttribute("activeExamDurationMillis", Math.max(1, exam.getDurationMinutes()) * 60_000L);
            session.setAttribute("activeExamAttemptToken", UUID.randomUUID().toString());
        }

        Long startedAt = (Long) session.getAttribute("activeExamStartedAt");
        if (startedAt == null) {
            startedAt = System.currentTimeMillis();
            session.setAttribute("activeExamStartedAt", startedAt);
        }
        Long savedDuration = (Long) session.getAttribute("activeExamDurationMillis");
        long durationMillis = savedDuration == null
                ? Math.max(1, exam.getDurationMinutes()) * 60_000L
                : savedDuration;
        if (savedDuration == null) session.setAttribute("activeExamDurationMillis", durationMillis);
        req.setAttribute("exam", exam);
        req.setAttribute("examDeadline", startedAt + durationMillis);
        req.setAttribute("attemptToken", session.getAttribute("activeExamAttemptToken"));
        view(req, res, "student/exam.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        HttpSession session = req.getSession(false);
        if (session == null) {
            res.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        synchronized (session) {
            try {
                @SuppressWarnings("unchecked")
                List<Question> examQuestions = (List<Question>) session.getAttribute("activeExam");
                Object examIdValue = session.getAttribute("activeExamId");
                String attemptToken = (String) session.getAttribute("activeExamAttemptToken");
                String submittedToken = req.getParameter("attemptToken");
                if (examQuestions == null || examQuestions.isEmpty() || !(examIdValue instanceof Integer examId)
                        || attemptToken == null || !attemptToken.equals(submittedToken)) {
                    res.sendRedirect(req.getContextPath() + "/student/dashboard");
                    return;
                }

                int userId = (int) session.getAttribute("userId");
                String examTitle = (String) session.getAttribute("activeExamTitle");
                Map<Integer, String> answers = new HashMap<>();
                int score = 0;
                int total = 0;
                for (Question question : examQuestions) {
                    String selected = req.getParameter("q" + question.getId());
                    if (selected != null && !selected.matches("[ABCD]")) selected = null;
                    answers.put(question.getId(), selected);
                    total += question.getMarks();
                    if (question.getCorrectOption().equals(selected)) score += question.getMarks();
                }

                int resultId = results.save(examId, examTitle, userId, score, total, answers, examQuestions);
                clearAttempt(session);
                res.sendRedirect(req.getContextPath() + "/student/result?id=" + resultId);
            } catch (Exception e) {
                throw new ServletException(e);
            }
        }
    }

    private void clearAttempt(HttpSession session) {
        session.removeAttribute("activeExam");
        session.removeAttribute("activeExamId");
        session.removeAttribute("activeExamTitle");
        session.removeAttribute("activeExamStartedAt");
        session.removeAttribute("activeExamDurationMillis");
        session.removeAttribute("activeExamAttemptToken");
    }

    private void view(HttpServletRequest req, HttpServletResponse res, String path) throws ServletException, IOException {
        req.getRequestDispatcher("/WEB-INF/views/" + path).forward(req, res);
    }
}
