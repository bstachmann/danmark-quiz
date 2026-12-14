import type {
  QuestionOutcome,
  QuizMode,
  QuizPhase,
  QuizStateSnapshot,
  QuizSummary,
  SerializedQuizState,
  StaticQuestion,
  StaticQuizData,
} from "./types.js";

export interface StartQuizOptions {
  readonly mode?: QuizMode;
  readonly durationSeconds?: number;
}

export class SinglePlayerQuizEngine {
  static readonly MAX_POINTS_PER_QUESTION = 100;
  static readonly MIN_DURATION_SECONDS = 10;
  static readonly MAX_DURATION_SECONDS = 90;

  private readonly quizData: StaticQuizData;
  private readonly clock: () => number;

  private phase: QuizPhase = "welcome";
  private mode: QuizMode = "timed";
  private durationSeconds: number;
  private currentIndex = 0;
  private questionStartedAtMs: number | null = null;
  private outcomes: QuestionOutcome[] = [];
  private attemptSeed = 1;

  constructor(quizData: StaticQuizData, clock: () => number = () => Date.now()) {
    if (quizData.questions.length === 0) {
      throw new Error("Quiz data must contain at least one question");
    }
    this.quizData = quizData;
    this.clock = clock;
    this.durationSeconds = SinglePlayerQuizEngine.clampDuration(
      quizData.defaultDurationSeconds || 30,
    );
  }

  get quizTitle(): string {
    return this.quizData.title;
  }

  get questions(): readonly StaticQuestion[] {
    return this.quizData.questions;
  }

  getState(): QuizStateSnapshot {
    const currentQuestion = this.resolveCurrentQuestion();
    const durationMs = this.durationSeconds * 1000;
    const remainingMs = this.getRemainingMs();
    const totalScore = this.outcomes.reduce((acc, item) => acc + item.pointsEarned, 0);
    const maxScoreSoFar = this.outcomes.length * SinglePlayerQuizEngine.MAX_POINTS_PER_QUESTION;
    const lastOutcome = this.outcomes.length > 0 ? this.outcomes[this.outcomes.length - 1] : null;

    return {
      phase: this.phase,
      mode: this.mode,
      durationSeconds: this.durationSeconds,
      currentIndex: this.currentIndex,
      totalQuestions: this.quizData.questions.length,
      currentQuestion,
      lastOutcome,
      outcomes: [...this.outcomes],
      totalScore,
      maxScoreSoFar,
      remainingMs,
      durationMs,
      hasNextQuestion: this.currentIndex + 1 < this.quizData.questions.length,
    };
  }

  startQuiz(options: StartQuizOptions = {}): QuizStateSnapshot {
    if (options.mode) {
      this.mode = options.mode;
    }
    if (options.durationSeconds !== undefined) {
      this.durationSeconds = SinglePlayerQuizEngine.clampDuration(options.durationSeconds);
    }
    this.outcomes = [];
    this.currentIndex = 0;
    this.attemptSeed += 1;
    this.phase = "question";
    this.questionStartedAtMs = this.clock();
    return this.getState();
  }

  submitAnswer(optionIndex: number): QuizStateSnapshot {
    if (this.phase !== "question") {
      return this.getState();
    }
    const question = this.quizData.questions[this.currentIndex];
    const option = question.options.find((opt) => opt.index === optionIndex);
    if (!option) {
      throw new Error(`Invalid option index ${optionIndex} for question '${question.id}'`);
    }

    const now = this.clock();
    const startedAt = this.questionStartedAtMs ?? now;
    const durationMs = this.durationSeconds * 1000;
    const elapsedMs = Math.max(0, now - startedAt);

    if (this.mode === "timed" && elapsedMs >= durationMs) {
      return this.handleTimeout();
    }

    const remainingMs = Math.max(0, durationMs - elapsedMs);
    const isCorrect = option.isCorrect;
    const pointsEarned = isCorrect
      ? this.mode === "timed"
        ? SinglePlayerQuizEngine.calculateSpeedScore(remainingMs, durationMs)
        : SinglePlayerQuizEngine.MAX_POINTS_PER_QUESTION
      : 0;

    const quipPool = isCorrect ? this.quizData.quips.correct : this.quizData.quips.wrong;
    const quip = SinglePlayerQuizEngine.pickQuip(
      quipPool,
      `${this.attemptSeed}|${question.id}|${optionIndex}`,
    );

    this.outcomes.push({
      questionId: question.id,
      questionIndex: this.currentIndex,
      questionTitle: question.title,
      selectedOptionIndex: option.index,
      selectedOptionText: option.text,
      correctAnswers: question.correctAnswers,
      isCorrect,
      answered: true,
      pointsEarned,
      maxPoints: SinglePlayerQuizEngine.MAX_POINTS_PER_QUESTION,
      elapsedMs,
      quip,
    });

    this.phase = "explanation";
    this.questionStartedAtMs = null;
    return this.getState();
  }

  handleTimeout(): QuizStateSnapshot {
    if (this.phase !== "question") {
      return this.getState();
    }
    const question = this.quizData.questions[this.currentIndex];
    const durationMs = this.durationSeconds * 1000;
    const quip = SinglePlayerQuizEngine.pickQuip(
      this.quizData.quips.wrong,
      `${this.attemptSeed}|${question.id}|timeout`,
    );

    this.outcomes.push({
      questionId: question.id,
      questionIndex: this.currentIndex,
      questionTitle: question.title,
      selectedOptionIndex: null,
      selectedOptionText: null,
      correctAnswers: question.correctAnswers,
      isCorrect: false,
      answered: false,
      pointsEarned: 0,
      maxPoints: SinglePlayerQuizEngine.MAX_POINTS_PER_QUESTION,
      elapsedMs: durationMs,
      quip,
    });

    this.phase = "explanation";
    this.questionStartedAtMs = null;
    return this.getState();
  }

  nextQuestion(): QuizStateSnapshot {
    if (this.phase !== "explanation") {
      return this.getState();
    }
    if (this.currentIndex + 1 < this.quizData.questions.length) {
      this.currentIndex += 1;
      this.phase = "question";
      this.questionStartedAtMs = this.clock();
    } else {
      this.phase = "finished";
      this.questionStartedAtMs = null;
    }
    return this.getState();
  }

  restart(): QuizStateSnapshot {
    this.phase = "welcome";
    this.currentIndex = 0;
    this.outcomes = [];
    this.questionStartedAtMs = null;
    return this.getState();
  }

  getRemainingMs(): number {
    const durationMs = this.durationSeconds * 1000;
    if (this.phase !== "question" || this.mode !== "timed") {
      return durationMs;
    }
    if (this.questionStartedAtMs === null) {
      return durationMs;
    }
    const elapsed = Math.max(0, this.clock() - this.questionStartedAtMs);
    return Math.max(0, durationMs - elapsed);
  }

  getSummary(): QuizSummary {
    const totalQuestions = this.quizData.questions.length;
    const totalScore = this.outcomes.reduce((acc, item) => acc + item.pointsEarned, 0);
    const maxTotalScore = totalQuestions * SinglePlayerQuizEngine.MAX_POINTS_PER_QUESTION;
    const correctCount = this.outcomes.filter((item) => item.isCorrect).length;
    const accuracyPercent =
      totalQuestions > 0 ? Math.round((correctCount / totalQuestions) * 100) : 0;

    return {
      totalScore,
      maxTotalScore,
      correctCount,
      totalQuestions,
      accuracyPercent,
      outcomes: [...this.outcomes],
    };
  }

  getQuestionById(questionId: string): StaticQuestion | undefined {
    return this.quizData.questions.find((q) => q.id === questionId);
  }

  serialize(): SerializedQuizState {
    return {
      version: 1,
      phase: this.phase,
      mode: this.mode,
      durationSeconds: this.durationSeconds,
      currentIndex: this.currentIndex,
      questionStartedAtMs: this.questionStartedAtMs,
      outcomes: [...this.outcomes],
    };
  }

  restore(saved: SerializedQuizState): boolean {
    if (saved.version !== 1) return false;
    if (saved.currentIndex < 0 || saved.currentIndex >= this.quizData.questions.length) {
      return false;
    }
    const validIds = new Set(this.quizData.questions.map((q) => q.id));
    if (!saved.outcomes.every((o) => validIds.has(o.questionId))) {
      return false;
    }

    this.phase = saved.phase;
    this.mode = saved.mode === "relaxed" ? "relaxed" : "timed";
    this.durationSeconds = SinglePlayerQuizEngine.clampDuration(saved.durationSeconds);
    this.currentIndex = saved.currentIndex;
    this.outcomes = [...saved.outcomes];
    this.questionStartedAtMs =
      this.phase === "question" ? (saved.questionStartedAtMs ?? this.clock()) : null;
    return true;
  }

  private resolveCurrentQuestion(): StaticQuestion | null {
    if (this.phase === "question" || this.phase === "explanation") {
      return this.quizData.questions[this.currentIndex] ?? null;
    }
    return null;
  }

  static clampDuration(seconds: number): number {
    const rounded = Math.round(seconds);
    return Math.max(
      SinglePlayerQuizEngine.MIN_DURATION_SECONDS,
      Math.min(SinglePlayerQuizEngine.MAX_DURATION_SECONDS, rounded),
    );
  }

  static calculateSpeedScore(remainingMs: number, durationMs: number): number {
    if (durationMs <= 0) return 0;
    const clamped = Math.max(0, Math.min(durationMs, remainingMs));
    return Math.max(
      0,
      Math.min(
        SinglePlayerQuizEngine.MAX_POINTS_PER_QUESTION,
        Math.round((clamped / durationMs) * SinglePlayerQuizEngine.MAX_POINTS_PER_QUESTION),
      ),
    );
  }

  static pickQuip(quips: readonly string[], seed: string): string {
    if (quips.length === 0) return "";
    let hash = 0;
    for (let i = 0; i < seed.length; i += 1) {
      hash = (Math.imul(31, hash) + seed.charCodeAt(i)) | 0;
    }
    const index = ((hash % quips.length) + quips.length) % quips.length;
    return quips[index];
  }

  static rankTitleForAccuracy(accuracyPercent: number): string {
    if (accuracyPercent >= 90) return "Honorary Dane";
    if (accuracyPercent >= 75) return "Copenhagen Cyclist";
    if (accuracyPercent >= 55) return "Hygge Enthusiast";
    if (accuracyPercent >= 35) return "Curious Tourist";
    return "Needs More Smørrebrød";
  }
}
