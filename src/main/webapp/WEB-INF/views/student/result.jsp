<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Exam review"/>
<%@ include file="../header.jspf" %>

<c:choose>
  <c:when test="${result.deletedByAdmin}">
    <p class="eyebrow">EXAM REVIEW</p>
    <h1 class="h2">Attempt record</h1>
    <p class="text-secondary mb-4"><em>Deleted by admin</em></p>
  </c:when>
  <c:otherwise>
    <p class="eyebrow">EXAM REVIEW</p>
    <h1 class="h2"><c:choose><c:when test="${empty result.examId}"><em>Deleted by admin</em></c:when><c:otherwise><c:out value="${result.examTitle}"/></c:otherwise></c:choose></h1>
    <p class="text-secondary mb-4">Score: <strong>${result.score} / ${result.total}</strong> · <c:out value="${result.submittedAt}"/></p>
    <c:forEach var="a" items="${answers}" varStatus="i">
      <section class="card border-0 shadow-sm mb-3"><div class="card-body p-4">
        <div class="d-flex justify-content-between gap-3"><h2 class="h5"><span class="text-secondary">${i.count}.</span> <c:out value="${a.text}"/></h2><span class="badge ${a.isCorrect?'text-bg-success':'text-bg-danger'} align-self-start">${a.isCorrect?'Correct':'Incorrect'}</span></div>
        <p class="mb-1">Your answer: <strong><c:choose><c:when test="${empty a.selected}">Not answered</c:when><c:otherwise>${a.selected} — <c:out value="${a[a.selected]}"/></c:otherwise></c:choose></strong></p>
        <p class="mb-0">Correct answer: <strong>${a.correct} — <c:out value="${a[a.correct]}"/></strong></p>
      </div></section>
    </c:forEach>
  </c:otherwise>
</c:choose>

<a class="btn btn-outline-primary" href="${pageContext.request.contextPath}/student/dashboard">Back to dashboard</a>
<%@ include file="../footer.jspf" %>
