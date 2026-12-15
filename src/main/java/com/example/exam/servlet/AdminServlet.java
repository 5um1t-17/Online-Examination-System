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
        List<Question> questionBank = questions.all();
        String editId = req.getParameter("edit");
        List<Integer> selectedIds = new ArrayList<>();
        List<Question> selectedQuestions = new ArrayList<>();
        if (editId != null && !editId.isBlank()) {
            int id = Integer.parseInt(editId);
            req.setAttribute("exam", exams.find(id));
            selectedIds.addAll(exams.questionIds(id));
            for (int selectedId : selectedIds) {
                questionBank.stream().filter(question -> question.getId() == selectedId).findFirst()
                        .ifPresent(selectedQuestions::add);
            }
        }
        List<Question> availableQuestions = questionBank.stream()
                .filter(question -> !selectedIds.contains(question.getId())).toList();
        req.setAttribute("selectedQuestions", selectedQuestions);
        req.setAttribute("availableQuestions", availableQuestions);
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
        if (title.isBlank() || title.length() > 160 || description.length() > 1000 || duration < 1 || duration > 1440) {
            throw new IllegalArgumentException("Enter an exam title, a description under 1000 characters, and a duration from 1 to 1440 minutes.");
        }
        Set<Integer> questionIds = new LinkedHashSet<>();
        String[] values = req.getParameterValues("questionIds");
        if (values != null) for (String value : values) questionIds.add(Integer.parseInt(value));
        String idValue = req.getParameter("id");
        int id = idValue == null || idValue.isBlank() ? 0 : Integer.parseInt(idValue);
        List<Question> editedQuestions = readEditedQuestions(req, id, questionIds);
        List<Question> newQuestions = readNewQuestions(req);
        boolean active = req.getParameter("active") != null;
        if (active && questionIds.isEmpty() && newQuestions.isEmpty()) {
            throw new IllegalArgumentException("Select at least one question before making the exam visible to students.");
        }

        Exam exam = new Exam(id, title, description, duration, active, 0, 0);
        exams.save(exam, new ArrayList<>(questionIds), newQuestions, editedQuestions);
        return questionIds.isEmpty() && newQuestions.isEmpty();
    }

    private List<Question> readEditedQuestions(HttpServletRequest req, int examId, Set<Integer> selectedIds) throws SQLException {
        String[] ids = req.getParameterValues("existingQuestionId");
        String[] texts = req.getParameterValues("existingQuestionText");
        String[] optionsA = req.getParameterValues("existingOptionA");
        String[] optionsB = req.getParameterValues("existingOptionB");
        String[] optionsC = req.getParameterValues("existingOptionC");
        String[] optionsD = req.getParameterValues("existingOptionD");
        String[] correctOptions = req.getParameterValues("existingCorrectOption");
        String[] marksValues = req.getParameterValues("existingMarks");
        if (length(ids) > 100) throw new IllegalArgumentException("An exam can contain at most 100 questions.");
        if (length(ids) > 0 && examId <= 0) throw new IllegalArgumentException("Existing questions can only be edited while updating an exam.");

        Set<Integer> attachedIds = examId > 0 ? new LinkedHashSet<>(exams.questionIds(examId)) : Set.of();
        List<Question> edited = new ArrayList<>();
        for (int i = 0; i < length(ids); i++) {
            int questionId;
            try { questionId = Integer.parseInt(valueAt(ids, i)); }
            catch (NumberFormatException e) { throw new IllegalArgumentException("An existing question ID is invalid."); }
            if (!attachedIds.contains(questionId)) throw new IllegalArgumentException("A question submitted for editing is not part of this exam.");
            if (!selectedIds.contains(questionId)) continue;

            Question question = new Question();
            question.setId(questionId);
            question.setText(valueAt(texts, i));
            question.setOptionA(valueAt(optionsA, i));
            question.setOptionB(valueAt(optionsB, i));
            question.setOptionC(valueAt(optionsC, i));
            question.setOptionD(valueAt(optionsD, i));
            question.setCorrectOption(valueAt(correctOptions, i));
            try { question.setMarks(Integer.parseInt(valueAt(marksValues, i))); }
            catch (NumberFormatException e) { throw new IllegalArgumentException("Enter a valid mark value for each edited question."); }

            if (question.getText().isBlank() || question.getText().length() > 5000
                    || question.getOptionA().isBlank() || question.getOptionA().length() > 500
                    || question.getOptionB().isBlank() || question.getOptionB().length() > 500
                    || question.getOptionC().isBlank() || question.getOptionC().length() > 500
                    || question.getOptionD().isBlank() || question.getOptionD().length() > 500
                    || !question.getCorrectOption().matches("[ABCD]")
                    || question.getMarks() < 1 || question.getMarks() > 100) {
                throw new IllegalArgumentException("Complete the edited question with four options, a correct answer, and marks from 1 to 100.");
            }
            edited.add(question);
        }
        return edited;
    }

    private List<Question> readNewQuestions(HttpServletRequest req) {
        String[] texts = req.getParameterValues("newQuestionText");
        String[] optionsA = req.getParameterValues("newOptionA");
        String[] optionsB = req.getParameterValues("newOptionB");
        String[] optionsC = req.getParameterValues("newOptionC");
        String[] optionsD = req.getParameterValues("newOptionD");
        String[] correctOptions = req.getParameterValues("newCorrectOption");
        String[] marksValues = req.getParameterValues("newMarks");
        int rowCount = Math.max(Math.max(length(texts), length(optionsA)), Math.max(Math.max(length(optionsB), length(optionsC)),
                Math.max(Math.max(length(optionsD), length(correctOptions)), length(marksValues))));
        if (rowCount > 100) throw new IllegalArgumentException("An exam can contain at most 100 new questions at a time.");

        List<Question> newQuestions = new ArrayList<>();
        for (int i = 0; i < rowCount; i++) {
            Question question = new Question();
            question.setText(valueAt(texts, i));
            question.setOptionA(valueAt(optionsA, i));
            question.setOptionB(valueAt(optionsB, i));
            question.setOptionC(valueAt(optionsC, i));
            question.setOptionD(valueAt(optionsD, i));
            String correct = valueAt(correctOptions, i);
            String marksValue = valueAt(marksValues, i);

            boolean blank = question.getText().isBlank() && question.getOptionA().isBlank()
                    && question.getOptionB().isBlank() && question.getOptionC().isBlank() && question.getOptionD().isBlank();
            if (blank) continue;
            if (question.getText().length() > 5000 || question.getOptionA().length() > 500
                    || question.getOptionB().length() > 500 || question.getOptionC().length() > 500
                    || question.getOptionD().length() > 500 || !correct.matches("[ABCD]")) {
                throw new IllegalArgumentException("Complete each new question. Question text is limited to 5000 characters and each option to 500.");
            }
            int marks;
            try {
                marks = Integer.parseInt(marksValue);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Enter a valid mark value for each new question.");
            }
            if (marks < 1 || marks > 100) throw new IllegalArgumentException("Question marks must be from 1 to 100.");
            question.setCorrectOption(correct);
            question.setMarks(marks);
            if (question.getText().isBlank() || question.getOptionA().isBlank() || question.getOptionB().isBlank()
                    || question.getOptionC().isBlank() || question.getOptionD().isBlank()) {
                throw new IllegalArgumentException("Complete the question text and all four answer options.");
            }
            newQuestions.add(question);
        }
        return newQuestions;
    }

    private int length(String[] values) { return values == null ? 0 : values.length; }

    private String valueAt(String[] values, int index) {
        return values == null || index >= values.length || values[index] == null ? "" : values[index].trim();
    }

    private String value(HttpServletRequest req, String name) {
        String value = req.getParameter(name);
        return value == null ? "" : value.trim();
    }

    private void view(HttpServletRequest req, HttpServletResponse res, String path) throws ServletException, IOException {
        req.getRequestDispatcher("/WEB-INF/views/" + path).forward(req, res);
    }
}
