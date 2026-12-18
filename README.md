# SmartPark – Discover. Explore. Park.

SmartPark is a web-based smart parking management and reservation system that helps drivers discover parking facilities, explore multi-floor layouts in 3D, and manage reservations. It also provides dedicated tools for parking-facility owners and platform administrators.

**Live application:** https://smart-park-ri05.onrender.com

## Overview

Finding a suitable parking space can be difficult when drivers have to compare locations, understand complex parking layouts, and rely on disconnected or manual processes. SmartPark brings parking discovery, facility management, reservations, and entry/exit workflows into one application.

The system supports three roles:

- **Customer:** Discover facilities, explore parking layouts, manage vehicles, reserve slots, make test-mode payments, and review facilities.
- **Owner:** Manage facilities and their building/floor/section/slot structure, configure slot details and pricing, handle parking entry/exit, and view operational information.
- **Administrator:** Review and approve facilities, moderate platform content, and oversee platform activity.

## Features

- Location-based parking facility discovery
- Interactive 3D exploration of buildings, floors, and parking slots
- Vehicle management and vehicle-slot compatibility checks
- Parking slot and pricing management
- Reservation creation, viewing, and cancellation
- Reservation-overlap protection at the database level
- QR/booking-reference based parking entry and exit workflows
- Billing and payment verification flow (gateway configured for testing)
- Customer reviews and facility ratings
- Owner and administrator dashboards
- Parking recommendations using distance, availability, rating, and feature matching
- Indoor route guidance using graph-based shortest-path calculation

> **Availability note:** Slot availability is based on application/database records. The current implementation does not claim live occupancy detection from physical IoT sensors. The payment integration is in test mode and should not be treated as production payment settlement.

## Technology Stack

### Backend
- Java 21
- Jakarta Servlets 6
- Apache Tomcat 10.1
- Maven (WAR packaging)
- JDBC and PostgreSQL
- HikariCP connection pooling
- Nimbus JOSE + JWT for token verification

### Frontend
- HTML5
- CSS3
- Vanilla JavaScript
- Three.js for interactive 3D parking layouts

### Database and authentication
- Supabase PostgreSQL
- Supabase Authentication
- PostgreSQL constraints, transactions, and Row Level Security (RLS)

### Testing and deployment
- JUnit 5
- Docker
- Render

## Architecture

SmartPark follows a layered architecture:

```text
Browser (HTML, CSS, JavaScript, Three.js)
                  |
             HTTP / JSON
                  |
       Authentication Filter
          (JWT and roles)
                  |
         Servlet Controllers
                  |
              Services
         (business rules)
                  |
            Repositories
           (JDBC / HikariCP)
                  |
        Supabase PostgreSQL
```

The browser communicates with the Java backend through HTTP endpoints that exchange JSON. The frontend does not connect directly to PostgreSQL.

### Backend layers

| Layer | Responsibility |
|---|---|
| `model` | Domain entities and enums |
| `dto` | Data-transfer objects for API requests and responses |
| `controller` | Servlet endpoints and HTTP request handling |
| `service` | Application rules and validations |
| `repository` | Database access using JDBC |
| `security` | Authentication and authorization support |
| `config` | Application and database configuration |
| `util` | Shared utility code |

## Important Workflows and Design Decisions

### Reservation workflow
1. The customer selects a facility, slot, vehicle, and reservation period.
2. The service validates the request and reservation duration.
3. The repository checks the slot and persists the reservation within a database transaction.
4. PostgreSQL constraints protect against overlapping reservations, including concurrent requests.

Reservation durations are validated between **15 minutes and 24 hours**.

### Parking entry and exit
The owner/operator verifies a QR pass or booking reference. The backend processes the reservation and parking session, updates the relevant status, and prevents a consumed QR pass from being reused.

### Security
- Supabase Authentication is used for user authentication.
- Protected backend endpoints validate bearer JWTs.
- Role checks restrict customer, owner, and administrator operations.
- PostgreSQL Row Level Security policies provide an additional database access-control layer.
- Credentials and secrets must be supplied through environment variables, never committed to the repository.

### 3D parking layout
Facility owners configure the building and parking structure. Slot position, dimensions, and rotation data are used by the Three.js frontend to render the interactive layout. The 3D view represents configured facility data; it is not a live sensor feed.

## Local Setup

### Prerequisites
- Java JDK 21
- Apache Maven
- Apache Tomcat 10.1
- A configured Supabase PostgreSQL project

### 1. Clone the repository

```bash
git clone https://github.com/Kiran-2503/Smart_parking_and_management_system.git
cd Smart_parking_and_management_system
```

### 2. Configure database environment variables

Configure these environment variables in the environment used to run Tomcat:

| Variable | Description |
|---|---|
| `SMARTPARK_DB_URL` | Supabase PostgreSQL JDBC connection URL |
| `SMARTPARK_DB_USER` | PostgreSQL database user |
| `SMARTPARK_DB_PASSWORD` | PostgreSQL database password |

Use the connection details for your own Supabase project. Do not put credentials in source files or commit them to Git.

### 3. Build the application

From the repository root, run:

```bash
mvn -f backend/pom.xml clean package
```

On Windows, if Maven is installed at a custom path, use its `mvn.cmd` executable.

The build creates:

```text
backend/target/smartpark.war
```

### 4. Deploy to Tomcat

Copy `backend/target/smartpark.war` into the Tomcat 10.1 `webapps` directory and start Tomcat. The application will be available under the `/smartpark` context path unless the WAR is deployed with a different context name.

### 5. Health endpoints

- `GET /api/health` – application health
- `GET /api/health/database` – database configuration/connectivity status

The database health endpoint can report `NOT_CONFIGURED` when database environment variables have not been supplied.

## Project Structure

```text
Smart_parking_and_management_system/
├── backend/
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/com/smartpark/
│       │   │   ├── config/
│       │   │   ├── controller/
│       │   │   ├── dto/
│       │   │   ├── model/
│       │   │   ├── repository/
│       │   │   ├── security/
│       │   │   ├── service/
│       │   │   └── util/
│       │   └── webapp/
│       └── test/
└── README.md
```

## Future Scope

- IoT sensors and camera-based live occupancy detection
- Production payment processing, refunds, and settlement
- SMS and WhatsApp notifications
- Dedicated mobile application
- Predictive parking demand and availability analytics
