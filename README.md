# Employee Profile Management App

A **Kotlin Multiplatform (KMP)** & **Compose Multiplatform** mobile application for Android and iOS enabling end-to-end management of employee profiles with Room KMP persistence, native camera/gallery/document integrations, PDF export, and documented algorithms & data structures.

---

## Architecture & Modules

| Module | Purpose |
|---|---|
| `:sharedLogic` | Shared domain models, enums, form validation, phone normalizer, all DSA implementations, Room KMP database + TypeConverters, DataStore preferences, repository, and Koin common/platform modules. |
| `:sharedUI` | Shared Compose Multiplatform Material 3 UI (`Light` & `Dark` themes), ViewModels (`StateFlow`, `combine`, `debounce`), navigation (`SharedTransitionLayout`), and `expect/actual` platform pickers, image loader, and PDF exporter. |
| `:androidApp` | Android entry point (`EmployeeApplication`, `MainActivity` edge-to-edge, `FileProvider`, runtime permissions for Camera & Photo Library). |
| `:iosApp` | iOS host app (`ContentView.swift` wrapping `MainViewController()`, `Info.plist` camera & photo usage keys, Xcode framework build phase). |

---

## Implemented Features

### 1. Reusable Employee Form (Create & Edit)
- Real-time & **blur-triggered (`onFocusChanged`) validation** with inline error messages beneath each field.
- Submit button disabled until all required fields are valid.
- Enum-driven options (no hardcoded UI option lists): `Gender`, `Department`, `Skill`, `EmploymentType`.
- **Fields:** Full Name (trimmed, min 3 chars, no duplicates), Email (lowercased before storing), Phone Number (normalized 10 digits), Address (4 visible lines, min 6 chars), Gender (RadioButton group), Department (ExposedDropdown), Skills (multi-select Checkboxes + scrollable ChipGroup), Employment Type (ExposedDropdown), Is Active (Switch, default ON), Joining Date (`DatePickerDialog` formatted `DD MMM YYYY`, non-future), Salary (numeric with dynamic currency prefix).
- **Dynamic Currency:** Configured centrally in `AppCurrency` (defaulting to `$` / `USD` via `AppCurrency.DEFAULT` / `SettingsViewModel.setCurrency`) to update monetary formatting across all screens and PDF reports from one place.

### 2. Profile Image, Resume Upload & PDF Export
- **Profile Image:** Bottom sheet offering **Take Photo (Camera)** and **Choose from Gallery** with runtime permissions on Android and `Info.plist` authorization checks on iOS. Displays an `80.dp` circular avatar with camera overlay; saved to app-private files (local file path stored in Room, no Base64).
- **Document Upload:** Supports PDF, DOC, and DOCX files; rejects files **> 5 MB** with a Snackbar error; displays file-type icon, file name, formatted size, and remove (`×`) action; stores path and metadata in Room.
- **PDF Export:** Generates and shares native PDF reports (`android.graphics.pdf.PdfDocument` + `FileProvider` on Android; `UIGraphicsPDFRenderer` + `UIActivityViewController` on iOS) for individual Employee Profiles and the Organization Department Summary.

### 3. Local Database & Preferences
- **Room KMP** (`EmployeeDatabase`, `EmployeeEntity`, `EmployeeDao`) with `@TypeConverter` (`List<String> ↔ String`) for skills, `normalizedPhone` indexed column, `createdAt` / `updatedAt` timestamps, and paginated DAO queries.
- **DataStore Preferences** persisting Dark Mode (`System` / `Light` / `Dark`) and active `AppCurrency`.

### 4. Search, Filter, Sort, Pagination & Animations
- Debounced search across **Full Name**, **Email**, and **Department** simultaneously with **Trie prefix autocomplete** suggestions and highlighted match spans.
- **Filter bottom sheet** (multi-select Department chips, Active/Inactive, Employment Type) combined with **AND** logic, active count badge, and **Clear All Filters**.
- Session-persisted **Sort** (`Name A→Z / Z→A`, `Joining Date Newest / Oldest`, `Salary High→Low / Low→High`) composed reactively via Kotlin `combine()`.
- **Pagination:** Loads batches of 20 items with bottom loading trigger/indicator.
- **Animations:** `AnimatedVisibility` and `SharedTransitionLayout` shared-element transitions between Employee List Cards and Employee Detail Screen.
- **Long-press context menu:** View Details, Edit, Delete (with confirmation dialog + 5-second Undo Delete Snackbar).

---

## Algorithms & Data Structures (`:sharedLogic/commonMain`)

| Component | Data Structure | Time Complexity | Space Complexity | Location |
|---|---|---|---|---|
| **Duplicate Detection** (`DuplicateIndex`) | `HashMap<String, Long>` (email, normalizedPhone, name) | `O(1)` avg lookup/update, `O(n)` build | `O(n)` | `sharedLogic/.../domain/dsa/DuplicateIndex.kt` |
| **Top-N Highest Salaries** (`MinHeap`, `topNBySalary`) | Binary Min-Heap of fixed size `N` (`1..10`, default `5`) | `O(m log N)` | `O(N)` | `sharedLogic/.../domain/dsa/TopEarnersHeap.kt` |
| **Undo Delete** (`UndoDeleteStack`) | Bounded `ArrayDeque<Employee>` (max depth `10`) | `O(1)` push / pop | `O(1)` bounded (`<= 10`) | `sharedLogic/.../domain/dsa/UndoDeleteStack.kt` |
| **Autocomplete Search** (`EmployeeSearchTrie`) | Prefix Trie (`HashMap<Char, TrieNode>`) | `O(L)` insert, `O(P + K)` query | `O(T)` total chars | `sharedLogic/.../domain/dsa/EmployeeSearchTrie.kt` |
| **Recently Viewed** (`RecentlyViewedQueue`) | Bounded `ArrayDeque<Long>` (max `5`) | `O(1)` bounded | `O(1)` bounded (`<= 5`) | `sharedLogic/.../domain/dsa/EmployeeSearchTrie.kt` |

---

## iOS Notes
- All Compose Multiplatform UI, Room KMP persistence, DataStore preferences, Gallery picker, Document picker (PDF/DOC/DOCX), Search/Filter/Sort, Recently Viewed, Top Earners, Department Summary, and PDF Export share the same code and run on iOS.
- On the **iOS Simulator**, hardware camera capture is unavailable (`UIImagePickerController.isSourceTypeAvailable(.camera)` returns `false`) and displays a graceful message; camera capture works on a physical iOS device.

---

## Build & Test Commands

```bash
# Run shared domain, validation, and DSA unit tests (Android host)
./gradlew :sharedLogic:testAndroidHostTest :sharedUI:testAndroidHostTest

# Run shared unit tests on iOS Simulator (macOS with Xcode)
DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer ./gradlew :sharedLogic:iosSimulatorArm64Test

# Assemble Android Debug APK
./gradlew :androidApp:assembleDebug
# Output: androidApp/build/outputs/apk/debug/androidApp-debug.apk

# Link Compose Multiplatform iOS Simulator framework
DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer ./gradlew :sharedUI:linkDebugFrameworkIosSimulatorArm64
```

---

## Deliverables

- **GitHub Repository:** https://github.com/mohammadTahreem/employeemanagementapp
- **Android Debug APK (v1.0.0):** https://github.com/mohammadTahreem/employeemanagementapp/releases/tag/v1.0.0
- **Android Screen Recording:** https://drive.google.com/file/d/1RfRaUtJJc5Ot6dkA4rqyQ9Kjo2qmNTiE/view?usp=sharing
- **iOS Screen Recording:** https://drive.google.com/file/d/1TceOj2WAp8RULiCsTy94v4OuJovPfAFD/view?usp=sharing
