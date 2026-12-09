# Danmark Quiz

A real-time quiz web application built with **Kotlin**, **Ktor**, and **Gradle**.

- **Participant UI**: `http://localhost:8080`
- **Admin UI**: `http://localhost:8040`

## Running the App

```bash
./gradlew run
```

## Running Tests

```bash
./gradlew test
```

## Features

- **Dual Ktor servers** sharing a single live quiz engine:
  - Port `8080` for participants (nickname stored in `quiz_nickname` cookie, split explanation + ranking list view, active question view with lower-third responsive answer grid).
  - Port `8040` for the admin (question dropdown, configurable question duration slider defaulting to 30s, Start/Cancel control, Reset Quiz with confirmation keeping players active, and live scoreboard matrix with top sum row).
- **Rich Markdown DSL & per-question images**:
  - Multiline Markdown prompts (`#` title, context paragraphs, relative `![alt](image.jpg)` links, `##` question) and Markdown explanations.
  - Optional per-option images (`option("Aarhus", "aarhus.jpg")`).
  - Images placed right next to each question's `Question.kt` are served automatically at `/api/questions/{id}/assets/{file}`.
- **Responsive Answer Grid**:
  - On desktop, options arrange in `2×1`, `3×1`, `2×2`, or `3×2` grids fitted into the lower third of the viewport; on mobile, options stack vertically with natural scrolling.
- **Split Ranking Screen**:
  - Left half shows the Markdown explanation and correct answer from the last completed question; right half shows the live ranking list (`X/Y Questions` or `Final Results`).
- **Real-time updates & scoring**:
  - Live updates via Server-Sent Events (SSE).
  - Switching answers records the later timestamp. Correct answers score the integer percentage of remaining time (`0..100`); wrong or missing answers score `0`.
  - Re-running a completed question overwrites its prior scores; cancelling preserves prior results.

## Adding a Question

1. Create a new package directory under `src/main/kotlin/dk/quiz/questions/<nnn_name>/` (e.g. `015_example` to place it between `010` and `020`), drop any images right next to `Question.kt`, and define the question:

```kotlin
package dk.quiz.questions.`015_example`

import dk.quiz.dsl.multipleChoiceQuestion

val question = multipleChoiceQuestion(id = "015-example") {
    title = "Example Title"
    prompt = """
        # Context Heading

        ![Illustration](example.jpg)

        A short paragraph giving background context.

        ## What is the actual question?
    """
    explanation = """
        **Option B** is correct because ...
    """

    options {
        option("Option A", "option_a.jpg")
        correct("Option B", "option_b.jpg")
        option("Option C")
    }
}
```

2. Register it in `src/main/kotlin/dk/quiz/questions/QuizRegistry.kt`.
