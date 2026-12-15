<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Manage exams"/>
<%@ include file="../header.jspf" %>

<p class="eyebrow">ADMIN CONSOLE</p>
<h1 class="h2 mb-4">Manage exams</h1>
<c:if test="${not empty adminMessage}"><div class="alert alert-info"><c:out value="${adminMessage}"/></div></c:if>

<div class="row g-4">
  <div class="col-lg-6">
    <section class="card border-0 shadow-sm">
      <div class="card-body p-4">
        <h2 class="h5 mb-3"><c:choose><c:when test="${not empty exam}">Update exam</c:when><c:otherwise>Create an exam</c:otherwise></c:choose></h2>
        <form method="post" action="${pageContext.request.contextPath}/admin/exam/save">
          <input type="hidden" name="csrfToken" value="${csrfToken}">
          <c:if test="${not empty exam}"><input type="hidden" name="id" value="${exam.id}"></c:if>
          <label class="form-label" for="examTitle">Exam title</label>
          <input class="form-control mb-3" id="examTitle" name="title" maxlength="160" value="<c:out value='${exam.title}'/>" required>
          <label class="form-label" for="examDescription">Description</label>
          <textarea class="form-control mb-3" id="examDescription" name="description" rows="3" maxlength="1000"><c:out value="${exam.description}"/></textarea>
          <label class="form-label" for="durationMinutes">Duration in minutes</label>
          <input class="form-control mb-3" id="durationMinutes" name="durationMinutes" type="number" min="1" max="1440" value="${empty exam ? 30 : exam.durationMinutes}" required>
          <div class="form-text mb-3">Set the exam duration from 1 minute up to 24 hours.</div>

          <div class="form-check mb-3">
            <input class="form-check-input" id="examActive" name="active" type="checkbox" value="true" <c:if test="${empty exam or exam.active}">checked</c:if>>
            <label class="form-check-label" for="examActive">Visible to students</label>
            <div class="form-text">An exam needs at least one question before it can be opened to students.</div>
          </div>

          <c:if test="${not empty exam}">
            <fieldset class="mb-4">
              <legend class="form-label">Questions currently in this exam (${selectedQuestions.size()})</legend>
              <p class="small text-secondary">These questions are included when students take this exam. Uncheck one to remove it.</p>
              <c:choose>
                <c:when test="${empty selectedQuestions}"><div class="alert alert-info mb-0">This exam has no questions assigned yet. Add questions below.</div></c:when>
                <c:otherwise>
                  <div class="exam-current-questions">
                    <c:forEach var="q" items="${selectedQuestions}" varStatus="loop">
                      <section class="exam-current-question">
                        <div class="exam-question-choice">
                          <input class="form-check-input" type="checkbox" name="questionIds" value="${q.id}" checked aria-label="Keep question ${loop.count} in this exam">
                          <span><strong>Question <c:out value="${loop.count}"/>.</strong> <c:out value="${q.text}"/>
                            <small>A. <c:out value="${q.optionA}"/> · B. <c:out value="${q.optionB}"/></small>
                            <small>C. <c:out value="${q.optionC}"/> · D. <c:out value="${q.optionD}"/></small>
                            <small>Correct answer: <c:out value="${q.correctOption}"/> · <c:out value="${q.marks}"/> mark(s)</small>
                          </span>
                          <button class="btn btn-sm btn-outline-primary text-nowrap" type="button" data-toggle-question-editor>Edit question</button>
                        </div>
                        <div class="exam-question-inline-editor" hidden>
                          <input type="hidden" name="existingQuestionId" value="${q.id}">
                          <label class="form-label">Question text<textarea class="form-control new-question-prompt" name="existingQuestionText" rows="3" maxlength="5000" data-editor-required><c:out value="${q.text}"/></textarea></label>
                          <div class="new-question-options mt-3">
                            <label class="form-label">Option A<textarea class="form-control new-question-option" name="existingOptionA" rows="2" maxlength="500" data-editor-required><c:out value="${q.optionA}"/></textarea></label>
                            <label class="form-label">Option B<textarea class="form-control new-question-option" name="existingOptionB" rows="2" maxlength="500" data-editor-required><c:out value="${q.optionB}"/></textarea></label>
                            <label class="form-label">Option C<textarea class="form-control new-question-option" name="existingOptionC" rows="2" maxlength="500" data-editor-required><c:out value="${q.optionC}"/></textarea></label>
                            <label class="form-label">Option D<textarea class="form-control new-question-option" name="existingOptionD" rows="2" maxlength="500" data-editor-required><c:out value="${q.optionD}"/></textarea></label>
                          </div>
                          <div class="row g-3 mt-1">
                            <div class="col-sm-8"><label class="form-label">Correct answer<select class="form-select" name="existingCorrectOption" data-editor-required><option value="A" ${q.correctOption eq 'A' ? 'selected' : ''}>A</option><option value="B" ${q.correctOption eq 'B' ? 'selected' : ''}>B</option><option value="C" ${q.correctOption eq 'C' ? 'selected' : ''}>C</option><option value="D" ${q.correctOption eq 'D' ? 'selected' : ''}>D</option></select></label></div>
                            <div class="col-sm-4"><label class="form-label">Marks<input class="form-control" name="existingMarks" type="number" min="1" max="100" value="${q.marks}" data-editor-required></label></div>
                          </div>
                          <p class="form-text mb-0">Saving updates this shared question in the question bank and other exams that use it.</p>
                        </div>
                      </section>
                    </c:forEach>
                  </div>
                </c:otherwise>
              </c:choose>
            </fieldset>
          </c:if>

          <fieldset class="mb-4">
            <legend class="form-label">Write questions for this exam</legend>
            <p class="small text-secondary">Write questions here to add them to this exam and the question bank, or reuse saved questions below.</p>
            <div id="newQuestionList"></div>
            <button class="btn btn-sm btn-outline-primary mb-3" id="addNewQuestion" type="button">Add a question</button>
            <template id="newQuestionTemplate">
              <section class="new-exam-question card mb-3" data-new-question>
                <div class="card-body p-3">
                  <div class="d-flex justify-content-between align-items-center mb-2">
                    <h3 class="h6 mb-0" data-question-heading>New question</h3>
                    <button class="btn btn-sm btn-outline-danger" type="button" data-remove-new-question>Remove</button>
                  </div>
                  <label class="form-label">Question text</label>
                  <textarea class="form-control new-question-prompt" name="newQuestionText" rows="4" maxlength="5000" required></textarea>
                  <div class="new-question-options mt-3">
                    <label class="form-label">Option A<textarea class="form-control new-question-option" name="newOptionA" rows="2" maxlength="500" required></textarea></label>
                    <label class="form-label">Option B<textarea class="form-control new-question-option" name="newOptionB" rows="2" maxlength="500" required></textarea></label>
                    <label class="form-label">Option C<textarea class="form-control new-question-option" name="newOptionC" rows="2" maxlength="500" required></textarea></label>
                    <label class="form-label">Option D<textarea class="form-control new-question-option" name="newOptionD" rows="2" maxlength="500" required></textarea></label>
                  </div>
                  <div class="row g-3 mt-1">
                    <div class="col-sm-8"><label class="form-label">Correct answer<select class="form-select" name="newCorrectOption" required><option value="A">A</option><option value="B">B</option><option value="C">C</option><option value="D">D</option></select></label></div>
                    <div class="col-sm-4"><label class="form-label">Marks<input class="form-control" name="newMarks" type="number" min="1" max="100" value="1" required></label></div>
                  </div>
                </div>
              </section>
            </template>
          </fieldset>

          <fieldset class="mb-4">
            <legend class="form-label">Add saved questions from the bank <span class="text-secondary fw-normal">(optional)</span></legend>
            <c:choose>
              <c:when test="${empty availableQuestions}">
                <div class="alert alert-info mb-0">No additional saved questions are available. You can write questions above or <a href="${pageContext.request.contextPath}/admin/questions">manage the question bank</a>.</div>
              </c:when>
              <c:otherwise>
                <div class="exam-question-picker">
                  <c:forEach var="q" items="${availableQuestions}">
                    <label class="exam-question-choice">
                      <input class="form-check-input" type="checkbox" name="questionIds" value="${q.id}">
                      <span><c:out value="${q.text}"/><small>A. <c:out value="${q.optionA}"/> · B. <c:out value="${q.optionB}"/> · C. <c:out value="${q.optionC}"/> · D. <c:out value="${q.optionD}"/></small><small>Answer <c:out value="${q.correctOption}"/> · <c:out value="${q.marks}"/> mark(s)</small></span>
                    </label>
                  </c:forEach>
                </div>
              </c:otherwise>
            </c:choose>
          </fieldset>

          <button class="btn btn-primary" type="submit">
            <c:choose><c:when test="${not empty exam}">Save exam changes</c:when><c:otherwise>Create exam</c:otherwise></c:choose>
          </button>
          <c:if test="${not empty exam}"><a class="btn btn-link" href="${pageContext.request.contextPath}/admin/exams">Cancel</a></c:if>
        </form>
      </div>
    </section>
  </div>

  <div class="col-lg-6">
    <section class="card border-0 shadow-sm">
      <div class="card-body">
        <div class="d-flex justify-content-between align-items-center gap-3 mb-3">
          <h2 class="h5 mb-0">Exam catalogue</h2>
          <span class="text-secondary small"><c:out value="${exams.size()}"/> total</span>
        </div>
        <c:choose>
          <c:when test="${empty exams}"><p class="text-secondary mb-0">No exams yet. Create one and select its questions.</p></c:when>
          <c:otherwise>
            <div class="table-responsive">
              <table class="table align-middle mb-0">
                <thead><tr><th>Exam</th><th>Setup</th><th>Attempts</th><th>Actions</th></tr></thead>
                <tbody>
                  <c:forEach var="item" items="${exams}">
                    <tr>
                      <td><strong><c:out value="${item.title}"/></strong><div class="small text-secondary"><c:out value="${item.description}"/></div><span class="badge ${item.active ? 'text-bg-success' : 'text-bg-light'}"><c:out value="${item.active ? 'Open' : 'Closed'}"/></span></td>
                      <td><c:out value="${item.durationMinutes}"/> min<br><span class="small text-secondary"><c:out value="${item.questionCount}"/> questions</span></td>
                      <td><c:out value="${item.attemptCount}"/></td>
                      <td class="text-nowrap">
                        <a class="btn btn-sm btn-outline-primary" href="${pageContext.request.contextPath}/admin/exams?edit=${item.id}">Edit</a>
                        <form class="d-inline" method="post" action="${pageContext.request.contextPath}/admin/exam/delete" data-site-confirm="Delete this exam? Students will no longer see it. Existing result records will be kept and labeled as deleted by admin." data-confirm-title="Delete exam" data-confirm-yes="Delete exam">
                          <input type="hidden" name="csrfToken" value="${csrfToken}">
                          <input type="hidden" name="id" value="${item.id}">
                          <button class="btn btn-sm btn-outline-danger" type="submit">Delete</button>
                        </form>
                      </td>
                    </tr>
                  </c:forEach>
                </tbody>
              </table>
            </div>
          </c:otherwise>
        </c:choose>
      </div>
    </section>
  </div>
</div>

<script>
  (function () {
    var list = document.getElementById('newQuestionList');
    var template = document.getElementById('newQuestionTemplate');
    var addButton = document.getElementById('addNewQuestion');
    if (!list || !template || !addButton) return;
    document.addEventListener('click', function (event) {
      var editButton = event.target.closest('[data-toggle-question-editor]');
      if (!editButton) return;
      var editor = editButton.closest('.exam-current-question').querySelector('.exam-question-inline-editor');
      editor.hidden = !editor.hidden;
      editor.querySelectorAll('[data-editor-required]').forEach(function (field) { field.required = !editor.hidden; });
      editButton.textContent = editor.hidden ? 'Edit question' : 'Close editor';
    });
    function updateHeadings() {
      Array.from(list.querySelectorAll('[data-question-heading]')).forEach(function (heading, index) {
        heading.textContent = 'New question ' + (index + 1);
      });
    }
    addButton.addEventListener('click', function () {
      list.appendChild(template.content.cloneNode(true));
      updateHeadings();
      var newest = list.querySelectorAll('[data-new-question]');
      newest[newest.length - 1].querySelector('[name="newQuestionText"]').focus();
    });
    list.addEventListener('click', function (event) {
      var removeButton = event.target.closest('[data-remove-new-question]');
      if (!removeButton) return;
      removeButton.closest('[data-new-question]').remove();
      updateHeadings();
    });
  })();
</script>

<%@ include file="../footer.jspf" %>
