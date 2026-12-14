<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Student dashboard"/>
<%@ include file="../header.jspf" %>

<p class="eyebrow">STUDENT DASHBOARD</p>
<h1 class="h2 mb-2">Available exams</h1>
<p class="text-secondary mb-4">Choose an exam when you are ready. You can retake an exam after submitting; every attempt is saved separately.</p>

<div class="row g-3 mb-5">
  <c:choose>
    <c:when test="${empty exams}">
      <div class="col-12"><div class="card border-0 shadow-sm"><div class="card-body p-4"><p class="text-secondary mb-0">There are no open exams right now. Please check back later.</p></div></div></div>
    </c:when>
    <c:otherwise>
      <c:forEach var="exam" items="${exams}">
        <div class="col-md-6 col-xl-4">
          <article class="exam-catalog-card card border-0 shadow-sm h-100">
            <div class="card-body p-4 d-flex flex-column">
              <p class="eyebrow">OPEN EXAM</p>
              <h2 class="h4 mb-2"><c:out value="${exam.title}"/></h2>
              <p class="text-secondary flex-grow-1"><c:out value="${exam.description}"/></p>
              <div class="exam-catalog-meta small mb-3">
                <span><c:out value="${exam.durationMinutes}"/> minutes</span>
                <span><c:out value="${exam.questionCount}"/> questions</span>
                <span><c:out value="${exam.attemptCount}"/> previous attempts</span>
              </div>
              <a class="btn btn-primary" href="${pageContext.request.contextPath}/student/exam?examId=${exam.id}">
                <c:choose><c:when test="${exam.attemptCount gt 0}">Retake exam</c:when><c:otherwise>Start exam</c:otherwise></c:choose>
              </a>
            </div>
          </article>
        </div>
      </c:forEach>
    </c:otherwise>
  </c:choose>
</div>

<section class="card border-0 shadow-sm">
  <div class="card-body">
    <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
      <h2 class="h5 mb-0">Recent attempts</h2>
      <a href="${pageContext.request.contextPath}/student/results">View all results</a>
    </div>
    <c:choose>
      <c:when test="${empty results}"><p class="text-secondary mb-0">Submitted attempts will appear here.</p></c:when>
      <c:otherwise>
        <div class="table-responsive">
          <table class="table align-middle mb-0">
            <thead><tr><th>Exam</th><th>Submitted</th><th>Score</th><th></th></tr></thead>
            <tbody>
              <c:forEach var="r" items="${results}" begin="0" end="4">
                <c:choose><c:when test="${r.deletedByAdmin}"><tr><td colspan="4"><em>Deleted by admin</em></td></tr></c:when><c:otherwise><tr>
                  <td><c:choose><c:when test="${empty r.examId}"><em>Deleted by admin</em></c:when><c:otherwise><c:out value="${r.examTitle}"/></c:otherwise></c:choose></td>
                  <td><c:out value="${r.submittedAt}"/></td>
                  <td><strong>${r.score} / ${r.total}</strong></td>
                  <td class="text-end"><a href="${pageContext.request.contextPath}/student/result?id=${r.id}">Review answers</a></td>
                </tr></c:otherwise></c:choose>
              </c:forEach>
            </tbody>
          </table>
        </div>
      </c:otherwise>
    </c:choose>
  </div>
</section>

<%@ include file="../footer.jspf" %>
