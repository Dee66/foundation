# Day 1 Requirements Questions

**Purpose**: Structured question guide for the first stakeholder session
**How to use**: Work through each section with the relevant stakeholders. Capture answers in the right column. Each question is open-ended and designed to surface scope, constraints, and priorities.

---

## Priority Questions for Day 1

If time is limited, these questions must be answered to start coding:

1. **Authentication (1.1, 1.2, 1.3):** How do we identify the customer? What does the mobile app send?
2. **Workflow (2.1, 2.6):** What is the happy path? What does "onboarding complete" mean?
3. **Data (3.1, 3.2):** What fields do we collect? Which are mandatory?
4. **Integrations (4.1, 4.5):** Which DHA provider? Do we check for existing customers?
5. **Compliance (5.1, 5.3):** What FICA checks are required? What data stays in South Africa?
6. **Performance (6.1, 6.2):** Expected volume? Latency targets?
7. **Timeline (7.1, 7.3):** Sprint length? First deliverable?

Everything else can be clarified in subsequent sessions.

---

## 1. Authentication & Authorization

These questions determine ADR-005 (authentication strategy) and define the security model for every endpoint.

| # | Question | Notes / Answer |
| --- | ---------- | ---------------- |
| 1.1 | What identity provider does AcmeBank use for internal services today? Is there an existing OAuth2/OIDC provider, or do teams issue their own JWT tokens? | |
| 1.2 | Will the onboarding API be called directly by a mobile app, by a BFF (backend-for-frontend), or by another internal service? | |
| 1.3 | How should we identify the customer before they are fully onboarded? They do not have credentials yet. Walk us through what the mobile app sends on the first request. | |
| 1.4 | Are there different user roles in the onboarding process (applicant, reviewer, approver)? What can each role do that the others cannot? | |
| 1.5 | Does the mobile app maintain a session, or is every request stateless with a token? | |
| 1.6 | What happens when a token expires mid-onboarding? Does the customer restart, or do we resume from where they left off? | |

---

## 2. Onboarding Workflow

These questions define the state machine, the happy path, and the failure modes.

| # | Question | Notes / Answer |
| --- | ---------- | ---------------- |
| 2.1 | Walk us through the onboarding journey from the customer's perspective. What screens do they see, in what order? | |
| 2.2 | Which steps must happen in sequence, and which can happen in parallel? For example, can document upload start before identity verification completes? | |
| 2.3 | What happens when a step fails? Does the customer retry immediately, get a notification to come back later, or does a human reviewer intervene? | |
| 2.4 | Is there an approval step where a AcmeBank employee reviews the application before it is finalised? If so, what do they see and what actions can they take? | |
| 2.5 | Can a customer abandon onboarding and resume later? How long do we keep partial applications before they expire? | |
| 2.6 | What is the definition of "onboarding complete"? Is it when all checks pass, when an account number is generated, when the customer logs in for the first time, or something else? | |
| 2.7 | Are there different onboarding paths for different customer types (individual, minor, business, existing customer upgrading)? | |

---

## 3. Data Model

These questions shape the domain entities, database schema, and data retention rules.

| # | Question | Notes / Answer |
| --- | ---------- | ---------------- |
| 3.1 | What personal information do we collect from the customer? List every field. | |
| 3.2 | Which of those fields are mandatory at submission vs. collected progressively during the journey? | |
| 3.3 | What documents does the customer upload? Are there different document types (ID book, smart ID card, proof of address)? What formats and size limits apply? | |
| 3.4 | How long must we retain onboarding data after the process completes? How long after rejection or abandonment? | |
| 3.5 | When a customer's application is rejected, do we delete their biometric data immediately or retain it for the appeal period? | |
| 3.6 | FICA requires a full audit trail. Should we log every state transition (PENDING, VERIFYING, APPROVED) with timestamp and actor, or is the final outcome sufficient? If regulatory guidance is unclear, we will default to logging every transition. | |
| 3.7 | Is there existing data in another system that we need to migrate, or does this system start with a clean database? | |

---

## 4. External Integrations

These questions determine the adapter implementations, SLAs, and fallback behaviour.

| # | Question | Notes / Answer |
| --- | ---------- | ---------------- |
| 4.1 | Which provider do we use for DHA identity verification? Is it XDS, Home Affairs direct API, or another provider? What is the expected response time, and what is the SLA? | |
| 4.2 | For biometric liveness detection, are we using AWS Rekognition, a third-party provider, or AcmeBank's own solution? **Compliance note:** AWS Rekognition is not available in the Cape Town (South Africa) region, which means biometric data would need to leave South Africa for processing. POPIA restricts cross-border data transfers. What is the approved approach? | |
| 4.3 | Where are uploaded documents stored? S3 in af-south-1? Is there a separate document management system? | |
| 4.4 | How are customers notified (SMS, email, push notification, in-app)? Which provider handles each channel? | |
| 4.5 | Is there an existing CIF (Customer Information File) system we query to check if a person is already a AcmeBank customer? What does that API look like? | |
| 4.6 | What virus scanning solution does AcmeBank use? Is it a network appliance, or an API we call before storing a file? | |
| 4.7 | For each external service: what happens when it is down? Do we queue the request, show the customer an error, or proceed without that check? | |
| 4.8 | Are there rate limits on any external API? If we onboard 1000 customers per hour, will any integration become a bottleneck? | |

---

## 5. Compliance & Regulatory

These questions validate FICA/POPIA implementation and audit requirements.

| # | Question | Notes / Answer |
| --- | ---------- | ---------------- |
| 5.1 | What specific FICA checks must pass before a customer is considered verified? List each check and its data source. | |
| 5.2 | Does POPIA require explicit consent for biometric data collection? If so, what is the consent flow, and where do we record it? | |
| 5.3 | What data may leave the af-south-1 region, and what must stay? Biometric templates, personal information, verification results? | |
| 5.4 | What does the compliance team need from the audit trail? Is it a raw event log, a human-readable report, or both? | |
| 5.5 | Are there specific time windows for data deletion after rejection or account closure? | |
| 5.6 | Is there a data subject access request (DSAR) process we need to support? When a customer asks "what do you have on me?", what do we return? | |
| 5.7 | Are there planned regulatory changes (FICA amendments, POPIA guidance updates) that we should design around? | |

---

## 6. Non-Functional Requirements

These questions set performance budgets, availability targets, and operational constraints.

| # | Question | Notes / Answer |
| --- | ---------- | ---------------- |
| 6.1 | How many concurrent onboarding sessions do we expect at peak? What is the expected daily volume? | |
| 6.2 | What response time is acceptable for each step? For example: identity check < 5 seconds, document upload < 10 seconds, full journey < 10 minutes. | |
| 6.3 | What is the availability target? 99.9% (8.7 hours downtime/year) or higher? | |
| 6.4 | Is there a maintenance window, or must the system operate 24/7? | |
| 6.5 | Who monitors the system in production? Is there an existing on-call rotation, or does this team build it? | |
| 6.6 | What alerting thresholds matter? Error rate > X%, response time > Y ms, queue depth > Z? | |
| 6.7 | Are there geographic distribution requirements? Single region (af-south-1) or multi-region failover? | |
| 6.8 | What is the monthly infrastructure budget for this service? AWS costs scale with transaction volume (DHA calls, S3 storage, Rekognition if used). Should we optimize for cost or prioritize reliability and speed? | |

---

## 7. Team & Process

These questions align working practices for the 4-developer team.

| # | Question | Notes / Answer |
| --- | ---------- | ---------------- |
| 7.1 | What is the sprint cadence? One-week, two-week, or continuous delivery? | |
| 7.2 | Who is the product owner, and how available are they for daily clarifications? | |
| 7.3 | How do we prioritise the first features? Is it "thinnest possible slice" (one journey, end to end) or "all endpoints, then integrations"? | |
| 7.7 | How do we handle scope changes after a sprint starts? | |

---

## 8. Week 1 Logistics (Not Blocking for Day 1)

These questions are important but do not block coding:

| # | Question | Notes / Answer |
| --- | ---------- | ---------------- |
| 7.4 | Do we have staging and production environments ready, or does the team need to provision them? | |
| 7.5 | Is there a QA team, or does this team own testing end-to-end? | |
| 7.6 | What is the deployment approval process? Can the team deploy to staging autonomously, or does every deployment require sign-off? | |

---

## After the Session

For each answered question:

1. Update the relevant ADR if it resolves a pending decision
2. Create implementation tickets with acceptance criteria
3. Prioritise the first sprint backlog based on dependencies (authentication first, then the thinnest user journey)
4. Schedule follow-up sessions for unanswered questions

Unanswered questions are not blockers. The infrastructure supports all options. Capture "we don't know yet" honestly and move forward with what is decided.
