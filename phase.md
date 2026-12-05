# FlowPay Implementation Phases

## Overview
This document defines a 5-phase sequential implementation roadmap for the FlowPay sandbox payment simulator. Each phase builds on the previous one, with concrete tasks, deliverables, and verification criteria. Phases should be implemented and audited sequentially before moving to the next phase.

---

## Phase 1: Spring Boot Backend + MySQL Ledger (Foundation)

### Duration: 3-4 days

### Objective
Establish the backend API, database schema, user authentication, and core transaction ledger with atomic operations and idempotency.

### Core Requirements
- MySQL database with users and demo_transactions tables
- Spring Boot REST API (Java 21, Spring Boot 3.4+)
- JWT authentication
- Atomic transfer operations with PESSIMISTIC_WRITE locking
- Idempotency keys for retry safety

### Tasks

#### 1.1 Database Setup
- [ ] Create MySQL database and user (DDL from architecture.md section 2)
- [ ] Run schema migration scripts for `users` table:
  - Columns: id, handle, phone_number, name, pin_hash, balance, fcm_token, is_active, created_at, updated_at
  - Indexes: idx_handle, idx_phone, idx_created_at
  - Constraints: UNIQUE(handle), UNIQUE(phone_number), CHECK(balance >= 0)
- [ ] Run schema migration for `demo_transactions` table:
  - Columns: id, reference_id, sender_id, recipient_id, amount, description, status, idempotency_key, balance snapshots, failure_reason, timestamps
  - Indexes: idx_reference_id, idx_sender_id, idx_recipient_id, idx_created_at, idx_status
  - Constraints: FOREIGN KEY to users(id), UNIQUE(reference_id), UNIQUE(idempotency_key)
- [ ] Run schema migration for `idempotency_keys` table:
  - Columns: id, key, response_body, response_status_code, created_at, expires_at
  - Indexes: idx_key, idx_expires_at
  - TTL cleanup event (delete after 24 hours)
- [ ] Verify all tables exist with `DESCRIBE users`, `DESCRIBE demo_transactions`, `DESCRIBE idempotency_keys`

#### 1.2 Spring Boot Project Initialization
- [ ] Create Spring Boot 3.4+ project with Maven
- [ ] Add dependencies:
  - `spring-boot-starter-web`
  - `spring-boot-starter-data-jpa`
  - `spring-boot-starter-security`
  - `mysql-connector-java` (or `com.mysql:mysql-connector-j`)
  - `io.jsonwebtoken:jjwt` (JWT library)
  - `org.projectlombok:lombok` (optional, for boilerplate reduction)
- [ ] Configure application.yml (see architecture.md section 7.1)
  - MySQL datasource URL, username, password
  - Hibernate dialect (MySQL8Dialect)
  - JPA/Hibernate settings
- [ ] Test Spring Boot startup: `mvn spring-boot:run` (should start without errors)
- [ ] Verify database connection: Check logs for "Hikari pool initialized"

#### 1.3 JWT Authentication Implementation
- [ ] Create JwtTokenProvider class:
  - Generate token method: `generateToken(userId, handle, expirationMillis)`
  - Parse token method: `parseToken(token)` → returns Claims (sub, handle, iat, exp)
  - Validate token method: `validateToken(token)` → returns boolean
  - Algorithm: HS256, Secret: 32-byte random key (from application.yml)
  - Expiration: 24 hours
- [ ] Create JWT SecurityFilter:
  - Intercept all requests (except /auth/signup, /auth/signin, /user/{handle})
  - Extract Bearer token from Authorization header
  - Validate token and populate SecurityContext with User principal
  - Return 401 Unauthorized if token is missing/invalid/expired
- [ ] Create SecurityConfig:
  - Disable CSRF (stateless API)
  - Set session creation policy to STATELESS
  - Add JwtAuthenticationFilter to security chain
  - Whitelist public endpoints: /auth/**, /user/{handle}
  - Require authentication for all other endpoints
- [ ] Test JWT flow manually with curl or Postman

#### 1.4 User Entity & Repository
- [ ] Create User JPA entity:
  - Attributes: id, handle, phoneNumber, name, pinHash, balance, fcmToken, isActive, createdAt, updatedAt
  - Annotations: @Entity, @Table(name="users"), @Column constraints
  - Methods: Getters/setters, equals, hashCode, toString
- [ ] Create UserRepository interface (extends JpaRepository<User, Long>):
  - Custom methods: `findByHandle(handle)`, `findByPhoneNumber(phoneNumber)`, `findByIdForUpdate(id)` (for pessimistic locking)
- [ ] Create User custom query methods with @Query:
  - `@Lock(LockModeType.PESSIMISTIC_WRITE)` for transaction operations
- [ ] Test repository methods with integration tests (or manual Spring Data queries)

#### 1.5 DemoTransaction Entity & Repository
- [ ] Create DemoTransaction JPA entity:
  - Attributes: id, referenceId, senderId, recipientId, amount, description, status (enum), idempotencyKey, senderBalanceBefore, senderBalanceAfter, recipientBalanceBefore, recipientBalanceAfter, failureReason, createdAt, updatedAt
  - Relationships: @ManyToOne User sender, @ManyToOne User recipient
  - Annotations: @Entity, @Table with indexes
- [ ] Create TransactionRepository interface:
  - Methods: `findByReferenceId(referenceId)`, `findBySenderId(senderId, Pageable)`, `findByRecipientId(recipientId, Pageable)`, `save(transaction)`
- [ ] Create IdempotencyKeyRepository:
  - Methods: `findByKey(key)`, `save(key)`, `deleteExpiredKeys()` (for cleanup)

#### 1.6 Service Layer: UserService
- [ ] Create UserService class:
  - **signup(name, phoneNumber, pin)** method:
    - Validate inputs (name 2-100 chars, phone format, PIN 4 digits)
    - Check phone uniqueness (throw 409 if duplicate)
    - Auto-generate handle from name (lowercase, underscores, check uniqueness)
    - Hash PIN with BCrypt (BCryptPasswordEncoder, strength 10)
    - Create User entity with balance = 10,000.00
    - Save to DB, return User object (without pin_hash)
  - **signin(phoneNumber, pin)** method:
    - Find user by phone (throw 404 if not found)
    - Verify PIN: bcrypt compare input PIN with stored pin_hash
    - Throw 401 if mismatch
    - Return User object
  - **getUserByHandle(handle)** method:
    - Query users table, return User or throw 404
  - **getUserBalance(userId)** method:
    - Query user balance from DB
    - Return balance (without sensitive fields)

#### 1.7 Service Layer: TransactionService
- [ ] Create TransactionService class with @Transactional:
  - **transferFunds(senderId, recipientHandle, amount, pin, idempotencyKey)** method:
    - **Step 1: Check Idempotency**
      - Query idempotency_keys table: `SELECT response_body FROM idempotency_keys WHERE key = ?`
      - If found and not expired: Return cached response (do not reprocess)
    - **Step 2: Validation**
      - Verify sender exists (throw 401 if not)
      - Verify recipient handle exists (throw 404 if not)
      - Verify PIN matches sender's pin_hash (throw 401 if mismatch)
      - Verify amount > 0 and <= 100,000 (throw 400 if invalid)
    - **Step 3: Atomic Transfer (SERIALIZABLE isolation)**
      - Annotation: `@Transactional(isolation = Isolation.SERIALIZABLE)`
      - Query: `SELECT balance FROM users WHERE id = :senderId FOR UPDATE;` (PESSIMISTIC_WRITE lock)
      - Verify balance >= amount (throw 400 Insufficient Balance if not)
      - Update sender: `UPDATE users SET balance = balance - amount WHERE id = senderId`
      - Update recipient: `UPDATE users SET balance = balance + amount WHERE id = recipientId`
      - Generate reference_id: format `SIM-YYYYMMDD-XXXXXX` (timestamp + 6-char random hex)
      - Create DemoTransaction entity:
        - status: SUCCESS
        - senderBalanceBefore, senderBalanceAfter, recipientBalanceBefore, recipientBalanceAfter (from DB)
        - idempotencyKey: passed parameter
      - INSERT into demo_transactions table
      - Commit transaction
    - **Step 4: Post-Transaction (outside DB transaction)**
      - Cache response in idempotency_keys table (expires_at = now + 24 hours)
      - Return success response with updated balances
  - **getTransactionHistory(userId, limit, offset, status)** method:
    - Query `demo_transactions WHERE sender_id = userId OR recipient_id = userId`
    - Sort by created_at DESC
    - Apply pagination (limit, offset)
    - Return list of transactions (non-sensitive fields only)
  - **getTransactionById(transactionId)** method:
    - Query by reference_id, return transaction or throw 404

#### 1.8 REST Controller: AuthController
- [ ] Create AuthController with @RestController @RequestMapping("/api/v1/auth"):
  - **POST /signup**
    - Endpoint: `POST /api/v1/auth/signup`
    - Request body: `{name, phoneNumber, pin}`
    - Response: 201 Created, `{success: true, data: {id, handle, name, balance, jwt_token, createdAt}, message}`
    - Error: 409 if phone duplicate, 400 if validation fails
  - **POST /signin**
    - Endpoint: `POST /api/v1/auth/signin`
    - Request body: `{phoneNumber, pin, fcmToken}`
    - Response: 200 OK, `{success: true, data: {id, handle, balance, jwt_token}, message}`
    - Error: 401 if phone/pin mismatch, 404 if user not found
    - Side effect: Update fcm_token in users table if provided
  - Use @Valid for request body validation
  - Return ResponseEntity<ApiResponse<?>> for consistency

#### 1.9 REST Controller: UserController
- [ ] Create UserController with @RestController @RequestMapping("/api/v1/user"):
  - **GET /user/{handle}**
    - Endpoint: `GET /api/v1/user/john_doe`
    - No authentication required
    - Response: 200 OK, `{success: true, data: {id, handle, name, balance}}`
    - Error: 404 if user not found
  - **GET /balance**
    - Endpoint: `GET /api/v1/user/balance`
    - Requires authentication (JWT token)
    - Response: 200 OK, `{success: true, data: {id, handle, balance, lastUpdated}}`
    - Extract user from SecurityContext

#### 1.10 REST Controller: TransactionController
- [ ] Create TransactionController with @RestController @RequestMapping("/api/v1/transactions"):
  - **POST /transfer**
    - Endpoint: `POST /api/v1/transactions/transfer`
    - Headers: `Authorization: Bearer <JWT>`, `Idempotency-Key: <UUID>`
    - Request body: `{recipientHandle, amount, pin, description}`
    - Requires authentication
    - Response: 201 Created, `{success: true, data: {transactionId, sender, recipient, amount, timestamp, status, disclaimer}, message}`
    - Errors:
      - 400: Insufficient balance, invalid amount, validation error
      - 401: Invalid PIN, unauthorized
      - 404: Recipient not found
      - 409: Duplicate request (cached response)
  - **GET /transactions**
    - Endpoint: `GET /api/v1/transactions?limit=20&offset=0&status=SUCCESS`
    - Requires authentication
    - Query params: limit (10-50, default 20), offset (default 0), status (optional)
    - Response: 200 OK, `{success: true, data: {transactions: [...], pagination: {total, limit, offset, hasMore}}}`
    - Return both SENT and RECEIVED transactions for authenticated user
  - **GET /transactions/{referenceId}**
    - Endpoint: `GET /api/v1/transactions/SIM-20250204-ABC123`
    - Requires authentication
    - Response: 200 OK, `{success: true, data: {transactionId, ...details...}}`
    - Error: 404 if not found

#### 1.11 Global Exception Handling
- [ ] Create GlobalExceptionHandler with @ControllerAdvice:
  - Handle: HttpMessageNotReadableException → 400 Bad Request
  - Handle: MethodArgumentNotValidException → 400 Validation Error
  - Handle: DataIntegrityViolationException → 409 Conflict (unique constraint)
  - Handle: EntityNotFoundException → 404 Not Found
  - Handle: AccessDeniedException → 403 Forbidden
  - Handle: JwtException → 401 Unauthorized
  - Handle: Custom exceptions (e.g., InsufficientBalanceException) → specific error codes
  - All responses follow standard format: `{success: false, error: ERROR_CODE, message, timestamp}`

#### 1.12 Unit & Integration Tests
- [ ] Write integration tests (JUnit 5 + Spring Test):
  - **UserServiceTest:**
    - Test signup (valid input, duplicate phone, invalid inputs)
    - Test signin (valid pin, invalid pin, user not found)
  - **TransactionServiceTest:**
    - Test transfer (success, insufficient balance, invalid pin, recipient not found)
    - Test idempotency (same request returns cached response)
    - Test atomicity (verify all-or-nothing, no partial debits)
    - Test balance snapshots (verify before/after recorded)
  - **ControllerTest:**
    - Test auth endpoints (signup 201, signin 200, errors)
    - Test transaction endpoints (transfer 201, get history 200)
  - Run tests: `mvn test` (all tests should pass)

#### 1.13 Database Verification & Audit
- [ ] Query database manually to verify:
  - Users table: 1-2 test users created with ₹10,000 balance
  - demo_transactions table: Sample transaction with reference_id `SIM-YYYYMMDD-XXXXXX`, balance snapshots
  - idempotency_keys table: Sample entry with response_body cached
- [ ] Check indexes are created: `SHOW INDEXES FROM users`, `SHOW INDEXES FROM demo_transactions`
- [ ] Verify constraints: `SELECT CONSTRAINT_NAME FROM INFORMATION_SCHEMA.KEY_COLUMN_USAGE WHERE TABLE_NAME='users'`
- [ ] Log sample API responses (without sensitive data) for verification

### Deliverables
1. **MySQL database** with schema (users, demo_transactions, idempotency_keys tables)
2. **Spring Boot application** (pom.xml, application.yml, project structure)
3. **REST API endpoints** (auth, user, transaction)
4. **JWT authentication** (token generation, validation, security filter)
5. **Atomic transfer logic** (SERIALIZABLE isolation, PESSIMISTIC_WRITE locking)
6. **Idempotency implementation** (request deduplication, cached responses)
7. **Unit & integration tests** (JUnit 5, Spring Test)
8. **Deployment** (local or staging) with database populated

### Verification Checklist
- [ ] Spring Boot starts without errors: `mvn spring-boot:run`
- [ ] All 3 tables created with correct schema: `SHOW TABLES` in MySQL
- [ ] Signup endpoint creates user with ₹10,000 balance: `POST /auth/signup`
- [ ] Signin returns valid JWT token: `POST /auth/signin`
- [ ] Transfer endpoint executes atomically: `POST /transactions/transfer`
- [ ] Idempotency keys prevent duplicates: Send same request twice, 2nd returns cached response
- [ ] Balance snapshots recorded: Verify senderBalanceBefore/After in DB
- [ ] Transaction history returns correct data: `GET /transactions`
- [ ] All error responses follow standard format
- [ ] All tests pass: `mvn test`
- [ ] No sensitive data (pins, full phone numbers) in API responses

---

## Phase 2: Firebase Cloud Messaging (Realtime Notifications)

### Duration: 1-2 days

### Objective
Integrate Firebase Cloud Messaging (FCM) to send real-time push notifications to recipients when payments are received.

### Core Requirements
- Firebase project setup with Firebase Admin SDK
- FCM token management on backend (store, update, rotation)
- Async notification service (non-blocking transaction flow)
- Rich notification formatting with disclaimers

### Tasks

#### 2.1 Firebase Project Setup
- [ ] Create Firebase project (or use existing)
- [ ] Enable Cloud Messaging in Firebase Console
- [ ] Download service account key (JSON file)
- [ ] Add Firebase Admin SDK dependency to pom.xml:
  ```xml
  <dependency>
      <groupId>com.google.firebase</groupId>
      <artifactId>firebase-admin</artifactId>
      <version>9.2.0</version>
  </dependency>
  ```
- [ ] Configure Firebase Admin SDK in Spring Boot:
  - Load service account from JSON file
  - Initialize FirebaseApp singleton
  - Store path to service account in environment variable (FIREBASE_CONFIG_PATH)

#### 2.2 FCM Token Management Service
- [ ] Create FcmTokenService class:
  - **storeFcmToken(userId, token)** method:
    - Update users.fcm_token field
    - Log token storage for audit
  - **getFcmToken(userId)** method:
    - Query users.fcm_token
    - Return token or null if not registered
  - **registerDeviceToken(userId, token)** method:
    - Called during signin
    - Update or create FCM token record

#### 2.3 FCM Notification Service
- [ ] Create FcmNotificationService class:
  - **sendPaymentReceivedNotification(transactionId, recipientId, senderHandle, amount)** method:
    - Retrieve recipient FCM token: `SELECT fcm_token FROM users WHERE id = ?`
    - If no token: Log and return (device offline or not registered)
    - Build Firebase message:
      ```java
      Message message = Message.builder()
          .setToken(fcmToken)
          .setNotification(Notification.builder()
              .setTitle("[DEMO] Payment Received")
              .setBody(String.format("Received ₹%.2f from %s", amount, senderHandle))
              .build())
          .putAllData(Map.of(
              "type", "PAYMENT_RECEIVED",
              "transactionId", transactionId,
              "senderHandle", senderHandle,
              "amount", amount.toString(),
              "timestamp", Instant.now().toString(),
              "disclaimer", "SIMULATED FUNDS ONLY"
          ))
          .build();
      ```
    - Send via Firebase Admin SDK: `FirebaseMessaging.getInstance().send(message)`
    - Log success/failure (do not throw exception, handle gracefully)
    - Return result (optional)

#### 2.4 Async Notification Dispatch
- [ ] Modify TransactionService.transferFunds() method:
  - After successful transfer commit, trigger async notification (non-blocking)
  - Use Spring @Async annotation:
    ```java
    @Async
    public void sendPaymentNotificationAsync(Transaction tx, Recipient recipient) {
        try {
            fcmNotificationService.sendPaymentReceivedNotification(
                tx.getTransactionId(),
                recipient.getId(),
                tx.getSender().getHandle(),
                tx.getAmount()
            );
        } catch (Exception e) {
            logger.error("Failed to send FCM notification", e);
            // Do not propagate error, transaction already committed
        }
    }
    ```
  - Ensure asyncExecutor is configured in Spring
- [ ] Update TransactionController.transfer() response:
  - Response should return immediately (not wait for notification)
  - Notification sent in background thread

#### 2.5 Notification Payload Structure
- [ ] Define notification payload (see architecture.md section 4):
  - Title: `[DEMO] Payment Received`
  - Body: `Received ₹500.00 from john_doe`
  - Data fields: type, transactionId, senderHandle, amount, timestamp, disclaimer
  - Android-specific: Sound, vibration, priority (HIGH), LED color

#### 2.6 Error Handling & Logging
- [ ] Create FcmException class for FCM-specific errors
- [ ] Log all FCM operations:
  - Token registration
  - Notification sent (with transaction ID)
  - Notification failed (with error reason)
  - Token invalid/expired (remove from DB)
- [ ] Implement graceful fallback:
  - If FCM unavailable: Transaction still succeeds, notification skipped
  - If FCM token invalid: Remove from DB, user can re-register on next signin

#### 2.7 Configuration & Secrets
- [ ] Add Firebase configuration to application.yml:
  ```yaml
  firebase:
    config:
      path: ${FIREBASE_CONFIG_PATH}
    messaging:
      enabled: true
  ```
- [ ] Store service account key path in environment variable (do not commit to git)
- [ ] Create .env.example with placeholder values

#### 2.8 Integration Tests
- [ ] Write tests for FcmNotificationService:
  - Mock FirebaseMessaging
  - Test notification payload structure
  - Test error handling (token not found, Firebase error)
- [ ] Write end-to-end test:
  - Create two test users
  - Execute transfer
  - Verify FCM message was constructed and sent
  - Verify notification includes disclaimer and transaction ID

#### 2.9 Manual Testing
- [ ] Deploy backend to staging environment
- [ ] Execute transfer via API: `POST /transactions/transfer`
- [ ] Verify FCM message sent (check Firebase Console logs)
- [ ] Verify payload structure in Firebase Console

### Deliverables
1. **Firebase Admin SDK integration** (service account key, initialization)
2. **FCM token management** (store, retrieve, update)
3. **Notification service** (build and send FCM messages)
4. **Async dispatch** (non-blocking, @Async)
5. **Configuration & secrets management** (.env, application.yml)
6. **Tests** (unit tests, integration tests, manual verification)

### Verification Checklist
- [ ] Firebase Admin SDK initializes successfully on startup
- [ ] FCM tokens stored in users.fcm_token field during signin
- [ ] Notification service builds correct payload with "[DEMO]" prefix
- [ ] Notification sent asynchronously (doesn't block transfer response)
- [ ] Transaction API response returns before notification sent
- [ ] Error handling: Transaction succeeds even if notification fails
- [ ] All tests pass: `mvn test`
- [ ] Firebase Console shows notification sent with correct payload

---

## Phase 3: Android Client - Auth & Home UI

### Duration: 3-4 days

### Objective
Build Android UI for authentication flow (signup/signin) and home dashboard with balance and transaction history. Establish project structure, navigation, and local data persistence.

### Core Requirements
- Jetpack Compose (Material 3) for UI
- Navigation Compose for screen routing
- DataStore for JWT token storage (encrypted)
- Hilt for dependency injection
- Retrofit2 for API communication

### Tasks

#### 3.1 Android Project Setup
- [ ] Create new Android project (Kotlin, min SDK 24, target SDK 34)
- [ ] Add dependencies (build.gradle.kts):
  ```kotlin
  implementation("androidx.compose.ui:ui:1.6.0")
  implementation("androidx.compose.material3:material3:1.1.0")
  implementation("androidx.navigation:navigation-compose:2.7.0")
  implementation("com.squareup.retrofit2:retrofit:2.10.0")
  implementation("com.squareup.okhttp3:okhttp:4.11.0")
  implementation("com.google.hilt:hilt-android:2.48")
  implementation("androidx.datastore:datastore-preferences:1.0.0")
  implementation("com.google.firebase:firebase-messaging:23.4.0")
  kapt("com.google.hilt:hilt-compiler:2.48")
  ```
- [ ] Configure Google services (Firebase setup):
  - Add google-services.json to app/
  - Add Firebase classpath to build.gradle
- [ ] Enable Compose in build.gradle:
  ```kotlin
  android {
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.3"
    }
    buildFeatures {
        compose = true
    }
  }
  ```

#### 3.2 Project Structure & Navigation
- [ ] Create folder structure:
  ```
  app/src/main/kotlin/com/flowpay/
    ├── ui/
    │   ├── screens/
    │   │   ├── auth/
    │   │   │   ├── SignupScreen.kt
    │   │   │   ├── SigninScreen.kt
    │   │   │   └── VerificationScreen.kt
    │   │   ├── home/
    │   │   │   ├── HomeScreen.kt
    │   │   │   ├── TransactionListScreen.kt
    │   │   │   └── BalanceCard.kt
    │   │   └── common/
    │   │       ├── SandboxBadge.kt
    │   │       ├── DemoLabel.kt
    │   │       └── ErrorDialog.kt
    │   ├── components/
    │   │   ├── PrimaryButton.kt
    │   │   ├── PINInput.kt
    │   │   ├── TransactionCard.kt
    │   │   └── BottomSheetLayout.kt
    │   └── theme/
    │       ├── Color.kt
    │       ├── Typography.kt
    │       └── Theme.kt
    ├── data/
    │   ├── api/
    │   │   ├── ApiClient.kt
    │   │   ├── ApiService.kt
    │   │   └── Interceptors.kt
    │   ├── local/
    │   │   ├── DataStoreManager.kt
    │   │   └── TokenRepository.kt
    │   ├── models/
    │   │   ├── User.kt
    │   │   ├── Transaction.kt
    │   │   └── ApiResponse.kt
    │   └── repository/
    │       ├── AuthRepository.kt
    │       └── TransactionRepository.kt
    ├── viewmodel/
    │   ├── AuthViewModel.kt
    │   ├── HomeViewModel.kt
    │   └── TransactionViewModel.kt
    ├── di/
    │   ├── ApiModule.kt
    │   ├── RepositoryModule.kt
    │   └── DataStoreModule.kt
    └── MainActivity.kt
  ```
- [ ] Create NavController and NavGraph in MainActivity:
  ```kotlin
  @Composable
  fun FlowPayNavGraph(navController: NavHostController) {
      NavHost(navController = navController, startDestination = "auth") {
          composable("auth") { SignupSigninScreen(navController) }
          composable("home") { HomeScreen(navController) }
          composable("transaction/{transactionId}") { backStackEntry ->
              TransactionDetailScreen(transactionId = backStackEntry.arguments?.getString("transactionId"))
          }
      }
  }
  ```

#### 3.3 Design System Implementation
- [ ] Create Color.kt (Material 3 colors from design.md):
  ```kotlin
  object FlowPayColors {
      val PrimaryBlue = Color(0xFF2563EB)
      val PrimaryDarkBlue = Color(0xFF1E40AF)
      val SuccessGreen = Color(0xFF10B981)
      val WarningOrange = Color(0xFFF59E0B)
      val ErrorRed = Color(0xFFEF4444)
      val SandboxBg = Color(0xFFFEF3C7)
      val SandboxText = Color(0xFF92400E)
      val DemoBg = Color(0xFFFFE4E6)
      val DemoText = Color(0xFFBE185D)
      // ... more colors
  }
  ```
- [ ] Create Typography.kt (Material 3 text styles):
  ```kotlin
  val FlowPayTypography = Typography(
      displayLarge = TextStyle(fontSize = 32.sp, fontWeight = FontWeight.Bold),
      headlineSmall = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold),
      bodyLarge = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Normal),
      // ... more styles
  )
  ```
- [ ] Create Theme.kt (Material3Theme):
  ```kotlin
  @Composable
  fun FlowPayTheme(
      darkTheme: Boolean = false,
      content: @Composable () -> Unit
  ) {
      val colorScheme = if (darkTheme) darkColorScheme() else lightColorScheme()
      MaterialTheme(
          colorScheme = colorScheme,
          typography = FlowPayTypography,
          content = content
      )
  }
  ```

#### 3.4 API Models & Retrofit Setup
- [ ] Create data models (models/):
  ```kotlin
  // User.kt
  data class User(
      val id: Long,
      val handle: String,
      val name: String,
      val balance: String,
      val createdAt: String? = null
  )
  
  // Transaction.kt
  data class Transaction(
      val transactionId: String,
      val senderHandle: String,
      val recipientHandle: String,
      val amount: String,
      val timestamp: String,
      val status: String,
      val type: String // "SENT" or "RECEIVED"
  )
  
  // ApiResponse.kt
  data class ApiResponse<T>(
      val success: Boolean,
      val data: T? = null,
      val error: String? = null,
      val message: String? = null
  )
  ```
- [ ] Create ApiService interface (data/api/):
  ```kotlin
  interface ApiService {
      @POST("auth/signup")
      suspend fun signup(@Body request: SignupRequest): ApiResponse<AuthResponse>
      
      @POST("auth/signin")
      suspend fun signin(@Body request: SigninRequest): ApiResponse<AuthResponse>
      
      @GET("user/{handle}")
      suspend fun getUser(@Path("handle") handle: String): ApiResponse<User>
      
      @GET("user/balance")
      suspend fun getBalance(): ApiResponse<User>
      
      @POST("transactions/transfer")
      suspend fun transferFunds(
          @Header("Idempotency-Key") idempotencyKey: String,
          @Body request: TransferRequest
      ): ApiResponse<TransactionResponse>
      
      @GET("transactions")
      suspend fun getTransactions(
          @Query("limit") limit: Int,
          @Query("offset") offset: Int
      ): ApiResponse<TransactionHistoryResponse>
  }
  ```
- [ ] Create ApiClient.kt:
  ```kotlin
  object ApiClient {
      private const val BASE_URL = "https://api.flowpay.local/v1/"
      
      fun createRetrofitService(context: Context, tokenProvider: suspend () -> String?): ApiService {
          val httpClient = OkHttpClient.Builder()
              .addInterceptor(BearerTokenInterceptor(tokenProvider))
              .addInterceptor(LoggingInterceptor()) // For debugging
              .build()
          
          val retrofit = Retrofit.Builder()
              .baseUrl(BASE_URL)
              .client(httpClient)
              .addConverterFactory(GsonConverterFactory.create())
              .build()
          
          return retrofit.create(ApiService::class.java)
      }
  }
  ```

#### 3.5 JWT Token Storage (DataStore)
- [ ] Create DataStoreManager class:
  ```kotlin
  class DataStoreManager(context: Context) {
      private val dataStore = context.createDataStore(name = "flowpay_prefs")
      
      private object PreferencesKeys {
          val JWT_TOKEN = stringPreferencesKey("jwt_token")
          val USER_HANDLE = stringPreferencesKey("user_handle")
          val USER_ID = longPreferencesKey("user_id")
      }
      
      suspend fun saveJwtToken(token: String) {
          dataStore.edit { preferences ->
              preferences[PreferencesKeys.JWT_TOKEN] = token
          }
      }
      
      suspend fun getJwtToken(): String? {
          return dataStore.data.first()[PreferencesKeys.JWT_TOKEN]
      }
      
      suspend fun clearAuthData() {
          dataStore.edit { preferences ->
              preferences.clear()
          }
      }
      
      val jwtTokenFlow: Flow<String?> = dataStore.data.map { 
          it[PreferencesKeys.JWT_TOKEN] 
      }
  }
  ```
- [ ] Create TokenRepository (wrapper for DataStore access)

#### 3.6 Hilt Dependency Injection Setup
- [ ] Create di/ApiModule.kt:
  ```kotlin
  @Module
  @InstallIn(SingletonComponent::class)
  object ApiModule {
      @Provides
      @Singleton
      fun provideApiService(
          context: Context,
          dataStoreManager: DataStoreManager
      ): ApiService {
          return ApiClient.createRetrofitService(
              context,
              { dataStoreManager.getJwtToken() }
          )
      }
  }
  ```
- [ ] Create di/DataStoreModule.kt:
  ```kotlin
  @Module
  @InstallIn(SingletonComponent::class)
  object DataStoreModule {
      @Provides
      @Singleton
      fun provideDataStoreManager(context: Context): DataStoreManager {
          return DataStoreManager(context)
      }
  }
  ```
- [ ] Annotate MainActivity with @AndroidEntryPoint

#### 3.7 Authentication ViewModels
- [ ] Create AuthViewModel:
  ```kotlin
  @HiltViewModel
  class AuthViewModel @Inject constructor(
      private val authRepository: AuthRepository,
      private val dataStoreManager: DataStoreManager
  ) : ViewModel() {
      private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Initial)
      val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()
      
      fun signup(name: String, phone: String, pin: String) = viewModelScope.launch {
          _uiState.value = AuthUiState.Loading
          try {
              val response = authRepository.signup(name, phone, pin)
              dataStoreManager.saveJwtToken(response.jwtToken)
              _uiState.value = AuthUiState.SignupSuccess(response.user)
          } catch (e: Exception) {
              _uiState.value = AuthUiState.Error(e.message ?: "Unknown error")
          }
      }
      
      fun signin(phone: String, pin: String, fcmToken: String) = viewModelScope.launch {
          _uiState.value = AuthUiState.Loading
          try {
              val response = authRepository.signin(phone, pin, fcmToken)
              dataStoreManager.saveJwtToken(response.jwtToken)
              _uiState.value = AuthUiState.SigninSuccess(response.user)
          } catch (e: Exception) {
              _uiState.value = AuthUiState.Error(e.message ?: "Unknown error")
          }
      }
  }
  
  sealed class AuthUiState {
      object Initial : AuthUiState()
      object Loading : AuthUiState()
      data class SignupSuccess(val user: User) : AuthUiState()
      data class SigninSuccess(val user: User) : AuthUiState()
      data class Error(val message: String) : AuthUiState()
  }
  ```

#### 3.8 Reusable UI Components
- [ ] Create SandboxBadge.kt (persistent on all screens):
  ```kotlin
  @Composable
  fun SandboxBadge() {
      Surface(
          modifier = Modifier
              .padding(8.dp)
              .clip(RoundedCornerShape(4.dp)),
          color = FlowPayColors.SandboxBg,
          border = BorderStroke(1.dp, Color(0xFFF59E0B))
      ) {
          Text(
              text = "SANDBOX MODE • NO REAL MONEY",
              style = MaterialTheme.typography.labelMedium,
              color = FlowPayColors.SandboxText,
              modifier = Modifier.padding(4.dp, 2.dp)
          )
      }
  }
  ```
- [ ] Create DemoLabel.kt:
  ```kotlin
  @Composable
  fun DemoLabel() {
      Surface(
          modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
          color = FlowPayColors.DemoBg,
          shape = RoundedCornerShape(4.dp)
      ) {
          Text(
              text = "DEMO TRANSACTION — SIMULATED FUNDS ONLY",
              style = MaterialTheme.typography.labelMedium,
              color = FlowPayColors.DemoText,
              modifier = Modifier
                  .padding(6.dp, 3.dp)
                  .fillMaxWidth(),
              textAlign = TextAlign.Center
          )
      }
  }
  ```
- [ ] Create PINInput.kt (4-digit PIN input circles)
- [ ] Create PrimaryButton.kt, SecondaryButton.kt

#### 3.9 Signup Screen Implementation
- [ ] Create SignupScreen.kt:
  ```kotlin
  @Composable
  fun SignupScreen(
      viewModel: AuthViewModel,
      navController: NavController
  ) {
      var name by remember { mutableStateOf("") }
      var phone by remember { mutableStateOf("") }
      var pin by remember { mutableStateOf("") }
      var confirmPin by remember { mutableStateOf("") }
      var errorMessage by remember { mutableStateOf("") }
      
      val uiState by viewModel.uiState.collectAsState()
      
      Column(
          modifier = Modifier
              .fillMaxSize()
              .padding(16.dp),
          verticalArrangement = Arrangement.Top
      ) {
          // App bar
          Row(modifier = Modifier.fillMaxWidth()) {
              Text("Create Account", style = MaterialTheme.typography.headlineSmall)
              Spacer(modifier = Modifier.weight(1f))
              SandboxBadge()
          }
          
          // Form fields
          Spacer(modifier = Modifier.height(24.dp))
          
          OutlinedTextField(
              value = name,
              onValueChange = { name = it },
              label = { Text("Full Name") },
              modifier = Modifier.fillMaxWidth()
          )
          
          OutlinedTextField(
              value = phone,
              onValueChange = { phone = it },
              label = { Text("Phone Number") },
              modifier = Modifier.fillMaxWidth()
          )
          
          PINInput(
              pin = pin,
              onPinChange = { pin = it },
              label = "Create a 4-digit PIN"
          )
          
          PINInput(
              pin = confirmPin,
              onPinChange = { confirmPin = it },
              label = "Confirm PIN"
          )
          
          // Error message
          if (errorMessage.isNotEmpty()) {
              Text(errorMessage, color = FlowPayColors.ErrorRed)
          }
          
          // CTA button
          Spacer(modifier = Modifier.weight(1f))
          PrimaryButton(
              text = "Get ₹10,000 Virtual Balance",
              onClick = {
                  if (pin == confirmPin) {
                      viewModel.signup(name, phone, pin)
                  } else {
                      errorMessage = "PINs do not match"
                  }
              },
              isLoading = uiState is AuthUiState.Loading,
              modifier = Modifier.fillMaxWidth()
          )
          
          // Handle success
          LaunchedEffect(uiState) {
              if (uiState is AuthUiState.SignupSuccess) {
                  navController.navigate("home") {
                      popUpTo("auth") { inclusive = true }
                  }
              }
          }
          
          DemoLabel()
      }
  }
  ```

#### 3.10 Signin Screen Implementation
- [ ] Create SigninScreen.kt (similar to Signup, with phone + PIN only)

#### 3.11 Home Dashboard Screen
- [ ] Create HomeScreen.kt:
  ```kotlin
  @Composable
  fun HomeScreen(
      viewModel: HomeViewModel,
      navController: NavController
  ) {
      val uiState by viewModel.uiState.collectAsState()
      
      LaunchedEffect(Unit) {
          viewModel.loadBalance()
          viewModel.loadTransactions()
      }
      
      Column(modifier = Modifier.fillMaxSize()) {
          // App bar with Sandbox Badge
          Row(modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp)) {
              Text("FlowPay", style = MaterialTheme.typography.displayLarge)
              Spacer(modifier = Modifier.weight(1f))
              SandboxBadge()
          }
          
          // Quick action cards
          LazyRow(modifier = Modifier.padding(16.dp)) {
              items(listOf(
                  Pair("Send Money", Icons.Default.Send),
                  Pair("Scan QR", Icons.Default.QrCode),
                  Pair("My QR", Icons.Default.QrCode),
                  Pair("Settings", Icons.Default.Settings)
              )) { (title, icon) ->
                  Card(modifier = Modifier.padding(8.dp)) {
                      Column(modifier = Modifier.padding(16.dp)) {
                          Icon(icon, contentDescription = null)
                          Text(title)
                      }
                  }
              }
          }
          
          // Balance card
          when (val state = uiState) {
              is HomeUiState.Success -> {
                  BalanceCard(balance = state.balance)
              }
          }
          
          // Recent transactions
          Text("Recent Transactions", style = MaterialTheme.typography.headlineSmall)
          LazyColumn {
              items(5) {
                  TransactionCard()
              }
          }
      }
  }
  ```

#### 3.12 Integration Tests
- [ ] Write Compose UI tests for SignupScreen
- [ ] Write ViewModel tests with MockK
- [ ] Test API integration (mock Retrofit)

### Deliverables
1. **Android project structure** (Kotlin + Jetpack Compose)
2. **Navigation system** (Compose NavController)
3. **Design system** (Material 3, colors, typography)
4. **API client setup** (Retrofit2, interceptors, models)
5. **JWT token storage** (DataStore, encrypted)
6. **Hilt dependency injection** (modules, annotations)
7. **Auth screens** (Signup, Signin, Verification)
8. **Home dashboard** (Balance, transaction list, quick actions)
9. **Reusable components** (SandboxBadge, DemoLabel, buttons, PIN input)
10. **UI tests & mocks**

### Verification Checklist
- [ ] Android project builds successfully: `gradle build`
- [ ] Compose preview renders SignupScreen without errors
- [ ] Navigation between Signup/Signin/Home screens works
- [ ] SandboxBadge persists on all screens
- [ ] JWT token saved to DataStore after signup
- [ ] Home screen displays balance and transaction list (mocked data)
- [ ] All UI text uses Material 3 typography
- [ ] Colors match design specification
- [ ] Touch targets >= 48dp for buttons
- [ ] No real payment app logos visible

---

## Phase 4: QR Code + Payment + Watermarked Receipt

### Duration: 3-4 days

### Objective
Implement QR code generation/scanning, complete payment flow with amount entry, and watermarked receipt display with proper sandbox labeling.

### Core Requirements
- CameraX + ML Kit barcode scanning
- QR code generation (FlowPay format: `flowpay://pay?pa=handle@flowpay`)
- Amount entry bottom sheet with PIN confirmation
- 1.2s processing animation
- Watermarked receipt screen with reference ID
- Shared receipt image generation (with watermarks)

### Tasks

#### 4.1 QR Code Generation
- [ ] Add dependencies (build.gradle.kts):
  ```kotlin
  implementation("com.google.zxing:core:3.5.2")
  implementation("androidx.compose.material:material-icons-extended:1.6.0")
  ```
- [ ] Create QRCodeGenerator utility:
  ```kotlin
  object QRCodeGenerator {
      fun generateQRCode(data: String, size: Int = 512): Bitmap {
          val writer = QRCodeWriter()
          val bitMatrix = writer.encode(data, BarcodeFormat.QR_CODE, size, size)
          val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565)
          for (x in 0 until size) {
              for (y in 0 until size) {
                  bitmap.setPixel(x, y, if (bitMatrix[x, y]) Color.BLACK else Color.WHITE)
              }
          }
          return bitmap
      }
  }
  ```
- [ ] Create MyQRScreen.kt:
  ```kotlin
  @Composable
  fun MyQRScreen(viewModel: QRViewModel) {
      val uiState by viewModel.uiState.collectAsState()
      
      Column(modifier = Modifier.fillMaxSize()) {
          // App bar
          Row(modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp)) {
              Text("My QR Code", style = MaterialTheme.typography.titleMedium)
              Spacer(modifier = Modifier.weight(1f))
              SandboxBadge()
          }
          
          Spacer(modifier = Modifier.weight(1f))
          
          // Handle display
          when (val state = uiState) {
              is QRUiState.Success -> {
                  Text(
                      text = "@${state.handle}@flowpay",
                      style = MaterialTheme.typography.headlineSmall,
                      modifier = Modifier.align(Alignment.CenterHorizontally)
                  )
                  
                  Spacer(modifier = Modifier.height(16.dp))
                  
                  // QR Code
                  Image(
                      bitmap = state.qrCodeBitmap.asImageBitmap(),
                      contentDescription = "My QR Code",
                      modifier = Modifier
                          .size(240.dp)
                          .align(Alignment.CenterHorizontally)
                  )
                  
                  Spacer(modifier = Modifier.height(16.dp))
                  
                  DemoLabel()
                  
                  Spacer(modifier = Modifier.weight(1f))
                  
                  // Action buttons
                  PrimaryButton(
                      text = "Share QR",
                      onClick = { viewModel.shareQRImage() }
                  )
              }
          }
      }
  }
  ```

#### 4.2 QR Code Scanning
- [ ] Add CameraX + ML Kit dependencies:
  ```kotlin
  implementation("androidx.camera:camera-core:1.3.0")
  implementation("androidx.camera:camera-camera2:1.3.0")
  implementation("androidx.camera:camera-lifecycle:1.3.0")
  implementation("androidx.camera:camera-view:1.3.0")
  implementation("com.google.mlkit:barcode-scanning:17.0.2")
  ```
- [ ] Create BarcodeAnalyzer:
  ```kotlin
  class BarcodeAnalyzer(
      private val onBarcodeDetected: (String) -> Unit
  ) : ImageAnalysis.Analyzer {
      private val scanner = BarcodeScanning.getClient()
      
      override fun analyze(imageProxy: ImageProxy) {
          val mediaImage = imageProxy.image ?: return
          val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
          
          scanner.process(image)
              .addOnSuccessListener { barcodes ->
                  for (barcode in barcodes) {
                      barcode.rawValue?.let { onBarcodeDetected(it) }
                  }
              }
              .addOnCompleteListener { imageProxy.close() }
      }
  }
  ```
- [ ] Create ScanQRScreen.kt:
  ```kotlin
  @Composable
  fun ScanQRScreen(
      viewModel: ScanQRViewModel,
      navController: NavController
  ) {
      val lifecycleOwner = LocalLifecycleOwner.current
      val context = LocalContext.current
      
      var isFlashOn by remember { mutableStateOf(false) }
      
      LaunchedEffect(Unit) {
          val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
          cameraProviderFuture.addListener({
              val cameraProvider = cameraProviderFuture.get()
              
              val cameraSelector = CameraSelector.Builder()
                  .requireLensFacing(CameraSelector.LENS_FACING_BACK)
                  .build()
              
              val imageAnalysis = ImageAnalysis.Builder()
                  .build()
                  .also {
                      it.setAnalyzer(
                          Executors.newSingleThreadExecutor(),
                          BarcodeAnalyzer { qrData ->
                              if (qrData.startsWith("flowpay://")) {
                                  viewModel.onQRScanned(qrData)
                              }
                          }
                      )
                  }
              
              val preview = Preview.Builder().build().also {
                  it.setSurfaceProvider(previewView.surfaceProvider)
              }
              
              cameraProvider.bindToLifecycle(
                  lifecycleOwner,
                  cameraSelector,
                  preview,
                  imageAnalysis
              )
          }, ContextCompat.getMainExecutor(context))
      }
      
      Box(modifier = Modifier.fillMaxSize()) {
          // Camera preview
          AndroidView(
              factory = { PreviewView(context) },
              modifier = Modifier.fillMaxSize()
          )
          
          // Scanning overlay
          Column(modifier = Modifier.fillMaxSize()) {
              Row(modifier = Modifier
                  .fillMaxWidth()
                  .padding(16.dp)) {
                  IconButton(onClick = { navController.popBackStack() }) {
                      Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                  }
                  Spacer(modifier = Modifier.weight(1f))
                  SandboxBadge()
              }
              
              Spacer(modifier = Modifier.weight(1f))
              
              // Scanning frame
              Box(modifier = Modifier
                  .size(240.dp)
                  .align(Alignment.CenterHorizontally)
                  .border(2.dp, FlowPayColors.PrimaryBlue)
              )
              
              Text(
                  text = "Point your camera at a QR code",
                  modifier = Modifier
                      .align(Alignment.CenterHorizontally)
                      .padding(16.dp)
              )
              
              Spacer(modifier = Modifier.weight(1f))
              
              // Flash button
              FloatingActionButton(
                  onClick = { isFlashOn = !isFlashOn },
                  modifier = Modifier
                      .align(Alignment.End)
                      .padding(16.dp)
              ) {
                  Icon(
                      if (isFlashOn) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                      contentDescription = "Toggle flash"
                  )
              }
          }
      }
  }
  ```

#### 4.3 Amount Entry Bottom Sheet
- [ ] Create AmountEntryBottomSheet.kt:
  ```kotlin
  @Composable
  fun AmountEntryBottomSheet(
      recipientHandle: String,
      onConfirm: (amount: String, pin: String) -> Unit,
      onDismiss: () -> Unit,
      viewModel: PaymentViewModel
  ) {
      val availableBalance by viewModel.availableBalance.collectAsState()
      var amount by remember { mutableStateOf("") }
      var pin by remember { mutableStateOf("") }
      
      ModalBottomSheet(
          onDismissRequest = onDismiss,
          sheetShape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
      ) {
          Column(
              modifier = Modifier
                  .fillMaxWidth()
              .padding(20.dp)
          ) {
              // Handle bar
              Box(
                  modifier = Modifier
                      .width(40.dp)
                      .height(4.dp)
                      .background(
                          color = FlowPayColors.TextLight,
                          shape = RoundedCornerShape(2.dp)
                      )
                      .align(Alignment.CenterHorizontally)
              )
              
              Spacer(modifier = Modifier.height(24.dp))
              
              // Recipient
              Text(
                  text = "@$recipientHandle@flowpay",
                  style = MaterialTheme.typography.titleMedium,
                  modifier = Modifier.align(Alignment.CenterHorizontally)
              )
              
              Spacer(modifier = Modifier.height(16.dp))
              
              // Amount input
              OutlinedTextField(
                  value = amount,
                  onValueChange = { amount = it },
                  label = { Text("Enter Amount") },
                  prefix = { Text("₹") },
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                  modifier = Modifier.fillMaxWidth()
              )
              
              Text(
                  text = "Available: ₹${availableBalance}",
                  style = MaterialTheme.typography.bodySmall,
                  color = FlowPayColors.TextMuted
              )
              
              Spacer(modifier = Modifier.height(16.dp))
              
              // PIN input
              PINInput(
                  pin = pin,
                  onPinChange = { pin = it },
                  label = "Confirm with PIN"
              )
              
              Spacer(modifier = Modifier.height(16.dp))
              
              // Demo label
              DemoLabel()
              
              Spacer(modifier = Modifier.height(16.dp))
              
              // Buttons
              Row(modifier = Modifier.fillMaxWidth()) {
                  SecondaryButton(
                      text = "Cancel",
                      onClick = onDismiss,
                      modifier = Modifier.weight(1f)
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  PrimaryButton(
                      text = "Confirm",
                      onClick = { onConfirm(amount, pin) },
                      modifier = Modifier.weight(1f)
                  )
              }
              
              Spacer(modifier = Modifier.height(32.dp))
          }
      }
  }
  ```

#### 4.4 Payment Processing Flow
- [ ] Create PaymentViewModel:
  ```kotlin
  @HiltViewModel
  class PaymentViewModel @Inject constructor(
      private val transactionRepository: TransactionRepository,
      private val dataStoreManager: DataStoreManager
  ) : ViewModel() {
      private val _paymentState = MutableStateFlow<PaymentState>(PaymentState.Idle)
      val paymentState: StateFlow<PaymentState> = _paymentState.asStateFlow()
      
      fun initiatePayment(
          recipientHandle: String,
          amount: String,
          pin: String
      ) = viewModelScope.launch {
          _paymentState.value = PaymentState.Processing
          
          try {
              val idempotencyKey = UUID.randomUUID().toString()
              val response = transactionRepository.transferFunds(
                  recipientHandle = recipientHandle,
                  amount = amount,
                  pin = pin,
                  idempotencyKey = idempotencyKey
              )
              
              _paymentState.value = PaymentState.Success(response)
          } catch (e: Exception) {
              _paymentState.value = PaymentState.Error(e.message ?: "Payment failed")
          }
      }
  }
  
  sealed class PaymentState {
      object Idle : PaymentState()
      object Processing : PaymentState()
      data class Success(val transaction: Transaction) : PaymentState()
      data class Error(val message: String) : PaymentState()
  }
  ```
- [ ] Create ProcessingAnimation.kt:
  ```kotlin
  @Composable
  fun ProcessingAnimation() {
      Column(
          modifier = Modifier
              .fillMaxSize()
              .padding(16.dp),
          verticalArrangement = Arrangement.Center,
          horizontalAlignment = Alignment.CenterHorizontally
      ) {
          val infiniteTransition = rememberInfiniteTransition()
          val rotation by infiniteTransition.animateFloat(
              initialValue = 0f,
              targetValue = 360f,
              animationSpec = infiniteRepeatable(
                  animation = tween(1000, easing = LinearEasing),
                  repeatMode = RepeatMode.Restart
              )
          )
          
          Box(
              modifier = Modifier
                  .size(64.dp)
                  .border(
                      width = 4.dp,
                      color = FlowPayColors.PrimaryBlue,
                      shape = CircleShape
                  )
                  .rotate(rotation)
          )
          
          Spacer(modifier = Modifier.height(16.dp))
          
          Text(
              text = "Processing Payment...",
              style = MaterialTheme.typography.bodyLarge
          )
          
          DemoLabel()
      }
  }
  ```
- [ ] Trigger processing animation for 1.2 seconds:
  ```kotlin
  LaunchedEffect(paymentState) {
      if (paymentState is PaymentState.Processing) {
          delay(1200) // 1.2 seconds
          // Animation auto-transitions to receipt screen in composable
      }
  }
  ```

#### 4.5 Receipt Screen Implementation
- [ ] Create ReceiptScreen.kt:
  ```kotlin
  @Composable
  fun ReceiptScreen(
      transaction: Transaction,
      onDone: () -> Unit,
      onShareReceipt: () -> Unit
  ) {
      Box(modifier = Modifier.fillMaxSize()) {
          // Watermark background
          Text(
              text = "SANDBOX • DEMO",
              modifier = Modifier
                  .fillMaxSize()
                  .wrapContentSize(Alignment.Center)
                  .rotate(-45f)
                  .alpha(0.1f),
              fontSize = 72.sp,
              fontWeight = FontWeight.Bold,
              color = Color.Black
          )
          
          Column(
              modifier = Modifier
                  .fillMaxSize()
                  .padding(16.dp),
              verticalArrangement = Arrangement.Top,
              horizontalAlignment = Alignment.CenterHorizontally
          ) {
              // App bar
              Row(modifier = Modifier.fillMaxWidth()) {
                  Text("Payment Successful", style = MaterialTheme.typography.titleMedium)
                  Spacer(modifier = Modifier.weight(1f))
                  SandboxBadge()
              }
              
              Spacer(modifier = Modifier.height(32.dp))
              
              // Success checkmark
              Icon(
                  imageVector = Icons.Default.CheckCircle,
                  contentDescription = "Success",
                  tint = FlowPayColors.SuccessGreen,
                  modifier = Modifier.size(64.dp)
              )
              
              Spacer(modifier = Modifier.height(16.dp))
              
              Text("Payment Sent", style = MaterialTheme.typography.headlineSmall)
              
              Spacer(modifier = Modifier.height(32.dp))
              
              // Receipt card
              Card(
                  modifier = Modifier
                      .fillMaxWidth()
                      .padding(16.dp),
                  elevation = CardDefaults.cardElevation(2.dp)
              ) {
                  Column(modifier = Modifier.padding(16.dp)) {
                      // Demo receipt header
                      Box(
                          modifier = Modifier
                              .fillMaxWidth()
                              .background(FlowPayColors.DemoBg)
                              .padding(8.dp)
                      ) {
                          Text(
                              text = "DEMO RECEIPT",
                              style = MaterialTheme.typography.labelMedium,
                              color = FlowPayColors.DemoText,
                              modifier = Modifier.align(Alignment.Center)
                          )
                      }
                      
                      Spacer(modifier = Modifier.height(16.dp))
                      
                      Divider()
                      
                      Spacer(modifier = Modifier.height(8.dp))
                      
                      // Transaction details
                      ReceiptRow("Reference ID", transaction.transactionId)
                      ReceiptRow("To", "@${transaction.recipientHandle}@flowpay")
                      ReceiptRow(
                          "Amount",
                          "₹${transaction.amount}",
                          style = MaterialTheme.typography.displaySmall,
                          color = FlowPayColors.SuccessGreen
                      )
                      ReceiptRow("Time", transaction.timestamp)
                      
                      Spacer(modifier = Modifier.height(16.dp))
                      
                      // Large demo label
                      DemoLabel()
                  }
              }
              
              Spacer(modifier = Modifier.weight(1f))
              
              // Action buttons
              PrimaryButton(
                  text = "Share Receipt",
                  onClick = onShareReceipt,
                  modifier = Modifier.fillMaxWidth()
              )
              
              Spacer(modifier = Modifier.height(8.dp))
              
              SecondaryButton(
                  text = "Done",
                  onClick = onDone,
                  modifier = Modifier.fillMaxWidth()
              )
          }
      }
  }
  
  @Composable
  fun ReceiptRow(
      label: String,
      value: String,
      style: TextStyle = MaterialTheme.typography.bodyMedium,
      color: Color = Color.Unspecified
  ) {
      Row(modifier = Modifier.fillMaxWidth()) {
          Text(label, style = MaterialTheme.typography.bodyMedium)
          Spacer(modifier = Modifier.weight(1f))
          Text(value, style = style, color = color)
      }
  }
  ```

#### 4.6 Receipt Image Sharing
- [ ] Create ReceiptImageGenerator:
  ```kotlin
  object ReceiptImageGenerator {
      fun generateReceiptImage(
          context: Context,
          transaction: Transaction
      ): Bitmap {
          val bitmap = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888)
          val canvas = Canvas(bitmap)
          val paint = Paint().apply { isAntiAlias = true }
          
          // White background
          canvas.drawColor(Color.WHITE)
          
          // Top banner (Sandbox)
          paint.color = Color.parseColor("#FEF3C7")
          canvas.drawRect(0f, 0f, 1080f, 60f, paint)
          
          // ... Draw receipt content ...
          
          // Watermark
          paint.alpha = 50
          paint.textSize = 120f
          canvas.save()
          canvas.rotate(-45f, 540f, 960f)
          canvas.drawText("SANDBOX • DEMO", 100f, 100f, paint)
          canvas.restore()
          
          return bitmap
      }
  }
  ```
- [ ] Implement share functionality:
  ```kotlin
  fun shareReceiptImage(context: Context, bitmap: Bitmap) {
      val file = File(context.cacheDir, "receipt.png")
      bitmap.compress(Bitmap.CompressFormat.PNG, 100, FileOutputStream(file))
      
      val uri = FileProvider.getUriForFile(
          context,
          "${context.packageName}.fileprovider",
          file
      )
      
      val intent = Intent(Intent.ACTION_SEND).apply {
          type = "image/png"
          putExtra(Intent.EXTRA_STREAM, uri)
      }
      
      context.startActivity(Intent.createChooser(intent, "Share Receipt"))
  }
  ```

#### 4.7 End-to-End Payment Flow Integration
- [ ] Connect all screens in navigation:
  - Home → Send Money → Amount Entry Bottom Sheet
  - Amount Entry → Processing Animation (1.2s) → Receipt Screen
  - Home → Scan QR → Amount Entry → Processing → Receipt
  - Receipt → Share or Done

#### 4.8 Error Handling Screens
- [ ] Create PaymentFailedScreen.kt:
  ```kotlin
  @Composable
  fun PaymentFailedScreen(
      error: String,
      onRetry: () -> Unit,
      onCancel: () -> Unit
  ) {
      Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
          Icon(
              imageVector = Icons.Default.Error,
              contentDescription = "Error",
              tint = FlowPayColors.ErrorRed,
              modifier = Modifier.size(64.dp)
          )
          Text("Payment Failed", style = MaterialTheme.typography.headlineSmall)
          Text(error, style = MaterialTheme.typography.bodyMedium)
          DemoLabel()
          
          PrimaryButton(text = "Try Again", onClick = onRetry)
          SecondaryButton(text = "Cancel", onClick = onCancel)
      }
  }
  ```

#### 4.9 Testing
- [ ] Integration tests for complete payment flow
- [ ] Test QR code generation/scanning
- [ ] Test processing animation timing (1.2s)
- [ ] Test receipt watermark rendering
- [ ] Test image sharing functionality

### Deliverables
1. **QR code generation** (FlowPay format)
2. **QR code scanning** (CameraX + ML Kit)
3. **My QR screen** (display handle + QR + share)
4. **QR scanner screen** (camera preview + scanning overlay)
5. **Amount entry bottom sheet** (recipient, amount, PIN)
6. **Payment processing animation** (1.2s rotating spinner)
7. **Receipt screen** (watermarked, with reference ID)
8. **Receipt image generation** (1080×1920, watermarks, disclaimers)
9. **Receipt sharing** (via Intent)
10. **Error handling screens** (payment failed, insufficient balance, etc.)

### Verification Checklist
- [ ] QR code generates successfully for `flowpay://pay?pa=handle@flowpay`
- [ ] QR scanner detects and parses FlowPay QR codes
- [ ] Camera preview displays with scanning overlay
- [ ] Amount entry bottom sheet shows recipient handle and available balance
- [ ] Processing animation runs for exactly 1.2 seconds
- [ ] Receipt screen displays with diagonal watermark
- [ ] Demo label prominently shown on receipt
- [ ] Reference ID in `SIM-YYYYMMDD-XXXXXX` format
- [ ] Shared receipt image includes top/middle/bottom watermarks and disclaimers
- [ ] Payment flow: QR scan → Amount → PIN → Processing → Receipt (no failures)
- [ ] Error responses handled gracefully with user-friendly messages
- [ ] All screens include Sandbox Badge
- [ ] No real payment app logos visible

---

## Phase 5: Android FCM Receiver & Multi-Device Testing

### Duration: 2-3 days

### Objective
Implement Firebase Cloud Messaging receiver on Android, display push notifications with disclaimers, and conduct multi-device end-to-end testing (payment sender + recipient).

### Core Requirements
- FirebaseMessagingService implementation
- Push notification display with disclaimers
- Rich notification with expandable text
- Deep link navigation to transaction details
- Multi-device testing (Sender Device + Recipient Device)

### Tasks

#### 5.1 Firebase Setup on Android
- [ ] Add google-services.json to app/ folder
- [ ] Configure Firebase in AndroidManifest.xml:
  ```xml
  <service
      android:name=".service.FlowPayMessagingService"
      android:exported="false">
      <intent-filter>
          <action android:name="com.google.firebase.MESSAGING_EVENT" />
      </intent-filter>
  </service>
  
  <receiver
      android:name=".receiver.BootCompleteReceiver"
      android:exported="false">
      <intent-filter>
          <action android:name="android.intent.action.BOOT_COMPLETED" />
      </intent-filter>
  </receiver>
  ```

#### 5.2 Notification Channel Setup
- [ ] Create notification channel in Application.onCreate():
  ```kotlin
  class FlowPayApplication : Application() {
      override fun onCreate() {
          super.onCreate()
          
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
              val channel = NotificationChannel(
                  "flowpay_channel",
                  "FlowPay Payments",
                  NotificationManager.IMPORTANCE_HIGH
              ).apply {
                  description = "Notifications for payment transactions"
                  enableVibration(true)
                  setShowBadge(true)
                  enableLights(true)
                  lightColor = Color.parseColor("#2563EB")
              }
              
              val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
              notificationManager.createNotificationChannel(channel)
          }
      }
  }
  ```

#### 5.3 FirebaseMessagingService Implementation
- [ ] Create FlowPayMessagingService.kt:
  ```kotlin
  class FlowPayMessagingService : FirebaseMessagingService() {
      private val TAG = "FCM"
      
      override fun onNewToken(token: String) {
          super.onNewToken(token)
          Log.d(TAG, "New FCM token: $token")
          
          // Store token locally and sync to backend
          lifecycleScope.launch {
              try {
                  val dataStoreManager = DataStoreManager(this@FlowPayMessagingService)
                  dataStoreManager.saveFcmToken(token)
              } catch (e: Exception) {
                  Log.e(TAG, "Failed to save FCM token", e)
              }
          }
      }
      
      override fun onMessageReceived(remoteMessage: RemoteMessage) {
          super.onMessageReceived(remoteMessage)
          Log.d(TAG, "Message received: ${remoteMessage.messageId}")
          
          // Extract notification data
          val title = remoteMessage.notification?.title ?: "[DEMO] Payment Received"
          val body = remoteMessage.notification?.body ?: "New transaction"
          val type = remoteMessage.data["type"]
          val transactionId = remoteMessage.data["transactionId"]
          val senderHandle = remoteMessage.data["senderHandle"]
          val amount = remoteMessage.data["amount"]
          val disclaimer = remoteMessage.data["disclaimer"]
          
          // Build rich notification
          val bigText = """
              $body
              
              Reference: $transactionId
              ⚠️ $disclaimer
              
              Educational Simulator — No Real Money
          """.trimIndent()
          
          // Create deep link intent
          val intent = Intent(this, MainActivity::class.java).apply {
              putExtra("route", "transaction_details")
              putExtra("transactionId", transactionId)
              flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
          }
          
          val pendingIntent = PendingIntent.getActivity(
              this, 0, intent,
              PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
          )
          
          // Build notification
          val notification = NotificationCompat.Builder(this, "flowpay_channel")
              .setSmallIcon(R.drawable.ic_flowpay)
              .setLargeIcon(
                  BitmapFactory.decodeResource(resources, R.drawable.logo_flowpay)
              )
              .setContentTitle(title)
              .setContentText(body)
              .setStyle(
                  NotificationCompat.BigTextStyle().bigText(bigText)
              )
              .setContentIntent(pendingIntent)
              .setAutoCancel(true)
              .setColor(ContextCompat.getColor(this, R.color.primary_blue))
              .setVibrate(longArrayOf(500, 100, 500))
              .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
              .setPriority(NotificationCompat.PRIORITY_HIGH)
              .build()
          
          // Display notification
          NotificationManagerCompat.from(this).notify(
              transactionId?.hashCode() ?: System.currentTimeMillis().toInt(),
              notification
          )
      }
  }
  ```

#### 5.4 Notification Interaction Handling
- [ ] Update MainActivity to handle deep links:
  ```kotlin
  @AndroidEntryPoint
  class MainActivity : ComponentActivity() {
      override fun onCreate(savedInstanceState: Bundle?) {
          super.onCreate(savedInstanceState)
          
          // Handle notification deep link
          val transactionId = intent.getStringExtra("transactionId")
          val route = intent.getStringExtra("route")
          
          setContent {
              FlowPayTheme {
                  val navController = rememberNavController()
                  
                  LaunchedEffect(transactionId) {
                      if (route == "transaction_details" && transactionId != null) {
                          navController.navigate("transaction/$transactionId")
                      }
                  }
                  
                  FlowPayNavGraph(navController)
              }
          }
      }
  }
  ```
- [ ] Create TransactionDetailScreen.kt (displays full transaction details when tapped from notification)

#### 5.5 FCM Token Management
- [ ] Update signin flow to send FCM token to backend:
  ```kotlin
  suspend fun signin(phone: String, pin: String): AuthResponse {
      // Get current FCM token
      val fcmToken = try {
          FirebaseMessaging.getInstance().token.await()
      } catch (e: Exception) {
          Log.w("FCM", "Failed to get FCM token", e)
          null
      }
      
      // Send to backend
      val response = apiService.signin(
          SigninRequest(
              phoneNumber = phone,
              pin = pin,
              fcmToken = fcmToken
          )
      )
      
      return response.data!!
  }
  ```

#### 5.6 Multi-Device Testing Setup
- [ ] **Device A (Sender):**
  - Create account: Phone A, PIN 1234
  - Signin successfully, receive JWT token
  - FCM token registered with backend
- [ ] **Device B (Recipient):**
  - Create account: Phone B, PIN 5678
  - Signin successfully, receive JWT token
  - FCM token registered with backend
  - Keep app in foreground or background (test both scenarios)

#### 5.7 End-to-End Payment Flow Test
- [ ] **On Device A (Sender):**
  1. Home screen: Check balance = ₹10,000
  2. Send Money → Enter Device B's handle
  3. Amount entry: ₹500, PIN 1234
  4. Confirm transfer
  5. Processing animation (1.2s)
  6. Receipt displayed with:
     - Reference ID: `SIM-YYYYMMDD-XXXXXX`
     - Demo label: "DEMO TRANSACTION — SIMULATED FUNDS ONLY"
     - Watermark: "SANDBOX • DEMO"
  7. Balance updated: ₹9,500
  8. Share receipt (optional)

- [ ] **On Device B (Recipient), simultaneously:**
  1. Wait for push notification
  2. Notification arrives with title: `[DEMO] Payment Received`
  3. Notification body: `Received ₹500.00 from Device A's handle`
  4. Expanded notification includes:
     - Reference ID
     - `SIMULATED FUNDS ONLY` disclaimer
     - Educational simulator notice
  5. Tap notification → App opens
  6. Navigate to transaction details (optional)
  7. Home screen balance updated: ₹10,500
  8. Transaction appears in history with RECEIVED tag

#### 5.8 Notification Disclaimer Verification
- [ ] Check notification title includes `[DEMO]` prefix
- [ ] Check notification body includes sender handle
- [ ] Check expanded text includes reference ID
- [ ] Check expanded text includes "SIMULATED FUNDS ONLY"
- [ ] Check expanded text includes "Educational Simulator"
- [ ] Verify no real payment language used
- [ ] Verify no real bank/UPI integration mentioned

#### 5.9 Logging & Debugging
- [ ] Enable FCM logging:
  ```xml
  <!-- AndroidManifest.xml -->
  <meta-data
      android:name="com.google.firebase.messaging.default_notification_channel_id"
      android:value="flowpay_channel" />
  ```
- [ ] Log all notification events:
  ```kotlin
  Log.d(TAG, "Notification received: $title")
  Log.d(TAG, "Transaction ID: $transactionId")
  Log.d(TAG, "Disclaimer: $disclaimer")
  ```
- [ ] Check Firebase Console for message delivery logs
- [ ] Check Android Logcat for FCM service logs

#### 5.10 Error Scenarios Testing
- [ ] **Device B offline during transfer:**
  - Device A: Transfer succeeds, receipt displayed
  - Device B: Reconnects, notification arrives (may be delayed)
  - Verify balance updates correctly on Device B
- [ ] **Invalid FCM token:**
  - Backend: Gracefully handle missing/invalid token
  - Device A: Transfer still succeeds
  - Device B: May not receive notification (app can fetch on signin)
- [ ] **Network latency:**
  - Simulate slow network (Developer Options → Network Throttling)
  - Verify notification eventually arrives
  - Verify receipt displays correctly despite delay

#### 5.11 Stress Testing
- [ ] Send 5+ transactions between devices
- [ ] Verify all notifications arrive with correct data
- [ ] Check no duplicate notifications
- [ ] Verify idempotency (send same request 2x, only 1 transaction recorded)

#### 5.12 Notification Styling Verification
- [ ] Small icon: FlowPay logo or rupee symbol (white on colored bg)
- [ ] Large icon: FlowPay logo or checkmark (192×192)
- [ ] Notification color: Primary Blue (#2563EB)
- [ ] Vibration: 500ms + 100ms pause + 500ms
- [ ] Sound: Default notification tone
- [ ] LED (if available): Primary Blue

#### 5.13 Documentation & Sign-off
- [ ] Document test results (device models, OS versions, timestamps)
- [ ] Screenshot flow:
  - Sender: Amount entry → Processing → Receipt
  - Recipient: Notification in tray → Expanded → App opened → Transaction details
- [ ] Verify all sandbox disclaimers visible in screenshots
- [ ] Create test report with checklist

### Deliverables
1. **FirebaseMessagingService** (receive and display notifications)
2. **Notification channel setup** (Android 8.0+)
3. **Rich notification with disclaimers** (title, body, big text, data)
4. **Deep link navigation** (notification tap → transaction details)
5. **FCM token management** (store, update, sync)
6. **Multi-device test execution** (Sender + Recipient)
7. **End-to-end flow validation** (payment → notification → updated balance)
8. **Error scenario testing** (offline, invalid token, latency)
9. **Test report & documentation**

### Verification Checklist
- [ ] FCM tokens registered successfully for both devices
- [ ] Notification arrives on Device B within 5 seconds of transfer on Device A
- [ ] Notification title includes `[DEMO]` prefix
- [ ] Notification body includes sender handle and amount
- [ ] Expanded notification includes reference ID and "SIMULATED FUNDS ONLY"
- [ ] Tapping notification opens app and navigates to transaction details
- [ ] Device B balance updated after notification received
- [ ] Device A and B balances are consistent (sum = ₹20,000)
- [ ] No duplicate notifications received
- [ ] All notifications include proper disclaimers (not real money)
- [ ] Error scenarios handled gracefully (offline, invalid token, etc.)
- [ ] No sensitive data (pins, full phone numbers) in notification payload
- [ ] All tests pass with clean logs (no crashes or errors)
- [ ] Multi-device flow tested on at least 2 real devices or emulators

---

## Post-Phase 5: Final Integration & Deployment Checklist

### Complete System Verification

After all 5 phases are complete, perform final system verification:

- [ ] Spring Boot backend starts without errors
- [ ] MySQL database contains sample users and transactions
- [ ] All REST API endpoints respond correctly (Postman collection)
- [ ] Android app installs and runs on emulator/real device
- [ ] Authentication flow (signup/signin) completes successfully
- [ ] Home dashboard displays balance and transaction history
- [ ] QR code generation and scanning work end-to-end
- [ ] Payment transfer flow: QR → Amount → PIN → Receipt
- [ ] Receipt displays with watermarks and all disclaimers
- [ ] FCM notifications arrive on recipient device
- [ ] Notification includes all required disclaimers
- [ ] No real payment app logos or bank names visible anywhere
- [ ] All screens include Sandbox Badge
- [ ] All transaction screens include Demo Label
- [ ] Error handling (network, validation, insufficient balance) works correctly
- [ ] Idempotency keys prevent duplicate transactions
- [ ] Database transactions are atomic (no partial debits)
- [ ] All logs clean (no warnings or errors in production)

### Deployment Readiness

- [ ] Environment configuration (API base URL, Firebase project, etc.)
- [ ] Database backups configured
- [ ] Logging and monitoring set up
- [ ] Security review completed (JWT, PIN hashing, HTTPS, etc.)
- [ ] Documentation complete (API docs, deployment guide, user manual)
- [ ] Team training/handoff completed

---

**End of Phase Implementation Roadmap**
