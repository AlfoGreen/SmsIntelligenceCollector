# Architecture Documentation — SMS Intelligence Collector

## 1. Architecture Overview

The application follows **Clean Architecture** with **MVVM** presentation pattern.

### Layers

```
┌─────────────────────────────────────────┐
│              UI Layer (Compose)          │
│  Screens, Navigation, Theme, Components │
├─────────────────────────────────────────┤
│           ViewModel Layer                │
│  State Management, UI Logic              │
├─────────────────────────────────────────┤
│           Domain Layer                    │
│  Models, Use Cases, Repository Interfaces│
├─────────────────────────────────────────┤
│            Data Layer                     │
│  Repository Implementations, DataStore   │
├─────────────────────────────────────────┤
│          Engine Layer                     │
│  Sender ID, Classification, Extraction   │
├─────────────────────────────────────────┤
│          Database Layer (Room)            │
│  Entities, DAOs, Migrations              │
└─────────────────────────────────────────┘
```

## 2. Module Structure

| Module | Purpose | Dependencies |
|--------|---------|--------------|
| `app` | Main application, DI setup, navigation | All feature modules, `core` |
| `core` | Database, engines, repositories, sync, export | - |
| `feature-dashboard` | Dashboard screen | `core` |
| `feature-messages` | Messages list and detail | `core` |
| `feature-senders` | Sender management | `core` |
| `feature-classification` | Category management | `core` |
| `feature-export` | CSV/JSON/XLSX export | `core` |
| `feature-settings` | Settings screen | `core` |
| `feature-sync` | Server synchronization (future) | `core` |

## 3. Key Components

### 3.1 Sender Identification Engine
- Location: `core/engine/sender/SenderIdentificationEngine.kt`
- Classifies senders into: PERSONAL, ORGANIZATIONAL_NUMERIC, SHORT_CODE, FIXED_LINE, ALPHANUMERIC, UNKNOWN
- Normalizes Persian/Arabic digits and phone formats
- Configurable rules (not hardcoded)

### 3.2 Message Classification Engine
- Location: `core/engine/classifier/MessageClassificationEngine.kt`
- Rule-based classification using Persian keyword dictionaries
- 17 main categories with subcategories
- Weighted scoring with exclusion keywords
- Extensible for future AI classifier

### 3.3 Entity Extractor
- Location: `core/engine/extractor/EntityExtractor.kt`
- Extracts URLs, domains, phone numbers, tracking codes
- Detects OTP presence (boolean only, never values)
- Identifies shortened URLs and IP addresses

### 3.4 Privacy Engine
- Location: `core/engine/privacy/PrivacyEngine.kt`
- Redacts bank card numbers (16-digit patterns)
- Redacts Sheba (IBAN) numbers
- Redacts OTP values near context keywords
- Redacts password strings
- Produces SHA-256 hashes for deduplication

## 4. Database Schema

### Tables
1. `sms_messages` — Collected organizational messages
2. `sms_senders` — Unique sender identifiers with statistics
3. `extracted_urls` — URLs found in messages
4. `sender_organization_mappings` — Sender-to-organization relationships
5. `message_categories` — Category definitions with keywords
6. `collection_statistics` — Daily collection statistics

### Deduplication
Messages are deduplicated using a composite key of:
- sender_id
- received_at
- message_body_hash (SHA-256 truncated to 32 chars)

## 5. Data Flow

```
Incoming SMS → SmsReceiver → SmsProcessor
    → SenderIdentificationEngine (identify sender)
    → Personal? → Skip (increment exclusion stats)
    → PrivacyEngine.redact() (remove sensitive data)
    → MessageClassificationEngine.classify() (categorize)
    → EntityExtractor.extract() (parse entities)
    → MessageRepository.storeMessage() (persist)
```

## 6. Privacy Principles

1. **Explicit opt-in** — No processing before consent
2. **Local-first** — Data stays on device by default
3. **Personal exclusion** — 09xx numbers never stored
4. **OTP redaction** — Values never persisted
5. **Sensitive data redaction** — Bank cards, passwords redacted
6. **User-controlled export** — Manual only
7. **User-controlled deletion** — Full data wipe available
8. **No hidden collection** — All processing is transparent

## 7. Testing Strategy

### Unit Tests
- Sender identification: Iranian/international phones, org prefixes, short codes
- Message classification: Banking, OTP, ads, delivery, government
- Privacy: Personal exclusion, OTP redaction, card redaction
- Database: Entity creation, relationships, deduplication

### Integration Tests (future)
- Database migrations
- SMS receiver integration
- End-to-end message processing