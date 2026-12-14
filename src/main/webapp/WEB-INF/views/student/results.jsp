<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="My results"/>
<%@ include file="../header.jspf" %>

<p class="eyebrow">STUDENT PORTAL</p>
<h1 class="h2 mb-4">My exam attempts</h1>
<div class="card border-0 shadow-sm"><div class="card-body">
  <c:choose>
    <c:when test="${empty results}"><p class="text-secondary mb-0">Your submitted exam attempts will appear here.</p></c:when>
    <c:otherwise>
      <div class="table-responsive">
        <table class="table align-middle mb-0">
          <thead><tr><th>Exam</th><th>Submitted</th><th>Score</th><th>Percentage</th><th></th></tr></thead>
          <tbody>
            <c:forEach var="r" items="${results}">
              <c:choose><c:when test="${r.deletedByAdmin}"><tr><td colspan="5"><em>Deleted by admin</em></td></tr></c:when><c:otherwise><tr>
                <td><c:choose><c:when test="${empty r.examId}"><em>Deleted by admin</em></c:when><c:otherwise><strong><c:out value="${r.examTitle}"/></strong></c:otherwise></c:choose></td>
                <td><c:out value="${r.submittedAt}"/></td>
                <td>${r.score} / ${r.total}</td>
                <td><c:choose><c:when test="${r.total gt 0}"><fmt:formatNumber value="${r.score * 100.0 / r.total}" maxFractionDigits="1"/>%</c:when><c:otherwise>—</c:otherwise></c:choose></td>
                <td><a href="${pageContext.request.contextPath}/student/result?id=${r.id}">Review answers</a></td>
              </tr></c:otherwise></c:choose>
            </c:forEach>
          </tbody>
        </table>
      </div>
    </c:otherwise>
  </c:choose>
</div></div>

<%@ include file="../footer.jspf" %>
