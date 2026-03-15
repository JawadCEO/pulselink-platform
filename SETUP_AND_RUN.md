# PulseLink — Setup & Run Guide

## Prerequisites
- IntelliJ IDEA (any edition)
- Java 17 (check: `java -version`)
- Docker Desktop (running)
- Git

---

## STEP 1 — Open in IntelliJ

1. Open IntelliJ → **File → Open**
2. Select the `pulselink-platform` folder (the one with `pom.xml`)
3. IntelliJ will detect Maven → click **"Load Maven Project"** if prompted
4. Wait for indexing to finish (bottom status bar)

---

## STEP 2 — Delete the junk folder

In the Project panel (left side), look for a folder named:
```
{config,controller,domain...}
```
Right-click it → **Delete** → OK. That's a leftover artifact.

---

## STEP 3 — Start Docker services

Open a terminal (inside IntelliJ: View → Tool Windows → Terminal, or use your system terminal):

```bash
# Navigate to project root (where docker-compose.yml is)
cd pulselink-platform

# Start PostgreSQL + Zookeeper + 3 Kafka brokers
docker-compose up -d pulselink-postgres pulselink-zookeeper kafka-broker-1 kafka-broker-2 kafka-broker-3

# Check everything is running
docker ps
```

Wait about 30 seconds for Kafka to fully start. You should see 5 containers running.

---

## STEP 4 — Configure IntelliJ Run Configuration

1. Open `PulseLinkApplication.java`
2. Click the green ▶ button → **"Edit Configurations..."**
3. Set the following:

| Field | Value |
|-------|-------|
| **Main class** | `com.jawad.pulselink.PulseLinkApplication` |
| **Active profiles** | `local` |
| **JVM options** | `-Xmx512m` |

4. Click **Apply → OK**

---

## STEP 5 — Run the application

Click the green ▶ button on `PulseLinkApplication.java`

Watch the console — you should see:
```
Started PulseLinkApplication in X.XXX seconds
```

---

## STEP 6 — Verify it's running

Open browser: http://localhost:8080/actuator/health

Expected response:
```json
{ "status": "UP" }
```

---

## STEP 7 — Test the full API flow

### 7a. Get a JWT token
```bash
curl -s -X POST http://localhost:8080/api/auth/token \
  -H "Content-Type: application/json" \
  -d '{"username":"dr.johnson","password":"PulseLink2024!"}' | jq .
```

Copy the `accessToken` value.

### 7b. Ingest a CRITICAL event
```bash
curl -s -X POST http://localhost:8080/api/v1/events \
  -H "Authorization: Bearer YOUR_TOKEN_HERE" \
  -H "Content-Type: application/json" \
  -d '{
    "patientId": "patient-001",
    "fhirResourceType": "Observation",
    "fhirPayload": "{\"resourceType\":\"Observation\",\"status\":\"final\"}",
    "urgencyLevel": "CRITICAL",
    "targetPhysicianId": "dr-johnson-001"
  }' | jq .
```

### 7c. Check metrics
```bash
curl -s http://localhost:8080/api/v1/events/metrics \
  -H "Authorization: Bearer YOUR_TOKEN_HERE" | jq .
```

### 7d. Check circuit breakers
```bash
curl -s http://localhost:8080/actuator/circuitbreakers | jq .
```

---

## STEP 8 — Run Tests in IntelliJ

### Run all tests:
Right-click `src/test` folder → **Run 'All Tests'**

### Run integration test only:
Open `ClinicalEventIntegrationTest.java` → click ▶ next to the class name

> No Docker needed for tests — they use H2 in-memory DB + embedded Kafka automatically.

---

## STEP 9 — Push changes to GitHub

After making any change:
```bash
git add .
git commit -m "feat: describe your change here"
git push origin main
```

---

## Troubleshooting

| Problem | Fix |
|---------|-----|
| `Connection refused` on port 5432 | Run `docker-compose up -d pulselink-postgres` |
| `Connection refused` on port 9092 | Run `docker-compose up -d kafka-broker-1` |
| Port 8080 already in use | Kill other process or change `server.port` to `8081` |
| Flyway migration error | Run `docker-compose down -v` then `up -d` again (resets DB) |
| Tests fail with Kafka error | Normal — embedded Kafka starts automatically for tests |

---

## Daily Workflow

```bash
# Morning: start services
docker-compose up -d pulselink-postgres kafka-broker-1

# Run app in IntelliJ with profile: local

# Make changes, test, then push:
git add .
git commit -m "feat: your change"
git push origin main

# Evening: stop services
docker-compose down
```
