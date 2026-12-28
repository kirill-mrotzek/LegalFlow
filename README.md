# LegalFlow

**Contract Lifecycle & Legal Risk Management Platform**

## Overview

LegalFlow is a backend Legal Tech platform for managing contracts, assessing contractual risks, providing explainable decision support, and managing legal review and approval workflows.

The project demonstrates how legal and business rules can be translated into deterministic, explainable software logic and integrated into contract-related workflows.

LegalFlow is built with Java and Spring Boot and is designed as a foundation for future AI-assisted contract analysis.

## Why LegalFlow?

Legal departments often need to:

- Evaluate contractual risks
- Determine the appropriate level of legal review
- Manage contract lifecycle states
- Control approval workflows
- Document important decisions
- Maintain an audit trail
- Identify upcoming contractual deadlines

LegalFlow models these processes as explicit business rules, risk factors, decision-support logic, workflow state transitions, and governance mechanisms.

The project demonstrates the practical intersection of:

- Legal expertise
- Legal Tech
- Backend Engineering
- Business Rule Engineering
- Contract Risk Management
- Workflow & Governance Engineering

---

## Key Features

### Contract Management

- Contract CRUD
- Contract search
- Filtering
- Pagination
- Contract status management
- Contract lifecycle management
- Contract renewal
- Upcoming contract deadlines

### Risk Management

- Explainable contractual risk assessment
- Configurable risk rules
- Type-safe risk factor model
- Risk scoring
- Risk levels: LOW / MEDIUM / HIGH
- Risk assessment history
- Risk dashboard

### Decision Support

- Explainable recommendations
- Decision support based on identifiable risk factors
- Legal review classification
- Standard / Enhanced legal review
- Decision history

### Review Workflow

- Review lifecycle management
- Explicit review state transitions
- Start / approve / reject review actions
- Role-based authorization
- Review governance

### Approval Workflow

- Sequential approval stages
- Role-based approval assignments
- Approval recipients
- Approval states: WAITING / PENDING / ACCEPTED / APPROVED / REJECTED / CANCELLED
- Approval history
- Approval state transition validation
- Concurrency protection

### Security & Governance

- Spring Security
- HTTP Basic authentication
- Role-based access control
- Method-level authorization
- Fine-grained authorities
- Audit trail
- Security-aware business operations
- Restricted Power Automate integration account

### API & Engineering

- REST API
- OpenAPI / Swagger documentation
- Centralized API error handling
- Bean Validation
- Transactional processing
- Pessimistic locking for critical operations
- Automated testing
- PostgreSQL persistence

---

# Architecture

```text
                         REST API
                            |
                            v
                  +-------------------+
                  |   Controllers     |
                  +---------+---------+
                            |
             +--------------+--------------+
             |              |              |
             v              v              v
      Contract          Risk          Decision
     Management       Assessment       Support
             |              |              |
             |              v              |
             |         Risk Engine          |
             |              |              |
             +--------------+--------------+
                            |
                            v
                  Legal Review Decision
                            |
                            v
                    Review Workflow
                            |
                            v
                    Approval Workflow
                            |
                            v
                     Human Decision
                            |
                            v
                  Audit / History Layer
                            |
                            v
                       PostgreSQL
```

The application separates several business concerns:

**Risk Assessment** — identifies and explains contractual risks.

**Decision Support** — translates identified risks into recommended organizational actions.

**Legal Review Decision** — determines the required level of legal review.

**Contract Lifecycle** — manages contractual lifecycle states.

**Review Workflow** — manages legal review state transitions.

**Approval Workflow** — manages sequential approval stages, assignments, recipients, and approval decisions.

**Governance & History** — records important decisions, risk assessments, renewals, approval history, and audit events.

---

# Risk Assessment

LegalFlow evaluates contracts using configurable risk rules.

Current risk factors include:

- High contract value
- Auto-renewal
- Long-term contract
- Foreign governing law within the EU
- Foreign governing law outside the EU
- Unlimited liability

Each risk factor contains:

- A type-safe `RiskFactorCode`
- Risk points
- An explanation
- A reason

The resulting assessment contains:

- Risk score
- Risk level
- Identifiable risk factors
- Explanations

Risk thresholds and selected rule parameters are externalized through application configuration.

The core legal and business decision logic remains implemented in Java.

### Risk Levels

```text
LOW
 |
 +-----------> MEDIUM
 |
 +-----------> HIGH
```

The risk engine is deterministic and explainable: the system can identify which rules contributed to the resulting risk assessment.

---

# Decision Support

The decision-support layer transforms risk assessment results into actionable recommendations.

It can provide:

- Recommended action
- Rationale
- Priority
- Required approval roles
- Next action

The model explicitly distinguishes between:

### Risk Assessment

**What risks exist?**

### Decision Support

**What organizational action should be considered based on those risks?**

The recommendations are explainable and based on identifiable risk factors rather than opaque scores.

---

# Legal Review

LegalFlow determines the required level of legal review based on contract characteristics and identified legal risks.

The system distinguishes between:

- Standard Review
- Enhanced Review

The legal review decision is stored together with:

- Review type
- Reason
- Decision timestamp
- Decision maker

Historical decisions are preserved separately from the current contract state.

---

# Review Workflow

Legal review is modeled as a separate workflow from the contract lifecycle.

Current review states:

```text
PENDING
   |
   v
IN_REVIEW
   |
   +-----------> APPROVED
   |
   +-----------> REJECTED
```

Available review actions include:

- Start review
- Approve review
- Reject review

The system validates allowed state transitions.

The project deliberately separates:

- Contract lifecycle state
- Legal review state
- Legal review type

This prevents workflow state from being confused with the contractual lifecycle.

## Approval Workflow

The approval workflow manages role-based approval assignments associated with a legal review.

The current implementation supports:

- Sequential approval stages
- Approval assignments and recipients
- Role-based approval authorization
- Explicit accept, approve, and reject actions
- Approval history
- Approval state transition validation
- Protection against concurrent approval state changes

Approval states:

```text
WAITING
   |
   v
PENDING
   |
   v
ACCEPTED
   |
   +-----------> APPROVED
   |
   +-----------> REJECTED
```

The workflow determines which approval is currently actionable and maintains the history of approval decisions.

Approval operations are validated against the assigned role, recipient, and current approval state.

---

# Contract Lifecycle

The contract lifecycle is modeled independently from the review workflow.

Current lifecycle states:

```text
DRAFT
  |
  v
SIGNED
  |
  v
ACTIVE
  +-----------> EXPIRED
  |
  +-----------> TERMINATED

EXPIRED -----------> ARCHIVED
TERMINATED --------> ARCHIVED
```

Invalid lifecycle transitions are rejected by the application.

Contract expiry is evaluated based on the contractual end date.

Contract renewal is modeled as a separate business operation: renewal extends the contractual end date without incorrectly treating renewal as a lifecycle state transition.

---

# Deadlines & Risk Dashboard

LegalFlow provides a query layer for upcoming contractual deadlines.

Upcoming deadlines can be queried based on a configurable time window.

The risk dashboard provides an aggregated view including:

- Total contracts
- High-risk contracts
- Medium-risk contracts
- Low-risk contracts
- Pending reviews
- Expiring contracts

The dashboard composes existing business services rather than duplicating their underlying business logic.

---

# History & Audit Trail

LegalFlow maintains historical records for important business decisions.

Current history components include:

- Risk Assessment History
- Legal Review Decision History
- Contract Renewal History
- Approval History
- Audit Trail

The audit trail records important business operations such as:

- Contract creation
- Contract updates
- Contract deletion
- Contract renewal
- Review start
- Review approval
- Review rejection
- Lifecycle status changes
- Approval-related events

Audit actors are derived from the authenticated security context rather than supplied by the client request.

This creates a foundation for governance, traceability, and security-aware decision workflows.

---

# Security

LegalFlow uses Spring Security for authentication and authorization.

The current implementation includes:

- HTTP Basic authentication
- Role-based access control
- Method-level authorization
- Fine-grained authorities
- Security-aware service methods
- Security integration tests

The authorization model distinguishes between different business responsibilities, including:

- Legal
- Finance
- Management
- Compliance
- Admin
- Power Automate (restricted integration account)

Authorization is expressed through business-specific authorities such as:

```text
CONTRACT_READ
CONTRACT_CREATE
CONTRACT_UPDATE
CONTRACT_DELETE
CONTRACT_STATUS_CHANGE

REVIEW_START
REVIEW_APPROVE
REVIEW_REJECT
REVIEW_STATUS_CHANGE

APPROVAL_ACCEPT

FINANCIAL_APPROVE
MANAGEMENT_APPROVE
COMPLIANCE_REVIEW
```

The current authentication implementation is intentionally lightweight and serves as the security foundation for future application-level authentication.

## Power Automate Integration Security

The Power Automate service account uses restricted permissions.

It can access the contract operations required for integration and start review workflows.

Approval decisions remain subject to business-role authorization, active approval assignments, and recipient validation.

---

# Reliability & Transaction Safety

LegalFlow incorporates transaction and concurrency controls for critical business operations.

The current implementation includes:

- Transactional service operations
- Pessimistic locking for critical approval operations
- Consistent contract-first locking order
- Protection against concurrent approval state changes
- Lifecycle state transition validation
- Typed approval state conflict exceptions
- HTTP 409 responses for invalid approval state transitions
- Centralized exception handling

These mechanisms help preserve data consistency when multiple requests attempt to modify the same contract or approval workflow.

---

# Power Automate Integration

LegalFlow exposes REST API endpoints that can be used by Microsoft Power Automate to orchestrate contract-related workflows.

The integration supports the following operations:

1. Contract creation
2. Risk assessment retrieval
3. Decision support retrieval
4. Starting a legal review workflow
5. Retrieving approval information

Power Automate communicates with LegalFlow through authenticated HTTP requests.

The integration uses a dedicated service account with restricted permissions.

Approval decisions remain separate from the Power Automate integration account and are performed by authorized users.

### Integration Scope

Implemented application capabilities:

- REST API integration endpoints
- Restricted service account
- Contract creation
- Risk assessment retrieval
- Decision support retrieval
- Review workflow initiation
- Approval workflow retrieval

Microsoft Forms and SharePoint are considered external components of the broader integration architecture. A live Microsoft 365 end-to-end integration is not claimed as completed.

For the architecture overview, see:

[Integration Architecture](docs/architecture/integration-architecture.md)

---

# Technology Stack

- Java 21
- Spring Boot
- Spring Web
- Spring Data JPA
- Hibernate
- PostgreSQL
- Flyway
- Bean Validation
- Spring Security
- Maven
- Lombok
- MapStruct
- JUnit 5
- Mockito
- Spring Boot Test
- MockMvc
- OpenAPI / Swagger

H2 was used during early development but has been removed from the current implementation.

---

# API

Main API areas include:

| Area | Endpoint |
|---|---|
| Contracts | `/contracts` |
| Risk Assessment | `/contracts/{id}/risk-assessment` |
| Decision Support | `/contracts/{id}/decision-support` |
| Contract Lifecycle | `/contracts/{id}/status` |
| Review Workflow | `/contracts/{id}/review/*` |
| Approval Workflow | `/contracts/{id}/approvals` |
| Accept Approval | `/approvals/{id}/accept` |
| Approve Approval | `/approvals/{id}/approve` |
| Risk Dashboard | `/dashboard/risk` |

OpenAPI documentation is available through Swagger UI when the application is running.

---

# Running the Application

## Requirements

- Java 21
- Maven
- PostgreSQL 17 or compatible PostgreSQL version

## Database

Create a PostgreSQL database and configure the application connection in:

```text
src/main/resources/application.properties
```

The database password should be supplied through an environment variable rather than committed to source control.

Example:

```text
LEGALFLOW_DB_PASSWORD
```

## Start the application

```bash
mvn spring-boot:run
```

Or build and run:

```bash
mvn clean package
java -jar target/legalflow-*.jar
```

---

# Testing

LegalFlow uses automated tests at several levels:

- Unit tests
- Service tests
- Repository tests
- Controller tests
- Integration tests
- Security tests
- API validation tests
- Error handling tests
- State transition tests
- End-to-end workflow tests through MockMvc
- PostgreSQL-backed end-to-end testing
- Approval workflow verification
- Audit event verification

The current test suite contains:

**331 tests — 0 failures — 0 errors**

The integration tests use a dedicated PostgreSQL test database.

The end-to-end workflow test verifies:

1. Contract creation through the REST API
2. Contract persistence
3. Risk assessment
4. Decision support
5. Review workflow initiation
6. Approval retrieval
7. Approval acceptance
8. Approval decision
9. Final review status
10. Audit event recording

The project therefore validates not only business logic in isolation, but also persistence, REST integration, security, workflow transitions, and database interactions.

The E2E test validates the LegalFlow application flow through its HTTP API and PostgreSQL database. It does not represent a live end-to-end test of Microsoft Forms and Power Automate in Microsoft 365.

---

# Swagger / OpenAPI

When the application is running, Swagger UI is available at:

`http://localhost:8080/swagger-ui/index.html`

---

# Example Workflow

A typical LegalFlow workflow:

```text
Create Contract
      |
      v
Risk Assessment
      |
      v
Decision Support
      |
      v
Legal Review Classification
      |
      +---- Standard Review
      |
      +---- Enhanced Review
      |
      v
Legal Review Workflow
      |
      v
Approval Workflow
      |
      +---- Accept
      |
      +---- Approve
      |
      +---- Reject
      |
      v
Contract Lifecycle
      |
      v
Signed / Active Contract
      |
      +---- Renewal
      |
      +---- Expiry
      |
      +---- Termination
      |
      v
Audit & History
```

The current implementation focuses on deterministic and explainable business logic.

AI-assisted contract analysis is planned as a subsequent development phase.

---

# Project Status

**Current phase: Power Automate Integration — completed**

LegalFlow has progressed from a contract and legal risk management backend to a platform with integrated review and approval workflow capabilities.

Implemented:

- Contract management
- Contract search and filtering
- Risk engine
- Configurable risk rules
- Risk API
- Risk assessment history
- Decision support
- Explainable recommendations
- Legal review classification
- Legal review workflow
- Contract lifecycle management
- Contract expiry
- Contract renewal
- Upcoming deadlines
- Risk dashboard
- Audit trail
- Decision history
- Approval assignments and recipients
- Sequential approval workflow
- Approval history
- Role-based access control
- Method-level authorization
- Restricted Power Automate service account
- Power Automate REST API integration
- PostgreSQL persistence
- Transaction-safe approval operations
- Pessimistic locking for critical operations
- Approval state conflict handling (HTTP 409)
- Dedicated REST controllers
- OpenAPI documentation
- Centralized error handling
- Automated test coverage
- End-to-end integration testing
- Integration architecture documentation

Current test status:

**331 / 331 tests passing**

---

# Roadmap

## Phase IX — Power Automate Integration

**Status: Completed**

- API contract and integration readiness
- Power Automate API integration
- Contract creation integration
- Risk assessment and decision support integration
- Review workflow integration
- Approval workflow API operations
- Error handling and reliability
- Transaction safety and concurrency protection
- End-to-end testing
- Integration architecture documentation

## Contract Intelligence

- Contract document model
- PDF / text extraction
- Clause analysis
- Rule-based document analysis

## AI / Legal AI

- LLM integration
- Embeddings
- Vector database
- Retrieval-Augmented Generation (RAG)
- AI-assisted contract risk analysis
- AI-assisted clause analysis
- AI Legal Agent

The AI layer will be introduced on top of the existing deterministic architecture rather than replacing it.

---

# Project Structure

The application follows a layered Spring Boot architecture.

```text
LegalFlow/
├── docs/
│   └── architecture/
│       └── integration-architecture.md
│
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── .../
│   │   │       ├── audit/
│   │   │       ├── config/
│   │   │       ├── controller/
│   │   │       ├── decision/
│   │   │       ├── dto/
│   │   │       ├── enums/
│   │   │       ├── exception/
│   │   │       ├── lifecycle/
│   │   │       ├── mapper/
│   │   │       ├── model/
│   │   │       ├── reference/
│   │   │       ├── repository/
│   │   │       ├── risk/
│   │   │       ├── security/
│   │   │       ├── service/
│   │   │       └── specification/
│   │   │
│   │   └── resources/
│   │       ├── application.properties
│   │       └── db/
│   │           └── migration/
│   │
│   └── test/
│       ├── java/
│       │   └── .../
│       └── resources/
│           └── application.properties
│
└── README.md
```

The controller layer is separated by business responsibility:

- `ContractController` — contract CRUD and search
- `RiskController` — risk assessment
- `DecisionSupportController` — decision support
- `ContractLifecycleController` — contract lifecycle
- `ReviewController` — review workflow
- `RiskDashboardController` — risk dashboard

---

# Design Principles

LegalFlow is built around several design principles:

- Separation of business concerns
- Explicit domain models
- Type-safe risk factor representation
- Explainable business decisions
- Configurable risk thresholds
- Explicit state transitions
- Separation of lifecycle and workflow states
- Validation at API and business levels
- Role-based authorization
- Security-aware business operations
- Transaction safety
- Concurrency protection
- Auditability and historical traceability
- Centralized error handling
- Automated testing
- Incremental architecture evolution

The project intentionally separates deterministic business logic from the future AI layer.

This allows AI-assisted functionality to be introduced without making core contractual workflows dependent on an opaque model.

---

# Future Legal AI Architecture

The planned AI layer will extend the existing deterministic risk and workflow architecture.

The intended direction includes:

```text
Contract Document
      |
      v
Text Extraction
      |
      v
Chunking
      |
      v
Embeddings
      |
      v
Vector Database
      |
      v
Retrieval
      |
      v
RAG / LLM
      |
      v
AI-Assisted Analysis
      |
      v
Legal Risk & Decision Support
```

The AI layer is planned and is not yet part of the current implementation.

The architectural goal is to combine:

**Deterministic Legal Logic**

with

**AI-Assisted Contract Intelligence**

while keeping the final business workflow explainable, auditable, and controllable.
