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
  - Port `8080` for participants (nickname stored in `quiz_nickname` cookie, live ranking list, active question view).
  - Port `8040` for the admin (question dropdown, Start/Cancel control, live scoreboard matrix with top sum row).
- **Real-time updates** via Server-Sent Events (SSE).
- **Time-based scoring**: each question runs for 30 seconds. Participants may switch answers while the question is running (updating their recorded timestamp). When time expires, correct answers score the integer percentage of remaining time (`0..100`), while wrong or missing answers score `0`.
- **Re-running questions**: starting a previously run question overwrites its prior results upon completion; cancelling preserves previous results.
- **Extensible Kotlin DSL**: each question lives in its own Kotlin package under `src/main/kotlin/dk/quiz/questions/` (ready for per-question assets such as images).

## Adding a Question

1. Create a new package directory under `src/main/kotlin/dk/quiz/questions/<your_question>/Question.kt`:

```kotlin
package dk.quiz.questions.q06_example

import dk.quiz.dsl.multipleChoiceQuestion

val question = multipleChoiceQuestion(id = "q06-example") {
    title = "Example Title"
    prompt = "Your question text?"
    durationSeconds = 30

    options {
        option("Option A")
        correct("Option B")
        option("Option C")
    }
}
```

2. Register it in `src/main/kotlin/dk/quiz/questions/QuizRegistry.kt`.
