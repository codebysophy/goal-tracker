# 2027 Goal Tracker App 🎄

[![CI/CD](https://github.com/codebysophy/goal-tracker/actions/workflows/ci.yml/badge.svg)](https://github.com/codebysophy/goal-tracker/actions/workflows/ci.yml)

Set a goal for 2027, let AI break it into 12 monthly milestones, check in every week, and get a short nudge from an AI coach based on how you're really doing.

Built in the open, one day at a time, in codebysophy's [**Techmas build**](https://codebysophy.github.io/techmas-2026/): 25 days from a spec to a deployed AI app. It's a code sample: a skeleton you can study, run and make your own.

## What it does

- **Goals**, with an optional "why"
- **Weekly check-ins**: on track or not, with a note. Your streak, longest streak and on-track percentage come from them.
- **12 monthly milestones**, planned by AI from your goal and your "why"
- **A weekly nudge** from an AI coach, based on your streak, your latest notes and this month's milestone. If the AI is slow, off, or answers badly, you get a plain nudge instead.
- **Search your notes by meaning**, not only by the exact words, using vector search in Oracle
- **Web pages** for all of it, made for a phone, plus a JSON API

## Tech stack

- Java 27, Spring Boot 4.2 (Web MVC, Data JPA, Validation, Thymeleaf, Actuator)
- Spring AI 2.0 with **OCI Generative AI** for chat and embeddings
- **Oracle Autonomous Database** (Always Free), with H2 for local development and tests
- JUnit 5 and MockMvc: 44 tests
- Docker, GitHub Actions, and an Ampere server on OCI's Always Free tier
- Maven (wrapper included, no local Maven install needed)

## Getting started

You need JDK 27 installed. (With SDKMAN!, `sdk env` picks the version in `.sdkmanrc`.)

```bash
git clone https://github.com/codebysophy/goal-tracker.git
cd goal-tracker
./mvnw spring-boot:run
```

Open `http://localhost:8080`. With no setup, goals are saved to a local H2 database file in `data/`, and AI is switched off: you can add goals and check in, the coach sends its plain nudge, and planning milestones answers that AI is off.

To use Oracle and AI, add the two setups below, then start it with both profiles:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=oracle,ai
```

## Connecting to Oracle (Day 9)

Without any setup, the app saves goals to a local H2 database file. To use your own Oracle Autonomous Database instead, you need two things that are **not** in this repo, because they hold your credentials:

- **Your database wallet**, unzipped to `~/wallets/goals` (outside the project, so it can never be committed).
- **`local.properties`** in the project folder, next to `pom.xml`, with the password you gave `local_dev`:

  ```
  DB_PASSWORD=your-local_dev-password
  ```

  It's in `.gitignore`, so your password stays on your machine. `src/main/resources/application-oracle.yaml` is in the repo, and reads the password from there. If your wallet isn't in `~/wallets/goals`, change the folder after `TNS_ADMIN=` in that file.

Then start the app with the `oracle` profile:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=oracle
```

Full setup, step by step: [Day 9](https://codebysophy.github.io/techmas-2026/day/9-connect-a-real-database/).

**Looking at an older tag?** Tags `day-09` to `day-18` keep the password inside `application-oracle.yaml`, and leave that file out of the repo. The commit "Keep the database password in local.properties, not in the Oracle profile" moved it to `local.properties`.

## Turning on AI (Day 13)

Without any setup, AI is switched off and `/api/ai/*` answers `503`. To turn it on you need two things that are **not** in this repo:

- **An OCI API key** in `~/.oci/config` (outside the project, so it can never be committed).
- **`local.properties`** in the project folder, next to `pom.xml` (the same file as for Oracle, if you set that up), with your compartment's OCID:

  ```
  OCI_COMPARTMENT_ID=ocid1.compartment.oc1..your-ocid
  ```

  It's in `.gitignore`, so it stays on your machine.

Then start the app with the `ai` profile (add `oracle` too if you set it up: `oracle,ai`):

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=ai
```

Full setup, step by step: [Day 13](https://codebysophy.github.io/techmas-2026/day/13-java-oci-generative-ai/).

## Running it with Docker (Day 19)

```bash
docker build -t goal-tracker .
docker run --rm -p 8080:8080 \
  --env-file local.properties \
  -e SPRING_PROFILES_ACTIVE=oracle,ai \
  -v ~/wallets/goals:/root/wallets/goals:ro \
  -v ~/.oci:/root/.oci:ro \
  goal-tracker
```

The `Dockerfile` builds the app with the full JDK, then runs it on a smaller Java runtime. `.dockerignore` keeps `local.properties`, keys and the wallet out of the image.

## How it's deployed (Days 20–23)

The app runs in a container on an Always Free Ampere server in Oracle Cloud:

- **Private:** no web ports are open. You reach it from your own devices only, over [Tailscale](https://tailscale.com), at an `https://...ts.net` address.
- **No key file on the server:** it uses Generative AI with its own identity (an OCI instance principal).
- **CI/CD:** every push runs the tests on GitHub Actions ([`ci.yml`](.github/workflows/ci.yml)). A push to `main` that passes is deployed: GitHub connects with a key that can only run the server's deploy script.
- **Monitoring:** `/actuator/health` checks the app and the database. Every five minutes, the server sends an "alive" signal to OCI Monitoring, and an OCI alarm emails if it stops.

None of the server's setup is in this repo: its secrets, its deploy script and its keys live on the server and in the repo's GitHub secrets. Step-by-step setup: the [Techmas days](https://codebysophy.github.io/techmas-2026/), 20 to 23.

## Web pages

| Path | Page |
| --- | --- |
| `/` | Your goals, and a form to add one |
| `/goals/{id}` | One goal: progress, this week's nudge, check-ins and milestones |

## API

| Method | Path | Description |
| --- | --- | --- |
| GET | `/api/goals` | Every goal, oldest first |
| GET | `/api/goals/{id}` | One goal |
| POST | `/api/goals` | Create a goal: `{"title": "...", "why": "..."}` |
| DELETE | `/api/goals/{id}` | Delete a goal, with its check-ins and milestones |
| GET | `/api/goals/{id}/check-ins` | A goal's check-ins, newest week first |
| POST | `/api/goals/{id}/check-ins` | Check in: `{"onTrack": true, "note": "..."}` |
| GET | `/api/goals/{id}/check-ins/search?q=...` | Check-ins closest in meaning to `q` (Oracle and AI only) |
| POST | `/api/goals/{id}/check-ins/reindex` | Add a goal's existing notes to the search |
| GET | `/api/goals/{id}/progress` | Streak, longest streak, on-track percentage |
| GET | `/api/goals/{id}/milestones` | A goal's milestones, January first |
| POST | `/api/goals/{id}/milestones` | Ask the AI for 12 monthly milestones, and save them |
| GET | `/api/goals/{id}/nudge` | This week's nudge from the AI coach |
| GET | `/api/ai/ask?q=...` | Ask the AI model a question |
| GET | `/actuator/health` | `UP` or `DOWN`, with the database check |
| GET | `/hello` | The Day 6 greeting |

## Running the tests

```bash
./mvnw test
```

The tests use an in-memory H2 database and switch AI off, so they need no setup and no secrets.

## Project structure

```
src/main/java/com/techmas/goal_tracker/
├── goal/        # goals: entity, repository, API
├── checkin/     # weekly check-ins, and search by meaning
├── progress/    # streaks and on-track percentage
├── milestone/   # 12 AI-planned milestones, checked before saving
├── coach/       # the weekly nudge: prompt, checks, fallback
├── ai/          # /api/ai/ask
├── web/         # the Thymeleaf pages
└── hello/       # GET /hello
src/main/resources/
├── application.yaml          # local settings (H2, AI off)
├── application-oracle.yaml   # the oracle profile
├── application-ai.yaml       # the ai profile
├── templates/                # goals.html, goal.html, error.html
└── static/style.css
```

## License

Released under the [Universal Permissive License (UPL), Version 1.0](LICENSE.txt).
