# 2027 Goal Tracker App 🎄

A goal-tracking API built with Spring Boot. Part of codebysophy's [**Techmas build**](https://codebysophy.github.io/techmas-2026/).

This repo is built in the open, step by step. Right now it is the starting scaffold: a running Spring Boot app with a single hello endpoint. Goal-tracking features land here as the build progresses.

## Tech stack

- Java 27
- Spring Boot 4.2 (Spring Web MVC)
- Maven (wrapper included, no local Maven install needed)

## Getting started

You need JDK 27 installed.

```bash
git clone https://github.com/codebysophy/goal-tracker.git
cd goal-tracker
./mvnw spring-boot:run
```

The app starts on `http://localhost:8080`.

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

## Try it

```bash
curl http://localhost:8080/hello
# Hello, Techmas! 🎄

curl "http://localhost:8080/hello?name=Sophy"
# Hello, Sophy! 🎄
```

## Endpoints

| Method | Path     | Description                                                  |
| ------ | -------- | ------------------------------------------------------------ |
| GET    | `/hello` | Returns a greeting. Optional `name` query parameter (default `Techmas`). |

## Running the tests

```bash
./mvnw test
```

## Project structure

```
src/main/java/com/techmas/goal_tracker/
├── GoalTrackerApplication.java   # application entry point
└── hello/
    └── HelloController.java      # GET /hello
src/main/resources/
└── application.yaml              # app configuration
```

## License

Released under the [Universal Permissive License (UPL), Version 1.0](LICENSE.txt).
