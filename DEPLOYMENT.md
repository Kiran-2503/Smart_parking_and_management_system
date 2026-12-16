# SmartPark Production Deployment Guide (Docker + Tomcat 10.1 on Render)

This guide documents how to deploy **SmartPark** (`smartpark.war`) to **Render** using the repository's multi-stage `Dockerfile` (Java 21 + Apache Tomcat 10.1) and **Supabase** (Auth + PostgreSQL).

---

## 1. Architecture Overview

- **Build Stage:** `maven:3.9.9-eclipse-temurin-21` compiles Java 21 sources, runs JUnit 5 unit tests, and packages `backend/target/smartpark.war`.
- **Runtime Stage:** `tomcat:10.1-jdk21-temurin` removes default webapps and deploys `smartpark.war` as `ROOT.war` so the application is served directly at `/` (e.g., `https://<your-service>.onrender.com/`).
- **Dynamic Port Binding:** At container startup, Tomcat's `conf/server.xml` connector port `8080` is replaced with Render's injected `PORT` environment variable (`8080` by default for local Docker runs).
- **Frontend Context Path Compatibility:** Both `js/api.js` and `js/auth.js` compute `getBasePath()` dynamically from `window.location.pathname`, so API calls (`/api/...`) and page redirects (`login.html`, `discover.html`, `customer-dashboard.html`, `owner-dashboard.html`, `admin-dashboard.html`) work seamlessly at the root context `/`.

---

## 2. Prerequisites

1. **GitHub Repository:** Ensure your latest code (including `Dockerfile` and `.dockerignore`) is pushed to `https://github.com/Kiran-2503/Smart_parking_and_management_system.git`.
2. **Supabase Project:**
   - Ensure all SQL migrations in `database/migrations/` (`001` through `010`) have been executed in the Supabase SQL Editor.
   - Note your **Supabase Project URL**, **Publishable / Anon Key**, and **PostgreSQL Connection Pooler** credentials (host, port, database, user, password).
   - In **Supabase Authentication → URL Configuration**, add your Render URL (`https://<your-service>.onrender.com`) to **Site URL** and **Redirect URLs**.

---

## 3. Required Environment Variables

Configure these in **Render → Service → Environment** (never commit them to Git):

| Variable | Required | Description |
| --- | --- | --- |
| `SMARTPARK_DB_URL` | Yes | JDBC URL for Supabase PostgreSQL (e.g. `jdbc:postgresql://<host>:5432/postgres?sslmode=require`) |
| `SMARTPARK_DB_USER` | Yes | Supabase PostgreSQL database username |
| `SMARTPARK_DB_PASSWORD` | Yes | Supabase PostgreSQL database password |
| `SMARTPARK_SUPABASE_URL` | Yes | Supabase project URL (e.g. `https://<project-ref>.supabase.co`) |
| `SMARTPARK_SUPABASE_ANON_KEY` | Yes | Supabase publishable/anon key (safe for frontend client initialization) |
| `SMARTPARK_RAZORPAY_KEY_ID` | Optional | Razorpay test/live Key ID (if using Razorpay payments instead of sandbox mode) |
| `SMARTPARK_RAZORPAY_KEY_SECRET` | Optional | Razorpay Key Secret for server-side signature verification |
| `PORT` | Managed by Render | Automatically injected by Render (defaults to `8080` locally) |

> **Security Note:** Never expose `SMARTPARK_DB_PASSWORD`, `SMARTPARK_RAZORPAY_KEY_SECRET`, or any Supabase `service_role` key in frontend code or Git commits.

---

## 4. Deploying on Render

1. Log in to [Render](https://render.com) and click **New + → Web Service**.
2. Connect the GitHub repository: `Kiran-2503/Smart_parking_and_management_system`.
3. Configure the service:
   - **Name:** `smartpark` (or your preferred service name)
   - **Language / Runtime:** `Docker`
   - **Branch:** `main`
   - **Dockerfile Path:** `./Dockerfile`
   - **Health Check Path:** `/api/health`
4. Add all required environment variables from **Section 3** under **Environment Variables**.
5. Click **Create Web Service** and wait for the Docker build and deployment to complete.

---

## 5. Health Checks & Post-Deployment Verification

Once Render reports the service as **Live**, verify these endpoints and pages in order:

1. **Application Health:**
   - `GET https://<your-service>.onrender.com/api/health` → expects HTTP `200` with `{"status":"UP"}`.
2. **Database Connectivity:**
   - `GET https://<your-service>.onrender.com/api/health/database` → expects HTTP `200` with `UP` (confirms HikariCP + Supabase PostgreSQL connectivity).
3. **Database Schema Verification:**
   - `GET https://<your-service>.onrender.com/api/health/schema` → confirms core tables exist.
4. **Auth Configuration:**
   - `GET https://<your-service>.onrender.com/api/auth/config` → confirms `"configured": true` and returns `supabaseUrl` + `supabaseAnonKey`.
5. **Frontend Pages & Workflows:**
   - `/` (`index.jsp`) → loads SmartPark landing gateway and CSS/JS assets.
   - `/discover.html` → loads public parking map and approved facilities.
   - `/facility.html?id=<id>` & `/explorer-3d.html?facilityId=<id>` → loads 3D Three.js floor explorer.
   - `/login.html` & `/register.html` → signs in and redirects to `customer-dashboard.html`, `owner-dashboard.html`, or `admin-dashboard.html` based on profile role.

---

## 6. Local Docker Verification (Optional)

To test the exact production container locally before pushing:

```bash
docker build -t smartpark-prod .
docker run --rm -p 8080:8080 \
  -e PORT=8080 \
  -e SMARTPARK_DB_URL="jdbc:postgresql://<host>:5432/postgres?sslmode=require" \
  -e SMARTPARK_DB_USER="<db-user>" \
  -e SMARTPARK_DB_PASSWORD="<db-password>" \
  -e SMARTPARK_SUPABASE_URL="https://<project-ref>.supabase.co" \
  -e SMARTPARK_SUPABASE_ANON_KEY="<publishable-key>" \
  smartpark-prod
```

Then open `http://localhost:8080/` and `http://localhost:8080/api/health`.
