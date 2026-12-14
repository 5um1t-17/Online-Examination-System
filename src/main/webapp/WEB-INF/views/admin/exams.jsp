<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Manage exams"/>
<%@ include file="../header.jspf" %>

<p class="eyebrow">ADMIN CONSOLE</p>
<h1 class="h2 mb-4">Manage exams</h1>
<c:if test="${not empty adminMessage}"><div class="alert alert-info"><c:out value="${adminMessage}"/></div></c:if>

<div class="row g-4">
  <div class="col-lg-5">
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
          <input class="form-control mb-3" id="durationMinutes" name="durationMinutes" type="number" min="1" max="240" value="${empty exam ? 30 : exam.durationMinutes}" required>

          <div class="form-check mb-3">
            <input class="form-check-input" id="examActive" name="active" type="checkbox" value="true" <c:if test="${empty questions}">disabled</c:if> <c:if test="${not empty questions and (empty exam or exam.active)}">checked</c:if>>
            <label class="form-check-label" for="examActive">Visible to students</label>
            <c:if test="${empty questions}"><div class="form-text">Add at least one question before opening this exam.</div></c:if>
          </div>

          <fieldset class="mb-4">
            <legend class="form-label">Questions in this exam</legend>
            <c:choose>
              <c:when test="${empty questions}">
                <div class="alert alert-info mb-0">The question bank is empty. You can create this as a closed draft, then add questions and edit the exam to open it.<div class="mt-2"><a class="btn btn-sm btn-outline-primary" href="${pageContext.request.contextPath}/admin/questions">Add questions</a></div></div>
              </c:when>
              <c:otherwise>
                <div class="exam-question-picker">
                  <c:forEach var="q" items="${questions}">
                    <label class="exam-question-choice">
                      <input class="form-check-input" type="checkbox" name="questionIds" value="${q.id}" <c:if test="${selectedQuestionIds.contains(q.id)}">checked</c:if>>
                      <span><c:out value="${q.text}"/><small><c:out value="${q.marks}"/> mark(s)</small></span>
                    </label>
                  </c:forEach>
                </div>
              </c:otherwise>
            </c:choose>
          </fieldset>

          <button class="btn btn-primary" type="submit">
            <c:choose><c:when test="${not empty exam}">Save exam changes</c:when><c:when test="${empty questions}">Create draft</c:when><c:otherwise>Create exam</c:otherwise></c:choose>
          </button>
          <c:if test="${not empty exam}"><a class="btn btn-link" href="${pageContext.request.contextPath}/admin/exams">Cancel</a></c:if>
        </form>
      </div>
    </section>
  </div>

  <div class="col-lg-7">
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

<%@ include file="../footer.jspf" %>
