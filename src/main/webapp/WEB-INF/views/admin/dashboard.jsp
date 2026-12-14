<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Admin dashboard"/>
<%@ include file="../header.jspf" %>

<div class="d-flex flex-wrap justify-content-between align-items-end gap-3 mb-4">
  <div>
    <p class="eyebrow">ADMIN CONSOLE</p>
    <h1 class="h2 mb-1">Exam overview</h1>
    <p class="text-secondary mb-0">Build exams from your question bank and review student attempts.</p>
  </div>
  <div class="d-flex flex-wrap gap-2">
    <a class="btn btn-outline-primary" href="${pageContext.request.contextPath}/admin/questions">Manage questions</a>
    <a class="btn btn-primary" href="${pageContext.request.contextPath}/admin/exams">Manage exams</a>
  </div>
</div>

<div class="row g-3 mb-4">
  <div class="col-md-4"><div class="stat-card"><span>Question bank</span><strong>${questionCount}</strong><small>questions available</small></div></div>
  <div class="col-md-4"><div class="stat-card"><span>Exams</span><strong>${examCount}</strong><small>managed exams</small></div></div>
  <div class="col-md-4"><div class="stat-card"><span>Exam attempts</span><strong>${results.size()}</strong><small>submitted attempts</small></div></div>
</div>

<div class="card border-0 shadow-sm">
  <div class="card-body">
    <h2 class="h5 mb-3">Latest attempts</h2>
    <c:choose>
      <c:when test="${empty results}"><p class="text-secondary mb-0">Student results will appear here after an exam is submitted.</p></c:when>
      <c:otherwise>
        <div class="table-responsive">
          <table class="table align-middle mb-0">
            <thead><tr><th>Student</th><th>Exam</th><th>Submitted</th><th>Score</th><th></th></tr></thead>
            <tbody>
              <c:forEach var="r" items="${results}" begin="0" end="9">
                <tr>
                  <td><c:out value="${r.studentName}"/></td>
                  <td><c:out value="${r.examTitle}"/></td>
                  <td><c:out value="${r.submittedAt}"/></td>
                  <td>${r.score} / ${r.total}</td>
                  <td class="text-end"><a href="${pageContext.request.contextPath}/admin/result?id=${r.id}">Review</a></td>
                </tr>
              </c:forEach>
            </tbody>
          </table>
        </div>
      </c:otherwise>
    </c:choose>
  </div>
</div>

<%@ include file="../footer.jspf" %>
