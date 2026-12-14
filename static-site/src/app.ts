import { SinglePlayerQuizEngine } from "./engine.js";
import type {
  QuizMode,
  QuizStateSnapshot,
  SerializedQuizState,
  StaticQuestion,
  StaticQuizData,
} from "./types.js";

const LETTERS = ["A", "B", "C", "D", "E", "F", "G", "H"] as const;
const STORAGE_KEY = "danmark_quiz_single_player_state_v1";

function requireElement<T extends HTMLElement>(id: string): T {
  const el = document.getElementById(id);
  if (!el) {
    throw new Error(`Missing required element #${id}`);
  }
  return el as T;
}

class StaticQuizApp {
  private readonly loadingSection = requireElement<HTMLElement>("loading-section");
  private readonly errorSection = requireElement<HTMLElement>("error-section");
  private readonly errorMessage = requireElement<HTMLElement>("error-message");

  private readonly scorePill = requireElement<HTMLElement>("score-pill");
  private readonly headerRestartBtn = requireElement<HTMLButtonElement>("header-restart-btn");

  private readonly welcomeSection = requireElement<HTMLElement>("welcome-section");
  private readonly welcomeCountPill = requireElement<HTMLElement>("welcome-count-pill");
  private readonly modeTimedBtn = requireElement<HTMLButtonElement>("mode-timed-btn");
  private readonly modeRelaxedBtn = requireElement<HTMLButtonElement>("mode-relaxed-btn");
  private readonly durationSettingsWrap = requireElement<HTMLElement>("duration-settings-wrap");
  private readonly durationSlider = requireElement<HTMLInputElement>("duration-slider");
  private readonly durationValue = requireElement<HTMLElement>("duration-value");
  private readonly startQuizBtn = requireElement<HTMLButtonElement>("start-quiz-btn");
  private readonly resumeQuizBtn = requireElement<HTMLButtonElement>("resume-quiz-btn");

  private readonly questionSection = requireElement<HTMLElement>("question-section");
  private readonly questionMeta = requireElement<HTMLElement>("question-meta");
  private readonly questionTitleTag = requireElement<HTMLElement>("question-title-tag");
  private readonly questionTimerWrap = requireElement<HTMLElement>("question-timer-wrap");
  private readonly questionTimer = requireElement<HTMLElement>("question-timer");
  private readonly questionProgress = requireElement<HTMLElement>("question-progress");
  private readonly questionPrompt = requireElement<HTMLElement>("question-prompt");
  private readonly optionsContainer = requireElement<HTMLElement>("options-container");
  private readonly questionHint = requireElement<HTMLElement>("question-hint");

  private readonly explanationSection = requireElement<HTMLElement>("explanation-section");
  private readonly resultBanner = requireElement<HTMLElement>("result-banner");
  private readonly resultBannerIcon = requireElement<HTMLElement>("result-banner-icon");
  private readonly resultBannerTitle = requireElement<HTMLElement>("result-banner-title");
  private readonly resultBannerSub = requireElement<HTMLElement>("result-banner-sub");
  private readonly resultBannerPoints = requireElement<HTMLElement>("result-banner-points");
  private readonly explanationEyebrow = requireElement<HTMLElement>("explanation-eyebrow");
  private readonly explanationTitle = requireElement<HTMLElement>("explanation-title");
  private readonly explanationChoiceSummary = requireElement<HTMLElement>(
    "explanation-choice-summary",
  );
  private readonly explanationCorrect = requireElement<HTMLElement>("explanation-correct");
  private readonly explanationBody = requireElement<HTMLElement>("explanation-body");
  private readonly progressTitle = requireElement<HTMLElement>("progress-title");
  private readonly progressSubtitle = requireElement<HTMLElement>("progress-subtitle");
  private readonly progressFill = requireElement<HTMLElement>("quiz-progress-fill");
  private readonly progressScoreValue = requireElement<HTMLElement>("progress-score-value");
  private readonly progressCorrectValue = requireElement<HTMLElement>("progress-correct-value");
  private readonly nextQuestionBtn = requireElement<HTMLButtonElement>("next-question-btn");

  private readonly finalSection = requireElement<HTMLElement>("final-section");
  private readonly finalTrophyCaption = requireElement<HTMLElement>("final-trophy-caption");
  private readonly finalTotalScore = requireElement<HTMLElement>("final-total-score");
  private readonly finalMaxScore = requireElement<HTMLElement>("final-max-score");
  private readonly finalCorrectCount = requireElement<HTMLElement>("final-correct-count");
  private readonly finalAccuracy = requireElement<HTMLElement>("final-accuracy");
  private readonly finalReviewList = requireElement<HTMLElement>("final-review-list");
  private readonly playAgainBtn = requireElement<HTMLButtonElement>("play-again-btn");

  private engine: SinglePlayerQuizEngine | null = null;
  private selectedMode: QuizMode = "timed";
  private selectedDuration = 30;
  private renderedQuestionId: string | null = null;
  private timerHandle: number | null = null;
  private pendingSavedState: SerializedQuizState | null = null;

  async init(): Promise<void> {
    this.bindEvents();
    try {
      const response = await fetch("data/quiz.json", { cache: "no-cache" });
      if (!response.ok) {
        throw new Error(`Failed to load quiz metadata (HTTP ${response.status})`);
      }
      const quizData = (await response.json()) as StaticQuizData;
      this.engine = new SinglePlayerQuizEngine(quizData);
      this.selectedDuration = this.engine.getState().durationSeconds;
      this.durationSlider.value = String(this.selectedDuration);
      this.durationValue.textContent = `${this.selectedDuration}s`;
      this.welcomeCountPill.textContent = `${quizData.totalQuestions} Questions`;

      this.pendingSavedState = this.readSavedState();
      if (this.pendingSavedState && this.pendingSavedState.phase !== "welcome") {
        this.resumeQuizBtn.classList.remove("hidden");
      }

      this.loadingSection.classList.add("hidden");
      this.updateModeControls();
      this.render(this.engine.getState());
    } catch (err) {
      this.loadingSection.classList.add("hidden");
      this.errorSection.classList.remove("hidden");
      this.errorMessage.textContent =
        err instanceof Error ? err.message : "Could not load quiz data.";
    }
  }

  private bindEvents(): void {
    this.modeTimedBtn.addEventListener("click", () => {
      this.selectedMode = "timed";
      this.updateModeControls();
    });

    this.modeRelaxedBtn.addEventListener("click", () => {
      this.selectedMode = "relaxed";
      this.updateModeControls();
    });

    this.durationSlider.addEventListener("input", () => {
      this.selectedDuration = Number(this.durationSlider.value);
      this.durationValue.textContent = `${this.selectedDuration}s`;
    });

    this.startQuizBtn.addEventListener("click", () => {
      if (!this.engine) return;
      this.clearSavedState();
      this.pendingSavedState = null;
      this.resumeQuizBtn.classList.add("hidden");
      const state = this.engine.startQuiz({
        mode: this.selectedMode,
        durationSeconds: this.selectedDuration,
      });
      this.persistState();
      this.render(state);
    });

    this.resumeQuizBtn.addEventListener("click", () => {
      if (!this.engine || !this.pendingSavedState) return;
      if (this.engine.restore(this.pendingSavedState)) {
        const restored = this.engine.getState();
        this.selectedMode = restored.mode;
        this.selectedDuration = restored.durationSeconds;
        this.updateModeControls();
        this.render(restored);
      }
    });

    this.nextQuestionBtn.addEventListener("click", () => {
      if (!this.engine) return;
      const state = this.engine.nextQuestion();
      this.persistState();
      this.render(state);
    });

    const restartHandler = () => {
      if (!this.engine) return;
      this.stopTimer();
      this.clearSavedState();
      this.pendingSavedState = null;
      this.resumeQuizBtn.classList.add("hidden");
      this.renderedQuestionId = null;
      this.render(this.engine.restart());
    };

    this.playAgainBtn.addEventListener("click", restartHandler);
    this.headerRestartBtn.addEventListener("click", restartHandler);

    document.addEventListener("keydown", (event) => {
      this.handleKeyDown(event);
    });
  }

  private handleKeyDown(event: KeyboardEvent): void {
    if (!this.engine) return;
    if (event.metaKey || event.ctrlKey || event.altKey) return;
    const target = event.target as HTMLElement | null;
    if (target && (target.tagName === "INPUT" || target.tagName === "TEXTAREA")) {
      return;
    }

    const state = this.engine.getState();
    if (state.phase === "question" && state.currentQuestion) {
      const key = event.key.toUpperCase();
      let optionIdx = -1;
      if (key >= "1" && key <= "8") {
        optionIdx = Number(key) - 1;
      } else {
        optionIdx = LETTERS.indexOf(key as (typeof LETTERS)[number]);
      }
      if (optionIdx >= 0 && optionIdx < state.currentQuestion.options.length) {
        event.preventDefault();
        this.submitOption(state.currentQuestion.options[optionIdx].index);
      }
    } else if (state.phase === "explanation" && event.key === "Enter") {
      event.preventDefault();
      this.nextQuestionBtn.click();
    }
  }

  private updateModeControls(): void {
    const isTimed = this.selectedMode === "timed";
    this.modeTimedBtn.classList.toggle("active", isTimed);
    this.modeTimedBtn.setAttribute("aria-pressed", String(isTimed));
    this.modeRelaxedBtn.classList.toggle("active", !isTimed);
    this.modeRelaxedBtn.setAttribute("aria-pressed", String(!isTimed));
    this.durationSettingsWrap.classList.toggle("hidden", !isTimed);
  }

  private submitOption(optionIndex: number): void {
    if (!this.engine) return;
    this.stopTimer();
    const state = this.engine.submitAnswer(optionIndex);
    this.persistState();
    this.render(state);
  }

  private render(state: QuizStateSnapshot): void {
    this.welcomeSection.classList.add("hidden");
    this.questionSection.classList.add("hidden");
    this.explanationSection.classList.add("hidden");
    this.finalSection.classList.add("hidden");

    const showHeaderControls = state.phase !== "welcome";
    this.scorePill.classList.toggle("hidden", !showHeaderControls);
    this.headerRestartBtn.classList.toggle("hidden", !showHeaderControls);
    this.scorePill.textContent = `Score: ${state.totalScore} pts`;

    switch (state.phase) {
      case "welcome":
        this.stopTimer();
        this.renderedQuestionId = null;
        this.welcomeSection.classList.remove("hidden");
        break;
      case "question":
        if (state.currentQuestion) {
          this.renderQuestion(state, state.currentQuestion);
        }
        break;
      case "explanation":
        this.stopTimer();
        if (state.currentQuestion) {
          this.renderExplanation(state, state.currentQuestion);
        }
        break;
      case "finished":
        this.stopTimer();
        this.renderedQuestionId = null;
        this.renderFinalSummary();
        break;
    }
  }

  private renderQuestion(state: QuizStateSnapshot, question: StaticQuestion): void {
    this.questionSection.classList.remove("hidden");
    this.questionMeta.textContent = `Question ${question.index + 1} of ${state.totalQuestions}`;
    this.questionMeta.className = "pill running";
    this.questionTitleTag.textContent = question.title;

    if (this.renderedQuestionId !== question.id) {
      this.renderedQuestionId = question.id;
      this.questionPrompt.innerHTML = question.promptHtml;
      this.questionPrompt.scrollTop = 0;
    }

    if (state.mode === "timed") {
      this.questionTimerWrap.classList.remove("hidden");
      this.questionHint.textContent =
        "Faster correct answers earn up to 100 points. Click any photo to view its attribution.";
      this.startTimer();
    } else {
      this.stopTimer();
      this.questionTimerWrap.classList.add("hidden");
      this.questionHint.textContent =
        "Relaxed mode: take your time — correct answers earn 100 points. Click any photo to view its attribution.";
    }

    this.optionsContainer.dataset.grid = StaticQuizApp.gridLayoutForCount(question.options.length);
    this.optionsContainer.innerHTML = "";

    for (const opt of question.options) {
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = "option-btn";

      if (opt.imageUrl) {
        const thumbLink = document.createElement("a");
        thumbLink.className = "option-thumb-link";
        thumbLink.href = opt.creditAnchor ? `credits.html#${opt.creditAnchor}` : "credits.html";
        thumbLink.target = "_blank";
        thumbLink.rel = "noopener noreferrer";
        thumbLink.title = opt.creditTitle
          ? `View image attribution: ${opt.creditTitle}`
          : "View image attribution";
        thumbLink.addEventListener("click", (event) => {
          event.stopPropagation();
        });

        const img = document.createElement("img");
        img.className = "option-thumb";
        img.src = opt.imageUrl;
        img.alt = opt.text;
        thumbLink.appendChild(img);
        btn.appendChild(thumbLink);
      }

      const content = document.createElement("div");
      content.className = "option-content";

      const letter = document.createElement("span");
      letter.className = "option-letter";
      letter.textContent = LETTERS[opt.index] ?? String(opt.index + 1);

      const label = document.createElement("span");
      label.className = "option-label";
      label.textContent = opt.text;

      content.appendChild(letter);
      content.appendChild(label);
      btn.appendChild(content);

      btn.addEventListener("click", () => this.submitOption(opt.index));
      this.optionsContainer.appendChild(btn);
    }
  }

  private renderExplanation(state: QuizStateSnapshot, question: StaticQuestion): void {
    this.explanationSection.classList.remove("hidden");
    const outcome = state.lastOutcome;

    if (outcome) {
      this.resultBanner.classList.remove("hidden");
      if (outcome.isCorrect) {
        this.resultBanner.className = "result-banner correct";
        this.resultBannerIcon.textContent = "✓";
        this.resultBannerTitle.textContent = "Correct answer!";
        this.resultBannerSub.textContent = outcome.quip;
        this.resultBannerPoints.textContent = `+${outcome.pointsEarned} pts`;
      } else {
        this.resultBanner.className = "result-banner wrong";
        this.resultBannerIcon.textContent = "✕";
        this.resultBannerTitle.textContent = outcome.answered ? "Wrong answer" : "Time's up!";
        this.resultBannerSub.textContent = outcome.quip;
        this.resultBannerPoints.textContent = "+0 pts";
      }

      if (outcome.answered && outcome.selectedOptionText && !outcome.isCorrect) {
        this.explanationChoiceSummary.textContent = `Your answer: ${outcome.selectedOptionText}`;
        this.explanationChoiceSummary.classList.remove("hidden");
      } else {
        this.explanationChoiceSummary.classList.add("hidden");
      }
    } else {
      this.resultBanner.classList.add("hidden");
      this.explanationChoiceSummary.classList.add("hidden");
    }

    this.explanationEyebrow.textContent = `Question ${question.index + 1} of ${state.totalQuestions}`;
    this.explanationTitle.textContent = question.title;

    if (question.correctAnswers.length > 0) {
      this.explanationCorrect.textContent = `Correct answer: ${question.correctAnswers.join(", ")}`;
      this.explanationCorrect.classList.remove("hidden");
    } else {
      this.explanationCorrect.classList.add("hidden");
    }

    this.explanationBody.innerHTML = question.explanationHtml
      ? question.explanationHtml
      : '<p class="explanation-empty">No additional explanation provided for this question.</p>';

    const answeredCount = state.outcomes.length;
    const correctCount = state.outcomes.filter((item) => item.isCorrect).length;
    const pct = Math.round((answeredCount / state.totalQuestions) * 100);

    this.progressTitle.textContent = `${answeredCount} / ${state.totalQuestions} Answered`;
    this.progressSubtitle.textContent = state.hasNextQuestion
      ? "Ready for the next question whenever you are."
      : "That was the final question!";
    this.progressFill.style.width = `${pct}%`;
    this.progressScoreValue.textContent = `${state.totalScore} / ${state.maxScoreSoFar} pts`;
    this.progressCorrectValue.textContent = `${correctCount} / ${answeredCount} correct`;

    this.nextQuestionBtn.textContent = state.hasNextQuestion
      ? "Next Question →"
      : "View Final Results →";
    this.nextQuestionBtn.focus();
  }

  private renderFinalSummary(): void {
    if (!this.engine) return;
    this.finalSection.classList.remove("hidden");

    const summary = this.engine.getSummary();
    const rankTitle = SinglePlayerQuizEngine.rankTitleForAccuracy(summary.accuracyPercent);

    this.finalTrophyCaption.textContent = `${rankTitle} — ${summary.totalScore} / ${summary.maxTotalScore} pts`;
    this.finalTotalScore.textContent = `${summary.totalScore}`;
    this.finalMaxScore.textContent = `out of ${summary.maxTotalScore} pts`;
    this.finalCorrectCount.textContent = `${summary.correctCount} / ${summary.totalQuestions}`;
    this.finalAccuracy.textContent = `${summary.accuracyPercent}%`;

    this.finalReviewList.innerHTML = "";
    for (const outcome of summary.outcomes) {
      const question = this.engine.getQuestionById(outcome.questionId);
      const details = document.createElement("details");
      details.className = `review-item ${outcome.isCorrect ? "is-correct" : "is-wrong"}`;

      const summaryEl = document.createElement("summary");
      summaryEl.className = "review-summary";

      const badge = document.createElement("span");
      badge.className = `review-badge ${outcome.isCorrect ? "correct" : "wrong"}`;
      badge.textContent = outcome.isCorrect ? "✓" : "✕";

      const info = document.createElement("div");
      info.className = "review-info";

      const title = document.createElement("span");
      title.className = "review-title";
      title.textContent = `Q${outcome.questionIndex + 1}. ${outcome.questionTitle}`;

      const sub = document.createElement("span");
      sub.className = "review-sub";
      sub.textContent = outcome.isCorrect
        ? `Answered: ${outcome.selectedOptionText ?? ""}`
        : outcome.answered
          ? `Your answer: ${outcome.selectedOptionText ?? ""} • Correct: ${outcome.correctAnswers.join(", ")}`
          : `Time's up • Correct: ${outcome.correctAnswers.join(", ")}`;

      info.appendChild(title);
      info.appendChild(sub);

      const pts = document.createElement("span");
      pts.className = `review-points ${outcome.pointsEarned > 0 ? "positive" : ""}`;
      pts.textContent = `+${outcome.pointsEarned} pts`;

      summaryEl.appendChild(badge);
      summaryEl.appendChild(info);
      summaryEl.appendChild(pts);
      details.appendChild(summaryEl);

      if (question?.explanationHtml) {
        const body = document.createElement("div");
        body.className = "review-explanation markdown-content";
        body.innerHTML = question.explanationHtml;
        details.appendChild(body);
      }

      this.finalReviewList.appendChild(details);
    }
  }

  private startTimer(): void {
    this.stopTimer();
    this.updateTimerDisplay();
    this.timerHandle = window.setInterval(() => {
      this.updateTimerDisplay();
    }, 100);
  }

  private stopTimer(): void {
    if (this.timerHandle !== null) {
      window.clearInterval(this.timerHandle);
      this.timerHandle = null;
    }
  }

  private updateTimerDisplay(): void {
    if (!this.engine) return;
    const state = this.engine.getState();
    if (state.phase !== "question" || state.mode !== "timed") {
      this.stopTimer();
      return;
    }
    const leftMs = this.engine.getRemainingMs();
    if (leftMs <= 0) {
      this.stopTimer();
      const timedOut = this.engine.handleTimeout();
      this.persistState();
      this.render(timedOut);
      return;
    }
    const leftSec = Math.ceil(leftMs / 1000);
    const pct = Math.max(0, Math.min(100, (leftMs / Math.max(1, state.durationMs)) * 100));
    this.questionTimer.textContent = `${leftSec}s`;
    this.questionTimer.className = `timer-value${leftSec <= 5 ? " low" : ""}`;
    this.questionProgress.style.width = `${pct.toFixed(1)}%`;
  }

  private persistState(): void {
    if (!this.engine) return;
    try {
      const serialized = this.engine.serialize();
      window.sessionStorage.setItem(STORAGE_KEY, JSON.stringify(serialized));
    } catch {
      // Ignore storage errors in private browsing modes
    }
  }

  private readSavedState(): SerializedQuizState | null {
    try {
      const raw = window.sessionStorage.getItem(STORAGE_KEY);
      if (!raw) return null;
      return JSON.parse(raw) as SerializedQuizState;
    } catch {
      return null;
    }
  }

  private clearSavedState(): void {
    try {
      window.sessionStorage.removeItem(STORAGE_KEY);
    } catch {
      // Ignore storage errors
    }
  }

  private static gridLayoutForCount(count: number): string {
    if (count <= 2) return "2x1";
    if (count === 3) return "3x1";
    if (count === 4) return "2x2";
    return "3x2";
  }
}

const app = new StaticQuizApp();
void app.init();
