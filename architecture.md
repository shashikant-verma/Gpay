# FlowPay Architecture Specification

## Overview
FlowPay is a full-stack sandbox payment simulator with a Java Spring Boot backend, MySQL database, Firebase Cloud Messaging for notifications, and an Android client built in Kotlin + Jetpack Compose. This document defines the system architecture, database schema, API contracts, security patterns, and integration flows.

---

## 1. System Architecture Diagram

```
┌─────────────────────────────────────────────────────────────────────┐
│                        Android Client (Kotlin)                      │
│  ┌────────────────────────────────────────────────────────────┐    │
│  │  Jetpack Compose UI (Material 3)                           │    │
│  │  - Auth Flow (Signup/Signin)                              │    │
│  │  - Home Dashboard, QR Scanner, Receipt                    │    │
│  │  - Bottom Sheets (Amount Entry, PIN Confirm)             │    │
│  └────────────────────────────────────────────────────────────┘    │
│                         ↕                                           │
│  ┌────────────────────────────────────────────────────────────┐    │
│  │  Retrofit2 + OkHttp (HTTP Client)                         │    │
│  │  - Base URL: https://api.flowpay.local/v1               │    │
│  │  - JWT Bearer Token (DataStore)                          │    │
│  │  - Request/Response Interceptors                         │    │
│  └────────────────────────────────────────────────────────────┘    │
│                         ↕                                           │
│  ┌────────────────────────────────────────────────────────────┐    │
│  │  Firebase Messaging (FCM)                                 │    │
│  │  - Register Device Token on startup                      │    │
│  │  - Listen for Push Notifications                         │    │
│  │  - Parse & Display Notifications                         │    │
│  └────────────────────────────────────────────────────────────┘    │
│                         ↕                                           │
│  ┌────────────────────────────────────────────────────────────┐    │
│  │  Hilt Dependency Injection                                │    │
│  │  - ViewModels, Repositories, Use Cases                   │    │
│  │  - Retrofit Services, FCM Handler                        │    │
│  └────────────────────────────────────────────────────────────┘    │
└─────────────────────────────────────────────────────────────────────┘
                              ↕ HTTPS
                              ↕
┌─────────────────────────────────────────────────────────────────────┐
│                   Spring Boot Backend (Java 21)                     │
│  ┌────────────────────────────────────────────────────────────┐    │
│  │  Spring Web (REST Endpoints)                              │    │
│  │  - POST   /auth/signup                                    │    │
│  │  - POST   /auth/signin                                    │    │
│  │  - GET    /user/{handle}                                  │    │
│  │  - POST   /transactions/transfer (atomic, idempotent)    │    │
│  │  - GET    /transactions (paginated)                      │    │
│  │  - GET    /user/balance                                  │    │
│  └────────────────────────────────────────────────────────────┘    │
│                         ↕                                           │
│  ┌────────────────────────────────────────────────────────────┐    │
│  │  Spring Security (JWT + Bearer Tokens)                    │    │
│  │  - JWT Token Generation (HS256)                          │    │
│  │  - Authentication Filter                                 │    │
│  │  - Authorization Checks                                  │    │
│  └────────────────────────────────────────────────────────────┘    │
│                         ↕                                           │
│  ┌────────────────────────────────────────────────────────────┐    │
│  │  Business Logic (Services)                                │    │
│  │  - UserService (registration, auth, balance)             │    │
│  │  - TransactionService (atomic transfer, ledger updates)  │    │
│  │  - IdempotencyService (deduplication)                    │    │
│  │  - FCMNotificationService (push notifications)           │    │
│  └────────────────────────────────────────────────────────────┘    │
│                         ↕                                           │
│  ┌────────────────────────────────────────────────────────────┐    │
│  │  Spring Data JPA + Hibernate ORM                          │    │
│  │  - Entity mapping (User, DemoTransaction, Idempotency)   │    │
│  │  - Custom query methods                                  │    │
│  │  - Pessimistic locking (PESSIMISTIC_WRITE)              │    │
│  └────────────────────────────────────────────────────────────┘    │
│                         ↕                                           │
│  ┌────────────────────────────────────────────────────────────┐    │
│  │  Firebase Admin SDK                                       │    │
│  │  - Send Push Notifications via FCM                       │    │
│  └────────────────────────────────────────────────────────────┘    │
└─────────────────────────────────────────────────────────────────────┘
                              ↕
┌─────────────────────────────────────────────────────────────────────┐
│                   MySQL Database (8.0+)                             │
│  ┌────────────────────────────────────────────────────────────┐    │
│  │  users                                                     │    │
│  │  - id (PK), handle, phone, pin_hash, balance              │    │
│  │  - fcm_token, created_at, updated_at                      │    │
│  │                                                            │    │
│  │  demo_transactions                                        │    │
│  │  - id (PK), reference_id, sender_id, recipient_id         │    │
│  │  - amount, timestamp, status, idempotency_key            │    │
│  │                                                            │    │
│  │  idempotency_keys                                         │    │
│  │  - id (PK), key, response, created_at, expires_at        │    │
│  └────────────────────────────────────────────────────────────┘    │
└─────────────────────────────────────────────────────────────────────┘
                              ↕
┌─────────────────────────────────────────────────────────────────────┐
│                 Firebase Cloud Messaging (FCM)                      │
│  - Topic: flowpay-payments-{userId}                                │
│  - Payload: Transaction data, timestamps, disclaimer               │
└─────────────────────────────────────────────────────────────────────┘
```

---

## 2. Database Schema (MySQL 8.0+)

### 2.1 Users Table

```sql
CREATE TABLE users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    handle VARCHAR(50) UNIQUE NOT NULL COMMENT '@username@flowpay',
    phone_number VARCHAR(20) UNIQUE NOT NULL,
    name VARCHAR(100) NOT NULL,
    pin_hash VARCHAR(255) NOT NULL COMMENT 'Bcrypt hash of 4-digit PIN',
    balance DECIMAL(15, 2) NOT NULL DEFAULT 10000.00 COMMENT 'Sandbox balance in rupees',
    fcm_token VARCHAR(500) COMMENT 'Firebase Cloud Messaging device token',
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    INDEX idx_handle (handle),
    INDEX idx_phone (phone_number),
    INDEX idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

#### Constraints & Notes:
- **handle:** Auto-generated from name (e.g., `john_doe@flowpay`), stored without `@` prefix, case-insensitive
- **pin_hash:** Bcrypt(10) hash of 4-digit PIN, never stored plain text
- **balance:** DECIMAL(15, 2) for financial precision, initialized to ₹10,000.00
- **fcm_token:** Optional, updated when user logs in or token refreshes
- **is_active:** Soft delete flag for data retention

---

### 2.2 Demo Transactions Table

```sql
CREATE TABLE demo_transactions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    reference_id VARCHAR(50) UNIQUE NOT NULL COMMENT 'SIM-YYYYMMDD-XXXXXX format',
    sender_id BIGINT NOT NULL,
    recipient_id BIGINT NOT NULL,
    amount DECIMAL(15, 2) NOT NULL COMMENT 'Sandbox rupees',
    description VARCHAR(255),
    status ENUM('PENDING', 'SUCCESS', 'FAILED', 'REVERSED') DEFAULT 'PENDING',
    idempotency_key VARCHAR(255) UNIQUE COMMENT 'Deduplication key (UUID)',
    sender_balance_before DECIMAL(15, 2),
    sender_balance_after DECIMAL(15, 2),
    recipient_balance_before DECIMAL(15, 2),
    recipient_balance_after DECIMAL(15, 2),
    failure_reason VARCHAR(255),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    FOREIGN KEY (sender_id) REFERENCES users(id),
    FOREIGN KEY (recipient_id) REFERENCES users(id),
    INDEX idx_reference_id (reference_id),
    INDEX idx_sender_id (sender_id),
    INDEX idx_recipient_id (recipient_id),
    INDEX idx_created_at (created_at),
    INDEX idx_status (status),
    INDEX idx_idempotency_key (idempotency_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

#### Constraints & Notes:
- **reference_id:** Format `SIM-YYYYMMDD-XXXXXX` (e.g., `SIM-20250204-ABC123`), globally unique
- **status:** Atomic state machine: PENDING → SUCCESS/FAILED → (optional) REVERSED
- **idempotency_key:** UUID, enables retry safety (same request = same result)
- **balance snapshots:** Stored before/after for audit trail and dispute resolution
- **failure_reason:** Specific message for failed transactions (e.g., "Insufficient balance")
- **PESSIMISTIC_WRITE locking:** Applied during update (see transaction flow)

---

### 2.3 Idempotency Keys Table

```sql
CREATE TABLE idempotency_keys (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    key VARCHAR(255) UNIQUE NOT NULL COMMENT 'UUID (mobile client-generated)',
    response_body LONGTEXT NOT NULL COMMENT 'JSON response cached from first request',
    response_status_code INT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP COMMENT 'TTL: 24 hours from creation',
    
    INDEX idx_key (key),
    INDEX idx_expires_at (expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

#### Constraints & Notes:
- **key:** Client-generated UUID (or mobile can generate server-side), ensures request idempotency
- **response_body:** Full cached response from first successful request (JSON), returned on retries
- **expires_at:** Automatic cleanup after 24 hours (cronjob or database event)
- **Purpose:** Prevents duplicate transactions if mobile client retries due to network failure

---

### 2.4 Database Indexes & Optimization

```sql
-- Transaction lookup by reference
ALTER TABLE demo_transactions ADD INDEX idx_ref_id_status (reference_id, status);

-- User balance & transaction history
ALTER TABLE demo_transactions ADD INDEX idx_sender_created (sender_id, created_at DESC);
ALTER TABLE demo_transactions ADD INDEX idx_recipient_created (recipient_id, created_at DESC);

-- Cleanup queries (expired idempotency keys)
CREATE EVENT IF NOT EXISTS cleanup_idempotency_keys
ON SCHEDULE EVERY 1 DAY
DO
    DELETE FROM idempotency_keys WHERE expires_at < NOW();
```

---

## 3. REST API Specification

### 3.1 Base Configuration

```
Base URL: https://api.flowpay.local/v1
Content-Type: application/json
Authentication: Bearer <JWT_TOKEN>
```

#### JWT Token Structure (HS256)
```json
{
  "sub": "user_id",
  "handle": "john_doe",
  "iat": 1704067200,
  "exp": 1704153600,
  "iss": "flowpay-sandbox"
}
```
- **Expiration:** 24 hours
- **Algorithm:** HS256
- **Secret:** 32-byte random key (server configuration)

---

### 3.2 Authentication Endpoints

#### 3.2.1 POST /auth/signup

**Request:**
```json
{
  "name": "John Doe",
  "phone_number": "+919876543210",
  "pin": "1234"
}
```

**Response (201 Created):**
```json
{
  "success": true,
  "data": {
    "id": 1,
    "handle": "john_doe@flowpay",
    "name": "John Doe",
    "phone_number": "+919876543210",
    "balance": "10000.00",
    "jwt_token": "eyJhbGc...SflKxw",
    "created_at": "2025-02-04T10:00:00Z"
  },
  "message": "Account created successfully. You have been granted ₹10,000.00 in simulated funds."
}
```

**Validation Rules:**
- `name`: 2-100 characters, alphanumeric + spaces
- `phone_number`: 10-20 digits, starts with +
- `pin`: Exactly 4 digits
- `phone_number`: Must be unique (409 Conflict if duplicate)

**Error Response (409):**
```json
{
  "success": false,
  "error": "PHONE_ALREADY_REGISTERED",
  "message": "This phone number is already registered. Please sign in instead."
}
```

---

#### 3.2.2 POST /auth/signin

**Request:**
```json
{
  "phone_number": "+919876543210",
  "pin": "1234",
  "fcm_token": "eFcFqDU:APA91bFqYX1kL6..."
}
```

**Response (200 OK):**
```json
{
  "success": true,
  "data": {
    "id": 1,
    "handle": "john_doe@flowpay",
    "name": "John Doe",
    "balance": "10000.00",
    "jwt_token": "eyJhbGc...SflKxw",
    "signed_in_at": "2025-02-04T10:30:00Z"
  },
  "message": "Signed in successfully."
}
```

**Validation Rules:**
- `phone_number` + `pin`: Must match registered user (401 Unauthorized if mismatch)
- `fcm_token`: Optional, stored for push notifications

**Error Response (401):**
```json
{
  "success": false,
  "error": "INVALID_CREDENTIALS",
  "message": "Phone number or PIN is incorrect."
}
```

---

### 3.3 User Endpoints

#### 3.3.1 GET /user/{handle}

**URL:** `/user/john_doe`

**Response (200 OK):**
```json
{
  "success": true,
  "data": {
    "id": 1,
    "handle": "john_doe@flowpay",
    "name": "John Doe",
    "balance": "9500.00"
  }
}
```

**Use Case:** Recipient validation before payment (verify handle exists)

**Error Response (404):**
```json
{
  "success": false,
  "error": "USER_NOT_FOUND",
  "message": "No user found with handle '@john_doe@flowpay'."
}
```

---

#### 3.3.2 GET /user/balance

**Headers:** `Authorization: Bearer <JWT_TOKEN>`

**Response (200 OK):**
```json
{
  "success": true,
  "data": {
    "id": 1,
    "handle": "john_doe@flowpay",
    "balance": "9500.00",
    "last_updated": "2025-02-04T14:30:45Z"
  }
}
```

**Use Case:** Refresh balance on home screen

---

### 3.4 Transaction Endpoints

#### 3.4.1 POST /transactions/transfer (Atomic, Idempotent)

**Headers:** 
```
Authorization: Bearer <JWT_TOKEN>
Idempotency-Key: 550e8400-e29b-41d4-a716-446655440000
```

**Request:**
```json
{
  "recipient_handle": "jane_smith",
  "amount": "500.00",
  "pin": "1234",
  "description": "Lunch money"
}
```

**Response (201 Created):**
```json
{
  "success": true,
  "data": {
    "transaction_id": "SIM-20250204-ABC123",
    "sender": {
      "handle": "john_doe@flowpay",
      "balance_after": "9500.00"
    },
    "recipient": {
      "handle": "jane_smith@flowpay",
      "balance_after": "10500.00"
    },
    "amount": "500.00",
    "timestamp": "2025-02-04T14:30:45Z",
    "status": "SUCCESS",
    "disclaimer": "DEMO TRANSACTION — SIMULATED FUNDS ONLY"
  },
  "message": "Payment transferred successfully."
}
```

**Backend Logic (Atomic Transaction):**

1. **Idempotency Check:**
   - If `Idempotency-Key` exists in cache, return cached response (200 OK)
   - Skip all business logic, return immediately

2. **Validation:**
   - Verify JWT token (401 Unauthorized if invalid/expired)
   - Verify recipient handle exists (404 if not)
   - Verify PIN matches sender's pin_hash (401 if mismatch)
   - Verify amount > 0 and <= 100,000 (validation error if not)

3. **Atomic Transfer (single DB transaction):**
   ```
   START TRANSACTION ISOLATION LEVEL SERIALIZABLE;
   
   SELECT users.balance INTO @sender_balance
   FROM users
   WHERE id = :sender_id
   FOR UPDATE;  -- PESSIMISTIC_WRITE lock
   
   IF @sender_balance < :amount THEN
       RAISE ERROR 'Insufficient balance';
   END IF;
   
   UPDATE users SET balance = balance - :amount WHERE id = :sender_id;
   UPDATE users SET balance = balance + :amount WHERE id = :recipient_id;
   
   INSERT INTO demo_transactions (
       reference_id, sender_id, recipient_id, amount, status,
       idempotency_key, sender_balance_after, recipient_balance_after
   ) VALUES (...);
   
   COMMIT;
   ```

4. **Post-Transaction (outside DB transaction):**
   - Cache response in idempotency table (expires in 24h)
   - Trigger FCM notification to recipient (asynchronous, non-blocking)

**Error Responses:**

**Insufficient Balance (400):**
```json
{
  "success": false,
  "error": "INSUFFICIENT_BALANCE",
  "message": "Your balance (₹1000.00) is less than the requested amount (₹5000.00).",
  "current_balance": "1000.00"
}
```

**Invalid PIN (401):**
```json
{
  "success": false,
  "error": "INVALID_PIN",
  "message": "PIN is incorrect. Please try again."
}
```

**User Not Found (404):**
```json
{
  "success": false,
  "error": "RECIPIENT_NOT_FOUND",
  "message": "No user found with handle '@jane_smith@flowpay'."
}
```

**Duplicate Request (Retry with same Idempotency-Key):**
```json
{
  "success": true,
  "data": {
    "transaction_id": "SIM-20250204-ABC123",
    ... (same response as first request)
  },
  "message": "Payment already processed (cached response)."
}
```

---

#### 3.4.2 GET /transactions

**Headers:** `Authorization: Bearer <JWT_TOKEN>`

**Query Parameters:**
- `limit`: 10-50 (default: 20)
- `offset`: 0-10000 (default: 0)
- `status`: PENDING, SUCCESS, FAILED, REVERSED (optional, default: all)

**URL:** `/transactions?limit=20&offset=0&status=SUCCESS`

**Response (200 OK):**
```json
{
  "success": true,
  "data": {
    "transactions": [
      {
        "transaction_id": "SIM-20250204-ABC123",
        "sender_handle": "john_doe@flowpay",
        "recipient_handle": "jane_smith@flowpay",
        "amount": "500.00",
        "type": "SENT",
        "timestamp": "2025-02-04T14:30:45Z",
        "status": "SUCCESS",
        "reference_id": "SIM-20250204-ABC123"
      },
      {
        "transaction_id": "SIM-20250203-XYZ789",
        "sender_handle": "alice@flowpay",
        "recipient_handle": "john_doe@flowpay",
        "amount": "1000.00",
        "type": "RECEIVED",
        "timestamp": "2025-02-03T10:15:30Z",
        "status": "SUCCESS",
        "reference_id": "SIM-20250203-XYZ789"
      }
    ],
    "pagination": {
      "total": 42,
      "limit": 20,
      "offset": 0,
      "has_more": true
    }
  }
}
```

**Use Case:** Transaction history on home dashboard

---

### 3.5 Error Handling Standard

**All error responses follow this format:**

```json
{
  "success": false,
  "error": "ERROR_CODE",
  "message": "Human-readable error message",
  "timestamp": "2025-02-04T14:30:45Z",
  "request_id": "req-123456" (optional, for logging)
}
```

#### Common Error Codes
- `UNAUTHORIZED`: 401 — Invalid/expired JWT token
- `INVALID_CREDENTIALS`: 401 — Wrong phone/PIN
- `FORBIDDEN`: 403 — User attempting action on another user's account
- `NOT_FOUND`: 404 — User/transaction not found
- `CONFLICT`: 409 — Duplicate phone, duplicate request (retry with same Idempotency-Key)
- `BAD_REQUEST`: 400 — Invalid input (validation error)
- `INTERNAL_SERVER_ERROR`: 500 — Unexpected server error
- `SERVICE_UNAVAILABLE`: 503 — Database/FCM unavailable

---

## 4. Firebase Cloud Messaging (FCM) Payload

### 4.1 FCM Notification Payload

**Server-side code (Spring Boot):**

```java
// Pseudo-code for Firebase Admin SDK
Message message = Message.builder()
    .setToken(recipientFcmToken)
    .setNotification(Notification.builder()
        .setTitle("[DEMO] Payment Received")
        .setBody("Received ₹500.00 from john_doe")
        .build())
    .putData("type", "PAYMENT_RECEIVED")
    .putData("transactionId", "SIM-20250204-ABC123")
    .putData("senderHandle", "john_doe")
    .putData("amount", "500.00")
    .putData("timestamp", "2025-02-04T14:30:45Z")
    .putData("disclaimer", "SIMULATED FUNDS ONLY")
    .build();

String response = FirebaseMessaging.getInstance().send(message);
```

### 4.2 Android Client: Notification Reception

**FirebaseMessagingService (Kotlin):**

```kotlin
class FlowPayMessagingService : FirebaseMessagingService() {
    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        val title = remoteMessage.notification?.title ?: "[DEMO] Payment Received"
        val body = remoteMessage.notification?.body ?: "New transaction"
        val type = remoteMessage.data["type"]
        val transactionId = remoteMessage.data["transactionId"]
        
        // Build large notification with disclaimer
        val bigText = "${body}\nRef: ${transactionId}\n⚠️ SIMULATED FUNDS ONLY"
        
        // Create notification with deep link
        val intent = Intent(this, MainActivity::class.java).apply {
            putExtra("route", "transaction_details")
            putExtra("transactionId", transactionId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val notification = NotificationCompat.Builder(this, "flowpay_channel")
            .setSmallIcon(R.drawable.ic_flowpay)
            .setLargeIcon(BitmapFactory.decodeResource(resources, R.drawable.logo_flowpay))
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setColor(ContextCompat.getColor(this, R.color.primary_blue))
            .setVibrate(longArrayOf(500, 100, 500))
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            .build()
        
        NotificationManagerCompat.from(this).notify(transactionId.hashCode(), notification)
    }
}
```

---

## 5. Security Guardrails

### 5.1 Authentication & Authorization

- **JWT Bearer Token:** All requests (except `/auth/signup`, `/auth/signin`, `/user/{handle}`) require valid JWT
- **Token Expiration:** 24 hours, refresh token not implemented in Phase 1
- **PIN Hashing:** Bcrypt(10 rounds) stored server-side, never transmitted in plain text
- **HTTPS Only:** All endpoints require HTTPS (TLS 1.2+), enforce in production

### 5.2 Data Security

- **Sensitive Fields:** No PII (phone numbers, pins) returned in responses, only stored securely
- **Balance Snapshots:** Always recorded before/after transaction for audit trail
- **Idempotency Keys:** Prevent replay attacks and ensure transaction atomicity
- **PESSIMISTIC_WRITE Locking:** Prevent race conditions during balance updates

### 5.3 Transaction Integrity

- **Atomicity:** All-or-nothing transfers (no partial debits)
- **Isolation:** SERIALIZABLE isolation level to prevent race conditions
- **Idempotency:** Clients generate UUID for each request; server caches response for 24 hours
- **Reference ID Format:** `SIM-` prefix ensures demo transactions are distinguishable from real ones

### 5.4 FCM Security

- **Device Token Rotation:** FCM tokens updated on each signin
- **Topic-based Messaging:** Optional topic subscriptions per user (not used in Phase 1)
- **Payload Encryption:** FCM payloads encrypted in transit by Firebase

### 5.5 Rate Limiting (Optional, Phase 2+)

```
- Auth endpoints: 5 requests per minute per IP
- Transaction endpoints: 10 requests per minute per user
- User lookup: 20 requests per minute per IP
```

### 5.6 Input Validation (Backend)

```java
// All inputs validated server-side, never trust client input
@Valid
@PostMapping("/transactions/transfer")
public ResponseEntity<?> transferFunds(
    @Valid @RequestBody TransferRequest request,
    @AuthenticationPrincipal User user
) {
    // Validation checks:
    if (request.getAmount() <= 0 || request.getAmount() > 100000) {
        throw new ValidationException("Amount must be between ₹1 and ₹100,000");
    }
    if (request.getRecipientHandle() == null || request.getRecipientHandle().isEmpty()) {
        throw new ValidationException("Recipient handle is required");
    }
    // ... more validation
}
```

---

## 6. API Integration Flow Diagrams

### 6.1 Signup Flow

```
1. Android Client: POST /auth/signup
   {name, phone, pin}
                ↓
2. Backend: Validate inputs
   - Phone format valid?
   - Name length 2-100?
   - PIN exactly 4 digits?
                ↓
3. Backend: Check phone uniqueness
   - Query: SELECT * FROM users WHERE phone_number = ?
   - If exists: 409 Conflict
                ↓
4. Backend: Atomic account creation (transaction)
   - INSERT INTO users (handle, phone, name, pin_hash, balance)
   - VALUES (auto_gen_handle, phone, name, bcrypt(pin), 10000.00)
   - COMMIT
                ↓
5. Backend: Generate JWT token (24h expiration)
                ↓
6. Android: Store JWT in DataStore (encrypted)
   - POST response saved locally
   - Display success screen with ₹10,000 balance
```

### 6.2 Payment Transfer Flow

```
1. Android: User enters recipient handle + amount + PIN
   - Bottom sheet data collection
                ↓
2. Android: Generate Idempotency-Key (UUID)
   - POST /transactions/transfer
   - Headers: {Authorization: Bearer <JWT>, Idempotency-Key: <UUID>}
   - Body: {recipient_handle, amount, pin}
                ↓
3. Backend: Check Idempotency-Key cache
   - Query: SELECT response_body FROM idempotency_keys WHERE key = ?
   - If found: Return 200 with cached response (do not reprocess)
                ↓
4. Backend: Validate sender JWT token
   - Decode JWT, extract user_id
   - If expired/invalid: 401 Unauthorized
                ↓
5. Backend: Validate recipient handle
   - Query: SELECT id FROM users WHERE handle = ?
   - If not found: 404 Not Found
                ↓
6. Backend: Verify sender PIN
   - Query: SELECT pin_hash FROM users WHERE id = ?
   - Compare bcrypt(input_pin) with pin_hash
   - If mismatch: 401 Invalid PIN
                ↓
7. Backend: Atomic transfer (SERIALIZABLE isolation)
   BEGIN TRANSACTION;
   
   SELECT balance FROM users WHERE id = :sender_id FOR UPDATE;
   IF balance < amount: ROLLBACK, return 400 Insufficient Balance
   
   UPDATE users SET balance = balance - amount WHERE id = :sender_id;
   UPDATE users SET balance = balance + amount WHERE id = :recipient_id;
   
   INSERT INTO demo_transactions 
       (reference_id, sender_id, recipient_id, amount, status, idempotency_key, ...)
       VALUES ('SIM-20250204-ABC123', :sender_id, :recipient_id, ...);
   
   COMMIT;
                ↓
8. Backend: Cache response in idempotency_keys table
   - INSERT idempotency_keys (key, response_body, expires_at = now + 24h)
                ↓
9. Backend: Trigger FCM notification (async, non-blocking)
   - Query recipient FCM token: SELECT fcm_token FROM users WHERE id = ?
   - POST Firebase Admin SDK message:
     {title: "[DEMO] Payment Received", body: "Received ₹500 from john_doe", data: {...}}
   - Log result (success/failure), do not block response
                ↓
10. Android: Receive 201 Created response
    - Extract transaction_id: "SIM-20250204-ABC123"
    - Display 1.2s processing animation
    - Display watermarked demo receipt screen
    - Update local balance (from response)
    - Refresh transaction history
                ↓
11. Android (recipient device): Receive FCM push notification
    - System displays "[DEMO] Payment Received - Received ₹500 from john_doe"
    - User taps notification → Open app → Home dashboard
    - Fetch updated balance and transaction history
```

### 6.3 FCM Notification Delivery

```
1. Backend: Transaction committed successfully
                ↓
2. Backend: Async task (non-blocking)
   - Retrieve recipient FCM token from DB
   - Construct Firebase message payload
   - Call Firebase Admin SDK: send(message)
                ↓
3. Firebase Cloud Messaging
   - Route message to recipient's device
                ↓
4. Android Device: Receive push notification
   - System displays notification in tray
   - FlowPayMessagingService.onMessageReceived() called
   - Parse payload, extract transaction data
   - Build rich notification (title, body, big text with disclaimer)
   - Create deep link intent to transaction details
   - Notify user with sound/vibration
                ↓
5. User taps notification
   - App opens, navigates to home dashboard or transaction details
   - Display updated balance and transaction history
```

---

## 7. Database Connection & Configuration

### 7.1 Spring Boot Configuration (application.yml)

```yaml
spring:
  application:
    name: flowpay-api
  
  datasource:
    url: jdbc:mysql://localhost:3306/flowpay_db?useSSL=false&serverTimezone=UTC
    username: flowpay_user
    password: ${DB_PASSWORD}
    driver-class-name: com.mysql.cj.jdbc.Driver
    hikari:
      maximum-pool-size: 10
      minimum-idle: 5
      connection-timeout: 10000
  
  jpa:
    hibernate:
      ddl-auto: validate  # Use Flyway/Liquibase for migrations in production
    properties:
      hibernate:
        dialect: org.hibernate.dialect.MySQL8Dialect
        format_sql: true
        jdbc:
          batch_size: 20
          fetch_size: 50
  
  security:
    jwt:
      secret: ${JWT_SECRET}  # 32-byte random key
      expiration: 86400000   # 24 hours in milliseconds

firebase:
  config:
    path: ${FIREBASE_CONFIG_PATH}  # Path to service account JSON
```

### 7.2 MySQL Setup Script

```bash
# Create database
mysql -u root -p
CREATE DATABASE flowpay_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'flowpay_user'@'localhost' IDENTIFIED BY 'secure_password';
GRANT ALL PRIVILEGES ON flowpay_db.* TO 'flowpay_user'@'localhost';
FLUSH PRIVILEGES;

# Run DDL scripts (see section 2 above)
mysql -u flowpay_user -p flowpay_db < schema.sql
```

---

## 8. Deployment Architecture (Sandbox Environment)

```
┌─────────────────────────────────────────────────────────┐
│          Local Development Environment                 │
│  - Spring Boot (localhost:8080)                        │
│  - MySQL (localhost:3306)                              │
│  - Firebase Emulator (optional, localhost:9099)        │
│  - Android Emulator (localhost:5037)                   │
└─────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────┐
│         Staging / Demo Deployment                      │
│  - Spring Boot (api.flowpay.local or IP:8080)          │
│  - MySQL (staging-db:3306)                             │
│  - Firebase Project (staging project ID)               │
│  - SSL Certificate (self-signed for demo)              │
└─────────────────────────────────────────────────────────┘

No production deployment (sandbox project only)
```

---

## 9. Logging & Monitoring

### 9.1 Application Logging (Logback)

```xml
<!-- logback-spring.xml -->
<configuration>
  <appender name="CONSOLE" class="ch.qos.logback.core.ConsoleAppender">
    <encoder>
      <pattern>
        %d{HH:mm:ss.SSS} [%thread] %-5level %logger{36} - %msg%n
      </pattern>
    </encoder>
  </appender>

  <appender name="FILE" class="ch.qos.logback.core.rolling.RollingFileAppender">
    <file>logs/flowpay.log</file>
    <encoder>
      <pattern>%d{HH:mm:ss.SSS} [%thread] %-5level %logger{36} - %msg%n</pattern>
    </encoder>
    <rollingPolicy class="ch.qos.logback.core.rolling.SizeAndTimeBasedRollingPolicy">
      <fileNamePattern>logs/flowpay.%d{yyyy-MM-dd}.%i.log</fileNamePattern>
      <maxFileSize>10MB</maxFileSize>
      <maxHistory>30</maxHistory>
    </rollingPolicy>
  </appender>

  <logger name="com.flowpay" level="DEBUG"/>
  <logger name="org.springframework" level="INFO"/>
  <logger name="org.hibernate" level="INFO"/>

  <root level="INFO">
    <appender-ref ref="CONSOLE"/>
    <appender-ref ref="FILE"/>
  </root>
</configuration>
```

### 9.2 Transaction Audit Logging

```java
// Log all transactions for compliance/audit
@Aspect
@Component
public class TransactionAuditAspect {
    private static final Logger audit = LoggerFactory.getLogger("AUDIT");
    
    @AfterReturning(pointcut = "@annotation(TransactionAudit)", returning = "result")
    public void logTransaction(JoinPoint joinPoint, Object result) {
        String method = joinPoint.getSignature().getName();
        // Log: [TRANSACTION] sender_id, recipient_id, amount, timestamp, status
        audit.info("[TRANSACTION] Method: {}, Result: {}", method, result);
    }
}
```

---

## 10. Testing & Verification Checklist

- [ ] Database schema created successfully (all tables, indexes, constraints)
- [ ] Spring Boot startup without errors
- [ ] JWT token generation and validation working
- [ ] Signup endpoint creates user with ₹10,000 balance
- [ ] Signin endpoint returns valid JWT token
- [ ] Transfer endpoint executes atomically (no partial debits)
- [ ] Idempotency keys prevent duplicate transactions
- [ ] Balance snapshots recorded for audit trail
- [ ] FCM notification sent successfully to recipient
- [ ] Android client receives and displays notification with "[DEMO]" prefix
- [ ] All responses include sandbox/demo disclaimers
- [ ] Error responses follow standard format
- [ ] Rate limiting (if implemented) blocks excess requests
- [ ] HTTPS enforced (self-signed cert in dev)

---

**End of Architecture Specification**
