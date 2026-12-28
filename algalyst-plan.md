# algalyst — Detailed Product and Implementation Plan

**Application name:** algalyst  
**Document status:** Consolidated implementation specification  
**Initial market:** India  
**Initial platforms:** Android and responsive web  
**Development and platform operations team:** Two developers

## 1. Summary

Build a customizable platform that independent paying guest accommodation businesses can use to manage properties, residents, employees, rooms, beds, rent payment status, expenses, incidents, cleaning, food messages, announcements, assets, and Wi-Fi credentials.

A business can own multiple properties. A person can belong to multiple businesses and properties through one verified phone account. Permissions depend on the business, property, role, and relationship to the requested record.

The initial deployment will use AWS, eligible introductory credits, and a small server. Capacity will increase as measured demand grows.

The platform will distinguish two completely different payment processes:

| Process | Behavior |
|---|---|
| Resident rent | Paid outside the application; the application records monthly submission and administrator confirmation |
| PG platform subscription | Paid online through Razorpay, with automatic monthly recurring billing and automated access updates |

### Initial scale

- Approximately 2–3 PG properties.
- Approximately 20–30 tenants and guests initially; actual numbers may vary.
- All agreed modules are part of the intended release.
- Launch timing depends on development, testing, provider activation, and release readiness.
- The earlier two-week estimate is a tentative target, not a delivery commitment.

### Decision conventions

- Requirements explicitly agreed during discussion are treated as confirmed.
- Details introduced below as **implementation defaults** make the specification actionable without another broad questionnaire.
- External account activation, provider approval, and hosting eligibility are deployment dependencies.
- The application name has been finalized as **algalyst**.

---

## 2. Product Boundaries

### Included

1. Multiple businesses and properties.
2. Multiple owners/admins and co-admins.
3. Employees, including cleaners.
4. Tenant and short-stay guest registration.
5. QR-based application and administrator approval.
6. Floors, rooms, beds, reservations, and maintenance blocks.
7. Bed transfers, notice periods, and checkout.
8. Monthly rent status and payment verification.
9. Immutable admission deposit amount.
10. Expense tracking with customizable categories.
11. Quantity-based room and common-area assets.
12. Incidents and incident comments.
13. Cleaning schedules and completion history.
14. Meal item entry and manually shared WhatsApp messages.
15. Announcements and events.
16. Push notifications for events.
17. Room Wi-Fi password visibility.
18. Dashboards, reports, imports, and exports.
19. Property subscriptions and three-month trials.
20. Permanent business change history and logical archival.
21. Backups, monitoring, and a tested recovery procedure.

### Excluded from the initial release

- iOS application.
- Offline synchronization.
- Tenant rent collection through a payment gateway.
- Partial rent payments.
- One rent payment covering multiple months.
- Rent receipts and downloadable rent statements.
- Automated late fees.
- Deposit deduction or refund accounting.
- Payroll, salaries, attendance, leave, and employee advances.
- Visitor management for non-resident visitors.
- Grocery stock quantities and consumption tracking.
- Meter readings or resident utility cost allocation.
- Automated recurring expense reminders.
- Incident assignment within the application.
- Event registration, attendance, or capacity management.
- Meal feedback, dietary plans, and meal-skipping requests.
- Full conditional form builder.
- Custom languages and branding beyond the PG name.
- Paid feature tiers.
- Guaranteed zero data loss on the initial single-server deployment.

---

## 3. Business, Property, and Identity Model

### Hierarchy

```text
Platform
└── Business
    ├── Owners/admins
    ├── Co-admins
    ├── Employees
    └── Properties
        ├── Property subscription and trial
        ├── Registration QR/form
        ├── Floors
        │   └── Rooms
        │       ├── Beds
        │       ├── Room assets
        │       └── Wi-Fi network links
        ├── Common areas and their assets
        ├── Resident stays
        ├── Cleaning schedules
        ├── Incidents
        ├── Expenses
        └── Meals and announcements
```

### Identity rules

- Use generated stable IDs for users and business records.
- Never use a phone number as a primary key.
- Normalize phone numbers before uniqueness checks.
- A phone change must not change the user’s record ID or history.
- A user can hold several roles through separate memberships.
- Being an employee does not automatically mean being a resident.
- An employee can also have a resident stay.
- Tenant/guest is a classification of a stay, allowing a returning person to have different stay types over time.
- Historical stays remain separate from current occupancy.

### Context selection

After login, users with multiple memberships select a business and property.

Every request must be authorized against the selected context. Supplying another property ID must never grant access to it.

---

## 4. Roles and Permissions

| Capability | Platform team | Owner/admin | Co-admin | Employee | Tenant/guest |
|---|---|---|---|---|---|
| Onboard a business/property | Yes | Configure existing business properties | Configure existing business properties | No | No |
| Appoint owners/co-admins | Initial onboarding and platform recovery | Yes | No | No | No |
| Manage property operations | Explicit support access only | Yes | Yes | Own permitted operations | No |
| Review resident applications | No by default | Yes | Yes | No | Own application |
| Assign beds and configure rent | No by default | Yes | Yes | No | No |
| View identity documents | No by default | Yes | Yes | Own documents only | Own documents only |
| Mark own rent paid | Only through a resident role | Through resident role | Through resident role | Through resident role | Yes |
| Verify/reopen rent status | No by default | Yes | Yes | No | No |
| Enter expenses | No by default | Yes | Yes | No | No |
| Maintain meal items | No by default | Yes | Yes | Yes, for authorized properties | Read messages only |
| Maintain cleaning schedules | No by default | Yes | Yes | No | No |
| Complete cleaning tasks | No by default | Yes | Yes | Own assigned tasks | No |
| Report incidents | No by default | Yes | Yes | Yes | Yes |
| Close incidents | No by default | Yes | Yes | No | No |
| Reopen incidents | No by default | Yes | Yes | Own reports | Own reports |
| View Wi-Fi passwords | No by default | Yes | Yes | Through an active resident role | Current room networks |
| Manage subscription | Platform configuration | Yes | Yes | No | No |

### Ownership protections

- Support multiple owners and multiple co-admins.
- Co-admins have business-wide routine administrative access.
- Owner/co-admin appointment and ownership changes remain owner-controlled.
- Prevent removal of the last active owner.
- Record role appointments, revocations, and property membership changes in the audit history.

### Platform support access — implementation default

Platform staff can inspect onboarding, subscription, deployment, and delivery metadata.

Access to resident documents or private property content requires an explicit support authorization recorded with actor, reason, scope, and expiry.

---

## 5. Authentication and Registration

### Authentication

- Phone OTP is the login method.
- SMS is the default delivery channel.
- WhatsApp is an optional fallback.
- Use a provider abstraction so messaging providers can change later.
- Use short-lived access sessions with renewable, revocable sessions.
- Store browser sessions in secure cookies; store mobile credentials in Android secure storage.
- Rate-limit OTP requests by phone, IP, and device context.
- OTPs expire and are single-use.
- Never log OTPs or authentication secrets.

**Implementation defaults:**

- Six-digit OTP.
- Five-minute expiry.
- Sixty-second resend cooldown.
- Maximum five verification attempts per challenge.
- Request WhatsApp fallback explicitly; do not automatically send both channels.

### Property QR

- Each property has a permanent opaque registration URL.
- The QR encodes that URL.
- The URL does not change during ordinary operation.
- It opens the property form on the web and can deep-link into the Android application.
- It exposes the PG name and registration form, not vacancies, resident lists, or documents.

### Registration fields

Initial tenant and guest fields:

| Field | Default |
|---|---|
| Full name | Required |
| Phone | Required and OTP-verified |
| Photo | Required |
| Government ID type | Required; Aadhaar/PAN initially |
| Government ID number | Required |
| Government ID document | Required |
| Emergency contact name | Required |
| Emergency contact phone | Required |
| Tenant/guest selection | Required |

Admins/co-admins can make profile and document fields optional and add custom fields.

Verified phone, property routing, and tenant/guest selection remain system-required because they establish account ownership and application context.

Custom field types:

- Short text.
- Long text.
- Number.
- Date.
- Dropdown.
- Checkbox.

Custom fields have stable IDs so renaming a label does not corrupt previous responses.

### Application workflow

```text
OTP-verified applicant
    → Submitted
    → Approved
    OR Rejected
    → Corrected and resubmitted
```

- Complete registration in one session.
- No persistent application draft before submission.
- A submitted or rejected application remains stored.
- Administrators add a reason when rejecting an application.
- Applicants can correct and resubmit it.
- Preserve submitted versions and the form version used.
- Approval requires a separate admission step.
- Approval must not silently reserve or occupy a bed before admission succeeds.

### Admission

Owner/admin or co-admin provides:

- Joining date.
- Available bed.
- Stay type.
- Agreed monthly rent.
- Initial month charge.
- Security deposit amount.
- Optional planned checkout and notice details.

Approval and admission must prevent concurrent double assignment.

### Profile updates

Residents can update their own:

- Photo.
- Emergency contact information.

Other approved identity/profile changes are administrator-managed.

---

## 6. Floors, Rooms, Beds, and Occupancy

### Property structure

Administrators can:

- Create, rename, archive, and restore floors.
- Create rooms under floors.
- Create beds under rooms.
- Link Wi-Fi networks.
- Manage room and common-area assets.
- View current occupancy and date-specific availability.

Room labels are unique within a property. Bed labels are unique within a room.

Do not represent a bed as both an occupancy record and an ordinary room asset. A bed is a first-class accommodation resource.

### Availability

Availability is derived from:

1. Active bed assignments.
2. Confirmed reservations.
3. Maintenance blocks.

A bed can appear as:

- Available.
- Occupied.
- Reserved.
- Maintenance-blocked.
- Archived.

Date ranges determine future availability.

### Reservations

**Implementation defaults:**

- Reservations require an administrator, resident/applicant reference, and start/end dates.
- Reservations do not automatically create a rent record.
- Reservations can be confirmed, cancelled, expired, or converted into admission.
- Past reservations remain in history.
- Maintenance blocks and occupancy must not overlap a confirmed reservation.
- Use half-open date ranges so one stay can end when another starts.

PostgreSQL range exclusion constraints can enforce non-overlapping allocations at the database level. [PostgreSQL range constraints](https://www.postgresql.org/docs/18/rangetypes.html)

### Transfers

- Support transfers between beds and rooms within the same property.
- End the old allocation and create the new allocation atomically.
- Preserve the stay and allocation history.
- A changed rent starts the upcoming month.
- Moving between properties requires checkout/removal from one property and a new admission in the other.
- No automatic cross-property transfer or financial carry-over.

### Notice and checkout

- Record notice submission date and proposed checkout date.
- Administrators approve or update checkout.
- No automatic penalty or notice-period charge calculation.
- At checkout, release the bed and revoke current occupancy permissions.
- Preserve access to the resident’s own historical stay and rent records.
- Block new ordinary rent generation after checkout.
- Outstanding historical rent statuses remain available for review and correction.

### Returning residents

Rejoining creates a new stay under the existing user identity. Previous stays and deposits remain separate.

---

## 7. Rent and Deposit Management

### Financial boundary

This module tracks agreed rent amounts and whether each month has been submitted and confirmed as paid. It is not a full accounting ledger or payment collection system.

### Monthly rent record

Each record contains:

- Business/property/stay IDs.
- Billing year and month.
- Expected combined amount.
- Due date.
- Status.
- Resident-marked timestamp.
- Administrator confirmation timestamp.
- Confirming administrator ID.
- Reopening comment and history.

Enforce uniqueness on `(stay_id, billing_year, billing_month)`.

The record uses the stay ID rather than the phone number so returning residents and phone changes do not merge unrelated history.

### Amount and billing rules

- Accommodation and food are combined.
- Administrators enter the first-month amount manually.
- Guest charges are also entered manually.
- Do not calculate daily/weekly tariffs or automatic prorating.
- Administrators can enter a guest’s agreed amount against the applicable billing month.
- Partial payments are excluded.
- Each month is handled independently.
- No automatic penalties or late fees.
- Billing generation day and due day are configurable per property.
- **Default:** generate on day 1; due on day 10.
- For a configured day absent from a month, use that month’s last day.

### Rent changes

- Record a new rate with an effective date.
- Ordinary rate edits apply from the next calendar month.
- Preserve old rates and previously generated records.
- Do not automatically rewrite historical amounts.
- Initial/current-month amount corrections require an explicit administrator correction with a comment and audit entry.

### Payment states

```text
UNPAID
  ├── Resident marks paid → PENDING_VERIFICATION
  │                         ├── Administrator verifies → PAID
  │                         └── Administrator reopens → UNPAID
  └── Administrator marks paid directly → PAID

PAID
  └── Administrator reopens with comment → UNPAID
```

### Resident marking

- One action: “Mark as paid.”
- No screenshot, transaction reference, method, or separate proof required.
- Store the server timestamp.
- Stop reminders immediately after successful marking.
- Disable repeated marking until an administrator reopens the record.

### Administrator confirmation

- Administrators verify payment outside the application.
- “Verify” completes a pending record.
- “Mark paid” directly completes an unpaid record.
- Record the actor and timestamp.
- Do not require a separate payment date, method, or proof.

### Reopening

- Only owner/admin or co-admin.
- Comment is mandatory.
- Preserve all earlier submissions and confirmations.
- Return the current record to `UNPAID`.
- Clear current-cycle submission/confirmation fields while retaining event history.
- Resume reminders on the next eligible scheduled run.

### Duplicate protection

UI disabling is supplemented by:

- Database uniqueness.
- Conditional state transitions.
- Idempotency keys.
- Transactional updates.
- Version checks for concurrent administrator actions.

### Deposits

- Store the admission deposit as a numeric monetary amount.
- It is mandatory during admission, with zero allowed.
- It is immutable after admission.
- No document proof.
- No deposit settlement statement, refund workflow, or deduction accounting.

### Collection reports

- Count only `PAID` records as confirmed collections.
- Report pending resident submissions separately.
- Reopening removes the record from current confirmed totals.
- Use confirmation date for cash collection period reports.
- Also offer a billing-month view.
- Historical reports are reproducible through payment events and change history.
- Collections minus recorded expenses is labeled a cash summary, not accounting profit.

---

## 8. Notifications and WhatsApp

### Channel policy

| Purpose | Delivery |
|---|---|
| Login OTP | SMS default; WhatsApp fallback |
| Rent reminders | Automated private WhatsApp messages |
| Meal messages | Administrator-assisted sharing to a configured common group/channel |
| Events | App push plus administrator-assisted WhatsApp sharing |
| Wi-Fi change announcement | Optional administrator-triggered announcement to a floor audience |

Use one platform-managed WhatsApp business sender for automated individual messages.

### Rent reminders

- Default time: 9:00 AM, Asia/Kolkata.
- Time and message draft configurable by admins/co-admins per property.
- Default start: day 1 of the billing month.
- Continue after day 10 until resident submission or administrator confirmation.
- Only `UNPAID` records qualify.
- Pending verification and paid records are skipped.
- Re-check eligibility immediately before dispatch.
- Property subscription restrictions and recipient communication preferences are checked.
- One logical reminder per stay/month/local day.

If a resident has multiple overdue months, combine them into one private daily property reminder listing the unpaid months, rather than sending one message per month.

### Editable templates

- Administrators can edit default message drafts and supported variables.
- Separate drafts from provider-approved live templates.
- Changes requiring provider approval do not replace the live version prematurely.
- OTP content follows provider authentication-template restrictions.
- WhatsApp business-initiated delivery must follow current provider/template rules. [WhatsApp template requirements](https://www.twilio.com/docs/content/session-definitions), [authentication templates](https://www.twilio.com/docs/content/whatsappauthentication)

### Message delivery states

```text
QUEUED → PROCESSING → ACCEPTED → DELIVERED
                     └── FAILED / UNKNOWN / CANCELLED
```

- “Accepted” does not mean delivered.
- Persist provider message IDs.
- Authenticate delivery callbacks.
- Use bounded retries for definite transient failures.
- An ambiguous provider timeout is not blindly retried: reconcile first where possible.
- Exactly-once recipient delivery cannot be guaranteed.
- Provider outages do not change rent status.

### Meal messages

- Food reminders are optional.
- Require a configured common WhatsApp destination.
- Support breakfast, lunch, and dinner.
- Property-specific usual item text can be copied into a dated meal entry.
- Owners/admins, co-admins, and employees can change meal items for their permitted property.
- No weekly menu calendar engine or recurring day-of-week rule system.
- Show dated meal entries in a simple calendar/list.
- No dietary variants, feedback, or attendance.

**Implementation defaults:**

- Preparation times: 8:00 AM, 1:00 PM, and 8:00 PM.
- Administrators can change times.
- Prepared messages expire at the next meal preparation time.
- Unshared expired messages are not sent later.

Administrators can edit and copy/share a message using native or browser sharing. Store that sharing was initiated, not that a particular WhatsApp group received it.

Do not promise automatic posting into arbitrary WhatsApp groups or Channels.

### Events and announcements

- Events are simple announcements.
- Support title, message, event date/time, location, audience, and optional attachment.
- No RSVP or attendance.
- Administrators publish, edit, or cancel.
- Store in an app announcement feed.
- Send push on initial event publication.
- Material edits or cancellation offer an explicit “notify again” action.
- WhatsApp sharing is manual.
- Audiences: property, floor, or selected current residents/employees.

### Push

Use an Android/web push integration, with registered device/browser tokens and an adapter boundary.

Push failure never removes the announcement from the feed.

---

## 9. Incidents

### Fields

- Category.
- Priority.
- Description.
- Optional photos.
- Reporter.
- Property and optional room/common area.
- Status.
- Creation and update timestamps.
- Comments.

### Categories and priorities

Initial categories:

- Wi-Fi issues.
- Utilities damage.

Administrators can create, rename, deactivate, or reorder categories.

Preserve categories referenced by old incidents.

Priorities:

- `BLOCKER`.
- `MEDIUM`.
- `LOW`.

### Lifecycle

```text
OPEN → IN_PROGRESS → CLOSED
CLOSED → OPEN
```

- Administrators update progress and close incidents.
- Reporter or administrator can reopen.
- Closing/reopening records actor, timestamp, and comment.
- No employee assignment field or in-app assignment workflow.

### Visibility

- Reporter.
- Owner/admin and co-admin.
- Affected roommates for a room-scoped issue.
- No unrestricted property-wide incident feed.

**Implementation default:** maintain an audience snapshot when a room incident is reported. New roommates do not automatically gain access to old reports, and former roommates do not gain access to later room incidents.

---

## 10. Cleaning and Employees

### Employee profiles

Record:

- User reference.
- Name and verified phone.
- Employee type, including cleaner.
- Assigned properties.
- Joining date.
- Active/inactive status.
- Optional administrator notes.

Employment history survives deactivation.

An employee may also have a tenant/guest stay.

### Cleaning schedules

- Owner/admin and co-admin create and modify schedules.
- Default frequency: daily.
- Locations include rooms, bathrooms, and named common areas.
- Assign scheduled work to cleaners.
- A schedule change affects future uncompleted occurrences; it does not rewrite past completion history.
- Deactivating a cleaner prevents future assignments and alerts administrators to outstanding work.

### Occurrences

Each cleaning occurrence records:

- Location.
- Scheduled date/time.
- Assigned cleaner.
- Status.
- Completed timestamp and actor.
- Optional note.

States:

- `PENDING`.
- `DONE`.
- `SKIPPED`, with administrator reason.

Cleaners mark their own work done. Administrators can correct completion with a reason.

No employee payroll or attendance module.

---

## 11. Expenses and Assets

### Expense ledger

Only owner/admin and co-admin can create or edit expenses.

Fields:

- Property.
- Category.
- Amount.
- Payment date.
- Paid-by label.
- Notes.
- Optional receipt.
- Entered-by administrator.
- Creation/update timestamps.

Initial categories:

- Cooking items.
- Groceries.
- Washing soap.
- Cleaning supplies.
- Wi-Fi.
- Water.
- Other.

Categories can be renamed and extended.

Wi-Fi and water spending use the same expense model. They are not resident charges or separate billing systems.

- No recurring expense reminder.
- No stock quantity or consumption calculations.
- Corrections are audited.
- UI removal archives a record instead of destroying it.

### Assets

Track quantities only.

Room assets:

- Room.
- Asset type/name.
- Quantity.
- Optional note.

Common-area assets:

- Common-area reference.
- Asset type/name.
- Quantity.
- Optional note.

Initial asset types can include cupboard, TV, table, chair, and other.

Maintain separate room and common-area records. Do not add individual serial numbers, depreciation, repair histories, or replacement accounting.

---

## 12. Wi-Fi Credentials

### Records

Each network contains:

- Property.
- Name/SSID.
- Optional label.
- Encrypted password.
- Room associations.
- Updated timestamp and administrator.

Rooms can link to multiple networks.

### Visibility

- Administrators can manage credentials.
- Current occupants can see and copy passwords for networks linked to their current room.
- Employees only receive resident password access through an active resident stay.
- Transfers update credential visibility.
- Checkout immediately removes credential visibility.
- Historical stay access never exposes current or historical passwords.

Removing visibility does not disconnect a device already connected to the router. Network access enforcement is outside the application.

### Password change

- Admin/co-admin updates the credential.
- Offer an optional announcement to a selected floor.
- Announcement text should direct residents to the credentials screen rather than place the password in push payloads.
- The resident screen is a simple network list with view/copy actions, not a router-management page.

---

## 13. Platform Subscription

### Commercial rules

- Billing unit: one property.
- Default total price: ₹399/month.
- Configurable by platform administrators.
- Three calendar months of trial from property enrollment.
- Tenants and employees do not buy subscriptions.
- No initial limits on beds, employees, or residents.
- No initial premium feature tiers.
- No offline subscription payment or manual paid toggle.
- Provider: Razorpay first.

### Trial

- Store enrollment and trial-end timestamps.
- Calculate the trial end by adding three calendar months in the property time zone.
- Do not reset the trial when a property is renamed, archived, or restored.
- Show trial expiry in the administrator interface.
- Administrators can authorize the recurring mandate before expiry.
- Start paid access without charging twice for overlapping trial time.

### Subscription states

```text
TRIAL
ACTIVE
RENEWAL_PENDING
EXPIRED
CANCELLED
```

Store provider state separately from local access entitlement.

A provider saying that a mandate is authenticated must not be confused with a successfully paid subscription period.

### Verification and activation

- Backend creates the provider subscription and maps it to the property.
- Checkout occurs through the provider.
- Verify responses and signed webhooks server-side.
- Grant access only after verified payment or a valid trial.
- Store provider payment and billing-period IDs uniquely.
- Duplicate notifications cannot extend access twice.
- Out-of-order notifications cannot regress verified paid access.
- Reconcile uncertain payments using provider APIs and a scheduled reconciliation job.
- Successful verified payment restores access automatically without waiting for platform-team review.

Razorpay exposes subscription lifecycle events, including successful charges and failed-retry states. Integrate against current provider behavior rather than assuming every callback represents a payment. [Razorpay subscription events](https://github.com/razorpay/markdown-docs/blob/master/webhooks/all.md)

### Renewal and cancellation

**Implementation defaults:**

- Monthly automatic recurring billing.
- Provider-supported retries for failed renewal.
- No extra application grace period beyond the existing paid-through timestamp.
- Cancelling stops future renewal; access remains until the paid period ends.
- If a mandate fails, offer provider-supported online recovery.
- No offline extension workflow.
- Refunds/disputes appear for platform review; verified entitlement corrections are audited.

### Price changes

- Create versioned prices.
- Changing the default price affects new subscriptions.
- Existing subscriptions retain their agreed price until an explicit migration.
- Do not silently alter recurring mandates.
- Tax presentation is included within the configured customer-facing total; actual invoicing configuration must match the business’s applicable tax setup.

### Expired property access

- Block property administrative mutations.
- Hide available-bed lists, counts, exports, and availability-derived dashboard figures.
- Retain authorized historical read access.
- Allow authentication, account security, subscription payment, and renewal.
- Allow platform webhooks and recovery jobs to update subscription status.
- Retain resident stay-history access.
- Do not allow co-admins to bypass expiry through another endpoint.

**Implementation default:** operational writes, including cleaner completion and resident rent submissions, become read-only while the property is expired. The UI explains that the PG’s subscription must be renewed.

Stop property operational notification generation while expired; already stored announcements remain readable.

---

## 14. Pages and Navigation

### Shared

- Login/OTP.
- Business/property selector.
- Own profile.
- Account/session settings.
- Announcement feed.
- Access-expired explanation.
- Error and permission-denied screens.

### Platform administration

- Business/property onboarding.
- Initial owner assignment.
- Enrollment and trial overview.
- Subscription/payment status.
- Price configuration.
- Provider delivery failures.
- System health and backup status.
- Support access authorizations.
- Platform audit search.

### Owner/admin and co-admin

- Dashboard.
- Properties and settings.
- Floors, rooms, and beds.
- Availability, reservations, and maintenance blocks.
- Registration form settings and QR.
- Pending/rejected/approved applications.
- Residents, admission, and stay details.
- Transfers, notice, and checkout.
- Monthly rent board.
- Pending verification and rent history.
- Employees.
- Cleaning schedules/history.
- Incidents.
- Meal items and prepared WhatsApp messages.
- Events/announcements.
- Expenses and categories.
- Room/common-area assets.
- Wi-Fi credentials.
- Reports, exports, and imports.
- Property subscription.
- Administrative history.

Owner-only navigation adds ownership and co-admin management.

### Employees

- Own profile.
- Assigned properties.
- Own cleaning schedule, if applicable.
- Completion history.
- Meal item entry.
- Own/authorized incidents.
- Announcements.
- Resident pages when the employee also has an active stay.

### Tenants and guests

- Application status and corrections.
- Own profile.
- Current stay and room.
- Current roommate names.
- Monthly rent status and mark-paid action.
- Own rent and stay history.
- Own/authorized incidents.
- Current room Wi-Fi credentials.
- Meal information.
- Announcements/events.
- Notice/checkout request.

Roommates see names only; do not expose identity documents, phone numbers, emergency contacts, or financial records.

---

## 15. Dashboard and Reports

### Initial dashboard cards

- Occupied beds.
- Available beds.
- Reserved beds.
- Maintenance-blocked beds.
- Unmarked rent.
- Pending payment verifications.
- Confirmed collections.
- Expenses.
- Open incidents.
- Upcoming checkouts.
- Pending registrations.

### Filters

- Business.
- Property.
- Month/date range.

### Reports

- Billing-month rent status.
- Confirmation-date collections.
- Expense category summary.
- Property expense details.
- Resident/stay history.
- Occupancy and reservations.
- Cleaning completion history.
- Incident status summary.

CSV and PDF export are included.

Reports are permission-scoped. Expired properties cannot expose availability through exports or aggregate summaries.

Imports:

- Initial resident/stay data.
- Property room/bed structure.
- Expenses.
- Historical monthly rent status.

Use a preview-and-confirm import process with row-level errors and duplicate detection. Never bypass OTP ownership or admission constraints by importing users.

---

## 16. Technical Architecture

### Stack

- React with TypeScript for responsive web.
- React Native with TypeScript for Android, using Expo development builds and Continuous Native Generation (agreed 2026-12-06). P02 owns setup; subsequent feature implementation follows the backend/web-first sequence in the implementation roadmap.
- Spring Boot monorepo with [identity-service](services/identity-service/README.md) as the first independently runnable service (2026-12-29).
- Java 27 as the current backend implementation baseline, following the latest-stable version policy agreed on 2026-12-05; exact patch versions are recorded with the toolchain. Android’s native build JDK follows the compatible pinned Expo toolchain separately.
- PostgreSQL for transactional records.
- MongoDB for published flexible content documents.
- Private object storage for documents and backups.
- Docker Compose for initial deployment.
- HTTPS reverse proxy.
- REST APIs documented with OpenAPI.
- SQL migrations managed through Flyway.
- Use the latest stable technologies and dependencies when introduced or updated, including non-LTS releases; verify compatibility and pin exact versions, wrappers and lockfiles. Exclude previews and floating latest image tags. Keep framework-managed dependencies aligned with their selected BOM and surface material compatibility conflicts.

### Backend modules

1. Identity and sessions.
2. Businesses and permissions.
3. Property structure.
4. Applications and admission.
5. Occupancy and reservations.
6. Rent.
7. Employees and cleaning.
8. Incidents.
9. Expenses and assets.
10. Wi-Fi.
11. Content, meals, and announcements.
12. Messaging.
13. Platform subscriptions.
14. Reporting/import/export.
15. Audit and archival.

Identity owns authentication, sessions and its local audit records. The business service uses Spring RestClient for centralized session authentication. Each service owns a separate PostgreSQL database on the same initial server. Defer other splits until agreed. Run scheduled jobs and outbox processing within the application, with database locking so additional application instances can be introduced safely.

### Shared client code

Share:

- API types.
- Validation rules.
- Status labels.
- Formatting utilities.

Web and Android retain platform-appropriate UI components.

---

## 17. SQL Data Model

### Common conventions

- UUID primary keys.
- Business/property ownership on scoped records.
- UTC timestamps internally.
- Asia/Kolkata for business schedules.
- Monetary values stored as integer paise.
- API timestamps use epoch milliseconds.
- Billing month is stored explicitly; do not derive it from payment timestamps.
- Logical archival fields on removable business records.
- Optimistic version column on concurrently edited records.
- Foreign keys and scoped uniqueness constraints.

### Identity and structure

| Table | Important fields |
|---|---|
| `users` | ID, normalized phone, account status |
| `sessions` | User, hashed token reference, expiry, revocation |
| `businesses` | Name, status |
| `business_memberships` | Business, user, role, status |
| `properties` | Business, PG name, public registration slug, enrollment, time zone |
| `employee_profiles` | User, business, employee type, joining date, status |
| `employee_properties` | Employee, property |
| `floors` | Property, name, display order |
| `rooms` | Property, floor, name |
| `beds` | Property, room, name, default rent, archived status |
| `common_areas` | Property, optional floor, name |

### Registration and stays

| Table | Important fields |
|---|---|
| `resident_applications` | Property, applicant, type, form version, status |
| `application_revisions` | Application, immutable submitted answers/version, timestamp |
| `document_metadata` | Owner, property, document type, private object key, checksum |
| `resident_profiles` | User, scoped profile details, encrypted ID details |
| `stays` | User, property, tenant/guest type, joining/checkout dates, status, immutable deposit |
| `bed_allocations` | Bed, stay or reservation reference, start/end, allocation kind/status |
| `notice_requests` | Stay, requested checkout, approval state, comments |
| `rent_rates` | Stay, amount, effective month |

Use one allocation timeline for occupancy, reservations, and maintenance blocks so conflicts can be enforced across all allocation kinds.

### Rent and subscriptions

| Table | Important fields |
|---|---|
| `rent_records` | Stay, year/month, expected amount, due date, current status/timestamps |
| `rent_events` | Rent record, action, actor, comment, timestamp |
| `subscription_prices` | Price/version, total paise, currency, interval, provider plan ID |
| `property_subscriptions` | Property, trial end, provider ID/state, paid-through, access state |
| `subscription_payments` | Property, provider payment/invoice ID, amount, period, verification |
| `webhook_receipts` | Provider/event ID, verified receipt, processing state |

### Operations

| Table | Important fields |
|---|---|
| `incident_categories` | Property, label, active status |
| `incidents` | Reporter, property/location, category, priority, status |
| `incident_comments` | Incident, author, comment, timestamp |
| `incident_audiences` | Incident, authorized user |
| `cleaning_schedules` | Property/location, cleaner, recurrence, start/end |
| `cleaning_occurrences` | Schedule, date, assigned employee, completion status |
| `expense_categories` | Property, name, active status |
| `expenses` | Property, category, amount, paid date/by, notes, receipt |
| `asset_types` | Property, label |
| `room_assets` | Room, asset type, quantity, notes |
| `common_area_assets` | Common area, asset type, quantity, notes |
| `wifi_networks` | Property, SSID, encrypted password, label |
| `room_wifi_links` | Room, Wi-Fi network |

### Content, messaging, and history

| Table | Important fields |
|---|---|
| `content_versions` | Content ID, property, type, version, payload, actor, checksum |
| `announcements` | Property, content version, event details, published status |
| `announcement_audiences` | Announcement, audience definition |
| `device_tokens` | User/device, platform, provider token, active status |
| `notification_rules` | Property, purpose, schedule, enabled flag |
| `notification_jobs` | Purpose, recipient/context, local date, state, deduplication key |
| `notification_attempts` | Job, provider ID, attempt state, error |
| `outbox_events` | Event type, aggregate/version, payload reference, processing state |
| `audit_events` | Actor, business/property, action, entity, request, timestamp |
| `record_versions` | Entity key, revision, encrypted/redacted before/after data |
| `archive_records` | Original entity/reference, archive actor/time, retained snapshot |
| `import_jobs` | Type, uploader, status, validation summary |

---

## 18. NoSQL Model and Cross-Database Consistency

### MongoDB collections

| Collection | Purpose |
|---|---|
| `registration_form_versions` | Published form definitions and custom fields |
| `meal_entries` | Property/date/meal item documents |
| `message_template_versions` | Editable message content and publication state |
| `announcement_content` | Announcement bodies and flexible metadata |

Example meal document:

```json
{
  "_id": "generated-id",
  "businessId": "business-id",
  "propertyId": "property-id",
  "version": 3,
  "serviceDate": "2026-12-20",
  "meal": "BREAKFAST",
  "items": ["Idli", "Sambar"],
  "updatedBy": "user-id",
  "updatedAt": 1797724800000
}
```

### Consistency strategy

Avoid requiring a distributed SQL/MongoDB transaction.

For flexible content:

1. Authorize and validate the request.
2. Store an immutable content revision and outbox event in one PostgreSQL transaction.
3. Project the revision into MongoDB.
4. Apply a revision only if it is newer than the published document.
5. Record projection completion.
6. Retry failed projection without creating a duplicate revision.

The SQL content journal is the durable mutation record; MongoDB is the published document read model.

- Critical operational workflows remain SQL transactions.
- Forms pin a specific published version.
- If MongoDB is unavailable, the application can read the latest committed content revision from SQL.
- MongoDB can be rebuilt from retained revisions.
- Expose pending publication rather than silently claiming an update is published.

This intentional duplication satisfies the SQL/NoSQL requirement while avoiding fragile dual writes.

---

## 19. API Contracts

### General

- Base path: `/api/v1`.
- Authenticated business/property context.
- Server-enforced authorization on every operation.
- Pagination and filters for lists.
- Consistent validation errors with request IDs.
- Idempotency keys for admission, rent transitions, imports, and subscription creation.
- Version checks for conflicting edits.
- Return `409 Conflict` for stale or incompatible state.
- File access uses short-lived authorized download URLs.

### Main endpoint groups

| Group | Representative operations |
|---|---|
| `/auth` | Request/verify OTP, refresh session, logout |
| `/me` | Profile, memberships, stays, sessions |
| `/platform` | Onboard business/property, prices, subscriptions, support authorizations |
| `/businesses` | Memberships, owners, co-admins |
| `/properties` | Settings, floors, rooms, beds, common areas |
| `/public/registration/{slug}` | Fetch published form, submit verified application |
| `/applications` | Review, reject, resubmit, admit |
| `/stays` | Details, rent rates, notice, checkout |
| `/allocations` | Reserve, transfer, block, cancel |
| `/rent-records` | List, mark paid, verify, reopen |
| `/employees` | Profiles, property membership |
| `/cleaning` | Schedules, occurrences, completion |
| `/incidents` | Create, comment, progress, close, reopen |
| `/expenses` | Categories, entries, attachments |
| `/assets` | Room/common-area quantities |
| `/wifi` | Admin maintenance and authorized resident credentials |
| `/meals` | Entries and prepared messages |
| `/announcements` | Events, audiences, publication |
| `/subscriptions` | Checkout, status, cancellation, reconciliation |
| `/webhooks` | Razorpay and messaging callbacks |
| `/reports` | Dashboard, CSV/PDF, exports |
| `/imports` | Preview, validation, confirmation |
| `/history` | Authorized audit/version search |

### Example rent operations

```text
POST /rent-records/{id}/mark-paid
POST /rent-records/{id}/verify
POST /rent-records/{id}/reopen
```

`reopen` requires a comment. Actor and timestamps are derived by the server.

### Public error behavior

Do not reveal whether a phone belongs to another PG, or whether an unauthorized document or record exists.

---

## 20. Security, Audit, and Retention

### Security controls

- HTTPS only.
- Private database ports.
- Separate application and migration database roles.
- Scoped object-storage permissions.
- Encryption of government ID numbers and Wi-Fi credentials.
- No public identity-document URLs.
- Restricted file types and upload size.
- No executable uploads.
- Secret storage outside repository and database exports.
- Ownership and role changes revoke or refresh permissions promptly.
- Malware/file checks before documents become downloadable.
- No production identity documents in testing.

### Permanent history

- Business record removal is logical archival.
- Preserve prior versions.
- Record actor, action, entity, time, request ID, and applicable before/after state.
- Ordinary application roles cannot update/delete history rows.
- Capture SQL changes transactionally.
- Flexible content changes are preserved through content revisions.
- Record document access and privileged support access.
- Do not store OTPs, authentication tokens, or plaintext passwords in logs.
- Sensitive snapshots remain encrypted and separately permissioned.
- Business users cannot invoke permanent purge endpoints.

Retaining application history is distinct from retaining short-lived OTP challenges, sessions, and infrastructure logs. Such technical records require bounded retention.

**Default backup retention:** 30 days of recovery versions. Business history itself remains retained.

Permanent identity-document retention must undergo a privacy and retention review before a public rollout. This review is a release dependency, not an assumption that indefinite storage is automatically acceptable.

---

## 21. AWS Deployment and Scaling

### Account approach

- Use eligible AWS credits and offers for testing.
- Verify actual account eligibility before provisioning.
- Use a paid account plan before hosting real users, retaining eligible credits.
- Configure billing notifications and credit-expiry monitoring.
- Budget alerts are notifications, not hard spending caps.

AWS’s Free account plan can end when credits are exhausted or after its time limit; the paid plan allows continued operation with billable usage beyond applicable credits. [AWS plan comparison](https://docs.aws.amazon.com/awsaccountbilling/latest/aboutv2/free-tier-plans.html)

### Initial environment

- AWS Lightsail, initially evaluating 4 GB RAM.
- Mumbai region, subject to service availability.
- Docker Compose.
- Reverse proxy serving HTTPS and React.
- Spring Boot application.
- PostgreSQL and MongoDB with persistent volumes.
- Private object storage for documents and independent backups.
- Centralized error reporting and uptime checks.

The published 4 GB Lightsail Linux bundle is $24/month before extras; credits may offset eligible usage. [Lightsail pricing](https://aws.amazon.com/lightsail/pricing/)

### Budget

Planning allowance: approximately ₹3,000–₹5,000/month for an initial single-server deployment, subject to final resource selection, exchange rates, tax, and backup storage.

Separate costs:

- SMS OTP.
- WhatsApp messaging.
- Razorpay fees.
- Domain registration.
- Google Play account.
- Additional testing environments.

Do not assume introductory credits cover every external provider or service.

### Environment separation

- Local development using synthetic data.
- Separate staging databases, buckets, and provider test credentials.
- Production isolated from staging.
- Staging can be provisioned temporarily to reduce cost.
- Never use a development deployment to mutate production data.

### Scaling path

1. Measure memory, CPU, disk, response time, and job backlog.
2. Increase server capacity after load tests and observed demand.
3. Separate databases from application hosting.
4. Add application replicas.
5. Move scheduling and delivery workers to separately scaled processes.
6. Add database redundancy appropriate to the agreed budget.
7. Evaluate orchestration only when operational needs justify it.

A Lightsail size upgrade uses a snapshot/new instance and traffic switch, requiring a controlled migration. [Lightsail upgrade process](https://docs.aws.amazon.com/lightsail/latest/userguide/how-to-create-larger-instance-from-snapshot-using-console.html)

Application replicas must not duplicate rent generation, cleaning occurrences, reminders, or subscription activation.

---

## 22. Backups and Recovery

### Accepted launch tradeoff

The initial deployment prioritizes budget.

- One application/database server.
- No synchronous standby.
- No guarantee of zero lost writes on server failure.
- No guarantee that every disaster can be resolved within 30 minutes.
- Thirty minutes is the initial tested recovery target.

### Recovery design

Maintain:

1. Database backups.
2. PostgreSQL recovery logs.
3. Document/object version protection.
4. Permanent business change history.
5. Infrastructure configuration and deployment instructions.
6. Separate recovery credentials and encryption-key recovery procedure.

### Implementation defaults

- PostgreSQL daily base backups with recovery-log shipping.
- Target a recovery-log upload interval of five minutes.
- Operational data-loss target: up to fifteen minutes for a single-server loss, subject to testing.
- Daily MongoDB backup; newer flexible content can be reconstructed from SQL revisions.
- Off-server storage in a recovery bucket inaccessible for deletion by the ordinary application role.
- Thirty-day backup recovery window.
- Monitor backup completion and log-upload lag.

These targets are not guarantees before validation.

### Recovery procedure

1. Detect and classify the outage.
2. Stop conflicting writes.
3. Provision replacement infrastructure from recorded configuration.
4. Restore PostgreSQL and replay available recovery logs.
5. Restore or rebuild MongoDB content.
6. Reconnect document storage.
7. Validate roles, current occupancy, rent states, and subscription entitlement.
8. Reconcile provider payments and delivery callbacks.
9. Switch traffic.
10. Record elapsed time and any observed loss.

Run restoration tests before launch, monthly afterward, and after material storage changes.

An audit table in the failed database cannot independently recover that database. Keep external backups and recovery records.

---

## 23. Testing and Acceptance Criteria

### Isolation and permissions

- Cross-business and cross-property access denied.
- Co-admin cannot appoint owners/co-admins.
- Last owner cannot be removed.
- Employees cannot access unrelated staff/resident records.
- Roommates cannot view IDs or rent.
- Expired property cannot reveal availability through APIs, reports, or caches.
- Subscription renewal remains accessible while expired.

### Registration

- Static QR reaches the correct property.
- SMS OTP and WhatsApp fallback work.
- Optional fields are respected.
- Custom form versions preserve old submissions.
- Rejection, correction, and resubmission work.
- Concurrent approval cannot double-assign a bed.
- Government documents remain private.

### Occupancy

- Overlapping reservation/admission/maintenance fails.
- Adjacent stays are allowed.
- Transfer history remains intact.
- Property transfer uses separate stays.
- Checkout revokes credentials immediately.
- Returning residents retain earlier history.

### Rent

- One record per stay/month.
- Initial charges and monthly rate changes behave correctly.
- Deposit cannot change after admission.
- Resident mark stops reminders.
- Administrator direct mark completes payment.
- Reopening requires comment and resumes eligibility.
- Concurrent marks and duplicate requests do not duplicate transitions.
- Amount/date reports distinguish billing month from confirmation month.

### Notifications

- Exactly three configured meal preparations per day.
- Optional meal sharing requires a destination.
- Expired meals are not sent later.
- Sharing initiation is not labeled delivered.
- Rent reminders skip pending/paid records.
- Late provider callbacks do not corrupt delivery state.
- Event push and announcement feed work independently.
- Provider failure does not block normal app use.

### Operations

- Cleaner sees and completes only assigned tasks.
- Schedule edits preserve history.
- Incident category changes preserve prior incidents.
- Reporter can reopen own incident.
- Expenses are administrator-only.
- Asset quantities remain nonnegative.
- Room and common-area assets stay separate.

### Subscriptions

- Three-calendar-month trial.
- One subscription per property.
- Mandate authentication does not incorrectly grant paid time.
- Verified payment restores access automatically.
- Duplicate/out-of-order callbacks are safe.
- Failed renewal expires access at the correct time.
- Cancellation preserves already-paid access.
- Price edits do not silently change existing mandates.

### Recovery and performance

- Restore staging from actual backup artifacts.
- Measure the 30-minute recovery target.
- Verify audit/history completeness after restoration.
- Load-test the actual 4 GB candidate.
- Initial test scenario: 100 registered residents and 20 concurrent ordinary users.
- Target p95 under one second for ordinary reads and two seconds for internal writes, excluding uploads and external providers.
- Measure Android startup, poor-network errors, and reconnection behavior.
- Do not launch if memory exhaustion or backup failures remain unresolved.

---

## 24. Development Milestones

### Milestone 1 — Foundation

- Repository and local environments.
- Database migrations.
- OTP authentication.
- Business/property context.
- Roles and permission enforcement.
- Platform onboarding.
- Audit foundation.
- AWS staging and deployment pipeline.

### Milestone 2 — Property and resident lifecycle

- Floors, rooms, beds.
- Static registration QR.
- Custom form fields and uploads.
- Application review.
- Admission and immutable deposit.
- Reservations, transfers, notice, checkout.
- Historical resident access.

### Milestone 3 — Rent and subscriptions

- Monthly rent generation.
- Resident/admin status workflow.
- Reopening and history.
- Rent reminders.
- Razorpay trial/recurring subscription.
- Expiry authorization.
- Payment reconciliation.

### Milestone 4 — Daily operations

- Employees and cleaners.
- Cleaning schedules/completion.
- Incidents.
- Expenses.
- Room/common-area assets.
- Wi-Fi credentials.
- Meal preparation/sharing.
- Announcements and push.

### Milestone 5 — Reporting and release

- Dashboard and filters.
- CSV/PDF reports.
- Import preview/confirmation.
- End-to-end Android/web testing.
- Security review.
- Backup restoration drill.
- Load test.
- Pilot onboarding and release checks.

Two developers can divide primary ownership between backend/infrastructure and web/Android, but both review permission, payment, and recovery changes.

The two-week aspiration must be reassessed after foundation and resident-lifecycle work. Do not remove testing or recovery validation to preserve the date.

---

## 25. Launch Dependencies and Checklist

### Accounts and external approvals

- AWS account and verified credit eligibility.
- Selected region and budget notifications.
- Razorpay live account and recurring-payment activation.
- SMS sender/provider setup.
- Platform WhatsApp business sender.
- Required live message templates.
- Android/web push credentials.
- Google Play developer account.
- Domain and HTTPS.
- Support email/contact.
- Privacy and identity-document retention review.

### Product readiness

- All role workflows tested on Android and web.
- No public government document URLs.
- No duplicate bed allocation.
- No duplicate rent/subscription activation.
- Notification retry behavior verified.
- Trial expiry behavior verified.
- Data import dry run completed.
- Recovery procedure tested.
- Platform team can monitor errors and failed jobs.
- Pilot owners understand offline rent verification.
- No launch blocker remains unresolved.

### Launch rollout

1. Onboard one pilot property.
2. Validate registration, admission, rent marking, cleaning, and notifications.
3. Monitor live errors and resource use.
4. Correct pilot defects.
5. Onboard the remaining initial properties.
6. Reassess capacity before broader onboarding.

---

## 26. Future Enhancements

Consider only after the initial workflows are stable:

- iOS.
- Additional languages and branding.
- Configurable home-dashboard layouts.
- Role customization beyond the agreed roles.
- In-app incident assignment.
- Employee attendance/payroll.
- Grocery quantities and stock alerts.
- Asset condition and repair history.
- More notification strategies.
- Dietary menus and meal feedback.
- Event attendance.
- Online tenant rent collection.
- Partial payments and detailed accounting.
- Deposit settlement/refund workflows.
- Meter-based resident utilities.
- Subscription feature tiers.
- Stronger database redundancy.
- Selected offline capabilities.

## 27. Remaining Non-Blocking Choices

- Domain for algalyst.
- Final SMS/WhatsApp provider selection.
- Confirmed AWS credit eligibility.
- Exact dependency versions and tested server sizing.
- Provider live-account approval.
- Final privacy/retention policy and tax configuration.

These do not require reopening the agreed feature scope. They must be resolved at the relevant implementation or release milestone.
