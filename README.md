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

Out of the box the app saves goals to a local H2 database file, so the steps above are all you need.

To run it against your own Oracle Autonomous Database instead, you add two things that are **not** in this repo, because they hold your credentials: a wallet and a settings file.

**1. Download your wallet**

In the Oracle Cloud console, open your Autonomous Database, choose **Database connection**, and download the wallet. Unzip it to `wallets/goals` in your home folder:

```bash
mkdir -p ~/wallets/goals
unzip ~/Downloads/Wallet_goals.zip -d ~/wallets/goals
```

Check that `~/wallets/goals/tnsnames.ora` exists. Keep the wallet outside the project folder so it can never be committed.

**2. Create `application-oracle.yaml`**

Create `src/main/resources/application-oracle.yaml`, next to `application.yaml`, and paste:

```yaml
spring:
  datasource:
    url: jdbc:oracle:thin:@goals_low?TNS_ADMIN=${user.home}/wallets/goals
    username: LOCAL_DEV
    password: 'your database password'
  h2:
    console:
      enabled: false
```

Change three things to match your database:

- `goals_low`: a service name from your wallet's `tnsnames.ora`. It is your database name followed by `_low`.
- `LOCAL_DEV`: your database user.
- `password`: that user's password.

This file is listed in `.gitignore`, so your password stays on your machine.

**3. Start the app with the `oracle` profile**

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=oracle
```

The startup log should say `The following 1 profile is active: "oracle"`. Goals you add now are saved in Oracle. Leave the profile off to go back to H2.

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
