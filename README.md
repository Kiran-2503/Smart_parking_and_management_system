
# SmartPark – Discover. Explore. Park.

**SmartPark** is an interactive 3D location-based smart parking management and reservation system.

Our goal is to make finding, exploring, and reserving parking spaces easier through location discovery, real-time application-based availability, and interactive 3D parking layouts.

## Technology Stack

- Java 21
- Maven
- Java Servlets and JSP
- HTML, CSS and JavaScript
- Three.js
- Supabase PostgreSQL
- Supabase Authentication

## Core Features

- Location-based parking discovery
- Interactive 3D building and floor exploration
- Parking slot availability
- Vehicle management
- Parking reservations
- Entry and exit management
- Billing and payments
- Owner and admin dashboards
- Reports and analytics

## Documentation

See [PRD.md](PRD.md) for the complete product requirements.

## Project Status

Initial project setup.

## Backend Setup (Java 21 + Maven + Tomcat 10.1)

### 1. Environment Variables
Set the following environment variables before starting Apache Tomcat (never hardcode or commit credentials):

- `SMARTPARK_DB_URL` — Supabase PostgreSQL JDBC URL (e.g., `jdbc:postgresql://<HOST>:<PORT>/<DATABASE>?sslmode=require`)
- `SMARTPARK_DB_USER` — PostgreSQL database user
- `SMARTPARK_DB_PASSWORD` — PostgreSQL database password

If these variables are not set, the application will still start, and `/api/health/database` will safely report `{"status":"NOT_CONFIGURED"}`.

### 2. Build the WAR
```powershell
& "C:\Tools\apache-maven-3.10.3\bin\mvn.cmd" -f backend/pom.xml clean package
```
This produces `backend/target/smartpark.war`.

### 3. Health Endpoints
- `GET /api/health` — Application health (`{"status":"UP", ...}`)
- `GET /api/health/database` — Database connectivity status (`UP`, `DOWN`, or `NOT_CONFIGURED`)
