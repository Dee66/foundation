# Research: Facial Recognition & eKYC for Banking Customer Onboarding

**Date:** 2026-02-12  
**Audience:** Development team, architects, product owner  
**Status:** Research only; no implementation decisions until ADR review  
**Sources:** AWS documentation, POPIA Act, FIC (Financial Intelligence Centre), AcmeBank public website, ISO standards references, AWS sample repositories

---

## Table of Contents

1. [Executive Summary](#1-executive-summary)
2. [Facial Recognition in Banking Onboarding](#2-facial-recognition-in-banking-onboarding)
3. [eKYC Flow: Step-by-Step](#3-ekyc-flow-step-by-step)
4. [AWS Rekognition Deep Dive](#4-aws-rekognition-deep-dive)
5. [Liveness Detection](#5-liveness-detection)
6. [Frontend Technology Choices](#6-frontend-technology-choices)
7. [South African Regulatory Requirements](#7-south-african-regulatory-requirements)
8. [Architecture Patterns](#8-architecture-patterns)
9. [Security Considerations](#9-security-considerations)
10. [Mapping to Current Codebase](#10-mapping-to-current-codebase)
11. [Open Questions for ADRs](#11-open-questions-for-adrs)
12. [Appendix: SA ID Number Validation](#appendix-a-sa-id-number-validation)
13. [Appendix: AWS API Reference Summary](#appendix-b-aws-api-reference-summary)

---

## 1. Executive Summary

Modern banking onboarding combines **document verification** (ID document OCR), **biometric verification** (facial comparison), and **liveness detection** (anti-spoofing) into a single digital flow called **eKYC** (electronic Know Your Customer). For a South African bank like AcmeBank, this must comply with **FICA** (Financial Intelligence Centre Act) for identity verification and **POPIA** (Protection of Personal Information Act) for biometric data handling.

### Key Findings

| Area | Recommendation | Confidence |
| ------ | --------------- | ------------ |
| Biometric engine | AWS Rekognition (already scaffolded as `BiometricVerification` port) | High |
| Liveness detection | AWS Rekognition Face Liveness (ISO 30107-3 level) | High |
| Document OCR | Amazon Textract (pairs with Rekognition for ID extraction) | High |
| Frontend for web | React (AWS Amplify FaceLivenessDetector component is React-native) | High |
| Frontend for mobile | React Native (AWS Amplify has native iOS/Android SDKs) | Medium |
| ID verification | DHA integration via third-party (XDS, Experian SA, or similar) | Medium |
| Image transfer | Multipart upload (not base64) for anything >100KB | High |
| Data residency | af-south-1 (Cape Town) for POPIA compliance | High |

### What This Means for Our Codebase

Our existing `BiometricVerification` port interface already models the right abstractions (`compareFaces`, `detectLiveness`). The `IdentityVerification` port covers DHA integration. The `DocumentStorage` port covers S3 image storage. **No new ports are needed**. The current architecture anticipated this workflow correctly.

---

## 2. Facial Recognition in Banking Onboarding

### 2.1 How Modern Banks Implement Facial Verification

The standard pattern used by banks (AU Small Finance Bank, Aella Credit, Carbon/OneFi, and increasingly South African banks) follows a **three-step verification model**:

#### Step 1: Document Capture

- User photographs their government-issued ID (SA Smart ID card, green ID book, or passport)
- OCR extracts text fields (name, ID number, date of birth)
- The photo on the ID document is extracted as the **reference face**

#### Step 2: Selfie Capture with Liveness

- User takes a live selfie through the device camera
- Liveness detection confirms a real person (not a photo/video/mask)
- A **reference image** (best frame) is extracted from the liveness session

#### Step 3: Face Comparison

- The selfie reference image is compared against the ID document photo
- A **similarity score** (0-100) determines match/no-match
- Typical threshold: 90%+ similarity for banking

### 2.2 Typical UX Flow

```text
[Welcome Screen]
    → "Let's verify your identity"
    → Explain what's needed (ID card + selfie)
    
[ID Document Capture]
    → Camera opens (rear camera)
    → Guide overlay shows card placement
    → Auto-capture when document is detected
    → Review screen: "Is the text readable?"
    → Option to retake
    
[Selfie with Liveness]
    → Camera opens (front camera)
    → Instruction: "Position your face in the oval"
    → Colored lights flash on screen (anti-spoofing)
    → 3-second countdown, then capture
    → Processing spinner: "Verifying..."
    
[Result]
    → Success: Continue to next onboarding step
    → Failure: "We couldn't verify you" + retry option
    → Max retries (typically 3): Route to branch visit
```

### 2.3 Real-World Benchmarks

- **AU Small Finance Bank** (India): 2.7M+ customers onboarded via video KYC using Rekognition
- **Aella Credit** (West Africa): "Reduced verification errors significantly." Specifically noted Rekognition's accuracy across diverse skin tones
- **Q5id**: False acceptance rate of 1 in 933 billion using Rekognition
- **Software Colombia**: Reduced identity spoofing fraud by 95% using Face Liveness

---

## 3. eKYC Flow: Step-by-Step

### 3.1 Complete Flow Architecture

```text
┌──────────────────────────────────────────────────────────────────┐
│                     CLIENT (Mobile/Web App)                      │
├──────────────────────────────────────────────────────────────────┤
│                                                                  │
│  1. Collect personal info  ──→  Basic form (name, ID number)     │
│  2. Validate SA ID number  ──→  Luhn check (client-side)         │
│  3. Capture ID document    ──→  Camera + document guide overlay  │
│  4. Upload ID image        ──→  Multipart POST to backend        │
│  5. Liveness check         ──→  FaceLivenessDetector component   │
│  6. Wait for result        ──→  Polling or WebSocket             │
│  7. Show result            ──→  Success/retry/branch fallback    │
│                                                                  │
└─────────────┬────────────────────────────────────────────────────┘
              │
              ▼
┌──────────────────────────────────────────────────────────────────┐
│                     BACKEND (Spring Boot)                        │
├──────────────────────────────────────────────────────────────────┤
│                                                                  │
│  1. Receive ID image       ──→  Virus scan, size/type validation │
│  2. Store image            ──→  S3 (encrypted, af-south-1)       │
│  3. Extract text from ID   ──→  Amazon Textract (OCR)            │
│  4. Validate ID number     ──→  Cross-check OCR vs submitted     │
│  5. Create liveness session──→  Rekognition CreateFaceLivenessSession │
│  6. Return session ID      ──→  Client uses for liveness check   │
│  7. Get liveness results   ──→  Rekognition GetFaceLivenessSessionResults │
│  8. Compare faces          ──→  Rekognition CompareFaces          │
│  9. DHA verification       ──→  Third-party API (XDS/Experian)   │
│  10. Store result          ──→  Audit log (pass/fail + scores)   │
│  11. Delete raw images     ──→  Retention policy enforcement     │
│                                                                  │
└──────────────────────────────────────────────────────────────────┘
```

### 3.2 API-Level Flow Detail

| Step | Client Action | Backend Endpoint | External Service | Response |
| ------ | -------------- | ----------------- | ------------------ | ---------- |
| 1 | Submit personal info | `POST /api/v1/onboarding/start` | None | `onboardingId` |
| 2 | Upload ID document photo | `POST /api/v1/onboarding/{id}/document` | VirusScanner, S3 | `documentId` |
| 3 | Request liveness session | `POST /api/v1/onboarding/{id}/liveness` | Rekognition | `sessionId` |
| 4 | Complete liveness (client-side SDK) | - (direct to AWS) | Rekognition Streaming | - |
| 5 | Notify backend liveness done | `POST /api/v1/onboarding/{id}/liveness/{sessionId}/complete` | Rekognition (get results) | Liveness score |
| 6 | - (backend auto) | - | Rekognition CompareFaces | Similarity score |
| 7 | - (backend auto) | - | Textract + DHA | Extracted data + verification |
| 8 | Poll for result | `GET /api/v1/onboarding/{id}/status` | None | Status + next steps |

### 3.3 Image Quality Requirements

For successful face comparison, input images must meet:

| Requirement | Minimum | Recommended |
| ------------- | --------- | ------------- |
| Resolution | 80x80 pixels (face region) | 200x200+ pixels |
| File size | 5KB | 100KB - 5MB |
| Format | JPEG, PNG | JPEG (smaller transfer) |
| Face visibility | Both eyes visible | Full face, no obstructions |
| Lighting | Evenly lit | No harsh shadows |
| Angle | Within 30° of frontal | Direct frontal |

---

## 4. AWS Rekognition Deep Dive

### 4.1 Services Used in Identity Verification

| Service | Purpose | API Operations |
| --------- | --------- | ---------------- |
| **Rekognition** | Face detection, comparison, liveness | CompareFaces, DetectFaces, CreateFaceLivenessSession, GetFaceLivenessSessionResults |
| **Textract** | ID document OCR | AnalyzeDocument, AnalyzeID |
| **S3** | Image storage | PutObject, GetObject, DeleteObject |
| **Cognito** | Frontend auth for Amplify SDK | (managed by Amplify) |

### 4.2 CompareFaces API

The core face-matching operation. Compares a source face (selfie) against a target face (ID document photo).

**Java SDK v2 usage pattern:**

```java
// This is reference documentation, not implementation code.
// Actual implementation depends on ADR decisions.

CompareFacesRequest request = CompareFacesRequest.builder()
    .sourceImage(Image.builder()
        .s3Object(S3Object.builder()
            .bucket("onboarding-images")
            .name("selfie-reference.jpg")
            .build())
        .build())
    .targetImage(Image.builder()
        .s3Object(S3Object.builder()
            .bucket("onboarding-images")
            .name("id-document-face.jpg")
            .build())
        .build())
    .similarityThreshold(90.0f)  // Banking-grade threshold
    .build();

CompareFacesResponse response = rekognitionClient.compareFaces(request);

// Key outputs:
// response.faceMatches()         - List of matching faces with similarity scores
// response.unmatchedFaces()      - Faces that didn't match
// response.sourceImageFace()     - Bounding box + confidence of detected source face
```

**Key parameters:**

- `similarityThreshold`: Float 0-100. Faces below this aren't returned as matches. Banking: 90%+.
- Images can be provided as S3 references or raw bytes (`Image.builder().bytes(...)`)
- Max image size: 5MB (S3) or 5MB (bytes)
- Recommended: Use S3 references (avoids base64 bloat in API calls)

### 4.3 Face Liveness Session Flow

The Face Liveness feature uses a **session-based architecture**:

```text
Backend                          Client App                       AWS Rekognition
   │                                │                                   │
   │  1. CreateFaceLivenessSession  │                                   │
   │ ──────────────────────────────►│                                   │
   │  ◄── sessionId ───────────────│                                   │
   │                                │                                   │
   │                                │  2. FaceLivenessDetector(sessionId)│
   │                                │ ─────────────────────────────────►│
   │                                │   (WebSocket streaming of video)  │
   │                                │ ◄── real-time feedback ──────────│
   │                                │ ◄── DisconnectEvent ─────────────│
   │                                │                                   │
   │  3. GetFaceLivenessSessionResults(sessionId)                       │
   │ ──────────────────────────────────────────────────────────────────►│
   │  ◄── confidence score + reference image + audit images ───────────│
   │                                │                                   │
```

**API Operations:**

| Operation | Who Calls It | Purpose |
| ----------- | ------------- | --------- |
| `CreateFaceLivenessSession` | Backend | Creates a session, returns `sessionId` |
| `StartFaceLivenessSession` | Amplify SDK (client) | Streams video to Rekognition |
| `GetFaceLivenessSessionResults` | Backend | Retrieves confidence score + images |

**Session results include:**

- `confidence`: Float 0-100, probability the person is real and live
- `referenceImage`: Best-quality frame extracted (use for downstream CompareFaces)
- `auditImages`: Up to 4 frames for audit trail
- `sessionId`: Correlation ID for the entire check

### 4.4 DetectFaces API

Used for preliminary face quality validation before comparison:

```java
DetectFacesRequest request = DetectFacesRequest.builder()
    .image(Image.builder().s3Object(/* ... */).build())
    .attributes(Attribute.ALL)  // Returns all facial attributes
    .build();

DetectFacesResponse response = rekognitionClient.detectFaces(request);

// Useful outputs:
// faceDetails.confidence()     - Face detection confidence
// faceDetails.quality()        - Brightness + sharpness scores
// faceDetails.pose()           - Yaw, pitch, roll angles
// faceDetails.eyesOpen()       - Are eyes open?
// faceDetails.sunglasses()     - Wearing sunglasses?
```

**Use case:** Call DetectFaces on the uploaded ID document to validate image quality BEFORE attempting CompareFaces. If quality is poor, reject early with a helpful message.

### 4.5 Amazon Textract for ID Documents

Textract's `AnalyzeID` operation is purpose-built for identity documents:

```java
AnalyzeIdRequest request = AnalyzeIdRequest.builder()
    .documentPages(Document.builder()
        .s3Object(/* ID document image in S3 */)
        .build())
    .build();

// Returns structured fields:
// FIRST_NAME, LAST_NAME, DATE_OF_BIRTH, DOCUMENT_NUMBER,
// EXPIRATION_DATE, ID_TYPE, etc.
```

### 4.6 Cost Considerations

| Operation | Price (us-east-1) | Notes |
| ----------- | ------------------ | ------- |
| CompareFaces | $0.001 per image | Both source + target count |
| DetectFaces | $0.001 per image | |
| Face Liveness | $0.025 per session | Includes streaming + analysis |
| Textract AnalyzeID | $0.015 per page | |

For 10,000 onboardings/month: ~$420 (DetectFaces + Liveness + CompareFaces + Textract)

### 4.7 Alternatives to AWS Rekognition

| Provider | Strengths | Weaknesses |
| ---------- | ----------- | ------------ |
| **Azure Face API** | Strong liveness, GDPR focus | No af-south-1 data center |
| **Google Cloud Vision** | Excellent OCR | Facial comparison less mature for KYC |
| **iProov** | Banking-focused, ISO 30107-3 certified | Expensive, proprietary |
| **FaceTec** | 3D liveness, iBeta Level 2 certified | Requires on-device SDK |
| **Onfido** | Full eKYC platform (document + face) | Less control, higher cost |
| **Jumio** | Regulatory compliance focus | Black box, less customizable |

**Recommendation:** AWS Rekognition because:

1. Already using AWS infrastructure (S3, SQS, SNS scaffolded)
2. af-south-1 region available (POPIA data residency)
3. Java SDK v2 support (matches our stack)
4. Face Liveness is fully managed (no ML expertise needed)
5. React Amplify component available (reduces frontend work)

---

## 5. Liveness Detection

### 5.1 The Problem

Without liveness detection, attackers can:

- Hold a **printed photo** in front of the camera
- Display a **digital photo or video** on another device
- Wear a **3D-printed mask** resembling the target person
- Inject a **pre-recorded video** via virtual camera software
- Use **deepfake** technology to generate synthetic faces

### 5.2 ISO/IEC 30107-3: Presentation Attack Detection (PAD)

The international standard for biometric presentation attack detection:

- **Level 1 (PAD Level A):** Detects naive attacks (printed photos, screen photos)
- **Level 2 (PAD Level B):** Detects sophisticated attacks (video replay, 3D masks, deepfakes)
- Testing by accredited labs (e.g., iBeta Quality Assurance)
- Metrics: **APCER** (Attack Presentation Classification Error Rate) and **BPCER** (Bona Fide Presentation Classification Error Rate)

AWS Rekognition Face Liveness detects:

- Printed photo attacks
- Digital photo/video on screen
- 3D mask attacks
- Virtual camera / video injection attacks
- Deepfake video attacks

### 5.3 How AWS Face Liveness Works

1. Device renders a **colored oval** on screen
2. User moves face into the oval
3. A **sequence of colored lights** is displayed (challenge-response)
4. The lights reflect off the user's face, creating a unique pattern
5. Video is streamed in real-time to Rekognition
6. ML models analyze:
   - Light reflection patterns on the face (proves 3D structure)
   - Temporal consistency (proves not a static image)
   - Camera-level signals (detects virtual cameras)
   - Face texture analysis (detects masks)

### 5.4 End-User Experience (from AWS documentation)

1. **Start Screen:** Introduction + photosensitive warning
2. **Begin Check:** User taps "Begin check"
3. **Countdown:** 3-second countdown on camera view
4. **Oval + Lights:** User positions face in oval, colored lights flash
5. **Verifying:** Loading spinner ("Verifying...")
6. **Result:** Success notification or retry prompt

**Time to complete:** 2-5 seconds of active user participation  
**Retry behavior:** Configurable max retries (recommend 3)

### 5.5 Liveness Confidence Thresholds

| Threshold | Use Case | False Reject Rate |
| ----------- | ---------- | ------------------- |
| 50% | Low security (age verification) | Very low |
| 70% | Medium security (account creation) | Low |
| 90% | High security (banking, financial) | Moderate |
| 95%+ | Maximum security (high-value transactions) | Higher |

**Banking recommendation:** 90% threshold with fallback to branch visit.

---

## 6. Frontend Technology Choices

### 6.1 Framework Comparison for Banking

| Criterion | React | Angular | Vue |
| ----------- | ------- | --------- | ----- |
| **AWS Amplify support** | First-class (FaceLivenessDetector) | Community wrapper | Community wrapper |
| **Banking adoption** | High (fintech standard) | High (enterprise/enterprise banking) | Lower |
| **Mobile companion** | React Native (shared knowledge) | Ionic/NativeScript | Capacitor |
| **Type safety** | TypeScript support | TypeScript native | TypeScript support |
| **Component libraries** | MUI, Ant Design, Chakra | Angular Material | Vuetify, Quasar |
| **Accessibility (a11y)** | Good (manual effort) | Good (built-in ARIA) | Good |
| **Bundle size** | ~45KB | ~180KB | ~33KB |
| **Learning curve** | Moderate | Steep | Gentle |
| **Talent pool (SA)** | Large | Large | Smaller |

### 6.2 Why React is the Strongest Choice

1. **AWS Amplify FaceLivenessDetector is a React component.** This is the decisive factor. AWS provides:
   - `@aws-amplify/ui-react-liveness`: pre-built liveness UI
   - Handles camera access, video streaming, result display
   - Tested across device types and browsers
   - No need to build camera/liveness UI from scratch

2. **React Native for mobile:** shared React knowledge, code reuse potential
3. **Amplify React sample app exists:** [rekognition-identity-verification](https://github.com/aws-samples/rekognition-identity-verification) uses React frontend
4. **AcmeBank's existing app** is mobile-first; React Native gives native performance

### 6.3 Mobile Framework Comparison

| Criterion | React Native | Flutter |
| ----------- | ------------- | --------- |
| **AWS Amplify SDKs** | First-class support | Community packages |
| **Camera access** | react-native-camera, expo-camera | camera plugin |
| **Face Liveness SDK** | AWS provides native iOS/Android SDKs | Would need bridge |
| **Language** | JavaScript/TypeScript | Dart |
| **Code sharing with web** | High (React knowledge) | Lower |
| **Native performance** | Near-native | Near-native |
| **South African dev pool** | Larger | Growing |

**Recommendation:** React Native, primarily because AWS Amplify's Face Liveness has first-class React Native support.

### 6.4 Browser APIs Required for Facial Capture

| API | Purpose | Support |
| ----- | --------- | --------- |
| **MediaDevices.getUserMedia()** | Camera access | All modern browsers |
| **MediaStream API** | Video stream handling | All modern browsers |
| **Canvas API** | Frame extraction from video | All modern browsers |
| **WebRTC (RTCPeerConnection)** | Real-time video streaming | All modern browsers |
| **Permissions API** | Camera permission management | Chrome, Firefox, Edge |
| **Screen Orientation API** | Lock orientation during capture | Mobile browsers |

**Note:** The Amplify `FaceLivenessDetector` component abstracts all of these. If using Amplify, you don't directly interact with these APIs.

### 6.5 Camera Access Code Pattern (for reference)

```javascript
// This is what happens INSIDE the Amplify component.
// You generally don't write this yourself.

const stream = await navigator.mediaDevices.getUserMedia({
    video: {
        facingMode: 'user',        // Front camera
        width: { ideal: 1280 },
        height: { ideal: 720 },
        frameRate: { ideal: 30 }
    },
    audio: false
});

const videoElement = document.querySelector('video');
videoElement.srcObject = stream;

// For ID document capture (back camera):
const docStream = await navigator.mediaDevices.getUserMedia({
    video: {
        facingMode: 'environment',  // Rear camera
        width: { ideal: 1920 },
        height: { ideal: 1080 }
    }
});
```

---

## 7. South African Regulatory Requirements

### 7.1 FICA (Financial Intelligence Centre Act, No. 38 of 2001)

FICA mandates Customer Due Diligence (CDD) for all financial institutions. For customer onboarding:

**Required identification documents (Section 21):**

- South African Smart ID Card, or
- South African green ID book (valid until expiry), or
- Valid passport (foreign nationals)
- Plus proof of residential address (utility bill, bank statement, lease <3 months old)

**Electronic verification is permitted** under FICA Amendment Act (2017), which allows:

- Electronic facial verification against ID document
- Biometric verification
- Third-party identity verification services (accredited by SARB)

**Key FICA requirements for digital onboarding:**

| Requirement | Implementation |
| ------------- | --------------- |
| Verify identity | Compare selfie to ID document photo |
| Verify ID number | Cross-reference with DHA database |
| Record keeping | Store verification results for 5 years minimum |
| Risk-based approach | Higher-risk customers require enhanced due diligence |
| Suspicious activity | Report to FIC via goAML system |
| PEP screening | Check Politically Exposed Persons lists |
| Sanctions screening | Check UN, EU, OFAC sanctions lists |

### 7.2 POPIA (Protection of Personal Information Act, No. 4 of 2013)

POPIA is South Africa's data protection law (analogous to GDPR), fully enforceable since July 2021.

**Biometric data is classified as "special personal information" under Section 26.**

This means:

1. **Explicit consent required:** user must actively opt in to biometric processing
2. **Purpose limitation:** biometric data can only be used for the purpose stated (identity verification)
3. **Data minimisation:** only collect what's necessary
4. **Storage limitation:** delete when no longer needed
5. **Security safeguards:** "appropriate, reasonable technical and organisational measures"
6. **Data subject rights:** users can request access, correction, deletion
7. **Breach notification:** notify Information Regulator and affected persons

**Penalties for non-compliance:**

- Fines: R1 million to R10 million
- Imprisonment: 1-10 years (extreme cases)
- Compensation to affected data subjects
- Reputational damage

### 7.3 POPIA Compliance Checklist for Biometric Onboarding

| # | Requirement | Implementation |
| --- | ------------ | --------------- |
| 1 | Obtain explicit consent before capturing biometric data | Consent screen with clear explanation, checkbox, timestamp |
| 2 | Explain purpose of biometric collection | "To verify your identity for account opening" |
| 3 | Explain who will process the data | "AcmeBank Bank and our identity verification service provider (AWS)" |
| 4 | Allow withdrawal of consent | Provide mechanism to cancel and delete data |
| 5 | Store biometric data in South Africa or adequate jurisdiction | Use AWS af-south-1 (Cape Town) region |
| 6 | Encrypt biometric data at rest | S3 server-side encryption (AES-256 or KMS) |
| 7 | Encrypt biometric data in transit | TLS 1.3 for all API calls |
| 8 | Implement access controls | IAM roles, no direct access to biometric S3 bucket |
| 9 | Define retention period | Delete raw images after verification (keep only pass/fail result) |
| 10 | Maintain processing records | Audit log of all biometric processing activities |
| 11 | Appoint Information Officer | Required by POPIA Section 55 |
| 12 | Conduct DPIA (Data Protection Impact Assessment) | Required before processing special personal information |

### 7.4 Cross-Border Data Transfer (POPIA Section 72)

Biometric images sent to AWS Rekognition may cross borders. POPIA Section 72 allows transfer only if:

- The recipient country has adequate data protection, OR
- The data subject consents, OR
- Transfer is necessary for contract performance, OR
- Binding corporate rules are in place

**Mitigation:** Use AWS af-south-1 (Cape Town) region. Rekognition Face Liveness is available in select regions; if not available in af-south-1, data may route through us-east-1. This needs verification and explicit consent from the user.

**Current Rekognition Face Liveness regions:** us-east-1, us-west-2, eu-west-1, ap-south-1, ap-northeast-1. **Not yet available in af-south-1.** This is a critical finding; see [Open Questions](#11-open-questions-for-adrs).

### 7.5 DHA (Department of Home Affairs) Integration

South African banks verify identity against the DHA National Population Register. This is typically done through accredited third-party providers:

| Provider | Service | Integration |
| ---------- | --------- | ------------- |
| **XDS** | ID verification, address verification | REST API |
| **Experian SA** | Identity, credit, fraud screening | REST API |
| **TransUnion SA** | Identity verification, credit check | REST API |
| **ABSA (HomeAffairs4U)** | Direct DHA access (bank consortium) | Proprietary |

**What DHA verification returns:**

- Confirmation that ID number is valid and matches the person
- Photo on file (can be compared against selfie)
- Deceased status check
- ID document status (valid, expired, reported stolen)

### 7.6 SA ID Number Format and Validation

The South African ID number is a 13-digit number encoding personal information:

```text
YYMMDD SSSS C A Z
│      │    │ │ │
│      │    │ │ └── Check digit (Luhn algorithm)
│      │    │ └──── Citizenship (0=SA, 1=permanent resident)
│      │    └────── Obsolete (was race classification, now always 8)
│      └─────────── Gender sequence (0000-4999 female, 5000-9999 male)
└──────────────────── Date of birth
```

**Validation rules (already implemented in our `@SaIdNumber` validator):**

1. Exactly 13 digits
2. Valid date of birth (positions 1-6)
3. Gender sequence (positions 7-10): 0000-4999 = female, 5000-9999 = male
4. Citizenship digit (position 12): 0 or 1
5. Luhn checksum on all 13 digits must pass

**Note:** Our codebase already has `@SaIdNumber` and `@SaPhoneNumber` validators in `infrastructure/validation/`. These are correctly implemented for format validation. Business validation (checking against DHA) is a separate concern that belongs in the `IdentityVerification` port.

---

## 8. Architecture Patterns

### 8.1 Frontend-Backend Communication for Facial Recognition

#### Pattern 1: Backend-Proxied (Recommended)

```text
Client App ──→ Spring Boot Backend ──→ AWS Rekognition
                    ▲                         │
                    └─────────────────────────┘
                    (backend retrieves results)
```

- Client uploads images to backend
- Backend stores in S3
- Backend calls Rekognition APIs
- Client never talks directly to AWS

**Pros:** Full control, audit logging, rate limiting, security  
**Cons:** Backend is a bottleneck for image uploads

#### Pattern 2: Direct Upload with Backend Orchestration (Recommended for Liveness)

```text
Client App ──→ Spring Boot Backend ──→ CreateFaceLivenessSession
    │              ▲                         │
    │              │                    sessionId
    │              │                         │
    │              └─────────────────────────┘
    │
    ├── FaceLivenessDetector(sessionId) ──→ AWS Rekognition Streaming
    │                                          (direct WebSocket)
    │
    └── "Liveness complete" ──→ Backend ──→ GetFaceLivenessSessionResults
```

- Backend creates the liveness session
- Client streams video directly to Rekognition (via Amplify SDK)
- Backend retrieves results afterward

**Pros:** No video proxy through backend, lower latency  
**Cons:** Client needs AWS credentials (via Cognito Identity Pool)

#### Pattern 3: Presigned URL Upload (Recommended for document images)

```text
Client App ──→ Backend: "Give me upload URL"
    │                    │
    │              S3 presigned URL
    │              ◄─────┘
    │
    ├── Upload image directly to S3 (presigned URL)
    │
    └── "Upload complete" ──→ Backend ──→ Process image
```

**Pros:** Large file upload doesn't go through backend, scalable  
**Cons:** Slight complexity in presigned URL flow

### 8.2 Image Transfer: Base64 vs Multipart

| Approach | Max Size | Overhead | Use Case |
| ---------- | ---------- | ---------- | ---------- |
| **Base64 in JSON** | ~1MB practical | 33% size increase | Thumbnails, small images |
| **Multipart form-data** | 5MB+ | No overhead | Document photos, selfies |
| **S3 presigned URL** | 5GB | No overhead | Large files, direct upload |

**Recommendation:**

- **Document upload:** S3 presigned URL (user uploads directly to S3)
- **ID document photo:** Multipart form-data to backend (backend stores to S3)
- **Selfie/liveness:** Handled by Amplify SDK (streams directly to Rekognition)
- **Never use base64** for face images (too large, wastes bandwidth)

### 8.3 Image Size and Quality Management

```java
// Validations to apply on image upload (backend)
public class ImageUploadValidator {
    static final long MAX_FILE_SIZE = 5 * 1024 * 1024;  // 5MB
    static final long MIN_FILE_SIZE = 10 * 1024;         // 10KB
    static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/png");
    static final int MIN_DIMENSION = 100;               // pixels
    static final int MAX_DIMENSION = 4096;              // pixels
}
```

### 8.4 Handling Poor Quality Images

A critical UX concern. The pattern:

```text
1. Client captures image
2. Client-side quality check (optional, using JavaScript):
   - Is the image too dark/bright?
   - Is there detectable blur?
   - Is the file too small? (probably bad quality)
3. Upload to backend
4. Backend calls DetectFaces for quality assessment:
   - face.quality().brightness() < 40 → "Image too dark"
   - face.quality().sharpness() < 30 → "Image too blurry"
   - face.pose().yaw() > 30 → "Please face the camera directly"
   - face.sunglasses().value() == true → "Please remove sunglasses"
   - No face detected → "We couldn't detect a face in this image"
5. Return specific, actionable feedback to user
6. User retakes photo with guidance
```

**Error message guidelines:**

- Be specific: "Your photo is too dark" not "Photo rejected"
- Be actionable: "Move to a well-lit area" not just "Try again"
- Don't be technical: No "brightness score 23/100"
- Offer alternatives: After 3 failures, suggest branch visit

### 8.5 Async vs Sync Processing

| Operation | Duration | Pattern |
| ----------- | ---------- | --------- |
| Image upload | 1-3s | Synchronous (user waits) |
| Virus scan | 1-5s | Synchronous (block until clean) |
| Liveness check | 2-5s | Semi-sync (client-side SDK, streaming) |
| Face comparison | 1-2s | Synchronous |
| Document OCR | 2-5s | Async (notify when ready) |
| DHA verification | 2-30s | Async (external dependency, unpredictable) |

**Recommendation:** Steps 1-4 (upload through liveness) are synchronous from the user's perspective. Steps 5-7 (comparison, OCR, DHA) happen in the background with a status polling endpoint.

---

## 9. Security Considerations

### 9.1 Biometric Data Storage Regulations

Under POPIA, biometric data is "special personal information." Storage requirements:

| Requirement | Implementation |
| ------------- | --------------- |
| **Encryption at rest** | S3 SSE-KMS (customer-managed key in af-south-1) |
| **Encryption in transit** | TLS 1.3 minimum for all channels |
| **Access control** | Dedicated IAM role for biometric S3 bucket, no human access |
| **Logging** | CloudTrail logging on all S3 access |
| **Separation** | Biometric images in separate S3 bucket from other documents |
| **Key management** | AWS KMS with automatic key rotation |

### 9.2 Data Retention Policy

| Data Type | Retention | Justification |
| ----------- | ----------- | --------------- |
| Raw selfie images | Delete after verification complete (minutes) | POPIA minimisation |
| ID document images | Delete after OCR extraction (minutes) | POPIA minimisation |
| Liveness reference image | Delete after face comparison (minutes) | POPIA minimisation |
| Liveness audit images | 90 days (fraud investigation window) | FICA audit requirement |
| Verification result (pass/fail) | 5 years minimum | FICA record-keeping |
| Similarity scores | 5 years minimum | FICA record-keeping |
| Consent records | Duration of relationship + 5 years | POPIA compliance |
| Audit log entries | 5 years minimum | FICA record-keeping |

**Principle:** Store the **result**, not the **evidence**. Delete raw biometric images as soon as comparison is done. Keep only the decision (match/no-match) and scores.

### 9.3 Consent Requirements

POPIA requires **explicit, informed, voluntary** consent for biometric processing:

```text
Before biometric capture, present:

┌───────────────────────────────────────────────────────────┐
│                                                           │
│  BIOMETRIC CONSENT                                        │
│                                                           │
│  To open your account, we need to verify your identity    │
│  using facial recognition technology.                     │
│                                                           │
│  What we'll do:                                           │
│  • Take a selfie to confirm you're a real person          │
│  • Compare your selfie to your ID document photo          │
│  • Delete your photos after verification                  │
│                                                           │
│  Your biometric data will be:                             │
│  • Processed by AcmeBank Bank                              │
│  • Processed by Amazon Web Services (our technology       │
│    provider) in [region]                                  │
│  • Encrypted during transfer and processing               │
│  • Deleted within [X] minutes of verification             │
│                                                           │
│  You have the right to:                                   │
│  • Refuse (you can verify at a branch instead)            │
│  • Request deletion of your data                          │
│  • Contact our Information Officer at [email]             │
│                                                           │
│  [ ] I consent to biometric verification as described     │
│                                                           │
│  [Continue]  [Verify at Branch Instead]                   │
│                                                           │
└───────────────────────────────────────────────────────────┘
```

### 9.4 Threat Model for Biometric Onboarding

| Threat | Attack Vector | Mitigation |
| -------- | -------------- | ------------ |
| **Photo spoofing** | Printed/digital photo of victim | Liveness detection (Rekognition Face Liveness) |
| **Video replay** | Pre-recorded video of victim | Challenge-response (colored lights) |
| **Deepfake** | AI-generated face video | ML-based texture + temporal analysis |
| **3D mask** | Physical mask resembling victim | Light reflection analysis |
| **Virtual camera** | Software-injected video stream | Camera-level signal detection |
| **Man-in-the-middle** | Intercept images in transit | TLS 1.3 + certificate pinning |
| **Database breach** | Access stored biometric images | Delete images immediately after verification |
| **Insider threat** | Employee accesses biometric data | IAM least-privilege + CloudTrail audit |
| **Stolen identity** | Valid ID + matching selfie (real person) | DHA status check (stolen/lost ID) |
| **Account farming** | Multiple fake accounts | Face deduplication (SearchFaces across collection) |

### 9.5 Infrastructure Security

```yaml
# S3 bucket policy for biometric images (pseudocode)
biometric-images-bucket:
  encryption: aws:kms (customer-managed key)
  versioning: disabled (no historical copies)
  lifecycle:
    - expire: 1 day (safety net for failed deletions)
  block_public_access: true
  access_logging: enabled → audit-log-bucket
  cors: deny all (no direct browser access)
  iam:
    - role: onboarding-service-role
      actions: [s3:PutObject, s3:GetObject, s3:DeleteObject]
    - deny: all other principals
```

---

## 10. Mapping to Current Codebase

### 10.1 Existing Infrastructure That Supports This Flow

| Existing Component | Role in eKYC Flow |
| ------------------- | ------------------- |
| `BiometricVerification` port | Wraps Rekognition CompareFaces + Face Liveness |
| `MockBiometricVerificationAdapter` | Dev-profile stub for biometric calls |
| `IdentityVerification` port | Wraps DHA third-party verification |
| `MockIdentityVerificationAdapter` | Dev-profile stub for DHA calls |
| `DocumentStorage` port | Wraps S3 PutObject/GetObject/DeleteObject |
| `MockDocumentStorageAdapter` | Dev-profile stub (in-memory storage) |
| `VirusScanner` port | Scans uploaded documents before processing |
| `NotificationService` port | Sends SMS/email verification results |
| `@SaIdNumber` validator | Validates SA ID format + Luhn checksum |
| `@SaPhoneNumber` validator | Validates SA phone number format |
| `CorrelationIdFilter` | Traces requests through biometric flow |
| `IdempotencyFilter` | Prevents duplicate biometric submissions |
| `RequestResponseLoggingFilter` | Audit trail (with PII masking) |
| `ApiExceptionHandler` | Handles errors from biometric operations |
| `ApiResponse<T>` | Standard response wrapper for results |
| `WebSecurityConfig` | OWASP headers and CORS on all responses |
| `ResilienceConfig` | Circuit breakers for Rekognition calls |
| `AuditLog` table (Flyway) | Stores verification decisions |
| `AwsConfig` + `AwsProperties` | AWS SDK client configuration |

### 10.2 What Would Need to Be Built (Day 1+)

| Component | Layer | Depends On |
| ----------- | ------- | ------------ |
| Onboarding domain entities | Domain | ADR-003 (DDD vs anemic) |
| Onboarding REST controller | API | ADR-001, ADR-002 |
| Onboarding application service | Application | ADR-001 |
| AWS Rekognition adapter | Infrastructure | AwsConfig |
| AWS Textract adapter | Infrastructure | AwsConfig |
| DHA verification adapter | Infrastructure | Third-party API contract |
| S3 adapter for DocumentStorage | Infrastructure | AwsConfig |
| Image quality validation | Application | Rekognition DetectFaces |
| Consent management | Domain | POPIA requirements |
| Data retention scheduler | Infrastructure | Retention policy |
| Frontend (React/React Native) | Separate project | API contracts (ADR-001) |

### 10.3 BiometricVerification Port Analysis

Our existing port interface:

```text
BiometricVerification
├── compareFaces(sourceImage, targetImage) → FaceComparisonResult
├── detectLiveness(sessionId) → LivenessResult
└── (potentially) createLivenessSession() → sessionId
```

This maps cleanly to:

- `compareFaces` → Rekognition `CompareFaces` API
- `detectLiveness` → Rekognition `GetFaceLivenessSessionResults` API
- May need `createLivenessSession` → Rekognition `CreateFaceLivenessSession` API

---

## 11. Open Questions for ADRs

### Critical Decisions Needed

| # | Question | ADR | Impact |
| --- | ---------- | ----- | -------- |
| 1 | Rekognition Face Liveness is NOT available in af-south-1. Is processing biometric video in us-east-1 acceptable under POPIA with explicit consent? | New ADR | **Blocks biometric implementation** |
| 2 | Should we use Amplify SDK (React) or build custom WebSocket integration? | ADR-001 | Frontend architecture |
| 3 | Monolith or separate microservice for biometric verification? | ADR-001 | Module structure |
| 4 | What third-party do we use for DHA verification? (XDS vs Experian vs TransUnion) | New ADR | Vendor contract |
| 5 | What is the face similarity threshold? (90%? 95%? Configurable?) | Business decision | False accept/reject rate |
| 6 | What is the liveness confidence threshold? (90%? configurable?) | Business decision | User friction vs security |
| 7 | How many retries before fallback to branch? | Business decision | UX |
| 8 | Should we store face embeddings for duplicate detection? | POPIA + FICA | Fraud prevention vs privacy |
| 9 | Do we need React frontend, or will AcmeBank use their existing mobile app? | Product decision | Build vs integrate |
| 10 | What is the data retention period for audit images? | Legal + FICA | Storage cost + compliance |

### Recommendation

Before implementing any biometric functionality:

1. **ADR-006: Biometric Data Residency:** Resolve the af-south-1 gap for Face Liveness
2. **ADR-007: Frontend Technology:** React (Amplify) vs custom integration vs existing AcmeBank app
3. **ADR-008: DHA Verification Provider:** XDS vs Experian vs TransUnion
4. Get **product owner sign-off** on thresholds and retry policies
5. Conduct **Data Protection Impact Assessment** (POPIA requirement before processing special personal information)

---

## Appendix A: SA ID Number Validation

### Format: YYMMDDSSSSCA Z

| Position | Field | Valid Range | Example |
| ---------- | ------- | ------------- | --------- |
| 1-2 | Year of birth | 00-99 | 85 (1985 or 2085) |
| 3-4 | Month of birth | 01-12 | 09 (September) |
| 5-6 | Day of birth | 01-31 | 15 |
| 7-10 | Gender sequence | 0000-9999 | 5089 (male) |
| 11 | Citizenship | 0 or 1 | 0 (SA citizen) |
| 12 | Obsolete | Usually 8 | 8 |
| 13 | Check digit | 0-9 | Luhn result |

### Luhn Algorithm for SA ID

```text
ID: 8 5 0 9 1 5 5 0 8 9 0 8 ?

Step 1: Starting from rightmost digit (excluding check), 
        double every second digit:
        8  5  0  9  1  5  5  0  8  9  0  8
        ↓     ↓     ↓     ↓     ↓     ↓
       16  5  0  9  2  5 10  0 16  9  0  8

Step 2: Sum all digits (if doubled value > 9, sum its digits):
        (1+6) + 5 + 0 + 9 + 2 + 5 + (1+0) + 0 + (1+6) + 9 + 0 + 8
        = 7 + 5 + 0 + 9 + 2 + 5 + 1 + 0 + 7 + 9 + 0 + 8 = 53

Step 3: Check digit = (10 - (53 mod 10)) mod 10 = (10 - 3) mod 10 = 7

Full ID: 8509155089087
```

### Century Disambiguation

For dates of birth, the century is inferred:

- If parsing year ≤ current year's last 2 digits → 2000s (e.g., 05 = 2005)
- Otherwise → 1900s (e.g., 85 = 1985)

This is important for age verification in the onboarding flow.

---

## Appendix B: AWS API Reference Summary

### Rekognition API Operations for Identity Verification

| Operation | Input | Output | Cost |
| ----------- | ------- | -------- | ------ |
| `CreateFaceLivenessSession` | Settings (output S3 bucket, audit images config) | `SessionId` | Free |
| `GetFaceLivenessSessionResults` | `SessionId` | Confidence, ReferenceImage, AuditImages | $0.025/session |
| `CompareFaces` | SourceImage, TargetImage, SimilarityThreshold | FaceMatches (similarity scores), UnmatchedFaces | $0.001/image |
| `DetectFaces` | Image, Attributes | FaceDetails (quality, pose, landmarks, emotions) | $0.001/image |
| `IndexFaces` | CollectionId, Image | FaceRecords (for duplicate detection) | $0.001/image |
| `SearchFacesByImage` | CollectionId, Image, Threshold | FaceMatches (for duplicate detection) | $0.001/image |

### Textract API Operations

| Operation | Input | Output | Cost |
| ----------- | ------- | -------- | ------ |
| `AnalyzeID` | Document (S3 or bytes) | IdentityDocumentFields (name, DOB, ID number) | $0.015/page |
| `AnalyzeDocument` | Document, FeatureTypes | Blocks (lines, words, tables, forms) | $0.015/page |

### AWS SDK for Java v2 Dependencies

```xml
<!-- Required Maven dependencies for Rekognition + Textract -->
<dependency>
    <groupId>software.amazon.awssdk</groupId>
    <artifactId>rekognition</artifactId>
</dependency>
<dependency>
    <groupId>software.amazon.awssdk</groupId>
    <artifactId>textract</artifactId>
</dependency>
<dependency>
    <groupId>software.amazon.awssdk</groupId>
    <artifactId>s3</artifactId>
</dependency>
```

These are managed by the AWS BOM (`software.amazon.awssdk:bom`) which should already be in the parent POM.

---

## References

1. [AWS Rekognition Face Liveness](https://aws.amazon.com/rekognition/face-liveness/), product page
2. [AWS Blog: Detect real and live users](https://aws.amazon.com/blogs/machine-learning/detect-real-and-live-users-and-deter-bad-actors-using-amazon-rekognition-face-liveness/), technical deep dive
3. [AWS Identity Verification with Rekognition](https://aws.amazon.com/rekognition/identity-verification/), use cases and case studies
4. [AWS Rekognition Identity Verification Sample](https://github.com/aws-samples/rekognition-identity-verification), reference implementation (React + Python Lambda)
5. [POPIA (Protection of Personal Information Act)](https://popia.co.za/), full act text
6. [POPIA Summary (Michalsons)](https://www.michalsons.com/focus-areas/privacy-and-data-protection/protection-of-personal-information-act-popia), plain language summary
7. [Financial Intelligence Centre](https://www.fic.gov.za/), FICA regulatory body
8. [ISO/IEC 30107-3](https://www.iso.org/standard/67381.html), biometric presentation attack detection
9. [AcmeBank Bank](https://www.acmebankbank.co.za/), current digital banking offerings
