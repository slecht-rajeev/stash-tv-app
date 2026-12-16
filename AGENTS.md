# AGENTS.md — Stash Android TV Application

## 1. Purpose & Core Directives

This document defines the global engineering instructions, codebase structure, system architecture, and operating rules for AI coding agents working on the **Stash Android TV Application (`StashTvApp`)**.

All AI agents MUST follow these instructions when analyzing, implementing, refactoring, debugging, or testing code within this repository.

### Primary Objectives

1. **TV-First Experience**: Maintain a smooth, responsive, 100% remote-controllable UI for Android TV and Amazon Fire TV devices.
2. **Preserve Working Functionality**: Never break or delete existing functionality, screen routes, or working features.
3. **Architectural Consistency**: Adhere strictly to the established Clean Architecture + MVVM + Unidirectional Data Flow pattern.
4. **Focus & Remote Navigation**: Ensure D-Pad navigation, initial focus, focus indicators, and focus restoration behave predictably across all screens.
5. **GraphQL Schema Fidelity**: Maintain accurate integration with the Stash GraphQL server, supporting pagination, saved filter dynamic transformation, and tag updates.
6. **Idiomatic Kotlin & Jetpack Compose**: Write clean, testable, coroutine-based Kotlin code utilizing TV Material 3 components.

**Core Principle: Make the smallest correct change that fully solves the requested task while respecting existing architecture.**

---

## 2. Project Specification & Tech Stack

### Project Configuration

| Property | Value |
|---|---|
| Application Name | Stash TV App (`stashtvapp`) |
| Package Name | `com.kb2.stashtvapp` |
| Target Devices | Android TV / Amazon Fire TV (16:9 Widescreen Displays) |
| Minimum SDK | `28` (Android 9.0) |
| Target / Compile SDK | `35` (Android 15) |
| Java / JVM Toolchain | Java 17 |
| Gradle Version | `8.10.2` |
| Build Tooling | Android Gradle Plugin + Kotlin KSP + Apollo Kotlin 3 Plugin |

### Core Tech Stack

- **UI Framework**: Jetpack Compose for TV (`androidx.tv.material3`, `androidx.tv.material`)
- **Navigation**: Jetpack Navigation Compose (`androidx.navigation.compose`)
- **Dependency Injection**: Hilt (`dagger.hilt.android`, `@HiltAndroidApp`, `@AndroidEntryPoint`)
- **Asynchronous & Flow**: Kotlin Coroutines & `StateFlow` / `SharedFlow`
- **GraphQL Engine**: Apollo Kotlin 3 (`com.apollographql.apollo3`) with raw HTTP POST fallback (`HttpURLConnection`)
- **Media Playback**: AndroidX Media3 ExoPlayer (`androidx.media3.exoplayer`, `androidx.media3.ui`)
- **Image Loading**: Coil Compose (`coil.compose.AsyncImage`)
- **Serialization**: Kotlinx Serialization (`kotlinx.serialization.json`)
- **System Theme / Splash**: AndroidX Core SplashScreen (`androidx.core.splashscreen`)

### Backend Server Configuration

- **Default Endpoint**: `http://192.168.1.19:9999/graphql`
- **Base Media URL**: `http://192.168.1.19:9999`
- **Relative Path Resolution**: All relative media paths returned by Stash (streams, previews, screenshots) are converted to absolute URLs using `.toFullUrl()`:
  ```kotlin
  private fun String?.toFullUrl(): String {
      if (this == null) return ""
      if (startsWith("http")) return this
      return "$baseUrl$this"
  }
  ```

*Agents MUST NOT hardcode new backend addresses or alter existing server URL handling without explicit authorization.*

---

## 3. System Architecture

The application implements a layered architecture following Clean Architecture and MVVM principles with Unidirectional Data Flow (UDF).

```text
+-------------------------------------------------------------------------+
|                              PRESENTATION LAYER                         |
|                                                                         |
|   MainActivity (Single Activity Host) -> App (NavHost & Screen Router)  |
|                                     |                                   |
|   +---------------------------------+-------------------------------+   |
|   | DashboardScreen / HomeScreen / SceneDetailsScreen / VideoPlayer |   |
|   | (Jetpack Compose TV Material 3 & Remote Focus Management)       |   |
|   +---------------------------------+-------------------------------+   |
+-------------------------------------|-----------------------------------+
                                      | State Collection & Actions
                                      v
+-------------------------------------------------------------------------+
|                              VIEWMODEL LAYER                            |
|                                                                         |
|   @HiltViewModel Classes (e.g. HomeScreenViewModel, SearchScreenVM)     |
|   - Exposes immutable StateFlow<UiState> to the UI                      |
|   - Combines multiple domain flows via viewModelScope                   |
|   - Handles UI intents and triggers repository calls                    |
+-------------------------------------|-----------------------------------+
                                      | Domain Requests / Flows
                                      v
+-------------------------------------------------------------------------+
|                               REPOSITORY LAYER                          |
|                                                                         |
|   SceneRepository (Interface) <--- SceneRepositoryImpl (Singleton)     |
|   - Manages domain entities (Scene, Performer, Studio, HomeSection)     |
|   - Handles data mapping, frontPageContent dynamic section layout       |
|   - Coordinates API requests, local prefs, and cached data readers      |
+-------------------------------------|-----------------------------------+
                                      | GraphQL Operations / Local Storage
                                      v
+-------------------------------------------------------------------------+
|                            DATA SOURCE & API LAYER                      |
|                                                                         |
|   +-------------------------------+   +-----------------------------+   |
|   |   StashGraphQLDataSource      |   |      PreferenceManager      |   |
|   | - Apollo Client 3 (Queries)   |   | - SharedPreferences         |   |
|   | - HttpURLConnection Fallback  |   |   ("stash_prefs")           |   |
|   |   (Raw GraphQL Mutations)     |   |                             |   |
|   +-------------------------------+   +-----------------------------+   |
+-------------------------------------|-----------------------------------+
                                      v
                         Stash GraphQL Server (Port 9999)
```

### Architectural Component Responsibilities

#### 1. Presentation Layer (`com.kb2.stashtvapp.presentation`)
- **`MainActivity`**: Single Activity annotated with `@AndroidEntryPoint`. Sets up `installSplashScreen()`, `StashAppTheme`, surface background, and mounts the `App()` root composable.
- **`App` Composable**: Host for Jetpack Compose `NavHost`. Defines routes and manages screen transitions and backstack focus behavior via `isComingBackFromDifferentScreen`.
- **Screens**: Screen composables (e.g. `HomeScreen`, `SearchScreen`, `SceneDetailsScreen`, `VideoPlayerScreen`). Responsible purely for UI rendering, D-Pad focus handling, and rendering `Loading`, `Error`, or `Ready` states.
- **TV Controls & Focus**: Manages initial focus (`focusOnInitialVisibility()`), hover previews (3-second delay), focus indication (1.05x scale), and D-Pad key events.

#### 2. ViewModel Layer (`com.kb2.stashtvapp.presentation.screens.*`)
- Annotated with `@HiltViewModel`.
- Injects `SceneRepository` using Dagger/Hilt.
- Exposes immutable UI state wrapped in sealed interfaces (e.g., `HomeScreenUiState.Loading`, `HomeScreenUiState.Ready`).
- Transforms and aggregates data streams using `combine()`, `map()`, and `stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5_000), initialValue = ...)`.

#### 3. Domain Entity Layer (`com.kb2.stashtvapp.data.entities`)
Contains pure Kotlin domain data classes detached from GraphQL API specifics:
- `Scene`, `SceneDetails`, `SceneList`, `HomeSection`
- `Performer`, `PerformerDetails`
- `Studio`, `StudioDetails`
- `SearchResult` (scenes, performers, studios, tags)
- `SceneCategory`, `SceneCategoryDetails`, `SceneCategoryList`
- `SceneCast`, `SceneReviewsAndRatings`

#### 4. Repository Layer (`com.kb2.stashtvapp.data.repositories`)
- **`SceneRepository`**: Interface declaring data streams and suspend functions for fetching, filtering, searching, and mutating app data.
- **`SceneRepositoryImpl`**: Singleton implementation. Parses dynamic `frontPageContent` from Stash UI config to build custom home screen sections (saved filters, recommendations, positions tags), translates domain queries into GraphQL filters, and handles fallback data.

#### 5. Data Source Layer (`com.kb2.stashtvapp.data.repositories.StashGraphQLDataSource`)
- **Apollo Kotlin 3 Client**: Executes strongly-typed queries (`FindScenesQuery`, `FindSceneQuery`, `FindPerformersQuery`, `FindStudiosQuery`, `SearchScenesQuery`, etc.) generated from `.graphql` files in `src/main/graphql`.
- **Raw GraphQL HTTP Fallback**: Executes string payload mutations over `HttpURLConnection` when dynamic schema mutations or scalar updates are required (e.g. `sceneAddPlay`, `SceneUpdate` for rating/tags, `TagCreate`).
- **`PreferenceManager`**: Encapsulates `SharedPreferences` (`stash_prefs`) for persisting local settings (such as selected featured studio IDs).

#### 6. Dependency Injection (`com.kb2.stashtvapp.di`)
- Uses Hilt for dependency injection.
- `@HiltAndroidApp` on `StashTvApplication`.
- `NetworkModule`: Installed in `SingletonComponent`. Provides the singleton `ApolloClient` instance configured with the Stash server URL.

---

## 4. Codebase Directory & File Structure

```text
stashtvapp/src/main/
├── graphql/
│   └── com/kb2/stashtvapp/
│       ├── Config.graphql             # UI Config & saved filter queries
│       ├── Scenes.graphql             # Scene search, details & update mutations
│       ├── Search.graphql             # Global search (performers, scenes, tags, groups)
│       ├── Studios.graphql            # Studio list queries
│       └── schema.graphqls            # Stash GraphQL schema definition
│
└── java/com/kb2/stashtvapp/
    ├── MainActivity.kt                # Application entry point activity
    ├── StashTvApplication.kt          # Hilt Application class
    │
    ├── di/
    │   └── NetworkModule.kt           # Provides ApolloClient Singleton
    │
    ├── data/
    │   ├── entities/                  # Core domain models (Scene, Performer, Studio, etc.)
    │   ├── models/                    # Data transfer objects & response wrappers
    │   ├── local/
    │   │   └── PreferenceManager.kt   # Local SharedPreferences manager
    │   ├── repositories/
    │   │   ├── SceneRepository.kt     # Main Repository Interface
    │   │   ├── SceneRepositoryImpl.kt # Main Repository Implementation
    │   │   ├── StashGraphQLDataSource.kt # Apollo & raw HTTP API client
    │   │   ├── SceneDataSource.kt     # Supplementary data sources
    │   │   ├── SceneCategoryDataSource.kt
    │   │   ├── SceneCastDataSource.kt
    │   │   ├── TvDataSource.kt
    │   │   └── CachedDataReader.kt
    │   └── util/
    │       ├── AssetReader.kt
    │       └── StringConstants.kt
    │
    ├── presentation/
    │   ├── App.kt                     # NavHost routing configuration
    │   │
    │   ├── common/                    # Shared Compose UI components
    │   │   ├── PosterCard.kt          # Standard poster card component
    │   │   ├── PosterImage.kt         # Image loading helper card
    │   │   ├── SceneCard.kt           # Full scene card with video preview
    │   │   ├── SceneCardSimple.kt     # Simplified scene item card
    │   │   ├── SceneRow.kt            # Horizontal scrollable scene row
    │   │   ├── VideoPreviewPlayer.kt  # Card background video preview player
    │   │   ├── Error.kt               # Generic error screen state UI
    │   │   └── Loading.kt             # Generic loading screen state UI
    │   │
    │   ├── screens/
    │   │   ├── Screens.kt             # Navigation route enum & helper functions
    │   │   ├── dashboard/             # Top bar navigation & main screen container
    │   │   ├── home/                  # Home screen, hero carousels & sections
    │   │   ├── favourites/            # Favorites screen & scene filter chips
    │   │   ├── categories/            # Categories list & category scene list
    │   │   ├── scenes/                # Scene grid, details, cast list & ratings
    │   │   ├── performers/            # Performer list & performer details
    │   │   ├── studios/               # Studio list & studio details
    │   │   ├── search/                # Universal search screen (debounce search)
    │   │   ├── profile/               # User profile, accounts, settings & history
    │   │   └── videoPlayer/           # ExoPlayer video playback screen & controls
    │   │
    │   ├── theme/                     # App colors, typography, focus styles & theme
    │   └── utils/                     # BringIntoView, modifiers, padding & background utils
    │
    └── tvmaterial/                    # TV-custom Material 3 components (Dialogs, Shapes)
```

---

## 5. Stash GraphQL Engine Rules

### 5.1 Pagination Standard
- Stash's `findScenes` API does **not** accept `per_page: -1`.
- When fetching scenes without explicit page limits, specify `per_page = 200`:
  ```kotlin
  FindFilterType(
      per_page = Optional.present(200)
  )
  ```
- Fetching 200 items is a page limit, not a complete fetch. When full datasets are required, paginate sequentially using `page` numbers until the returned list size is less than `per_page`.
- For UI carousels and lists, request only the necessary item count to preserve device memory.

### 5.2 Dynamic Saved Filter Engine
Stash saved filters contain UI section metadata (`find_filter`, `object_filter`, `mode`, `sort`, `direction`).
- The repository provides `convertObjectFilterToSceneFilter()` to dynamically translate JSON saved filter payloads into Apollo `SceneFilterType`.
- Multi-value criterion mappings must support `INCLUDES`, `EXCLUDES`, `INCLUDES_ALL`, and scalar boolean/string normalizations.
- Both global search filters (`find_filter`) and scene-specific filters (`scene_filter`) MUST be preserved when parsing saved filters.

### 5.3 Scene Tag Mutations
Updating tags on a Stash scene (`sceneUpdate` with `tag_ids`) overrides the scene's full tag array.
When adding or toggling a tag:
1. Fetch existing scene details to obtain current `tag_ids`.
2. Append or remove the target tag ID without discarding unrelated tags.
3. Deduplicate tag IDs.
4. Execute the update with the full tag list.

---

## 6. Android TV UI & Navigation Standards

### 6.1 Landscape Aspect Ratios
- Primary display format is 16:9 widescreen.
- Standard scene thumbnails and player previews must use:
  ```kotlin
  Modifier.aspectRatio(16f / 9f)
  ```
  with `ContentScale.Crop`.
- Avoid stretching images.

### 6.2 D-Pad Navigation & Focus Management
- Interactive UI components MUST respond to remote key inputs: `DPAD_UP`, `DPAD_DOWN`, `DPAD_LEFT`, `DPAD_RIGHT`, `DPAD_CENTER` / `ENTER`, `BACK`.
- **Default Focus Scale**: Focused cards scale to `1.05f` (`focusedScale = 1.05f`).
- **Default Focus Visual**: `BorderStroke(2.dp, MaterialTheme.colorScheme.onSurface)`.
- **Focus Trap Avoidance**: Focus must never get trapped in a container without a clear exit path.
- **Scroll Alignment**: Ensure focused items scroll into view automatically using `BringIntoViewIfChildrenAreFocused`.
- **Initial Focus**: Screens must request initial focus on their primary interactive element once visible using `focusOnInitialVisibility()`. Avoid repeated focus requests during recompositions.

### 6.3 Focus Restoration Across Screens
- When navigating back from `SceneDetails` or `VideoPlayer` to `Dashboard`, pass and handle `isComingBackFromDifferentScreen` to restore focus to the previously active tab or list item.

### 6.4 Text Fields on TV
- Do NOT wrap `BasicTextField` inside a clickable `Surface(onClick = ...)` because the parent intercepting D-Pad ENTER will prevent text input focus.
- Use a non-clickable container (`Box` with background and border) for search and text input fields.

---

## 7. Video Playback Architecture (Media3 ExoPlayer)

### 7.1 Media3 Abstractions
- **`VideoPlayerScreen`**: Dedicated fullscreen video player route.
- **`rememberPlayer`**: Remembers and manages `ExoPlayer` lifecycle attached to a Compose `PlayerSurface`.
- **`VideoPreviewPlayer`**: Lightweight player component for auto-playing background previews on focused scene cards.

### 7.2 Hover Video Previews
- When a scene card gains focus, a background preview auto-starts after a 3-second delay (`delay(3_000L)`).
- Moving focus away immediately cancels the preview coroutine job and frees player resources.

### 7.3 Player Controls & Overlay
- Player controls overlay auto-hides after 3 seconds of inactivity using `rememberVideoPlayerState(hideSeconds = 3)`.
- D-Pad key presses reveal controls while active.
- Supports play/pause, seeking, repeat mode, previous/next video navigation, and position saving (`saveSceneActivity(sceneId, resumeTime)`).

---

## 8. State Management & Performance Guidelines

### 8.1 Unidirectional Data Flow
```text
User Remote Action -> ViewModel Intent -> Repository Operation -> StateFlow Emission -> Compose UI Recomposition
```
- UI state must be immutable.
- Always collect UI state in Compose using `collectAsStateWithLifecycle()`.

### 8.2 Compose Performance Optimization
- Use stable `key` parameters for all `LazyRow` and `LazyColumn` items.
- Use `remember` for non-trivial computations inside composable functions.
- Do not launch network requests or side-effects directly inside composable bodies; use `LaunchedEffect` or ViewModel initialization.
- Release Media3 `ExoPlayer` instances promptly when screens leave the backstack.

---

## 9. Gradle Build & Development Commands

Use the project's Gradle execution environment or standard Gradle wrapper.

### Key Gradle Commands

| Task | Command Line | Description |
|---|---|---|
| **Compile Kotlin** | `gradle_build("stashtvapp:compileDebugKotlin")` | Compiles Kotlin source files for the TV app module |
| **Assemble Debug APK** | `gradle_build("stashtvapp:assembleDebug")` | Builds debug APK for deployment |
| **Generate Apollo Code** | `gradle_build("stashtvapp:generateApolloSources")` | Generates Apollo Kotlin 3 types from `.graphql` files |
| **Clean Project** | `gradle_build("clean")` | Cleans build caches (use sparingly) |

#### Windows Shell Alternatives
```powershell
.\gradlew.bat :stashtvapp:compileDebugKotlin
.\gradlew.bat :stashtvapp:assembleDebug
.\gradlew.bat :stashtvapp:generateApolloSources
```

---

## 10. Feature Completion Checklist for Agents

Before completing any task, verify that all applicable criteria are met:

- [ ] **Functional Requirement**: The requested feature or bug fix is fully implemented.
- [ ] **Code Preserved**: No existing features, routes, or functional logic were accidentally deleted.
- [ ] **Architecture Followed**: Changes respect the Presentation -> ViewModel -> Repository -> DataSource flow.
- [ ] **D-Pad Usable**: Interactive UI elements can be focused and triggered using remote controls.
- [ ] **Focus Visuals**: Focused state is clearly visible and correctly styled.
- [ ] **GraphQL Schema Validated**: Operations match generated Apollo types and server schema.
- [ ] **Compilation**: Code compiles cleanly without unresolved symbols or import errors.
- [ ] **Scope Control**: No unrelated formatting, dependency changes, or extra rewrites were introduced.
