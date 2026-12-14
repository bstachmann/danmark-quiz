import assert from "node:assert/strict";
import test from "node:test";
import { SinglePlayerQuizEngine } from "../src/engine.js";
import type { StaticQuizData } from "../src/types.js";

function sampleQuizData(): StaticQuizData {
  return {
    title: "Danmark Quiz",
    defaultDurationSeconds: 30,
    totalQuestions: 2,
    quips: {
      correct: ["Correct quip A", "Correct quip B"],
      wrong: ["Wrong quip A", "Wrong quip B"],
    },
    questions: [
      {
        id: "capital",
        index: 0,
        title: "Capital City",
        type: "multiple_choice",
        durationSeconds: 30,
        prompt: "# Capital City",
        promptHtml: "<h1>Capital City</h1>",
        explanation: "København",
        explanationHtml: "<p>København</p>",
        correctAnswers: ["København"],
        options: [
          { index: 0, text: "Aarhus", isCorrect: false },
          { index: 1, text: "København", isCorrect: true },
        ],
        images: [],
      },
      {
        id: "flag",
        index: 1,
        title: "Flag",
        type: "multiple_choice",
        durationSeconds: 30,
        prompt: "# Flag",
        promptHtml: "<h1>Flag</h1>",
        explanation: "Dannebrog",
        explanationHtml: "<p>Dannebrog</p>",
        correctAnswers: ["Dannebrog"],
        options: [
          { index: 0, text: "Dannebrog", isCorrect: true },
          { index: 1, text: "Tricolore", isCorrect: false },
        ],
        images: [],
      },
    ],
  };
}

test("timed mode awards speed-proportional score and transitions through full quiz", () => {
  let now = 1_000;
  const engine = new SinglePlayerQuizEngine(sampleQuizData(), () => now);

  assert.equal(engine.getState().phase, "welcome");

  const q1State = engine.startQuiz({ mode: "timed", durationSeconds: 20 });
  assert.equal(q1State.phase, "question");
  assert.equal(q1State.currentQuestion?.id, "capital");
  assert.equal(q1State.remainingMs, 20_000);

  // Answer after 5 seconds -> 15s / 20s remaining = 75 pts
  now += 5_000;
  const afterQ1 = engine.submitAnswer(1);
  assert.equal(afterQ1.phase, "explanation");
  assert.equal(afterQ1.lastOutcome?.isCorrect, true);
  assert.equal(afterQ1.lastOutcome?.pointsEarned, 75);
  assert.equal(afterQ1.totalScore, 75);
  assert.equal(afterQ1.hasNextQuestion, true);

  // Advance to Q2 and answer wrongly
  now += 2_000;
  const q2State = engine.nextQuestion();
  assert.equal(q2State.phase, "question");
  assert.equal(q2State.currentQuestion?.id, "flag");

  now += 3_000;
  const afterQ2 = engine.submitAnswer(1);
  assert.equal(afterQ2.phase, "explanation");
  assert.equal(afterQ2.lastOutcome?.isCorrect, false);
  assert.equal(afterQ2.lastOutcome?.pointsEarned, 0);
  assert.equal(afterQ2.hasNextQuestion, false);

  // Finish quiz
  const finished = engine.nextQuestion();
  assert.equal(finished.phase, "finished");
  const summary = engine.getSummary();
  assert.equal(summary.totalScore, 75);
  assert.equal(summary.maxTotalScore, 200);
  assert.equal(summary.correctCount, 1);
  assert.equal(summary.accuracyPercent, 50);
});

test("relaxed mode awards full 100 points regardless of elapsed time", () => {
  let now = 5_000;
  const engine = new SinglePlayerQuizEngine(sampleQuizData(), () => now);
  engine.startQuiz({ mode: "relaxed" });

  now += 120_000;
  const afterQ1 = engine.submitAnswer(1);
  assert.equal(afterQ1.phase, "explanation");
  assert.equal(afterQ1.lastOutcome?.isCorrect, true);
  assert.equal(afterQ1.lastOutcome?.pointsEarned, 100);
});

test("timeout records unanswered 0-point outcome and allows continuing", () => {
  let now = 10_000;
  const engine = new SinglePlayerQuizEngine(sampleQuizData(), () => now);
  engine.startQuiz({ mode: "timed", durationSeconds: 10 });

  now += 10_500;
  const timedOut = engine.handleTimeout();
  assert.equal(timedOut.phase, "explanation");
  assert.equal(timedOut.lastOutcome?.answered, false);
  assert.equal(timedOut.lastOutcome?.isCorrect, false);
  assert.equal(timedOut.lastOutcome?.pointsEarned, 0);

  const q2 = engine.nextQuestion();
  assert.equal(q2.phase, "question");
  assert.equal(q2.currentQuestion?.id, "flag");
});

test("serialize and restore preserve quiz progress across reloads", () => {
  let now = 2_000;
  const data = sampleQuizData();
  const engineA = new SinglePlayerQuizEngine(data, () => now);
  engineA.startQuiz({ mode: "relaxed" });
  engineA.submitAnswer(1);

  const saved = engineA.serialize();
  const engineB = new SinglePlayerQuizEngine(data, () => now);
  assert.equal(engineB.restore(saved), true);
  assert.equal(engineB.getState().phase, "explanation");
  assert.equal(engineB.getState().totalScore, 100);
  assert.equal(engineB.getState().outcomes.length, 1);
});
