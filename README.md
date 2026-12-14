# Danmark Quiz

A real-time quiz web application built with **Kotlin**, **Ktor**, and **Gradle**.

- **Participant UI**: `http://localhost:8080`
- **Viewer / Share UI** (read-only): `http://localhost:8060`
- **Admin UI**: `http://localhost:8040`

## Running the App

```bash
./gradlew run
```

## Running Tests

```bash
./gradlew check
```

## Static Single-User Site (GitHub Pages)

Build the self-contained single-user static site (question metadata JSON, question images, static attribution page, and compiled TypeScript quiz logic) into `build/static-site/`:

```bash
./gradlew generateStaticSite
```

Host the generated site locally on port `4000` (automatically builds first if needed; pass `--build` to force a rebuild):

```bash
./serve-static.sh
```

Then open:

- **Single-User Quiz**: `http://localhost:4000/`
- **Image Credits & Attribution**: `http://localhost:4000/credits.html`

Clicking any image during the quiz opens its attribution entry on `credits.html`. A GitHub Actions workflow at `.github/workflows/pages.yml` builds and publishes `build/static-site` to GitHub Pages on pushes to `main`.

## Features

- **Three Ktor servers** sharing a single live quiz engine:
  - Port `8080` for participants (nickname stored in `quiz_nickname` cookie, split explanation + ranking list view, active question view with compact responsive answer grid).
  - Port `8060` for read-only viewing & screen sharing (no login or interactions; shows the active question with non-clickable options, last question explanation + live ranking between questions, and the final ranking screen when finished).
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

1. Create a new package directory under `src/main/kotlin/dk/quiz/questions/<name>/` (e.g. `julefrokost`), drop any images right next to `Question.kt`, and define the question with `correct(...)` listed first (options are displayed in a deterministic pseudo-random order automatically):

```kotlin
package dk.quiz.questions.example

import dk.quiz.dsl.multipleChoiceQuestion

val question = multipleChoiceQuestion(id = "example") {
    prompt = """
        # Example Title

        ![Illustration](example.jpg)

        A short paragraph giving background context.

        ## What is the actual question?
    """

    options {
        correct("Option B", "option_b.jpg")
        option("Option A", "option_a.jpg")
        option("Option C")
    }

    explanation = """
        **Option B** is correct because ...
    """
}
```

2. Add it at the desired position in `src/main/kotlin/dk/quiz/questions/QuizRegistry.kt` (the list order in `QuizRegistry` determines question order).
