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
