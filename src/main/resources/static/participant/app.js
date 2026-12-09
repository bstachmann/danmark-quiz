(() => {
  const LETTERS = ["A", "B", "C", "D", "E", "F", "G", "H"];

  const joinSection = document.getElementById("join-section");
  const joinForm = document.getElementById("join-form");
  const nicknameInput = document.getElementById("nickname-input");
  const joinError = document.getElementById("join-error");
  const nicknamePill = document.getElementById("nickname-pill");

  const rankingSection = document.getElementById("ranking-section");
  const rankingTitle = document.getElementById("ranking-title");
  const rankingSubtitle = document.getElementById("ranking-subtitle");
  const rankingStatusPill = document.getElementById("ranking-status-pill");
  const rankingList = document.getElementById("ranking-list");
  const rankingEmpty = document.getElementById("ranking-empty");

  const questionSection = document.getElementById("question-section");
  const questionMeta = document.getElementById("question-meta");
  const questionTitleTag = document.getElementById("question-title-tag");
  const questionTimer = document.getElementById("question-timer");
  const questionProgress = document.getElementById("question-progress");
  const questionPrompt = document.getElementById("question-prompt");
  const optionsContainer = document.getElementById("options-container");
  const answerError = document.getElementById("answer-error");

  let currentNickname = null;
  let currentState = null;
  let eventSource = null;
  let timerInterval = null;
  let timerAnchor = null;

  async function init() {
    try {
      const res = await fetch("/api/me");
      const data = await res.json();
      if (data.nickname) {
        onAuthenticated(data.nickname);
      } else {
        showJoinScreen();
      }
    } catch (err) {
      showJoinScreen();
    }
  }

  function showJoinScreen() {
    joinSection.classList.remove("hidden");
    rankingSection.classList.add("hidden");
    questionSection.classList.add("hidden");
    nicknamePill.classList.add("hidden");
    nicknameInput.focus();
  }

  function onAuthenticated(nickname) {
    currentNickname = nickname;
    nicknamePill.textContent = nickname;
    nicknamePill.classList.remove("hidden");
    joinSection.classList.add("hidden");
    connectEvents();
  }

  joinForm.addEventListener("submit", async (e) => {
    e.preventDefault();
    joinError.textContent = "";
    const nickname = nicknameInput.value.trim();
    if (!nickname) {
      joinError.textContent = "Please enter a nickname.";
      return;
    }

    try {
      const res = await fetch("/api/join", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ nickname }),
      });
      const data = await res.json();
      if (!res.ok) {
        joinError.textContent = data.error || "Could not join quiz.";
        return;
      }
      onAuthenticated(data.nickname);
    } catch (err) {
      joinError.textContent = "Network error. Please try again.";
    }
  });

  function connectEvents() {
    if (eventSource) {
      eventSource.close();
    }
    fetchStateOnce();
    eventSource = new EventSource("/api/events");
    eventSource.addEventListener("state", (event) => {
      try {
        const state = JSON.parse(event.data);
        renderState(state);
      } catch (err) {
        console.error("Failed to parse state event", err);
      }
    });
    eventSource.onerror = () => {
      // Browser EventSource auto-reconnects; fallback refresh keeps state synced
    };
  }

  async function fetchStateOnce() {
    try {
      const res = await fetch("/api/state");
      if (res.ok) {
        const state = await res.json();
        renderState(state);
      }
    } catch (_) {
      // ignore transient error
    }
  }

  function renderState(state) {
    currentState = state;
    if (state.nickname && state.nickname !== currentNickname) {
      currentNickname = state.nickname;
      nicknamePill.textContent = currentNickname;
      nicknamePill.classList.remove("hidden");
    }

    if (state.isRunning && state.activeQuestion) {
      renderActiveQuestion(state.activeQuestion);
    } else {
      stopCountdown();
      renderRanking(state);
    }
  }

  function renderRanking(state) {
    questionSection.classList.add("hidden");
    rankingSection.classList.remove("hidden");

    rankingTitle.textContent = state.rankingTitle;
    if (state.allQuestionsCompleted) {
      rankingSubtitle.textContent = "All questions have been completed!";
      rankingStatusPill.textContent = "Finished";
      rankingStatusPill.className = "pill complete";
    } else if (state.completedCount === 0) {
      rankingSubtitle.textContent = "Waiting for the host to start the first question...";
      rankingStatusPill.textContent = "Waiting";
      rankingStatusPill.className = "pill";
    } else {
      rankingSubtitle.textContent = state.lastCompletedQuestionTitle
        ? `Last scored: ${state.lastCompletedQuestionTitle} — waiting for the next question...`
        : "Waiting for the next question...";
      rankingStatusPill.textContent = "Standby";
      rankingStatusPill.className = "pill";
    }

    rankingList.innerHTML = "";
    if (!state.ranking || state.ranking.length === 0) {
      rankingEmpty.classList.remove("hidden");
      return;
    }
    rankingEmpty.classList.add("hidden");

    for (const entry of state.ranking) {
      const li = document.createElement("li");
      li.className = "ranking-item" + (entry.nickname === currentNickname ? " is-me" : "");

      const rankBadge = document.createElement("span");
      const rankClass = entry.rank <= 3 ? ` rank-${entry.rank}` : "";
      rankBadge.className = `rank-badge${rankClass}`;
      rankBadge.textContent = `#${entry.rank}`;

      const nameWrap = document.createElement("div");
      nameWrap.className = "ranking-name";
      const nameText = document.createElement("span");
      nameText.textContent = entry.nickname;
      nameWrap.appendChild(nameText);

      if (entry.nickname === currentNickname) {
        const youTag = document.createElement("span");
        youTag.className = "you-tag";
        youTag.textContent = "You";
        nameWrap.appendChild(youTag);
      }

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
          : `+0 last`;
        scoreWrap.appendChild(delta);
      }

      li.appendChild(rankBadge);
      li.appendChild(nameWrap);
      li.appendChild(scoreWrap);
      rankingList.appendChild(li);
    }
  }

  function renderActiveQuestion(q) {
    rankingSection.classList.add("hidden");
    questionSection.classList.remove("hidden");
    answerError.textContent = "";

    questionMeta.textContent = `Question ${q.index + 1} of ${q.totalQuestions}`;
    questionTitleTag.textContent = q.title;
    questionPrompt.textContent = q.prompt;

    startCountdown(q.remainingMs, q.durationSeconds * 1000);

    optionsContainer.innerHTML = "";
    if (q.type === "multiple_choice") {
      q.options.forEach((optText, idx) => {
        const btn = document.createElement("button");
        btn.type = "button";
        const isSelected = q.selectedOptionIndex === idx;
        btn.className = "option-btn" + (isSelected ? " selected" : "");

        const letter = document.createElement("span");
        letter.className = "option-letter";
        letter.textContent = LETTERS[idx] || String(idx + 1);

        const label = document.createElement("span");
        label.textContent = optText;

        btn.appendChild(letter);
        btn.appendChild(label);

        if (isSelected) {
          const check = document.createElement("span");
          check.className = "option-check";
          check.textContent = "Selected";
          btn.appendChild(check);
        }

        btn.addEventListener("click", () => submitMultipleChoice(idx));
        optionsContainer.appendChild(btn);
      });
    }
  }

  async function submitMultipleChoice(optionIndex) {
    answerError.textContent = "";
    try {
      const res = await fetch("/api/answer", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          type: "multiple_choice",
          optionIndex,
        }),
      });
      const data = await res.json();
      if (!res.ok) {
        answerError.textContent = data.error || "Could not record answer.";
        return;
      }
      renderState(data);
    } catch (err) {
      answerError.textContent = "Network error while saving answer.";
    }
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
