(() => {
  const LETTERS = ["A", "B", "C", "D", "E", "F", "G", "H"];

  const viewerStatusPill = document.getElementById("viewer-status-pill");

  const rankingSection = document.getElementById("ranking-section");
  const explanationCard = document.getElementById("explanation-card");
  const explanationEyebrow = document.getElementById("explanation-eyebrow");
  const explanationTitle = document.getElementById("explanation-title");
  const explanationCorrect = document.getElementById("explanation-correct");
  const explanationBody = document.getElementById("explanation-body");

  const rankingTitle = document.getElementById("ranking-title");
  const rankingSubtitle = document.getElementById("ranking-subtitle");
  const rankingStatusPill = document.getElementById("ranking-status-pill");
  const finalTrophyStage = document.getElementById("final-trophy-stage");
  const finalTrophyCaption = document.getElementById("final-trophy-caption");
  const rankingList = document.getElementById("ranking-list");
  const rankingEmpty = document.getElementById("ranking-empty");

  const questionSection = document.getElementById("question-section");
  const questionMeta = document.getElementById("question-meta");
  const questionTitleTag = document.getElementById("question-title-tag");
  const questionTimerWrap = document.getElementById("question-timer-wrap");
  const questionTimer = document.getElementById("question-timer");
  const questionProgress = document.getElementById("question-progress");
  const questionPrompt = document.getElementById("question-prompt");
  const optionsWaiting = document.getElementById("options-waiting");
  const optionsFooterBlock = document.getElementById("options-footer-block");
  const optionsContainer = document.getElementById("options-container");

  let currentQuestionId = null;
  let renderedOptionsQuestionId = null;
  let eventSource = null;
  let timerInterval = null;
  let timerAnchor = null;

  function init() {
    connectEvents();
  }

  function connectEvents() {
    if (eventSource) {
      eventSource.close();
    }
    fetchStateOnce();
    eventSource = new EventSource("/api/events");
    eventSource.addEventListener("state", (event) => {
      try {
        renderState(JSON.parse(event.data));
      } catch (err) {
        console.error("Failed to parse state event", err);
      }
    });
  }

  async function fetchStateOnce() {
    try {
      const res = await fetch("/api/state");
      if (res.ok) {
        renderState(await res.json());
      }
    } catch (_) {
      // ignore transient error
    }
  }

  function renderState(state) {
    if ((state.isRunning || state.showingQuestion) && state.activeQuestion) {
      viewerStatusPill.textContent = `Question ${state.activeQuestion.index + 1} of ${state.activeQuestion.totalQuestions}`;
      viewerStatusPill.className = state.isRunning ? "pill running" : "pill preview";
      renderActiveQuestion(state.activeQuestion, state.isRunning);
    } else {
      currentQuestionId = null;
      renderedOptionsQuestionId = null;
      stopCountdown();
      if (state.allQuestionsCompleted) {
        viewerStatusPill.textContent = "Final Results";
        viewerStatusPill.className = "pill complete";
      } else {
        viewerStatusPill.textContent = `${state.completedCount}/${state.totalQuestions} Questions`;
        viewerStatusPill.className = "pill";
      }
      renderRankingAndExplanation(state);
    }
  }

  function renderRankingAndExplanation(state) {
    questionSection.classList.add("hidden");
    rankingSection.classList.remove("hidden");

    // When all questions are completed and the host has moved past the last explanation,
    // display the dedicated Final Ranking screen across the viewport.
    const showFinalOnly = state.allQuestionsCompleted && !state.showingExplanation;
    rankingSection.classList.toggle("final-only", showFinalOnly);
    explanationCard.classList.toggle("hidden", showFinalOnly);

    if (!showFinalOnly) {
      const exp = state.lastQuestionExplanation;
      if (exp) {
        explanationEyebrow.textContent = `Last Question • Q${exp.questionIndex + 1}`;
        explanationTitle.textContent = exp.title;

        if (exp.correctAnswers && exp.correctAnswers.length > 0) {
          explanationCorrect.textContent = `Correct answer: ${exp.correctAnswers.join(", ")}`;
          explanationCorrect.classList.remove("hidden");
        } else {
          explanationCorrect.classList.add("hidden");
        }

        if (exp.explanationHtml) {
          explanationBody.innerHTML = exp.explanationHtml;
        } else {
          explanationBody.innerHTML = '<p class="explanation-empty">No additional explanation provided for this question.</p>';
        }
      } else {
        explanationEyebrow.textContent = "Quiz Briefing";
        explanationTitle.textContent = "Get Ready!";
        explanationCorrect.classList.add("hidden");
        explanationBody.innerHTML =
          '<p class="explanation-empty">After each question finishes, its correct answer and explanation will appear here.</p>';
      }
    }

    rankingTitle.textContent = state.rankingTitle;
    if (state.allQuestionsCompleted) {
      rankingSubtitle.textContent = "All questions have been completed!";
      rankingStatusPill.textContent = "Finished";
      rankingStatusPill.className = "pill complete";
      finalTrophyStage.classList.remove("hidden");
      const winners = (state.ranking || []).filter((e) => e.rank === 1);
      if (winners.length === 1) {
        finalTrophyCaption.textContent = `Champion: ${winners[0].nickname}!`;
      } else if (winners.length > 1) {
        finalTrophyCaption.textContent = `Champions: ${winners.map((w) => w.nickname).join(" & ")}!`;
      } else {
        finalTrophyCaption.textContent = "Thanks for playing!";
      }
    } else if (state.completedCount === 0) {
      rankingSubtitle.textContent = "Waiting for the host to start the first question...";
      rankingStatusPill.textContent = "Waiting";
      rankingStatusPill.className = "pill";
      finalTrophyStage.classList.add("hidden");
    } else {
      rankingSubtitle.textContent = "Waiting for the next question...";
      rankingStatusPill.textContent = "Standby";
      rankingStatusPill.className = "pill";
      finalTrophyStage.classList.add("hidden");
    }

    rankingList.innerHTML = "";
    if (!state.ranking || state.ranking.length === 0) {
      rankingEmpty.classList.remove("hidden");
      return;
    }
    rankingEmpty.classList.add("hidden");

    for (const entry of state.ranking) {
      const li = document.createElement("li");
      li.className = "ranking-item";

      const rankBadge = document.createElement("span");
      const rankClass = entry.rank <= 3 ? ` rank-${entry.rank}` : "";
      rankBadge.className = `rank-badge${rankClass}`;
      rankBadge.textContent = `#${entry.rank}`;

      const nameWrap = document.createElement("div");
      nameWrap.className = "ranking-name";
      const nameText = document.createElement("span");
      nameText.textContent = entry.nickname;
      nameWrap.appendChild(nameText);

      const scoreWrap = document.createElement("div");
      scoreWrap.className = "ranking-scores";
      const total = document.createElement("span");
      total.className = "ranking-total";
      total.textContent = `${entry.totalScore} pts`;
      scoreWrap.appendChild(total);

      if (entry.lastQuestionScore !== null && entry.lastQuestionScore !== undefined) {
        const delta = document.createElement("span");
        delta.className = "ranking-delta" + (entry.lastQuestionScore > 0 ? " positive" : "");
        delta.textContent = entry.lastQuestionScore > 0
          ? `+${entry.lastQuestionScore} last`
          : "+0 last";
        scoreWrap.appendChild(delta);
      }

      li.appendChild(rankBadge);
      li.appendChild(nameWrap);
      li.appendChild(scoreWrap);
      rankingList.appendChild(li);
    }
  }

  function gridLayoutForCount(count) {
    if (count <= 2) return "2x1";
    if (count === 3) return "3x1";
    if (count === 4) return "2x2";
    return "3x2";
  }

  function renderActiveQuestion(q, isRunning) {
    rankingSection.classList.add("hidden");
    questionSection.classList.remove("hidden");

    questionMeta.textContent = `Question ${q.index + 1} of ${q.totalQuestions}`;
    questionMeta.className = isRunning ? "pill running" : "pill preview";
    questionTitleTag.textContent = q.title;

    if (currentQuestionId !== q.id) {
      currentQuestionId = q.id;
      questionPrompt.innerHTML = q.promptHtml || "";
      questionPrompt.scrollTop = 0;
    }

    if (!isRunning) {
      renderedOptionsQuestionId = null;
      stopCountdown();
      questionTimerWrap.classList.add("hidden");
      optionsFooterBlock.classList.add("hidden");
      optionsWaiting.classList.remove("hidden");
      optionsContainer.innerHTML = "";
      return;
    }

    questionTimerWrap.classList.remove("hidden");
    optionsWaiting.classList.add("hidden");
    optionsFooterBlock.classList.remove("hidden");

    if (renderedOptionsQuestionId !== q.id) {
      renderedOptionsQuestionId = q.id;
      optionsContainer.dataset.grid = gridLayoutForCount(q.options.length);
      optionsContainer.innerHTML = "";

      if (q.type === "multiple_choice") {
        q.options.forEach((opt) => {
          const item = document.createElement("div");
          item.className = "option-btn option-readonly";

          if (opt.imageUrl) {
            const img = document.createElement("img");
            img.className = "option-thumb";
            img.src = opt.imageUrl;
            img.alt = opt.text;
            item.appendChild(img);
          }

          const content = document.createElement("div");
          content.className = "option-content";

          const letter = document.createElement("span");
          letter.className = "option-letter";
          letter.textContent = LETTERS[opt.index] || String(opt.index + 1);

          const label = document.createElement("span");
          label.className = "option-label";
          label.textContent = opt.text;

          content.appendChild(letter);
          content.appendChild(label);
          item.appendChild(content);

          optionsContainer.appendChild(item);
        });
      }
    }

    startCountdown(q.remainingMs, q.durationSeconds * 1000);
  }

  function startCountdown(remainingMs, durationMs) {
    timerAnchor = {
      receivedAt: performance.now(),
      remainingMs,
      durationMs: Math.max(1, durationMs),
    };
    updateCountdownUI();
    if (!timerInterval) {
      timerInterval = setInterval(updateCountdownUI, 100);
    }
  }

  function stopCountdown() {
    if (timerInterval) {
      clearInterval(timerInterval);
      timerInterval = null;
    }
    timerAnchor = null;
  }

  function updateCountdownUI() {
    if (!timerAnchor) return;
    const elapsed = performance.now() - timerAnchor.receivedAt;
    const leftMs = Math.max(0, timerAnchor.remainingMs - elapsed);
    const leftSec = Math.ceil(leftMs / 1000);
    const pct = Math.max(0, Math.min(100, (leftMs / timerAnchor.durationMs) * 100));

    questionTimer.textContent = `${leftSec}s`;
    questionTimer.className = "timer-value" + (leftSec <= 5 ? " low" : "");
    questionProgress.style.width = `${pct.toFixed(1)}%`;
  }

  init();
})();
