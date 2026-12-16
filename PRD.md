# SMARTPARK
## Product Requirements Document (PRD)

**Product name:** SmartPark  
**Tagline:** Discover. Explore. Park.  
**Document version:** 1.0  
**Status:** Baseline product specification  
**Project type:** Java-based web application  
**Academic context:** Third-semester Computer Science and Engineering Java OOP project  
**Primary backend language:** Java 21  
**Database platform:** Supabase PostgreSQL  

---

## 1. Executive Summary

SmartPark is a location-based parking discovery, visualization, reservation, and management platform. It helps customers find nearby parking facilities, inspect their layouts through an interactive 3D experience, check individual parking-slot availability, and reserve suitable spaces.

The product supports three primary roles:

1. **Customer** – discovers facilities, explores parking layouts, manages vehicles, and makes reservations.
2. **Parking owner/operator** – registers facilities, manages buildings, floors, slots, pricing, occupancy, and parking operations.
3. **Administrator** – reviews facilities, manages platform users and content, and monitors system-wide activity.

SmartPark's key differentiator is its two-level 3D parking experience:

- A user can open a complete 3D representation of a parking building and inspect its floors.
- Selecting a floor opens a detailed 3D view of that floor, where individual parking slots can be explored and selected.

The 3D experience is developed alongside the core parking functionality, rather than being postponed until the end of the project.

SmartPark is also an academic Java OOP project. Java must implement meaningful application and business logic. The codebase must remain modular, readable, testable, and understandable to the student presenting and defending it.

---

## 2. Product Vision

Make parking easier to discover, understand, reserve, and manage by combining location-based search, clear availability information, interactive 3D parking layouts, and reliable parking operations.

### 2.1 Product promise

A customer should be able to:

1. Find a parking facility near a chosen location.
2. Understand what the facility looks like and which floors it has.
3. Explore a selected floor in 3D.
4. identify a suitable available slot.
5. Review the slot's details and price.
6. Reserve it and later verify entry and exit.

A parking operator should be able to maintain the facility's layout and operational status without needing specialist CAD software.

### 2.2 Product principles

- **Clarity before complexity:** the interface should make parking status and next actions obvious.
- **Visual usefulness:** 3D must help users understand the facility, not merely decorate the application.
- **Reliable booking:** the backend and database, not the browser, determine whether a slot can be reserved.
- **Honest availability:** show the source and freshness of occupancy information where practical. Do not claim sensor-based live tracking unless sensors are actually integrated.
- **Explainable engineering:** Java classes and design decisions must be understandable during academic evaluation.
- **Progressive delivery:** build and test in small vertical slices rather than generating the entire application at once.

---

## 3. Problem Statement

Finding a suitable parking space in busy urban areas can be inconvenient. Drivers may have difficulty discovering nearby parking facilities, comparing their features, understanding the internal layout, and knowing whether a suitable slot is available.

Parking operators may also rely on disconnected or manual processes to manage facilities, slots, bookings, entry and exit records, and revenue.

Many basic parking applications display only a count of available spaces. They do not necessarily help a driver understand where those spaces are located inside a multi-floor building.

SmartPark addresses these problems through a centralized platform that combines facility discovery, floor-level visualization, slot selection, reservation, and parking operations.

---

## 4. Goals and Success Criteria

### 4.1 Product goals

- Enable customers to discover parking facilities by location, locality, or name.
- Present useful facility information before a customer makes a booking.
- Provide a complete 3D building overview and detailed 3D floor exploration.
- Display slot-level availability and vehicle compatibility.
- Support reservation creation, cancellation, and history.
- Support vehicle entry, exit, parking duration, and billing records.
- Give owners tools to configure and operate facilities.
- Give administrators tools to review and monitor the platform.
- Demonstrate meaningful Java OOP, JDBC, SQL, and layered application design.

### 4.2 Minimum success criteria for the academic demonstration

The demonstrable application should allow the team to:

- Sign in using role-appropriate accounts.
- Register or review a parking facility.
- View a facility and its floors.
- Open a 3D building overview and select a floor.
- Open the selected floor's 3D layout.
- Inspect a slot and see its current recorded status.
- Complete a valid reservation.
- Demonstrate that a conflicting reservation is rejected.
- Record a vehicle entry and exit through an authorized flow.
- Calculate a parking charge and create a payment record.
- Show relevant information in customer and owner dashboards.
- Explain the Java classes, OOP concepts, database relationships, and booking flow.

---

## 5. Scope

### 5.1 In scope

- Public landing page and facility discovery.
- Customer, owner/operator, and administrator roles.
- Authentication and profile management.
- Location-based facility search and map view.
- Facility, building, floor, section, and slot management.
- Interactive 3D building overview.
- Interactive 3D floor layouts.
- Slot details and vehicle compatibility.
- Vehicle registration and management.
- Reservations and cancellation.
- Parking entry and exit sessions.
- Billing and payment-record management.
- QR-based reservation verification.
- Customer and owner dashboards.
- Administrative tools.
- Reviews, favourites, amenities, and filters.
- Basic indoor route visualization.
- Analytics and reports.
- Responsive design and accessibility basics.
- Supabase PostgreSQL, Auth, and Storage integration.
- Java backend with JDBC and server-side validation.

### 5.2 Out of scope for the initial release

The following may be considered future extensions, but must not block the initial working product:

- Physical IoT sensors or camera-based occupancy detection.
- Guaranteed real-time occupancy from physical sensors.
- Full CAD/BIM building authoring.
- Automatic generation of accurate 3D buildings from architectural drawings.
- Real-time indoor positioning using Bluetooth beacons or UWB.
- Production payment-gateway settlement and refunds unless separately approved and configured.
- SMS/WhatsApp provider integration.
- Native Android or iOS applications.
- AI-powered predictive parking unless separately scoped.

### 5.3 Demonstration data

Sample facilities, vehicles, bookings, users, and occupancy records may be used during development and demonstration. Sample data must be clearly identified as demonstration data and must not be presented as verified real-world occupancy.

---

## 6. User Roles and Permissions

### 6.1 Customer

A customer can:

- Register, sign in, sign out, and recover access.
- Manage their profile.
- Register and manage their own vehicles.
- Search for facilities by location, locality, or name.
- View facility details, amenities, prices, and recorded availability.
- Explore the building and its floors in 3D.
- Inspect slots and their compatibility.
- Create and cancel reservations according to booking rules.
- View upcoming, active, completed, and cancelled bookings.
- View parking sessions, bills, and payment records.
- View and manage favourites.
- Submit ratings and reviews for eligible facilities.
- View booking QR codes where applicable.

A customer must not be able to edit facility layouts, change occupancy directly, access another customer's private records, or approve facilities.

### 6.2 Parking owner/operator

An owner/operator can:

- Register an owner account.
- Submit a facility for administrator review.
- Manage facilities they own or are assigned to operate.
- Add buildings, floors, sections, and slots.
- Configure vehicle categories, slot features, pricing, and operating hours.
- Configure slot positions and layout data used by the 3D viewer.
- Upload facility photographs and approved 3D assets.
- Update occupancy when authorized.
- View and manage reservations for their facilities.
- Record or verify vehicle entry and exit.
- View parking sessions and payment records for their facilities.
- View facility-level analytics and reports.
- Respond to or review feedback where supported.

An owner must not manage facilities belonging to unrelated owners or access platform-wide administrator functions.

### 6.3 Administrator

An administrator can:

- Access the administrative dashboard.
- Review, approve, reject, suspend, or request changes to facility submissions.
- Manage user and owner accounts according to policy.
- View and manage facilities across the platform.
- Review reported content and moderate reviews.
- Monitor bookings, sessions, and operational summaries.
- View platform-wide analytics.
- Manage platform configuration and supported categories.

Administrator privileges must be assigned through a controlled process. A user must not be able to grant themselves administrator privileges through a public registration form or client-side request.

### 6.4 Authorization rule

Every protected operation must be authorized on the server. Hiding a button in the frontend is not authorization. The Java backend and database access policies must prevent users from performing actions outside their role and ownership scope.

---

## 7. Functional Requirements

Priority definitions:

- **P0 – Essential:** required for a credible end-to-end application.
- **P1 – Important:** expected in the planned product, implemented after the core flow is stable.
- **P2 – Extension:** valuable enhancement that may be deferred if time or complexity requires it.

### 7.1 Public landing page and navigation — P0

The public site should:

- Explain what SmartPark does.
- Provide clear calls to action for finding parking and signing in.
- Introduce the 3D parking experience.
- Present key benefits and supported facilities.
- Provide navigation to sign-in, registration, and relevant information.
- Work on desktop and mobile screen sizes.

### 7.2 Authentication and profile management — P0

- Customer and owner registration.
- Sign-in and sign-out.
- Password recovery.
- Session handling.
- Profile viewing and editing.
- Role-aware routing and navigation.
- Protected routes and API endpoints.
- Administrator account provisioning through a controlled process.

Supabase Auth is the identity provider. The frontend may use the supported Supabase Auth client flow, but the Java backend must validate the access token before trusting the caller's identity. Never trust a user ID or role supplied only in a request body.

### 7.3 Location-based parking discovery — P0

Customers should be able to:

- Search by facility name or locality.
- Use their current location after granting browser permission.
- Search around a selected location if location permission is denied.
- View facilities on a map.
- View facilities in a corresponding list.
- Open a facility detail view.
- Filter facilities by vehicle category, price range, covered parking, EV charging, accessibility, and other supported amenities.
- View distance where a valid location calculation is available.

The map implementation may use Leaflet with an appropriate tile provider or Google Maps if credentials and project configuration are available. The chosen provider and its usage limits must be documented.

The system must provide a useful manual search fallback if location access is unavailable.

### 7.4 Facility and building management — P0

A facility record should support:

- Facility name and description.
- Address and locality.
- Latitude and longitude, when available.
- Contact and operating information.
- Owner association.
- Approval status.
- Facility photographs.
- Amenities.
- Pricing configuration.
- Buildings associated with the facility.

A facility may contain one or more buildings. A building may contain multiple floors. The data model must not assume that every facility is a single building.

Facility publication must depend on the configured approval workflow.

### 7.5 Floors, sections, and parking slots — P0

Owners/operators should be able to:

- Create and edit floors.
- Create sections or zones within floors.
- Add, update, disable, or remove slots where no active record prevents the operation.
- Assign unique slot codes within the relevant facility or floor scope.
- Set slot type and supported vehicle categories.
- Set pricing or associate a pricing rule.
- Mark slots as accessible, covered, EV-compatible, or otherwise specially equipped.
- Define slot positions and dimensions for the 2D/3D layout.
- Set a slot to maintenance or unavailable.

Suggested slot statuses:

- `AVAILABLE`
- `OCCUPIED`
- `RESERVED`
- `MAINTENANCE`
- `OUT_OF_SERVICE`

The backend must define valid state transitions. A slot must not be marked available if it has an active parking session or a reservation that currently blocks availability.

### 7.6 Interactive 3D parking experience — P0 signature feature

This is a central product requirement and must be developed alongside the core modules.

#### A. Building overview

When a customer opens a facility's 3D explorer, the application should display a 3D representation of the selected parking building.

Expected interactions:

- Rotate/orbit the camera.
- Zoom in and out.
- Pan where appropriate.
- Select a floor.
- See the relationship between the building and its floors.
- Return to facility details or map results.

The building model may be a stylized architectural representation for the first release. It does not need to be a photorealistic engineering model, but it must be clear, polished, and navigable.

#### B. Floor selection

- Display available floors using clear floor controls.
- Selecting a floor opens its detailed 3D floor view.
- Clearly identify the selected floor.
- Allow users to switch between floors without losing the facility context.
- Show a loading or fallback state if a floor model is unavailable.

#### C. Detailed 3D floor view

The selected floor must show its parking layout with individual slots.

Expected interactions:

- Rotate and zoom the floor model.
- Select an individual slot.
- Highlight a slot on hover.
- Show a selected-state outline or other clear visual treatment.
- Display a details panel for the selected slot.
- Provide a clear way to return to the building overview or select another floor.

Slot details should include, where applicable:

- Slot identifier.
- Availability status.
- Compatible vehicle categories.
- Price or pricing rule.
- Floor and section.
- Relevant amenities, such as EV charging or accessibility.
- Reservation action if the slot is eligible.

#### D. Slot visualization

The default visual status mapping should be:

| Status | Suggested visual |
|---|---|
| Available | Green |
| Occupied | Red |
| Reserved | Amber/yellow |
| Maintenance | Grey |
| Out of service | Muted/dark grey |

Color must not be the only way to communicate status. Provide labels, icons, tooltips, or accessible text so the meaning remains clear.

Occupied slots may display suitable vehicle models. Vehicle models should be optimized and should not make the scene unnecessarily heavy.

#### E. 3D asset and layout strategy

- Start with a small number of reusable, configurable facility/floor templates.
- Store layout metadata separately from visual assets.
- Keep slot identifiers and positions linked to database records.
- Use optimized models and textures.
- Load only the assets needed for the selected facility/floor where practical.
- Provide a simplified 2D floor layout or list fallback if WebGL is unavailable or the device cannot render the 3D scene.
- Do not require owners to use professional CAD tools.

#### F. Technical implementation

Use Three.js for the browser-based 3D viewer. The 3D frontend is responsible for rendering and interaction; Java remains responsible for authoritative slot data, permissions, reservations, and business rules.

The frontend must never decide that a slot is successfully reserved merely because it was clicked or visually highlighted. It must submit the reservation request to the Java backend and display the backend result.

### 7.7 Vehicle management — P0

Customers can:

- Add one or more vehicles.
- Edit their own vehicle details.
- Select a vehicle for a reservation.
- View their vehicle history where supported.

Vehicle information may include:

- Vehicle registration number.
- Vehicle category.
- Make/model, where useful.
- Color, where useful.
- EV indicator, where relevant.

Vehicle registration details are private and must only be visible to the vehicle owner and authorized facility staff/admins when needed for operations. Do not expose full registration details publicly.

### 7.8 Reservation management — P0

Customers can:

- Select a facility.
- Select a date and time window, if time-based booking is enabled.
- Select a compatible slot.
- Review booking details and estimated charges.
- Confirm a reservation.
- View booking confirmation and reference.
- Cancel a reservation according to cancellation rules.
- View booking history.

Reservation processing must:

1. Authenticate the caller.
2. Validate the facility, slot, vehicle, and requested time.
3. Check slot compatibility.
4. Check the slot's current status and overlapping reservations.
5. Apply the configured reservation rules.
6. Create the reservation atomically.
7. Update or derive availability consistently.
8. Return a clear success or failure response.

**Double-booking prevention is mandatory.** The server and database must protect against two users reserving the same slot for overlapping time windows. A client-side availability check alone is insufficient.

The implementation should use an appropriate database transaction and, where suitable, database constraints or locking. The exact concurrency strategy must be documented and tested.

### 7.9 Parking entry and exit — P0

Authorized owners/operators or staff can:

- Find a reservation or validate a walk-in vehicle.
- Record entry.
- Create or activate a parking session.
- Associate the session with the facility, slot, vehicle, and customer where known.
- Record exit.
- Calculate duration.
- Calculate the applicable charge.
- Close the session.
- Update slot availability consistently.

A slot with an active parking session must not be treated as available.

### 7.10 Billing and payment records — P0

- Calculate charges from the facility's configured pricing rules.
- Support the agreed initial pricing model, such as hourly or fixed-duration rates.
- Record the bill amount and calculation inputs.
- Maintain payment status and payment reference.
- Display receipts or bill summaries.
- Allow customers to view their own payment records.
- Allow authorized owners/operators to view records for their facilities.

The initial release may use a clearly labelled demonstration payment flow or record payments made externally. Do not claim that a real payment gateway is integrated unless it has been configured, tested, and verified.

### 7.11 QR-based entry and exit — P1

- Generate a unique QR code or secure booking token for an eligible reservation.
- Allow authorized staff to scan or enter the token.
- Validate that the token belongs to a valid booking.
- Reject invalid, expired, cancelled, or already-consumed tokens as appropriate.
- Record the verification event.
- Use the normal entry/exit business logic after successful verification.

QR contents must not expose unnecessary personal information. Prefer a random, unguessable reference that the backend validates.

### 7.12 Customer dashboard — P0

The customer dashboard should show:

- Upcoming reservations.
- Active parking sessions.
- Recent booking history.
- Registered vehicles.
- Favourite facilities.
- Payment and receipt history.
- Relevant notifications.
- Quick access to parking discovery.

The dashboard must show only the authenticated customer's data.

### 7.13 Owner/operator dashboard — P0

The owner dashboard should show:

- Facilities managed by the owner.
- Total slots.
- Available, occupied, reserved, and unavailable slots.
- Current parking sessions.
- Upcoming reservations.
- Recent operational activity.
- Revenue summaries, where payment records exist.
- Quick links to manage facilities, floors, slots, and pricing.

All counts and charts must be based on database records, not hardcoded demonstration values in the production UI.

### 7.14 Administrator dashboard — P1

- Platform-wide facility and user summaries.
- Pending facility approvals.
- Facility and owner management.
- Review moderation.
- Booking and session summaries.
- Platform-level reports.
- Audit-relevant administrative actions.

### 7.15 Reviews and ratings — P1

- Customers may submit a rating and review for an eligible facility.
- The system should define whether a completed reservation/session is required before reviewing.
- Customers may edit or delete their own review according to policy.
- Administrators may moderate reported or inappropriate content.
- Average rating must be calculated from stored reviews.

### 7.16 Favourites — P1

- Customers can add or remove facilities from their favourites.
- Favourite facilities appear in the customer dashboard.
- A customer must not view or edit another customer's favourites.

### 7.17 Indoor parking navigation — P1

- Highlight the selected slot on the floor layout.
- Show a predefined route from the entrance or a configured starting point to the slot.
- Display directional markers or a highlighted path.
- Support floor-specific route data.

Initial navigation is a visual route on a known floor layout. It is not real-time indoor positioning and must not be represented as such.

### 7.18 EV charging and special facilities — P1

Support facility and/or slot filters for:

- EV charging.
- Accessible parking.
- Covered parking.
- Two-wheeler parking.
- Family or priority parking, if the facility offers it.
- Other owner-configured amenities.

The application must distinguish a facility-level amenity from a specific slot capability.

### 7.19 Notifications — P1

In-app notifications may cover:

- Reservation confirmation.
- Reservation cancellation.
- Upcoming reservation reminder.
- Parking session started or completed.
- Payment record updated.
- Facility approval status.

External email, SMS, or messaging notifications are optional integrations and must be explicitly configured before being described as operational.

### 7.20 Parking layout designer — P1

Owners/operators should be able to configure a floor layout using a structured interface.

Initial capabilities:

- Create a floor.
- Define floor dimensions or a supported template.
- Add sections/zones.
- Add slots.
- Assign slot identifiers and categories.
- Set slot positions and orientation.
- Preview the 2D/3D result.
- Save the layout.

This is a guided layout configuration tool, not a full CAD application. Layout edits must not silently invalidate active reservations or sessions.

### 7.21 Analytics and reports — P1

Facility-level reports may include:

- Occupancy trends.
- Revenue summaries based on recorded payments.
- Booking counts.
- Peak usage periods.
- Floor-wise utilization.
- Vehicle category distribution.
- Parking session duration summaries.

Platform-level analytics are restricted to administrators. Owners may only view analytics for facilities they manage.

Reports must distinguish actual recorded values from estimates or sample data.

---

## 8. User Journeys

### 8.1 Customer: discover and reserve a slot

1. Customer opens SmartPark.
2. Customer signs in or continues to public facility discovery where permitted.
3. Customer searches by location or locality.
4. Customer views matching facilities on a map and list.
5. Customer opens a facility.
6. Customer launches the 3D building overview.
7. Customer selects a floor.
8. The detailed 3D floor layout loads.
9. Customer selects a slot.
10. Slot details and vehicle compatibility are displayed.
11. Customer chooses a registered vehicle and booking time.
12. Customer reviews the booking.
13. Customer confirms the reservation.
14. Java backend validates and creates the reservation atomically.
15. Customer receives a booking reference and confirmation.

### 8.2 Owner: configure a parking facility

1. Owner registers and signs in.
2. Owner submits facility details.
3. Administrator reviews the submission.
4. Once approved, the facility becomes eligible for publication.
5. Owner creates buildings and floors.
6. Owner creates sections and slots.
7. Owner configures slot properties and pricing.
8. Owner arranges slot positions using the layout designer.
9. Owner previews the floor representation.
10. Owner publishes or updates the facility according to permissions.

### 8.3 Staff/operator: record entry and exit

1. Authorized staff finds a reservation or verifies a QR token.
2. Backend validates the booking and facility scope.
3. Staff records vehicle entry.
4. Backend creates or activates a parking session.
5. The slot is recorded as occupied.
6. Staff records exit.
7. Backend calculates duration and charges.
8. Session is closed and payment status is recorded as applicable.
9. The slot becomes available only when no other blocking reservation or session applies.

### 8.4 Administrator: approve a facility

1. Administrator opens pending facility submissions.
2. Administrator reviews owner and facility details.
3. Administrator approves, rejects, or requests changes.
4. Backend records the decision and relevant metadata.
5. Owner can view the submission status.
6. Approved facility becomes eligible for customer discovery.

---

## 9. UI/UX and Visual Design Specification

### 9.1 Overall design direction

SmartPark must look like a deliberately designed mobility/urban-infrastructure product, not a generic AI-generated dashboard template.

The visual design must be polished, distinctive, usable, and consistent. It must avoid overused visual clichés such as excessive purple/blue neon gradients, random glowing cards, decorative blobs, emoji-heavy navigation, and repetitive card grids.

### 9.2 Hybrid visual identity

Different product areas use different visual treatments while sharing typography, spacing, iconography, and brand rules.

#### A. Public website — light, premium, editorial

- Spacious layouts.
- Warm white or soft neutral backgrounds.
- Graphite text.
- Carefully selected architectural or parking imagery.
- Strong typography and clear hierarchy.
- Restrained accent colors.
- Refined transitions and hover states.

#### B. Customer dashboard — light, clear, map-focused

- Clear map/list discovery.
- Obvious availability and pricing.
- Simple booking flow.
- Useful summaries and quick actions.
- Clean surfaces and readable data.
- Responsive layout.

#### C. Owner and administrator dashboards — professional and information-rich

- Structured navigation.
- Strong data hierarchy.
- Compact but readable tables and charts.
- Consistent status labels.
- Clear operational actions.
- Avoid decorative elements that compete with important information.

#### D. 3D parking explorer — dark architectural environment

- Graphite/charcoal environment.
- Realistic or carefully stylized architectural forms.
- Restrained lighting.
- Clearly visible slot-status indicators.
- Legible controls and information panels.
- Strong contrast between model, selected slot, and surrounding interface.

The dark 3D environment must remain usable and must not become a neon arcade aesthetic.

### 9.3 Color system

Use a restrained palette based on:

- Graphite and charcoal for dark surfaces and primary text.
- Warm white and soft neutral grey for light surfaces.
- Concrete/stone-inspired neutrals for supporting surfaces.
- A carefully selected green for available/success states.
- Amber for reserved or attention states.
- Red for occupied or destructive/error states.
- Muted grey for unavailable or maintenance states.

Define reusable design tokens for colors, spacing, typography, borders, shadows, radii, and interaction states. Do not scatter arbitrary hex values throughout the CSS.

Status colors must be paired with text, icons, or accessible labels.

### 9.4 Typography and iconography

- Use a modern, readable font family with appropriate fallback fonts.
- Establish consistent heading, body, label, and numeric styles.
- Use one consistent icon library/style, such as Lucide.
- Do not use emojis as interface icons.
- Do not mix unrelated icon styles.
- Icons must have accessible labels where their meaning is not obvious.

### 9.5 Interaction and motion

The interface should include meaningful interactions such as:

- Navigation hover and active states.
- Subtle facility-card hover elevation or image treatment.
- Button hover, focus, pressed, disabled, and loading states.
- Smooth panel and modal transitions.
- Tooltips for complex controls.
- Interactive charts and map markers.
- Slot hover highlighting and selected states.
- Smooth floor switching where practical.
- Loading skeletons or clear progress states.
- Toasts or inline feedback for completed and failed actions.

Motion must be restrained, purposeful, and performant. Respect reduced-motion preferences where practical.

### 9.6 Backgrounds and visual depth

Backgrounds should not be plain by default, but decorative treatment must remain subtle and intentional. Appropriate techniques include:

- Carefully selected architectural photography.
- Soft neutral surface layering.
- Subtle grid or blueprint references in relevant contexts.
- Low-contrast texture.
- Depth through spacing, borders, and shadows.
- Map and floor-plan details where they support the content.

Do not use large distracting gradients or decorative backgrounds that reduce text contrast.

### 9.7 Responsive design

The application should support:

- Desktop and laptop layouts.
- Tablet layouts.
- Mobile browser layouts for core customer journeys.

The 3D viewer should adapt to smaller screens, with touch-friendly controls and a usable fallback. Administrative data tables may use responsive scrolling or alternate compact layouts.

### 9.8 Quality bar

Before accepting a screen, review:

- Alignment and spacing consistency.
- Typography hierarchy.
- Color contrast.
- Empty, loading, error, and success states.
- Hover, focus, and disabled states.
- Responsive behavior.
- Keyboard usability for important controls.
- Whether visual effects interfere with performance or comprehension.

Do not consider a page complete merely because it renders.

---

## 10. Technology Stack and Technical Constraints

### 10.1 Backend

- Java 21.
- Maven.
- Java Servlets and JSP, hosted on Apache Tomcat.
- JDBC for PostgreSQL access.
- A clear separation between request handling, business logic, and data access.

The implementation should use a manageable architecture suitable for a student project. Do not introduce Spring Boot or additional frameworks unless the project owner explicitly approves a change to this PRD.

### 10.2 Frontend

- HTML5.
- CSS3.
- Vanilla JavaScript.
- Three.js for 3D rendering.
- Leaflet or Google Maps for geographic discovery.
- A consistent icon library such as Lucide.

Do not use React, Angular, Vue, or TypeScript.

### 10.3 Database, authentication, and storage

- Supabase PostgreSQL for relational data.
- Supabase Auth for identity and authentication.
- Supabase Storage for facility photographs, 3D assets, and other approved files.

Use JDBC from the Java backend for database operations. Keep database connection credentials on the server. The exact Supabase connection method (direct connection or an appropriate pooler) must be selected based on the deployment environment and documented.

### 10.4 Development and source control

- Google Antigravity as the AI-assisted development environment.
- Git and the existing GitHub repository for version control.
- Maven for backend dependency management.
- A documented local development and deployment process.

### 10.5 Architecture overview

**Browser / Presentation**
- HTML, CSS, JavaScript.
- Supabase Auth client flow where appropriate.
- Map interface.
- Three.js 3D viewer.

**Java web/application layer**
- Servlets and request validation.
- Access-token verification.
- Role and ownership authorization.
- Business services.
- Transaction coordination.

**Data access layer**
- JDBC.
- DAO/repository classes.
- Prepared statements.
- Connection management.
- Transaction handling.

**Supabase services**
- PostgreSQL.
- Auth.
- Storage.

### 10.6 Authentication flow

The intended flow is:

1. User authenticates using Supabase Auth.
2. The frontend receives an access token.
3. The frontend sends the token as a bearer token to protected Java endpoints.
4. Java validates the token using the supported Supabase JWT verification mechanism for the project's signing-key configuration.
5. Java derives the authenticated user identity from the verified token.
6. Java checks the user's role and resource ownership.
7. Java performs the requested operation.
8. Java returns a controlled response.

Do not trust a user ID, role, or ownership claim supplied only by the browser.

The token verification implementation must follow the current Supabase project configuration. Do not hardcode assumptions about signing algorithms or keys.

### 10.7 Database access and Row Level Security

- Never place database passwords or Supabase secret/service-role keys in browser code.
- Keep credentials in environment variables or an appropriate server-side secret configuration.
- Do not commit `.env` files or credentials to GitHub.
- Enable and configure Row Level Security for tables exposed through Supabase client APIs.
- Use least-privilege database credentials.
- Ensure Java server operations enforce role and ownership rules.
- Document which operations are performed through Java JDBC and which, if any, are performed directly through Supabase client APIs.

Do not assume that RLS automatically protects a privileged direct database connection. The application must enforce authorization in the correct layer.

---

## 11. Proposed Data Model

The final SQL schema must be reviewed before application-wide implementation. The following is the proposed logical model, not a requirement to create every table with these exact names if a justified design improvement is approved.

### 11.1 Core entities

| Entity | Purpose |
|---|---|
| `profiles` | Application profile and role information linked to Auth identity |
| `parking_facilities` | Facility details, location, owner, and approval status |
| `parking_buildings` | Buildings within a facility |
| `parking_floors` | Floors within a building |
| `parking_sections` | Zones or sections within a floor |
| `parking_slots` | Individual parking spaces and their properties |
| `vehicles` | Customer vehicles |
| `reservations` | Slot reservations and time windows |
| `parking_sessions` | Actual parking entry/exit sessions |
| `pricing_rules` | Facility pricing configuration |
| `payments` | Payment records and status |
| `reviews` | Customer ratings and feedback |
| `favourites` | Customer-saved facilities |
| `facility_amenities` | Facility-level amenities |
| `slot_amenities` | Slot-specific capabilities where needed |
| `notifications` | In-app notification records |
| `qr_tokens` | Secure booking verification references |
| `layout_assets` | References to 3D models or related layout assets |
| `layout_elements` | Slot/section positions and layout metadata |

### 11.2 Relationship expectations

- One Auth user has one application profile.
- One owner may manage multiple facilities.
- One facility may contain multiple buildings.
- One building contains multiple floors.
- One floor contains multiple sections.
- One section contains multiple slots.
- One customer may register multiple vehicles.
- One vehicle may be associated with multiple reservations over time.
- One reservation belongs to a customer, facility, slot, and selected vehicle where applicable.
- One parking session belongs to a facility and slot, and may be associated with a reservation and vehicle.
- Payment records reference the relevant booking/session or bill.
- Reviews and favourites are associated with users and facilities.

### 11.3 Data integrity

The schema must include:

- Primary keys.
- Foreign keys.
- Appropriate `NOT NULL`, `UNIQUE`, and `CHECK` constraints.
- Indexes for common lookups.
- Creation and update timestamps.
- Consistent status values.
- Appropriate deletion rules.
- Transaction-safe reservation operations.

The schema must define how overlapping time reservations are prevented. Evaluate database-supported constraints and transaction/locking strategies appropriate to the selected PostgreSQL design.

### 11.4 Suggested status values

Facility approval status may include:

- `PENDING`
- `APPROVED`
- `REJECTED`
- `SUSPENDED`
- `CHANGES_REQUESTED`

Reservation status may include:

- `PENDING`
- `CONFIRMED`
- `CANCELLED`
- `EXPIRED`
- `COMPLETED`

Parking session status may include:

- `ACTIVE`
- `COMPLETED`
- `CANCELLED`

Payment status may include:

- `PENDING`
- `PAID`
- `FAILED`
- `REFUNDED`
- `NOT_REQUIRED`

Use consistent enum/check-constraint or lookup-table strategy and document the choice.

### 11.5 3D layout data

The 3D model must be linked to database-backed facility, building, floor, section, and slot records.

Layout metadata should include, as needed:

- Model or template reference.
- Floor identifier.
- Slot identifier.
- Position coordinates.
- Rotation/orientation.
- Dimensions or supported slot type.
- Section association.
- Asset version or layout revision.

The 3D viewer must not rely on hardcoded slot status as its source of truth. It should obtain current authorized facility/layout/slot data from the backend.

---

## 12. Core Business Rules

1. A customer can manage only their own profile and vehicles.
2. A customer can view only their own private bookings, sessions, and payment records.
3. An owner can manage only facilities they own or are assigned to operate.
4. An owner cannot approve their own facility unless a separately approved policy explicitly permits it.
5. Only administrators can perform platform-level administration.
6. A reservation must use a slot compatible with the selected vehicle.
7. A slot cannot have conflicting confirmed reservations for overlapping time windows.
8. A slot with an active parking session cannot be reserved as available.
9. Reservation creation must be atomic.
10. Cancellation must follow the configured cancellation policy.
11. Entry must be associated with a valid reservation or an explicitly supported walk-in flow.
12. Exit must close the correct active session.
13. Charges must be calculated by server-side Java logic using the applicable pricing rule.
14. Payment records must not be treated as proof of gateway settlement unless a real gateway confirms the transaction.
15. Only authorized staff/operators can update occupancy through operational workflows.
16. The 3D viewer reflects recorded system status; it does not independently determine real-world occupancy.
17. Layout changes must not silently invalidate active bookings or parking sessions.
18. QR tokens must be unguessable, validated server-side, and protected against replay where appropriate.

---

## 13. Java OOP and Academic Requirements

Java OOP is a core academic requirement, not a decorative addition.

### 13.1 Required concepts

Demonstrate the following where they genuinely fit the domain:

- Classes and objects.
- Encapsulation.
- Inheritance.
- Abstraction.
- Interfaces.
- Polymorphism.
- Constructors and method overloading where useful.
- Method overriding.
- Exception handling.
- Collections and generics.
- JDBC and SQL.
- Layered design and separation of concerns.

Do not force every concept into every module. Avoid inheritance trees or design patterns added only to make the project appear more advanced.

### 13.2 Candidate domain classes

Potential domain classes include:

- `User`
- `Customer`
- `ParkingOwner`
- `Admin`
- `Vehicle`
- `ParkingFacility`
- `ParkingBuilding`
- `ParkingFloor`
- `ParkingSection`
- `ParkingSlot`
- `Reservation`
- `ParkingSession`
- `PricingRule`
- `Payment`
- `Review`

These are candidates. The final class model must be designed after the requirements and relationships are reviewed.

### 13.3 Candidate service classes

Potential business services include:

- `ReservationService`
- `AvailabilityService`
- `ParkingSessionService`
- `BillingService`
- `FacilityService`
- `VehicleService`
- `AuthenticationService` or token-verification support
- `QrVerificationService`
- `AnalyticsService`

### 13.4 Candidate data-access classes

Potential DAO/repository classes include:

- `UserDao`
- `FacilityDao`
- `ParkingSlotDao`
- `VehicleDao`
- `ReservationDao`
- `ParkingSessionDao`
- `PaymentDao`

Use prepared statements and close JDBC resources safely. Avoid SQL string concatenation with user-controlled values.

### 13.5 Explanation standard for every Java module

For every important Java file/class/method, maintain an explanation covering:

1. What it is.
2. Why it is needed.
3. Its attributes and data types.
4. Its constructor and methods.
5. How it works.
6. Which part of SmartPark uses it.
7. Which OOP concept it demonstrates.
8. Why this design was selected.
9. What alternative could have been used.
10. Likely faculty viva questions and clear answers.

The student must be able to explain the code without depending on Antigravity to answer basic questions.

---

## 14. Non-Functional Requirements

### 14.1 Security

- Verify authentication tokens server-side.
- Enforce role and ownership authorization.
- Validate all input on the server.
- Use prepared SQL statements.
- Protect secrets and database credentials.
- Configure RLS correctly for exposed Supabase tables.
- Prevent unauthorized access to personal and operational records.
- Protect QR verification against guessing and replay.
- Avoid exposing sensitive vehicle registration information.
- Log security-relevant failures without logging passwords, tokens, or secrets.

### 14.2 Performance

- Keep common API requests efficient.
- Add indexes for frequently queried columns.
- Avoid loading all facilities, slots, or 3D assets at once.
- Optimize 3D geometry, textures, and model size.
- Load a selected floor's assets when needed.
- Provide loading and fallback states.
- Avoid excessive animation and unnecessary network requests.

### 14.3 Reliability and consistency

- Use database transactions for multi-step critical operations.
- Prevent double booking.
- Maintain consistent slot, reservation, and session state.
- Handle database and network errors gracefully.
- Avoid reporting success before the backend confirms the operation.

### 14.4 Usability and accessibility

- Use clear labels and understandable error messages.
- Provide keyboard focus states for interactive controls.
- Maintain suitable color contrast.
- Do not rely on color alone for slot status.
- Use accessible labels for icon-only controls.
- Support reduced motion where practical.
- Provide a non-3D fallback for devices that cannot render WebGL.

### 14.5 Maintainability

- Use meaningful package, class, method, and variable names.
- Keep responsibilities separated.
- Avoid giant servlet classes and monolithic JavaScript files.
- Centralize configuration.
- Document environment setup.
- Keep schema and seed scripts under version control.
- Record implementation decisions.

---

## 15. Error Handling and Edge Cases

The application must handle at least the following:

- Location permission denied.
- No facilities found.
- Facility has no published 3D model.
- WebGL is unavailable.
- Floor layout is missing or invalid.
- Slot status changes while a customer is viewing it.
- Two customers attempt to reserve the same slot.
- Customer selects an incompatible vehicle.
- Reservation expires or is cancelled.
- Customer attempts to cancel an ineligible reservation.
- Invalid or already-used QR token.
- Vehicle entry is attempted for an invalid booking.
- Exit is attempted when no active session exists.
- Database connection fails.
- User session expires.
- User attempts an unauthorized operation.
- Owner attempts to modify another owner's facility.
- A layout change conflicts with active bookings or sessions.
- Payment operation fails or remains pending.

Errors should be logged appropriately and shown to users in clear, non-sensitive language.

---

## 16. Testing and Acceptance Criteria

### 16.1 Authentication and authorization

- A customer can register and sign in.
- An owner can register and sign in.
- An administrator account can access administrator-only functionality.
- A customer cannot access owner/admin endpoints.
- An owner cannot modify another owner's facility.
- A user cannot access another customer's private records.
- Expired or invalid access tokens are rejected.

### 16.2 Discovery and facility management

- Search returns matching facilities.
- Location search works when permission is granted.
- Manual locality search works when permission is denied.
- Facility details show the correct stored information.
- Only eligible/approved facilities are publicly discoverable.
- Owners can manage only authorized facilities.

### 16.3 3D explorer

- Building overview loads for a configured facility.
- User can rotate and zoom.
- Floor selection opens the correct floor.
- The detailed floor view shows the correct slots.
- Slot hover and selection states work.
- Slot details match backend data.
- Status changes are reflected after refresh or supported update.
- A missing model or unavailable WebGL results in a usable fallback.

### 16.4 Reservations

- A valid reservation succeeds.
- An incompatible vehicle is rejected.
- An unavailable slot is rejected.
- An overlapping reservation is rejected.
- Concurrent booking attempts do not create conflicting confirmed reservations.
- Cancellation updates the relevant records and availability.
- A customer cannot view or cancel another customer's reservation.

### 16.5 Entry, exit, and billing

- Valid entry creates or activates a parking session.
- Invalid entry is rejected.
- Exit closes the correct active session.
- Duration is calculated correctly.
- Charge calculation follows the configured pricing rule.
- The slot becomes available only when operational rules permit it.
- Payment status is accurately represented.

### 16.6 UI quality

- Public, customer, owner, and admin areas follow the hybrid design system.
- Hover, focus, active, disabled, loading, and error states are present.
- Core journeys work at desktop and mobile widths.
- No placeholder buttons are presented as functional.
- No fake analytics are presented as actual operational data.
- No unnecessary emoji-based interface elements are used.

### 16.7 Definition of done

A feature is complete only when:

- The agreed behavior is implemented.
- Frontend and backend are integrated.
- Database persistence works.
- Validation and authorization are tested.
- Important edge cases are handled.
- The UI has loading, empty, success, and error states where relevant.
- The feature has been manually tested.
- Relevant Java code is explained.
- Documentation is updated.
- No known critical defect remains for that feature.

---

## 17. Delivery Roadmap

The 3D experience must progress in parallel with the core application. The roadmap is organized into vertical slices so that each phase produces a working, testable result.

### Phase 0 — Repository and environment audit

- Inspect the existing GitHub repository.
- Inspect the current project files and branches.
- Confirm Java and Maven versions.
- Confirm Tomcat setup.
- Review the existing Supabase project configuration without exposing secrets.
- Identify existing database objects, if any.
- Document the local run process.
- Confirm deployment assumptions.
- Do not overwrite or delete existing work without review.

**Exit criteria:** a verified project baseline and an agreed implementation plan.

### Phase 1 — Product foundation and design system

- Establish application structure.
- Define routing/navigation.
- Create reusable UI tokens and components.
- Implement the public landing page.
- Implement responsive application shell.
- Establish light and dark visual contexts according to the hybrid design.
- Create empty/loading/error patterns.

**Exit criteria:** coherent visual foundation and navigable application shell.

### Phase 2 — Database, authentication, and Java foundation

- Finalize ER model and SQL schema.
- Configure Supabase Auth.
- Configure server-side token verification.
- Configure secure JDBC connectivity.
- Implement profile and role handling.
- Establish servlet, service, and DAO layers.
- Add exception and response handling.

**Exit criteria:** authenticated requests reach Java endpoints securely and authorized data can be read/written.

### Phase 3 — Facility discovery and core facility data

- Implement facility registration and approval.
- Implement buildings, floors, sections, and slots.
- Implement location/locality search.
- Implement map/list discovery.
- Implement facility detail pages.
- Implement owner facility management.

**Exit criteria:** a customer can discover a real database-backed facility and inspect its details.

### Phase 4 — 3D explorer foundation (parallel signature track)

- Build the Three.js scene foundation.
- Create a reusable building overview template.
- Implement camera controls.
- Implement floor selection.
- Create a detailed 3D floor template.
- Link slot meshes to database slot identifiers.
- Implement hover, selection, and slot detail panel.
- Load status from backend data.
- Add 2D/list fallback.

**Exit criteria:** a customer can open a building, select a floor, select a slot, and see the correct database-backed slot details.

### Phase 5 — Vehicles, reservations, and availability

- Implement vehicle management.
- Implement availability checks.
- Implement reservation creation and cancellation.
- Implement transaction-safe double-booking prevention.
- Integrate reservation status with the 3D explorer.
- Implement customer booking dashboard.

**Exit criteria:** an end-to-end reservation can be completed and conflicting bookings are rejected.

### Phase 6 — Parking operations, QR, and billing

- Implement entry and exit.
- Implement parking sessions.
- Implement duration and pricing calculation.
- Implement bill/payment records.
- Implement QR verification.
- Connect session state to slot availability.

**Exit criteria:** a booking can progress through operational entry, parking, exit, and billing records.

### Phase 7 — Owner/admin and advanced functionality

- Complete owner dashboard.
- Complete administrator dashboard.
- Add layout configuration tools.
- Add analytics and reports.
- Add reviews and favourites.
- Add amenities and EV filters.
- Add notifications.
- Add indoor route visualization.

**Exit criteria:** role-specific management and agreed P1 features work with persisted data.

### Phase 8 — Quality, documentation, and demonstration

- Functional and edge-case testing.
- Security and authorization review.
- Responsive UI review.
- 3D performance optimization.
- Fix critical defects.
- Prepare architecture and ER diagrams.
- Prepare Java class explanations.
- Prepare project report and presentation.
- Prepare demo data and demonstration sequence.
- Prepare likely viva questions and answers.

**Exit criteria:** a stable demonstrable application and a student who can explain its design and implementation.

---

## 18. Repository and Code Organization

The exact structure must be confirmed during Phase 0. A suitable starting structure is:

```text
SmartPark/
├── frontend/
│   ├── pages/
│   ├── css/
│   ├── js/
│   │   ├── api/
│   │   ├── auth/
│   │   ├── maps/
│   │   ├── three/
│   │   └── components/
│   └── assets/
│       ├── images/
│       ├── icons/
│       └── models/
├── backend/
│   ├── pom.xml
│   └── src/
│       └── main/
│           ├── java/
│           │   └── ... application packages ...
│           ├── resources/
│           └── webapp/
├── database/
│   ├── schema.sql
│   ├── seed.sql
│   └── migrations/
├── documentation/
│   ├── PRD.md
│   ├── architecture.md
│   ├── database-design.md
│   ├── java-explanations/
│   └── testing.md
├── .gitignore
└── README.md
```

If the existing repository already has a sound structure, preserve it and document any proposed restructuring before applying it.

---

## 19. Antigravity Development Instructions

Antigravity is an implementation assistant, not the product owner or the final authority on architecture.

### 19.1 First task: inspect, do not generate

Before writing application code:

1. Inspect the existing GitHub repository and current branch.
2. List the existing files and identify the current structure.
3. Inspect existing Java/Maven configuration.
4. Inspect existing frontend files.
5. Review the Supabase integration state and database schema where access is available.
6. Identify configured environment variables by name only; never print secret values.
7. Identify missing setup and dependencies.
8. Compare the repository with this PRD.
9. Report conflicts, risks, missing decisions, and proposed changes.
10. Present a phased implementation plan.

Do not replace, delete, or regenerate the repository as a first step.

### 19.2 Implementation rules

- Follow this PRD as the product source of truth.
- Do not implement the entire project in one generation.
- Work on one small, reviewable vertical slice at a time.
- Explain the planned files and changes before substantial implementation.
- Preserve existing working code unless a change is justified.
- Use Java for core business rules and backend operations.
- Keep JavaScript focused on presentation, browser interactions, maps, and 3D rendering.
- Use JDBC safely with prepared statements and managed resources.
- Use database transactions for critical multi-step operations.
- Validate all inputs on the server.
- Enforce authentication, role, and ownership checks on the server.
- Never expose secrets in frontend code or Git.
- Do not use React, Angular, Vue, or TypeScript.
- Do not introduce unnecessary frameworks or dependencies.
- Do not use hardcoded success responses in place of backend operations.
- Do not leave buttons or controls that look functional but do nothing.
- Do not mark a feature complete without testing it.
- Keep the UI aligned with the hybrid design specification.
- Avoid generic purple/blue neon-gradient AI templates and emoji-heavy interfaces.
- Optimize 3D assets and provide a fallback.
- Do not claim sensor-based live availability without actual sensor integration.

### 19.3 Required report after each implementation slice

After each slice, provide:

1. What was implemented.
2. Files created.
3. Files modified.
4. Important classes and methods.
5. OOP concepts used and why.
6. Database tables/queries affected.
7. API endpoints added or changed.
8. Security and authorization checks.
9. How to run the feature.
10. Tests performed and their results.
11. Known limitations or remaining issues.
12. A plain-language explanation suitable for the student's faculty viva.

Do not proceed to the next major slice until the current slice has been reviewed and tested.

---

## 20. Documentation Deliverables

Maintain the following project documents:

- `PRD.md` – this product specification.
- `README.md` – project overview, prerequisites, setup, run instructions, and environment configuration.
- `architecture.md` – system architecture and request/data flow.
- `database-design.md` – ER model, table descriptions, keys, constraints, and policies.
- `api-documentation.md` – endpoints, request/response examples, authentication, and error codes.
- `testing.md` – test cases and results.
- `java-explanations/` – class-by-class and module-by-module Java explanations.
- `implementation-log.md` – completed slices, decisions, and known limitations.

Keep documentation synchronized with the actual implementation. Do not document planned features as completed.

---

## 21. Risks and Mitigations

| Risk | Mitigation |
|---|---|
| 3D implementation becomes too large | Start with reusable templates and one detailed floor model |
| 3D performance is poor | Optimize assets, load selectively, and provide 2D fallback |
| Double booking occurs | Use server-side validation and database transaction/concurrency protection |
| Supabase authentication is trusted incorrectly | Validate tokens server-side and enforce authorization |
| Owners can access other facilities | Check ownership on every protected operation |
| Availability is mistaken for sensor-live data | Clearly define manual and system-recorded status |
| Project scope becomes unmanageable | Deliver vertical slices and prioritize P0 functionality |
| AI-generated code is not understood | Require class explanations, design rationale, and viva preparation |
| UI looks generic or inconsistent | Use design tokens, visual reviews, and the hybrid design rules |
| Credentials leak into GitHub | Use environment variables, `.gitignore`, and secret review |
| Layout edits conflict with bookings | Validate active reservations/sessions before applying changes |

---

## 22. Open Decisions to Confirm During Implementation

These decisions should be resolved before the affected module is implemented. Do not silently invent a business rule.

1. Whether reservations are always time-window based or whether some facilities support first-come/instant parking.
2. Reservation duration, grace period, expiry, and cancellation policy.
3. Exact pricing models, rounding rules, taxes, and extra charges.
4. Whether walk-in parking is supported in the first release.
5. Whether staff/operator accounts are separate from owner accounts.
6. Which map provider and tile/API plan will be used.
7. Which initial 3D facility templates and vehicle models will be included.
8. Whether the initial payment flow is demonstration-only, externally recorded, or connected to a real gateway.
9. Which email notification method, if any, is configured.
10. Whether facility approval is mandatory for every facility in the initial demonstration.

When a decision affects data integrity or security, resolve it before implementation rather than using a temporary shortcut.

---

## 23. Final Product Acceptance

SmartPark v1.0 is ready for final demonstration when:

- The application starts reliably using documented instructions.
- Authentication and role-based access work.
- Customers can discover facilities.
- Owners can manage approved facilities and their layouts.
- A customer can view a 3D building and select a floor.
- A customer can explore a detailed 3D floor and select a slot.
- Slot details and status come from persisted application data.
- A customer can reserve a compatible available slot.
- Conflicting reservations are prevented.
- Authorized staff can record entry and exit.
- Parking duration and billing records are calculated and persisted.
- Customer and owner dashboards show relevant real records.
- Core security and authorization tests pass.
- Important responsive and fallback states work.
- Critical defects are resolved.
- Documentation reflects the delivered implementation.
- The student can explain the architecture, Java classes, OOP concepts, database design, and core workflows.

---

## 24. Product Identity

**SMARTPARK**  
**Discover. Explore. Park.**

A location-based parking platform that makes parking facilities easier to find, understand, reserve, and manage through interactive 3D exploration and reliable Java-powered operations.

---

**End of PRD — Version 1.0**
