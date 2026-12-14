<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Exam results"/>
<%@ include file="../header.jspf" %>

<p class="eyebrow">ADMIN CONSOLE</p>
<h1 class="h2 mb-4">Student exam results</h1>
<c:if test="${not empty adminMessage}"><div class="alert alert-info"><c:out value="${adminMessage}"/></div></c:if>
<div class="card border-0 shadow-sm"><div class="card-body">
  <c:choose>
    <c:when test="${empty results}"><p class="text-secondary mb-0">No exam attempts yet.</p></c:when>
    <c:otherwise>
      <div class="table-responsive">
        <table class="table align-middle mb-0">
          <thead><tr><th>Student</th><th>Exam</th><th>Submitted</th><th>Score</th><th>Percent</th><th>Actions</th></tr></thead>
          <tbody>
            <c:forEach var="r" items="${results}">
              <tr>
                <td><c:out value="${r.studentName}"/></td>
                <td><c:choose><c:when test="${r.deletedByAdmin}"><em>Deleted by admin</em></c:when><c:otherwise><c:out value="${r.examTitle}"/></c:otherwise></c:choose></td>
                <td><c:out value="${r.submittedAt}"/></td>
                <td>${r.score} / ${r.total}</td>
                <td><c:choose><c:when test="${r.total gt 0}"><fmt:formatNumber value="${r.score * 100.0 / r.total}" maxFractionDigits="1"/>%</c:when><c:otherwise>—</c:otherwise></c:choose></td>
                <td class="text-nowrap"><c:if test="${not r.deletedByAdmin}"><a class="me-2" href="${pageContext.request.contextPath}/admin/result?id=${r.id}">Review</a><form class="d-inline" method="post" action="${pageContext.request.contextPath}/admin/result/delete" data-site-confirm="Delete this attempt? The student will see Deleted by admin in its place." data-confirm-title="Delete attempt" data-confirm-yes="Delete attempt"><input type="hidden" name="csrfToken" value="${csrfToken}"><input type="hidden" name="id" value="${r.id}"><input type="hidden" name="returnTo" value="results"><button class="btn btn-sm btn-outline-danger" type="submit">Delete</button></form></c:if><c:if test="${r.deletedByAdmin}"><em>Deleted by admin</em></c:if></td>
              </tr>
            </c:forEach>
          </tbody>
        </table>
      </div>
    </c:otherwise>
  </c:choose>
</div></div>

<%@ include file="../footer.jspf" %>
