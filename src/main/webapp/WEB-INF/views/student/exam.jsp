<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Take exam"/>
<%@ include file="../header.jspf" %>

<c:if test="${not empty error}">
  <div class="alert alert-info"><c:out value="${error}"/></div>
</c:if>

<c:choose>
  <c:when test="${not empty examError}">
    <section class="exam-empty card border-0 shadow-sm">
      <div class="card-body p-4 p-md-5">
        <p class="eyebrow">EXAM UNAVAILABLE</p>
        <h1 class="h2">This exam cannot be opened</h1>
        <p class="text-secondary"><c:out value="${examError}"/></p>
        <a class="btn btn-outline-primary" href="${pageContext.request.contextPath}/student/dashboard">Back to dashboard</a>
      </div>
    </section>
  </c:when>
  <c:when test="${empty sessionScope.activeExam}">
    <div class="exam-empty card border-0 shadow-sm">
      <div class="card-body p-4">
        <p class="eyebrow">ONLINE EXAM</p>
        <h1 class="h2">No exam is available</h1>
        <p class="text-secondary mb-0">The administrator has not added any questions yet. Please check back later.</p>
      </div>
    </div>
  </c:when>
  <c:otherwise>
    <div class="exam-heading mb-4">
      <div>
        <p class="eyebrow">ONLINE EXAM</p>
        <h1 class="h2 mb-2"><c:out value="${exam.title}"/></h1>
        <p class="text-secondary mb-0"><c:out value="${exam.description}"/> Answer each question and review your progress before submitting.</p>
      </div>
      <div class="exam-clock" id="examClock" data-deadline="${examDeadline}" role="timer" aria-live="off">
        <span>TIME REMAINING</span>
        <strong id="examTimer">30:00</strong>
      </div>
    </div>

    <div class="exam-progress mb-3" aria-live="polite">
      <span><strong id="answeredCount">0</strong> of <strong>${sessionScope.activeExam.size()}</strong> answered</span>
      <span id="progressMessage">Your progress is saved when you submit.</span>
    </div>

    <div class="exam-layout">
      <form id="examForm" class="exam-paper" method="post" action="${pageContext.request.contextPath}/student/exam">
        <input type="hidden" name="csrfToken" value="${csrfToken}">
        <input type="hidden" name="attemptToken" value="${attemptToken}">
        <c:forEach var="q" items="${sessionScope.activeExam}" varStatus="i">
          <section class="exam-question card border-0 shadow-sm mb-3" id="question-${i.count}" data-question="${i.count}">
            <div class="card-body p-4">
              <div class="d-flex justify-content-between align-items-center gap-3 mb-3">
                <p class="eyebrow mb-0">QUESTION ${i.count} <span aria-hidden="true">&middot;</span> ${q.marks} MARK<c:if test="${q.marks ne 1}">S</c:if></p>
                <span class="question-state" data-question-state="${i.count}">Unanswered</span>
              </div>
              <h2 class="h5 mb-3"><c:out value="${q.text}"/></h2>
              <label class="form-check option-row" for="q${q.id}A">
                <input class="form-check-input" type="radio" name="q${q.id}" id="q${q.id}A" value="A">
                <span class="form-check-label"><strong>A.</strong> <c:out value="${q.optionA}"/></span>
              </label>
              <label class="form-check option-row" for="q${q.id}B">
                <input class="form-check-input" type="radio" name="q${q.id}" id="q${q.id}B" value="B">
                <span class="form-check-label"><strong>B.</strong> <c:out value="${q.optionB}"/></span>
              </label>
              <label class="form-check option-row" for="q${q.id}C">
                <input class="form-check-input" type="radio" name="q${q.id}" id="q${q.id}C" value="C">
                <span class="form-check-label"><strong>C.</strong> <c:out value="${q.optionC}"/></span>
              </label>
              <label class="form-check option-row mb-0" for="q${q.id}D">
                <input class="form-check-input" type="radio" name="q${q.id}" id="q${q.id}D" value="D">
                <span class="form-check-label"><strong>D.</strong> <c:out value="${q.optionD}"/></span>
              </label>
            </div>
          </section>
        </c:forEach>
        <button class="btn btn-primary btn-lg w-100" type="button" data-bs-toggle="modal" data-bs-target="#submitExamModal">Review and submit exam</button>
      </form>

      <aside class="exam-sidebar card border-0 shadow-sm">
        <div class="card-body p-3">
          <h2 class="h6 mb-1">Question navigator</h2>
          <p class="small text-secondary mb-3">Select a number to jump to a question.</p>
          <nav class="question-grid" aria-label="Jump to question">
            <c:forEach var="q" items="${sessionScope.activeExam}" varStatus="i">
              <button class="question-jump" type="button" data-jump-to="question-${i.count}" aria-label="Go to question ${i.count}">${i.count}</button>
            </c:forEach>
          </nav>
          <div class="question-legend small text-secondary mt-3"><span class="legend-dot"></span> Answered</div>
        </div>
      </aside>
    </div>

    <div class="modal fade" id="submitExamModal" tabindex="-1" aria-labelledby="submitExamTitle" aria-describedby="submitExamDescription" aria-hidden="true">
      <div class="modal-dialog modal-dialog-centered">
        <div class="modal-content">
          <div class="modal-header">
            <h2 class="modal-title h5 mb-0" id="submitExamTitle">Submit your exam?</h2>
            <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
          </div>
          <div class="modal-body" id="submitExamDescription">
            <p class="mb-2">You have answered <strong id="modalAnsweredCount">0</strong> of <strong>${sessionScope.activeExam.size()}</strong> questions.</p>
            <p class="text-secondary mb-0">Submitting will save this attempt and calculate your score. You can retake the exam later; previous results remain in your history.</p>
          </div>
          <div class="modal-footer">
            <button type="button" class="btn btn-outline-light" data-bs-dismiss="modal">Continue exam</button>
            <button type="submit" class="btn btn-primary" id="confirmSubmit" form="examForm">Submit exam</button>
          </div>
        </div>
      </div>
    </div>

    <script>
      (function () {
        var form = document.getElementById('examForm');
        var clock = document.getElementById('examClock');
        var timer = document.getElementById('examTimer');
        var answerCount = document.getElementById('answeredCount');
        var modalAnswerCount = document.getElementById('modalAnsweredCount');
        var groups = Array.from(form.querySelectorAll('input[type="radio"]')).reduce(function (result, input) {
          if (!result[input.name]) result[input.name] = [];
          result[input.name].push(input);
          return result;
        }, {});
        function updateProgress() {
          var answered = 0;
          Object.keys(groups).forEach(function (name) {
            var inputs = groups[name];
            var number = inputs[0].closest('[data-question]').dataset.question;
            var selected = inputs.some(function (input) { return input.checked; });
            inputs.forEach(function (input) {
              input.closest('.option-row').classList.toggle('is-selected', input.checked);
            });
            var state = document.querySelector('[data-question-state="' + number + '"]');
            var jump = document.querySelector('[data-jump-to="question-' + number + '"]');
            if (selected) {
              answered++;
              state.textContent = 'Answered';
              state.classList.add('is-answered');
              jump.classList.add('is-answered');
            } else {
              state.textContent = 'Unanswered';
              state.classList.remove('is-answered');
              jump.classList.remove('is-answered');
            }
          });
          answerCount.textContent = answered;
          modalAnswerCount.textContent = answered;
        }
        form.addEventListener('change', updateProgress);
        document.querySelectorAll('[data-jump-to]').forEach(function (button) {
          button.addEventListener('click', function () {
            var target = document.getElementById(button.dataset.jumpTo);
            if (target) target.scrollIntoView({ behavior: 'smooth', block: 'start' });
          });
        });
        var deadline = Number(clock.dataset.deadline);
        var submitted = false;
        function updateTimer() {
          var remaining = Math.max(0, deadline - Date.now());
          var seconds = Math.ceil(remaining / 1000);
          var minutesPart = Math.floor(seconds / 60);
          var secondsPart = seconds % 60;
          timer.textContent = String(minutesPart).padStart(2, '0') + ':' + String(secondsPart).padStart(2, '0');
          if (seconds <= 300) clock.classList.add('is-warning');
          if (remaining <= 0 && !submitted) {
            submitted = true;
            timer.textContent = '00:00';
            form.requestSubmit();
          }
        }
        form.addEventListener('submit', function () {
          submitted = true;
          var button = document.getElementById('confirmSubmit');
          button.disabled = true;
          button.textContent = 'Submitting…';
        });
        updateProgress();
        updateTimer();
        window.setInterval(updateTimer, 1000);
      })();
    </script>
  </c:otherwise>
</c:choose>

<%@ include file="../footer.jspf" %>
