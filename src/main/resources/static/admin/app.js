(() => {
  const LETTERS = ["A", "B", "C", "D", "E", "F", "G", "H"];

  const progressPill = document.getElementById("admin-progress-pill");
  const statusPill = document.getElementById("admin-status-pill");
  const answeredPill = document.getElementById("answered-pill");
  const participantCountPill = document.getElementById("participant-count-pill");

  const questionSelect = document.getElementById("question-select");
  const durationSlider = document.getElementById("duration-slider");
  const durationValue = document.getElementById("duration-value");
  const startCancelBtn = document.getElementById("start-cancel-btn");
  const adminError = document.getElementById("admin-error");

  const resetBtn = document.getElementById("reset-btn");
  const resetModal = document.getElementById("reset-modal");
  const resetCancelBtn = document.getElementById("reset-cancel-btn");
  const resetConfirmBtn = document.getElementById("reset-confirm-btn");

  const timerWrap = document.getElementById("admin-timer-wrap");
  const adminRunningLabel = document.getElementById("admin-running-label");
  const adminTimer = document.getElementById("admin-timer");
  const adminProgressBar = document.getElementById("admin-progress-bar");

  const previewEyebrow = document.getElementById("preview-eyebrow");
  const previewCorrect = document.getElementById("preview-correct");
  const previewPrompt = document.getElementById("preview-prompt");
  const previewOptions = document.getElementById("preview-options");

  const tableEmpty = document.getElementById("table-empty");
  const tableScroll = document.getElementById("table-scroll");
  const scoreThead = document.getElementById("score-thead");
  const scoreTbody = document.getElementById("score-tbody");

  let currentState = null;
  let lastPreviewKey = null;
  let isDraggingSlider = false;
  let eventSource = null;
  let timerInterval = null;
  let timerAnchor = null;

  function init() {
    fetchStateOnce();
    connectEvents();
  }

  function connectEvents() {
    if (eventSource) eventSource.close();
    eventSource = new EventSource("/api/admin/events");
    eventSource.addEventListener("state", (event) => {
      try {
        renderState(JSON.parse(event.data));
      } catch (err) {
        console.error("Failed to parse admin state event", err);
      }
    });
  }

  async function fetchStateOnce() {
    try {
      const res = await fetch("/api/admin/state");
      if (res.ok) {
        renderState(await res.json());
      }
    } catch (_) {
      // ignore transient error
    }
  }

  questionSelect.addEventListener("change", async () => {
    if (!currentState || currentState.isRunning) return;
    adminError.textContent = "";
    try {
      const res = await fetch("/api/admin/select", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ questionId: questionSelect.value }),
      });
      const data = await res.json();
      if (!res.ok) {
        adminError.textContent = data.error || "Could not switch question.";
        return;
      }
      renderState(data);
    } catch (_) {
      adminError.textContent = "Network error while switching question.";
    }
  });

  durationSlider.addEventListener("input", () => {
    isDraggingSlider = true;
    durationValue.textContent = `${durationSlider.value}s`;
  });

  durationSlider.addEventListener("change", async () => {
    isDraggingSlider = false;
    if (!currentState || currentState.isRunning) return;
    adminError.textContent = "";
    const seconds = parseInt(durationSlider.value, 10);
    try {
      const res = await fetch("/api/admin/duration", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ durationSeconds: seconds }),
      });
      const data = await res.json();
      if (!res.ok) {
        adminError.textContent = data.error || "Could not update duration.";
        return;
      }
      renderState(data);
    } catch (_) {
      adminError.textContent = "Network error while updating duration.";
    }
  });

  startCancelBtn.addEventListener("click", async () => {
    if (!currentState) return;
    adminError.textContent = "";
    let endpoint = "/api/admin/show";
    if (currentState.isRunning) {
      endpoint = "/api/admin/cancel";
    } else if (currentState.showingQuestion) {
      endpoint = "/api/admin/start";
    } else if (currentState.showingExplanation && !currentState.hasNextQuestion) {
      endpoint = "/api/admin/next";
    }
    try {
      const res = await fetch(endpoint, { method: "POST" });
      const data = await res.json();
      if (!res.ok) {
        adminError.textContent = data.error || "Action failed.";
        return;
      }
      renderState(data);
    } catch (_) {
      adminError.textContent = "Network error while performing action.";
    }
  });

  // Reset confirmation modal
  function openResetModal() {
    resetModal.classList.remove("hidden");
    resetCancelBtn.focus();
  }

  function closeResetModal() {
    resetModal.classList.add("hidden");
  }

  resetBtn.addEventListener("click", openResetModal);
  resetCancelBtn.addEventListener("click", closeResetModal);
  resetModal.addEventListener("click", (e) => {
    if (e.target === resetModal) closeResetModal();
  });
  document.addEventListener("keydown", (e) => {
    if (e.key === "Escape" && !resetModal.classList.contains("hidden")) {
      closeResetModal();
    }
  });

  resetConfirmBtn.addEventListener("click", async () => {
    adminError.textContent = "";
    try {
      const res = await fetch("/api/admin/reset", { method: "POST" });
      const data = await res.json();
      if (!res.ok) {
        adminError.textContent = data.error || "Could not reset quiz.";
        closeResetModal();
        return;
      }
      closeResetModal();
      renderState(data);
    } catch (_) {
      adminError.textContent = "Network error while resetting quiz.";
      closeResetModal();
    }
  });

  function renderState(state) {
    currentState = state;

    // Header status pills
    progressPill.textContent = state.allQuestionsCompleted
      ? `Final Results (${state.completedCount}/${state.totalQuestions})`
      : `${state.completedCount}/${state.totalQuestions} Questions`;
    progressPill.className = "pill" + (state.allQuestionsCompleted ? " complete" : "");

    if (state.isRunning) {
      statusPill.textContent = "Running";
      statusPill.className = "pill running";
    } else if (state.showingQuestion) {
      statusPill.textContent = "Question Shown";
      statusPill.className = "pill preview";
    } else if (state.allQuestionsCompleted) {
      statusPill.textContent = "Completed";
      statusPill.className = "pill complete";
    } else {
      statusPill.textContent = "Idle";
      statusPill.className = "pill";
    }

    participantCountPill.textContent =
      state.participantCount === 1 ? "1 Participant" : `${state.participantCount} Participants`;

    // Upper half: dropdown + duration slider + Start/Cancel button
    questionSelect.innerHTML = "";
    for (const q of state.questions) {
      const opt = document.createElement("option");
      opt.value = q.id;
      const doneMark = q.hasBeenRun ? " ✓" : "";
      opt.textContent = `${q.index + 1}. ${q.title}${doneMark}`;
      if (q.id === state.selectedQuestionId) {
        opt.selected = true;
      }
      questionSelect.appendChild(opt);
    }
    questionSelect.disabled = state.isRunning;

    if (!isDraggingSlider) {
      durationSlider.value = String(state.questionDurationSeconds);
      durationValue.textContent = `${state.questionDurationSeconds}s`;
    }
    durationSlider.disabled = state.isRunning;

    if (state.isRunning) {
      startCancelBtn.textContent = "Cancel Question";
      startCancelBtn.className = "btn btn-danger";
      const allAnswered = state.participantCount > 0 && state.answeredCount >= state.participantCount;
      const ratioText = `${state.answeredCount}/${state.participantCount} answered`;
      answeredPill.textContent = ratioText;
      answeredPill.className = "pill " + (allAnswered ? "complete" : "running");
      answeredPill.classList.remove("hidden");
      adminRunningLabel.textContent = `Question running — ${ratioText}`;
      timerWrap.classList.remove("hidden");
      startCountdown(state.remainingMs, state.durationMs);
    } else if (state.showingQuestion) {
      startCancelBtn.textContent = "Start Question";
      startCancelBtn.className = "btn btn-primary";
      answeredPill.classList.add("hidden");
      timerWrap.classList.add("hidden");
      stopCountdown();
    } else if (state.showingExplanation && !state.hasNextQuestion) {
      startCancelBtn.textContent = state.allQuestionsCompleted ? "Show Final Results" : "Done";
      startCancelBtn.className = "btn btn-primary";
      answeredPill.classList.add("hidden");
      timerWrap.classList.add("hidden");
      stopCountdown();
    } else {
      startCancelBtn.textContent = "Show Question";
      startCancelBtn.className = "btn btn-primary";
      answeredPill.classList.add("hidden");
      timerWrap.classList.add("hidden");
      stopCountdown();
    }

    // Current question preview: show explanation after completion until Show Question is clicked
    const selectedQ = state.questions.find((q) => q.id === state.selectedQuestionId);
    const previewKey = selectedQ
      ? `${selectedQ.id}:${state.showingExplanation}:${state.showingQuestion}`
      : null;
    if (selectedQ && lastPreviewKey !== previewKey) {
      lastPreviewKey = previewKey;
      if (state.showingExplanation) {
        previewEyebrow.textContent = `Explanation • Q${selectedQ.index + 1}: ${selectedQ.title}`;
        previewEyebrow.classList.remove("hidden");

        const correctTexts = selectedQ.options.filter((o) => o.isCorrect).map((o) => o.text);
        if (correctTexts.length > 0) {
          previewCorrect.textContent = `Correct answer: ${correctTexts.join(", ")}`;
          previewCorrect.classList.remove("hidden");
        } else {
          previewCorrect.classList.add("hidden");
        }

        previewPrompt.innerHTML = selectedQ.explanationHtml || "<p>No explanation provided for this question.</p>";
        previewOptions.innerHTML = "";
        previewOptions.classList.add("hidden");
      } else {
        if (state.showingQuestion) {
          previewEyebrow.textContent = `Prompt Visible to Players (Options Hidden) • Q${selectedQ.index + 1}: ${selectedQ.title}`;
          previewEyebrow.classList.remove("hidden");
        } else {
          previewEyebrow.classList.add("hidden");
        }
        previewCorrect.classList.add("hidden");
        previewPrompt.innerHTML = selectedQ.promptHtml || "";
        previewOptions.classList.remove("hidden");
        previewOptions.innerHTML = "";
        for (const opt of selectedQ.options) {
          const chip = document.createElement("div");
          chip.className = "admin-option-chip" + (opt.isCorrect ? " correct" : "");
          if (opt.imageUrl) {
            const img = document.createElement("img");
            img.className = "admin-option-thumb";
            img.src = opt.imageUrl;
            img.alt = opt.text;
            chip.appendChild(img);
          }
          const label = document.createElement("span");
          const letter = LETTERS[opt.index] || String(opt.index + 1);
          label.textContent = `${letter}. ${opt.text}` + (opt.isCorrect ? " ✓" : "");
          chip.appendChild(label);
          previewOptions.appendChild(chip);
        }
      }
    }

    // Lower half: Score table (questions x participants) with Sum row at top
    renderScoreTable(state);
  }

  function renderScoreTable(state) {
    if (!state.participants || state.participants.length === 0) {
      tableEmpty.classList.remove("hidden");
      tableScroll.classList.add("hidden");
      return;
    }

    tableEmpty.classList.add("hidden");
    tableScroll.classList.remove("hidden");

    scoreThead.innerHTML = "";
    const headRow = document.createElement("tr");
    const qTh = document.createElement("th");
    qTh.textContent = "Question";
    headRow.appendChild(qTh);

    for (const p of state.participants) {
      const th = document.createElement("th");
      th.textContent = p.nickname;
      headRow.appendChild(th);
    }
    scoreThead.appendChild(headRow);

    scoreTbody.innerHTML = "";

    const sumRow = document.createElement("tr");
    sumRow.className = "sum-row";
    const sumLabel = document.createElement("td");
    sumLabel.textContent = "Sum";
    sumRow.appendChild(sumLabel);

    for (const p of state.participants) {
      const td = document.createElement("td");
      td.textContent = String(p.totalScore);
      sumRow.appendChild(td);
    }
    scoreTbody.appendChild(sumRow);

    for (const row of state.scoreRows) {
      const tr = document.createElement("tr");
      if ((state.isRunning || state.showingQuestion) && row.questionId === state.selectedQuestionId) {
        tr.className = "active-row";
      }

      const labelTd = document.createElement("td");
      labelTd.textContent = `${row.questionIndex + 1}. ${row.questionTitle}`;
      tr.appendChild(labelTd);

      for (const score of row.scores) {
        const td = document.createElement("td");
        if (score === null || score === undefined) {
          td.textContent = "–";
          td.className = "score-pending";
        } else {
          td.textContent = String(score);
          td.className = score > 0 ? "score-positive" : "score-zero";
        }
        tr.appendChild(td);
      }
      scoreTbody.appendChild(tr);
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

    adminTimer.textContent = `${leftSec}s`;
    adminTimer.className = "timer-value" + (leftSec <= 5 ? " low" : "");
    adminProgressBar.style.width = `${pct.toFixed(1)}%`;
  }

  init();
})();
