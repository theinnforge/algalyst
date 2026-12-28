# Algalyst architecture diagrams

[Architecture and feature plan](architecture.md) · [API ownership](api-plan.csv)

[identity-service](../../services/identity-service/README.md) is the first independently runnable Spring Boot service. In the API sheet, **Service** names the deployable and **Module** names the logical owner. [business-service](../../services/business-service/README.md) owns planned onboarding. Other modules remain unassigned.

## Deployment and integrations

Solid arrows show current connections. Dashed arrows show planned connections.

```mermaid
flowchart LR
  web[React web] -->|REST| api
  mobile[Expo Android] -.->|REST| api
  subgraph app["identity-service"]
    api["Spring MVC /api/v1"] --> auth[Identity]
    api --> base[Foundation]
    auth --> local[Local OTP adapter]
  end
  auth --> sql[(Identity PostgreSQL)]
  base -->|Audit and history| sql
  web --> domains["business-service :8081"]
  domains -->|RestClient platform authorization| api
  domains --> db[(algalyst_business)]
  future[Future modules] -.->|Transactions and outbox| store[(Future stores)]
  store -.->|Pending jobs and events| workers[Scheduled workers]
  workers -.->|Published content| mongo[(MongoDB)]
  workers -.->|Notifications| providers[Messaging providers]
  providers -.->|Delivery callbacks| future
  future -.->|Private files| files[Object storage]
  future -.->|Subscription checkout| pay[Razorpay]
  pay -.->|Signed webhooks| future
```

## How features connect

This is a proposed collaboration map. Each arrow points from a caller to the module whose capability it uses. The business adapter uses identity's GET and POST /api/v1/me/platform-access. Other calls may remain in-process. For example, Admission coordinates the bed allocation and initial rent setup in one PostgreSQL transaction. The highlighted modules already have code.

```mermaid
flowchart TB
  subgraph access["Access and enrollment"]
    biz[Businesses] -->|Resolve user| identity[Identity]
    biz -->|Check entitlement| sub[Subscriptions]
  end
  subgraph residents["Resident lifecycle"]
    admission[Admission] -->|Allocate bed| occ[Occupancy]
    admission -->|Set initial rate| rent[Rent]
    occ -->|Check bed| structure[Structure]
    rent -->|Read active stays| occ
  end
  subgraph operations["Property operations"]
    staff[Workforce] -->|Cleaning locations| structure
    expenses[Expenses] -->|Asset locations| structure
    wifi[Wi-Fi] -->|Check current room| occ
    incidents[Incidents] -->|Resolve assigned staff| staff
  end
  admission -->|Check property access| biz
  admission -->|Read published form| content[Content]
  messaging[Messaging] -->|Find unpaid months| rent
  messaging -->|Read templates| content
  reporting[Reporting] -->|Dues| rent
  reporting -->|Costs| expenses
  reporting -->|Availability| occ
  base[Foundation] -->|Record transactional history| audit[Audit]
  classDef existing fill:#d1fae5,stroke:#047857,color:#064e3b
  class identity,base,audit,biz existing
```

The diagram shows selected calls. All protected features enforce server-side scope and use shared audit infrastructure for applicable changes. The planned outbox and job tables handle asynchronous work without a separate message broker.
