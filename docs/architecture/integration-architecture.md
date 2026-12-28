# LegalFlow — Integration Architecture

## 1. Overview

LegalFlow is a Spring Boot REST API application that supports contract management, risk assessment, decision support, approval workflows, and audit history.

The integration architecture connects Microsoft Power Automate to LegalFlow through authenticated REST API requests.

## 2. Integration Diagram

```mermaid
flowchart TD
    subgraph Microsoft["Microsoft Power Platform"]
        Forms["Microsoft Forms<br/>Contract intake"]
        PA["Power Automate<br/>Workflow orchestration"]
        Forms --> PA
    end

    subgraph LegalFlow["LegalFlow — Spring Boot Application"]
        API["REST API<br/>HTTP Basic Authentication"]

        CM["Contract Management"]
        RA["Risk Assessment"]
        DS["Decision Support"]
        AW["Approval Workflow"]
        AH["Audit & History"]

        API --> CM
        API --> RA
        API --> DS
        API --> AW

        CM --> AH
        AW --> AH
    end

    DB[("PostgreSQL<br/>Application Database")]

    PA -->|"Authenticated API requests"| API

    CM --> DB
    RA --> DB
    DS --> DB
    AW --> DB
    AH --> DB

    Users["Authorized LegalFlow Users"]
    Users -->|"Accept / Approve / Reject"| API

    SP["SharePoint<br/>Potential Document Storage"]
    PA -.->|"Potential integration"| SP

    classDef implemented fill:#d9ead3,stroke:#38761d,color:#000
    classDef external fill:#cfe2f3,stroke:#1155cc,color:#000
    classDef planned fill:#fce5cd,stroke:#e69138,color:#000

    class API,CM,RA,DS,AW,AH,DB implemented
    class Forms,PA,Users external
    class SP planned
```

## 3. Main Components

| Component | Responsibility |
|---|---|
| Microsoft Forms | Collects contract request information |
| Power Automate | Orchestrates the integration workflow |
| REST API | Provides authenticated access to LegalFlow |
| Contract Management | Creates and manages contracts |
| Risk Assessment | Evaluates contract risks |
| Decision Support | Determines required approval roles |
| Approval Workflow | Starts and manages approval processes |
| Audit & History | Records relevant business events |
| PostgreSQL | Persists application data |

## 4. API Integration

Power Automate communicates with LegalFlow through authenticated REST API endpoints.

The integration supports the following operations:

- Contract creation: `POST /contracts`
- Risk assessment: `GET /contracts/{id}/risk-assessment`
- Decision support: `GET /contracts/{id}/decision-support`
- Start review workflow: `POST /contracts/{id}/review/start`
- Retrieve approvals: `GET /contracts/{id}/approvals`

Approval actions are performed by authorized LegalFlow users:

- Accept approval: `POST /approvals/{id}/accept`
- Approve or reject approval: corresponding approval endpoints.

The Power Automate service account has restricted permissions and does not perform approval decisions.

Requests are protected by HTTP Basic Authentication and role-based authorization.

## 5. Data Persistence

PostgreSQL is the primary relational database.

It stores contract information, risk assessment results, approval assignments, approval records, approval history, and audit events.

## 6. Document Storage

SharePoint is considered as a potential external document storage component for contract-related files.

Its direct integration with LegalFlow is not represented as an implemented capability in this architecture.

## 7. Reliability and Security

The integration incorporates:

- Authentication and role-based access control.
- Transactional processing.
- Protection against concurrent approval state changes.
- Pessimistic locking for critical approval operations.
- Centralized exception handling.
- HTTP conflict responses for invalid approval state transitions.

## 8. End-to-End Testing

The integration is covered by an end-to-end test using Spring Boot, MockMvc, and PostgreSQL.

The test verifies contract creation, risk assessment, decision support, approval workflow, and audit event recording.

The test validates the LegalFlow application flow through its HTTP API and database. It does not represent a live end-to-end test of Microsoft Forms and Power Automate in Microsoft 365.
