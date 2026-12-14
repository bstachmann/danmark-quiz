export type QuizMode = "timed" | "relaxed";

export type QuizPhase = "welcome" | "question" | "explanation" | "finished";

export interface StaticQuizQuips {
  readonly correct: readonly string[];
  readonly wrong: readonly string[];
}

export interface StaticOption {
  readonly index: number;
  readonly text: string;
  readonly imageUrl?: string | null;
  readonly creditAnchor?: string | null;
  readonly creditTitle?: string | null;
  readonly isCorrect: boolean;
}

export interface StaticQuestionImage {
  readonly fileName: string;
  readonly imageUrl: string;
  readonly creditAnchor?: string | null;
}

export interface StaticQuestion {
  readonly id: string;
  readonly index: number;
  readonly title: string;
  readonly type: string;
  readonly durationSeconds: number;
  readonly prompt: string;
  readonly promptHtml: string;
  readonly explanation: string;
  readonly explanationHtml: string;
  readonly correctAnswers: readonly string[];
  readonly options: readonly StaticOption[];
  readonly images: readonly StaticQuestionImage[];
}

export interface StaticQuizData {
  readonly title: string;
  readonly defaultDurationSeconds: number;
  readonly totalQuestions: number;
  readonly quips: StaticQuizQuips;
  readonly questions: readonly StaticQuestion[];
}

export interface QuestionOutcome {
  readonly questionId: string;
  readonly questionIndex: number;
  readonly questionTitle: string;
  readonly selectedOptionIndex: number | null;
  readonly selectedOptionText: string | null;
  readonly correctAnswers: readonly string[];
  readonly isCorrect: boolean;
  readonly answered: boolean;
  readonly pointsEarned: number;
  readonly maxPoints: number;
  readonly elapsedMs: number;
  readonly quip: string;
}

export interface QuizSummary {
  readonly totalScore: number;
  readonly maxTotalScore: number;
  readonly correctCount: number;
  readonly totalQuestions: number;
  readonly accuracyPercent: number;
  readonly outcomes: readonly QuestionOutcome[];
}

export interface QuizStateSnapshot {
  readonly phase: QuizPhase;
  readonly mode: QuizMode;
  readonly durationSeconds: number;
  readonly currentIndex: number;
  readonly totalQuestions: number;
  readonly currentQuestion: StaticQuestion | null;
  readonly lastOutcome: QuestionOutcome | null;
  readonly outcomes: readonly QuestionOutcome[];
  readonly totalScore: number;
  readonly maxScoreSoFar: number;
  readonly remainingMs: number;
  readonly durationMs: number;
  readonly hasNextQuestion: boolean;
}

export interface SerializedQuizState {
  readonly version: 1;
  readonly phase: QuizPhase;
  readonly mode: QuizMode;
  readonly durationSeconds: number;
  readonly currentIndex: number;
  readonly questionStartedAtMs: number | null;
  readonly outcomes: readonly QuestionOutcome[];
}
