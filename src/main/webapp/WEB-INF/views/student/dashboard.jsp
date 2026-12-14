<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Student dashboard"/>
<%@ include file="../header.jspf" %>

<div class="d-flex flex-wrap align-items-end justify-content-between gap-3 mb-4">
  <div>
    <p class="eyebrow">STUDENT DASHBOARD</p>
    <c:choose>
      <c:when test="${hasAttempted}">
        <h1 class="h2 mb-1">Your exam is complete</h1>
        <p class="text-secondary mb-0">Your attempt has been submitted. You can review your answers below.</p>
      </c:when>
      <c:otherwise>
        <h1 class="h2 mb-1">Ready for your exam?</h1>
        <p class="text-secondary mb-0">You have one attempt. It is timed, so start when you are ready.</p>
      </c:otherwise>
    </c:choose>
  </div>
  <c:choose>
    <c:when test="${hasAttempted}">
      <a class="btn btn-outline-primary btn-lg" href="${pageContext.request.contextPath}/student/result?id=${latestResult.id}">Review your exam</a>
    </c:when>
    <c:otherwise>
      <a class="btn btn-primary btn-lg" href="${pageContext.request.contextPath}/student/exam">Start exam</a>
    </c:otherwise>
  </c:choose>
</div>

<div class="card border-0 shadow-sm">
  <div class="card-body">
    <h2 class="h5 mb-3">Exam results</h2>
    <c:choose>
      <c:when test="${empty results}">
        <p class="text-secondary mb-0">Your submitted exam result will appear here.</p>
      </c:when>
      <c:otherwise>
        <div class="table-responsive">
          <table class="table align-middle mb-0">
            <thead><tr><th>Date</th><th>Score</th><th></th></tr></thead>
            <tbody>
              <c:forEach var="r" items="${results}" begin="0" end="4">
                <tr>
                  <td><c:out value="${r.submittedAt}"/></td>
                  <td><strong>${r.score} / ${r.total}</strong></td>
                  <td class="text-end"><a href="${pageContext.request.contextPath}/student/result?id=${r.id}">Review answers</a></td>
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
