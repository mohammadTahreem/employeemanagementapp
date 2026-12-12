# Employee Profile Management App — Implementation Plan & Design

> **Project:** `EmployeeManagementApp` (Kotlin Multiplatform + Compose Multiplatform for Android & iOS)  
> **Target Package:** `com.thrm.employeemanagementapp`  
> **Modules:** `:sharedLogic`, `:sharedUI`, `:androidApp`, `:iosApp`

- **Status:** Implemented across 7 incremental milestones.
- **Centralized Dynamic Currency:** `AppCurrency` (defaulting to `USD` / `$`) persisted in DataStore and switchable from the TopAppBar across all screens and PDF reports.

---

## 1. Architecture & Module Design

### 1.1 Existing Project Baseline & Required Structural Update
Currently in the workspace:
- `:sharedLogic` (`sharedLogic/build.gradle.kts`) targets Android, `iosArm64`, and `iosSimulatorArm64`.
- `:sharedUI` (`sharedUI/build.gradle.kts`) currently only configures the `android` target, while `iosApp/iosApp/ContentView.swift` imports `SharedLogic` directly with a SwiftUI placeholder.
- **Required change for Compose Multiplatform on both Android & iOS:**
  1. Add `iosArm64()` and `iosSimulatorArm64()` targets to `:sharedUI` (producing static framework `SharedUI` and exporting `:sharedLogic` if needed).
  2. Add `sharedUI/src/iosMain/kotlin/.../MainViewController.kt` exposing `ComposeUIViewController`.
  3. Update `iosApp/iosApp.xcodeproj/project.pbxproj` (`Compile Kotlin Framework` script phase) from `:sharedLogic:embedAndSignAppleFrameworkForXcode` to `:sharedUI:embedAndSignAppleFrameworkForXcode`, and update `iosApp/iosApp/ContentView.swift` to host `MainViewController()` via `UIViewControllerRepresentable`.

### 1.2 Layering & Clean Architecture
```text
┌────────────────────────────────────────────────────────────────────────┐
│                            Platform Entrypoints                         │
│  :androidApp (MainActivity, FileProvider, Permissions)                 │
│  :iosApp (iOSApp.swift, ContentView.swift, Info.plist)                 │
└───────────────────────────────────┬────────────────────────────────────┘
                                    │
┌───────────────────────────────────▼────────────────────────────────────┐
│                         :sharedUI (Compose MP)                         │
│  • commonMain: Navigation, Theme (Light/Dark), Screens, Components,    │
│                ViewModels (StateFlow + combine + debounce)             │
│  • androidMain / iosMain: MediaPicker (Camera/Gallery/Doc),            │
│                Permissions, Local Image Decoder, PDF Share Launcher    │
└───────────────────────────────────┬────────────────────────────────────┘
                                    │ api(project(":sharedLogic"))
┌───────────────────────────────────▼────────────────────────────────────┐
│                        :sharedLogic (Domain & Data)                    │
│  • commonMain:                                                         │
│      - domain/model: Employee, Gender, Department, Skill,              │
│                      EmploymentType, SortOption, FilterState, etc.     │
│      - domain/validation: PhoneNormalizer, FormValidator, FieldError   │
│      - domain/dsa: DuplicateIndex, MinHeap/topNBySalary,               │
│                    UndoDeleteStack, EmployeeSearchTrie,                │
│                    RecentlyViewedQueue                                 │
│      - data/db: Room KMP (EmployeeDatabase, EmployeeEntity, DAO,       │
│                 TypeConverters)                                        │
│      - data/prefs: DataStore Preferences (ThemeMode)                   │
│      - data/repository: EmployeeRepository                             │
│      - di: Koin common modules                                         │
│  • androidMain / iosMain: Room DB builder, DataStore path,             │
│                App-private file storage copy, Native PDF generator     │
└────────────────────────────────────────────────────────────────────────┘
```

### 1.3 Key Dependencies (`gradle/libs.versions.toml`)
Existing toolchain in repo: Kotlin `2.5.0`, AGP `9.3.1`, Compose Multiplatform `1.13.0`, Gradle `9.9.3`.
Planned KMP-compatible libraries (to be verified during Gradle sync in Milestone 1):
- **Coroutines:** `org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0`
- **Date/Time:** `org.jetbrains.kotlinx:kotlinx-datetime:0.8.0` (plus Kotlin stdlib `kotlin.time`)
- **Serialization (Navigation routes / helpers):** `org.jetbrains.kotlinx:kotlinx-serialization-json`
- **Room KMP + KSP:** `androidx.room:room-runtime:2.8.5`, `androidx.room:room-compiler:2.8.5`, `androidx.sqlite:sqlite-bundled:2.7.1`, KSP plugin `com.google.devtools.ksp:2.3.15`
- **DataStore (Dark Mode persistence):** `androidx.datastore:datastore-preferences-core:1.3.0`
- **Dependency Injection (Koin):** `io.insert-koin:koin-core:4.2.2`, `io.insert-koin:koin-compose:4.2.2`, `io.insert-koin:koin-compose-viewmodel:4.2.2`, `io.insert-koin:koin-android:4.2.2`
- **Navigation & Icons:** `org.jetbrains.androidx.navigation:navigation-compose:2.10.0`, `org.jetbrains.compose.material:material-icons-extended:1.7.3`

---

## 2. Domain Model & Validation Design (`:sharedLogic/commonMain`)

### 2.1 Strongly-Typed Enums (No Hardcoded Strings in Composables)
- `enum class Gender(val displayName: String)`: `MALE("Male")`, `FEMALE("Female")`, `PREFER_NOT_TO_SAY("Prefer not to say")`
- `enum class Department(val displayName: String, val shortCode: String)`: `ENGINEERING`, `HR`, `SALES`, `FINANCE`, `DESIGN`, `OPS`
- `enum class Skill(val displayName: String)`: `KOTLIN`, `COMPOSE`, `SWIFT`, `ANDROID`, `IOS`, `SQL`, `ARCHITECTURE`, `UI_UX`, `TESTING`, `CI_CD`
- `enum class EmploymentType(val displayName: String)`: `FULL_TIME("Full-Time")`, `PART_TIME("Part-Time")`, `CONTRACT("Contract")`
- `enum class SortOption(val displayName: String)`: `NAME_ASC`, `NAME_DESC`, `JOINING_DATE_NEWEST`, `JOINING_DATE_OLDEST`, `SALARY_HIGH_LOW`, `SALARY_LOW_HIGH`
- `enum class ThemeMode`: `SYSTEM`, `LIGHT`, `DARK`

### 2.2 `Employee` Domain Model
```kotlin
data class Employee(
    val id: Long = 0L,
    val fullName: String,
    val email: String,                // stored lowercased
    val phoneNumber: String,          // display/raw digits
    val normalizedPhone: String,      // cleaned digits for duplicate lookup
    val address: String,
    val gender: Gender,
    val department: Department,
    val skills: List<Skill>,
    val employmentType: EmploymentType,
    val isActive: Boolean = true,
    val joiningDateMillis: Long,      // epoch millis (start of day UTC)
    val salary: Double,
    val profileImagePath: String? = null,
    val resumePath: String? = null,
    val resumeName: String? = null,
    val resumeSizeBytes: Long? = null,
    val resumeMimeType: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)
```

### 2.3 Real-Time & Blur-Triggered Validation Rules (`EmployeeFormValidator`)
All fields track `touched: Boolean` (set `true` on `onFocusChanged` blur or selection change) and validate both on blur and on value change once touched; **Submit** remains disabled until `isFormValid == true`.

| Field | UI Component | Validation Rules | Normalization / Notes |
|---|---|---|---|
| **Full Name** | Single-line `OutlinedTextField` | Required; `trimmed.length >= 3`; no duplicate employee name (excluding self when editing) | Trim whitespace before validation & save |
| **Email** | `OutlinedTextField` (`KeyboardType.Email`) | Required; RFC-like regex match; no duplicate email (excluding self) | Lowercase + trim before validation & save |
| **Phone Number** | `OutlinedTextField` (`KeyboardType.Phone`) | Digits only after normalization; exactly 10 digits; no duplicate normalized phone (excluding self) | `raw.replace(Regex("[\\s()\\-+]"), "").removePrefix("91").removePrefix("0")` |
| **Address** | Multi-line `OutlinedTextField` (`minLines = 4`, `maxLines = 4`) | Required; `trimmed.length >= 6` | Trim before saving |
| **Gender** | `RadioButton` group | Required selection | Driven by `Gender.entries` |
| **Department** | `ExposedDropdownMenuBox` | Required selection | Driven by `Department.entries` |
| **Skills** | Multi-select `Checkbox` list + horizontal scrollable `FilterChip`/`InputChip` group | At least 1 skill selected | Driven by `Skill.entries` |
| **Employment Type** | `ExposedDropdownMenuBox` | Required selection | Driven by `EmploymentType.entries` |
| **Is Active** | `Switch` | Optional (always valid) | Default `true` (ON) |
| **Joining Date** | Read-only field + `DatePickerDialog` | Required; must not be a future date (`<= today`) | Formatted `DD MMM YYYY` (e.g., `12 Dec 2026`) |
| **Salary** | `OutlinedTextField` (`KeyboardType.Decimal`) | Required; valid number `> 0.0` | Currency symbol prefix (`₹`) |

---

## 3. Data Structures & Algorithms (`:sharedLogic/commonMain`)

All four mandatory algorithmic components live in `com.thrm.employeemanagementapp.domain.dsa` in `commonMain`, each documented with KDoc specifying **time complexity**, **space complexity**, and design rationale:

1. **Duplicate Detection (`DuplicateIndex`) — `HashSet` / `HashMap`**
   - Maintains in-memory `emailIndex: HashMap<String, Long>` (normalized email -> employee ID), `phoneIndex: HashMap<String, Long>` (normalized phone -> employee ID), and `nameIndex: HashMap<String, Long>` (trimmed lowercase full name -> employee ID).
   - Storing the owner `id` in a `HashMap` lets **Edit** mode exclude the currently edited record cleanly while preserving **`O(1)` average lookup** (`containsKey` / `id != editingEmployeeId`) before calling the DAO.
   - Rebuilt from DB on startup and updated in `O(1)` on every insert, update, or delete (and undo restore).
   - On duplicate detection during submit, displays an **inline field error** on Email, Phone, or Full Name (not a toast).
   - **Complexity:** Lookup `O(1)` average; Update `O(1)` average; Space `O(n)` where `n` = number of employees.

2. **Top-N Highest Salaries (`MinHeap<T>` + `topNBySalary`) — Fixed-Size Min-Heap**
   - Because `java.util.PriorityQueue` is JVM-only and unavailable in `commonMain`, implement a generic binary **`MinHeap<T>`** in `commonMain`.
   - `topNBySalary(employees: List<Employee>, n: Int = 5): List<Employee>` maintains a min-heap of size at most `n`:
     - Insert first `n` employees (`O(log n)` each).
     - For remaining employees, compare against `minHeap.peek()`; if `emp.salary > minHeap.peek().salary`, `poll()` and `add(emp)` (`O(log n)`).
     - Finally sort the `n` elements descending (`O(n log n)`).
   - **Complexity:** Time `O(m log n)` where `m` = total employees and `n` = top count; Space `O(n)`. Beats full sort `O(m log m)` when `n << m`.
   - Exposed in a **Top Earners** tab with rank badges (`1st`, `2nd`, ...) and a reactive **`N` stepper (`1–10`, default `5`)**.

3. **Undo Delete (`UndoDeleteStack`) — Bounded Stack (`ArrayDeque<Employee>`)**
   - Uses Kotlin's `ArrayDeque<Employee>` as a LIFO stack with max capacity `10` (drops oldest at bottom if capacity exceeded).
   - On delete (after confirmation dialog), removes from DB + `DuplicateIndex`, pushes onto stack, and shows an **Undo** `Snackbar` for 5 seconds.
   - Tapping **Undo** pops the stack and re-inserts the employee into DB + `DuplicateIndex`.
   - **Complexity:** Push `O(1)`, Pop `O(1)`, Space `O(k)` where `k <= 10` (`O(1)` bounded).

4. **Prefix Autocomplete (`EmployeeSearchTrie`) + Recently Viewed (`RecentlyViewedQueue`) — Trie & Queue**
   - **`EmployeeSearchTrie`:** Prefix tree indexing lowercase tokens from Full Name, Email, and Department for instant search suggestions as the user types.
     - Insert: `O(L)` per token (`L` = token length).
     - Prefix query: `O(P + K)` (`P` = prefix length, `K` = matched characters/employee IDs up to suggestion limit).
     - Space: `O(T)` where `T` = total characters across indexed tokens.
   - **`RecentlyViewedQueue`:** Bounded `ArrayDeque<Long>` (max `5` IDs) recording employee IDs opened in the Detail Screen, promoting existing entries to the front and evicting the oldest when full.
     - Enqueue/promote: `O(k)` where `k <= 5` (`O(1)` bounded); Space `O(k)`.
     - Displayed as a "Recently Viewed" horizontal chip/card strip on the Employee List / Details flow (also satisfies iOS demo requirement).

---

## 4. Local Database & Persistence (`Room KMP` + `DataStore`)

### 4.1 Room KMP Schema (`EmployeeEntity`)
- Table: `employees`
- Columns:
  - `id: Long` (`@PrimaryKey(autoGenerate = true)`)
  - `fullName: String`
  - `email: String`
  - `phoneNumber: String`
  - `normalizedPhone: String` (indexed for fast lookup)
  - `address: String`
  - `gender: String` (enum name)
  - `department: String` (enum name)
  - `skills: String` (comma-separated via `@TypeConverter` `List<String> ↔ String`)
  - `employmentType: String` (enum name)
  - `isActive: Boolean`
  - `joiningDateMillis: Long`
  - `salary: Double`
  - `profileImagePath: String?`
  - `resumePath: String?`
  - `resumeName: String?`
  - `resumeSizeBytes: Long?`
  - `resumeMimeType: String?`
  - `createdAt: Long`
  - `updatedAt: Long`
- **Room `TypeConverter`:**
  - `fromSkillsList(skills: List<String>): String` (`joinToString(",")`)
  - `toSkillsList(raw: String): List<String>` (`split(",").filter { it.isNotBlank() }`)

### 4.2 DAO Queries & Pagination (`EmployeeDao`)
- `observeAllEmployees(): Flow<List<EmployeeEntity>>` — drives `DuplicateIndex`, `EmployeeSearchTrie`, `topNBySalary`, and `DepartmentSummary`.
- `getEmployeesPage(limit: Int, offset: Int): List<EmployeeEntity>` & `observePagedEmployees(...)` — supports **page size 20** cursor/offset pagination on the Employee List with a bottom loading indicator (and works identically on both Android & iOS in `commonMain`).
- `getEmployeeById(id: Long): Flow<EmployeeEntity?>`
- `insertEmployee(entity: EmployeeEntity): Long` (`suspend`)
- `updateEmployee(entity: EmployeeEntity)` (`suspend`)
- `deleteEmployeeById(id: Long)` (`suspend`)
- `deleteAll()` / `countEmployees()`

### 4.3 Dark Mode Persistence (`DataStore`)
- `ThemePreferencesRepository` backed by `DataStore<Preferences>` (`androidx.datastore:datastore-preferences-core`).
- `expect/actual` factory provides the platform-appropriate `.preferences_pb` path (`context.filesDir` on Android, `NSFileManager` Documents/Library dir on iOS).
- Stores `THEME_MODE` (`SYSTEM` / `LIGHT` / `DARK`), defaulting to `SYSTEM`.

---

## 5. Platform Integrations (`expect/actual`)

### 5.1 Profile Image & Document Handling
To ensure picked files survive app restarts and URI permission expiry:
- Every picked/captured file is copied into app-private storage (`filesDir/avatars/` and `filesDir/resumes/` on Android; `NSDocumentDirectory/avatars/` and `NSDocumentDirectory/resumes/` on iOS) and only the **local file path** is stored in Room.
- **2A — Profile Image:**
  - Bottom sheet with **Take Photo (Camera)** and **Choose from Gallery**.
  - **Android:**
    - Camera: runtime permission check for `android.permission.CAMERA` (`ActivityResultContracts.RequestPermission`), then `ActivityResultContracts.TakePicture` writing to a temp `FileProvider` URI, copied to `avatars/`.
    - Gallery: `ActivityResultContracts.PickVisualMedia(ImageOnly)` (Android Photo Picker — no storage permission needed on API 33+, with graceful fallback / `READ_MEDIA_IMAGES` handling on older APIs if needed).
  - **iOS:**
    - `UIImagePickerController` (`.camera` and `.photoLibrary`) / `PHPickerViewController` presented from root `UIViewController`, checking `AVCaptureDevice` camera availability/authorization on simulator vs physical device (showing friendly message if camera is unavailable on Simulator).
    - `Info.plist` keys: `NSCameraUsageDescription`, `NSPhotoLibraryUsageDescription`.
  - **Rendering:** `expect/actual` `loadImageBitmap(path: String): ImageBitmap?` on `Dispatchers.IO` renders the `80.dp` circular avatar in the form header (with camera icon overlay) and list/detail avatars (with initials fallback when `null`).

- **2B — Document Upload (Resume):**
  - Filter MIME types: PDF (`application/pdf`), DOC (`application/msword`), DOCX (`application/vnd.openxmlformats-officedocument.wordprocessingml.document`).
  - **Size Validation:** Reject any file `> 5 * 1024 * 1024` bytes (5 MB) immediately with a **Snackbar error** before saving/attaching.
  - Display card: file-type icon, file name, formatted size (KB/MB), and remove (`×`) button.
  - **Android:** `ActivityResultContracts.OpenDocument(arrayOf("application/pdf", "application/msword", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"))`, querying `OpenableColumns.DISPLAY_NAME` & `SIZE`.
  - **iOS:** `UIDocumentPickerViewController` with `[UTType.pdf, ...doc/docx]` (`asCopy: true`), reading file size via `NSFileManager` and copying to `resumes/`.

### 5.2 PDF Export (`PdfExporter` `expect/actual`)
- Generates a clean PDF report for either an individual **Employee Profile** (from Detail Screen) or **Department Summary** (from Departments tab):
  - **Android:** `android.graphics.pdf.PdfDocument` written to `cacheDir/exports/` and shared via `FileProvider` + `Intent.ACTION_SEND` / chooser.
  - **iOS:** `UIGraphicsPDFRenderer` written to `NSTemporaryDirectory` and presented via `UIActivityViewController`.

---

## 6. UI Screens, State Management & Animations (`:sharedUI/commonMain`)

### 6.1 Navigation & Top-Level Structure
Bottom `NavigationBar` with 3 primary tabs + push routes inside `SharedTransitionLayout`:
1. **Employees (`EmployeeListScreen`)**
   - Always-visible top `SearchBar` (debounced `300 ms` via `Flow.debounce`) searching simultaneously across **Full Name**, **Email**, and **Department**.
   - **Trie Autocomplete** suggestion dropdown while typing + **highlighted matched substrings** (`AnnotatedString` with `SpanStyle`) in result cards.
   - **Filter icon button** with active filter count `Badge` opening a `ModalBottomSheet`:
     - Department multi-select `FilterChip`s
     - Active / Inactive status filter (`All` / `Active` / `Inactive`)
     - Employment Type filter (`All` / `Full-Time` / `Part-Time` / `Contract`)
     - Multiple filters combine with **AND** logic; **Clear All Filters** button.
   - **Sort dropdown/menu** (Name A→Z / Z→A, Joining Date Newest / Oldest, Salary High→Low / Low→High) held in ViewModel state for the session.
   - Reactive `combine(searchQuery, filterState, sortOption, employeesFlow, pageLimit)` in `EmployeeListViewModel`.
   - **Recently Viewed** horizontal strip (when non-empty).
   - **Employee Card:** Circular avatar (or initials fallback), Full Name, Department badge, Employment Type chip, formatted Salary, Joining Date (`DD MMM YYYY`), Active/Inactive indicator.
   - **Long-press context menu:** `View Details`, `Edit`, `Delete` (opens confirmation `AlertDialog`, then pushes to `UndoDeleteStack` and shows 5s `Snackbar`).
   - **Pagination:** Loads batches of 20 with a bottom loading indicator as the user scrolls near the end of the `LazyColumn`.
   - **Animations:** `AnimatedVisibility` for list card enter/exit and shared element transitions (`sharedElement` / `sharedBounds`) on avatar & name to `EmployeeDetailScreen`.
   - **Empty State UI** when database is empty or search/filter yields no matches.
   - **FAB (`+`)** to open `EmployeeFormScreen` in Create mode.

2. **Top Earners (`TopEarnersScreen`)**
   - Uses `topNBySalary(employees, n)` Min-Heap algorithm.
   - Interactive **`N` stepper (`1..10`, default `5`)** recomputing reactively.
   - Ranked cards (`1st`, `2nd`, `3rd`...) showing avatar, name, department, salary, and tap-to-view-details.

3. **Departments (`DepartmentSummaryScreen`)**
   - Aggregates employees by `Department` (`HashMap<Department, DepartmentSummary>`): headcount, active vs inactive count, total payroll, and average salary.
   - **Export PDF** button generating and sharing a formatted Department Summary PDF report.

4. **Employee Form (`EmployeeFormScreen`)** — Push route for Create (`employeeId = null`) & Edit (`employeeId != null`).
5. **Employee Detail (`EmployeeDetailScreen`)** — Push route showing full profile, avatar, contact info, skills chips, joining date, salary, resume attachment card, **Export PDF** button, Edit, and Delete actions; records view in `RecentlyViewedQueue`.

### 6.2 Theme & Dark Mode
- Custom Material 3 `LightColorScheme` and `DarkColorScheme` (`AppTheme`) with clean corporate indigo/teal palette and high-contrast status chips (Active green / Inactive muted).
- TopBar theme selector cycling or choosing `System` / `Light` / `Dark`, persisted in `DataStore`.

---

## 7. Testing Strategy (`commonTest`)

Target: **18+ meaningful unit tests** (exceeding the minimum 15 requirement) in `sharedLogic/src/commonTest`:
1. `PhoneNormalizerTest` (4 tests): `+91`, leading `0`, spaces/dashes/parentheses, non-digit stripping & 10-digit validation.
2. `EmployeeFormValidatorTest` (6 tests): Name min length & trimming, Email validation & lowercase, Address min 6 chars, Future joining date rejection, Negative/zero/non-numeric salary rejection, Skills non-empty & overall form validity gate.
3. `DuplicateIndexTest` (4 tests): O(1) duplicate email detection (case-insensitive), duplicate normalized phone detection, self-exclusion during Edit mode, index update after insert/update/delete.
4. `TopNBySalaryTest` (4 tests): `MinHeap` ordering invariant, `topNBySalary` with `m > n` (e.g., 20 employees, `n = 5`), `m < n`, configurable `n` stepper values (`1`, `10`), and empty list.
5. `UndoDeleteStackTest` (3 tests): LIFO pop order, max depth cap (`10` drops oldest), empty stack pop returns `null`.
6. `EmployeeSearchTrieTest` (3 tests): Prefix matching across name/email/department, case-insensitive lookup, clear/rebuild after updates.
7. `RecentlyViewedQueueTest` (2 tests): Deduplication moves viewed ID to front; capacity cap evicts oldest.

---

## 8. Incremental Implementation & Git Commit Roadmap

To satisfy Deliverable #1 (*incremental commits, no single-commit dump*), implementation will proceed in clean, testable milestones:

1. **Milestone 1 — Project Setup, KMP iOS UI Wiring & Dependencies**
   - Configure `libs.versions.toml`, KSP, Room KMP, Koin, DataStore, Navigation, and `sharedUI` iOS targets + `MainViewController` + `iosApp` Xcode wiring.
   - Verify Android & iOS compilation.
   - *Commit:* `chore: configure KMP dependencies, Koin, Room KMP, and Compose Multiplatform iOS target`

2. **Milestone 2 — Domain Models, Validation & DSA Layer + Unit Tests**
   - Implement enums, `Employee`, `PhoneNormalizer`, `EmployeeFormValidator`, and all DSA classes (`DuplicateIndex`, `MinHeap`/`topNBySalary`, `UndoDeleteStack`, `EmployeeSearchTrie`, `RecentlyViewedQueue`) with full KDoc complexity comments.
   - Write comprehensive `commonTest` suite (20+ tests) and verify all tests pass on Android host & iOS simulator test targets.
   - *Commit:* `feat(domain): add employee models, form validation, DSA modules, and unit tests`

3. **Milestone 3 — Room KMP Database, DataStore & Repository**
   - Implement `EmployeeEntity`, `Converters`, `EmployeeDao` (CRUD + paginated queries), `EmployeeDatabase`, `expect/actual` DB builder, `ThemePreferencesRepository`, and `EmployeeRepositoryImpl` wired via Koin.
   - *Commit:* `feat(data): implement Room KMP persistence, DataStore theme prefs, and repository`

4. **Milestone 4 — Theme, Navigation & Employee Form Screen**
   - Implement Material 3 Light/Dark `AppTheme`, `EmployeeFormViewModel`, `EmployeeFormScreen` with blur-triggered real-time validation, all 11 fields, DatePicker, Skills checkboxes + scrollable chip group, and inline duplicate errors.
   - *Commit:* `feat(ui): implement AppTheme and reusable EmployeeFormScreen with validation`

5. **Milestone 5 — Platform Integrations (Camera, Gallery, Document Upload & PDF Export)**
   - Implement `expect/actual` Android & iOS media pickers, runtime permissions, app-private file copying, 5 MB resume size check + snackbar, local `ImageBitmap` decoding, and `PdfExporter`.
   - *Commit:* `feat(platform): add Android/iOS camera, gallery, resume picker, and PDF export`

6. **Milestone 6 — Employee List (Search, Filter, Sort, Pagination, Undo, Animations) & Detail Screen**
   - Implement `EmployeeListViewModel` (`Flow.combine` + `debounce` + pagination of 20), `EmployeeListScreen` (Trie autocomplete, match highlighting, Filter bottom sheet with badge, Sort menu, Recently Viewed strip, long-press context menu, 5s Undo Snackbar, `AnimatedVisibility`, shared element transitions), and `EmployeeDetailScreen`.
   - *Commit:* `feat(ui): implement searchable/filterable EmployeeListScreen, DetailScreen, and animations`

7. **Milestone 7 — Top Earners, Department Summary & Final Verification**
   - Implement `TopEarnersScreen` (Min-Heap + `N` stepper `1–10`) and `DepartmentSummaryScreen` (headcount/payroll summary + PDF export).
   - Seed optional sample/demo check, run full `commonTest` + Android debug APK build + iOS framework/simulator build, and write comprehensive `README.md` (with architecture, DSA complexity table, iOS feature notes, APK & demo recording links).
   - *Commit:* `feat(ui): add TopEarners, DepartmentSummary, and finalize README documentation`
