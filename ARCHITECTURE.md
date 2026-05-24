# MUQ — MVVM Architecture

This project follows **MVVM** (Model–View–ViewModel) with a light **layered** structure so you can grow from a startup MVP toward a larger codebase without a rewrite.

## Layers

| Layer | Package | Responsibility |
|-------|---------|----------------|
| **View** | `ui/` | Activities, Fragments, layouts. Observes ViewModel state only. |
| **ViewModel** | `ui/<feature>/` | UI state, calls use cases, survives configuration changes. |
| **Domain** | `domain/` | Business rules, use cases, repository interfaces, domain models. |
| **Data** | `data/` | Repository implementations, API, local storage, DTOs. |
| **Core** | `core/` | Shared base classes, `Resource`, `Event`, utilities. |
| **DI** | `di/` | Dependency wiring (`AppContainer` until you adopt Hilt/Koin). |

## Data flow

```mermaid
flowchart LR
    View[Fragment / Activity] -->|observes LiveData| VM[ViewModel]
    VM -->|invoke| UC[UseCase]
    UC -->|calls| RepoI[Repository interface]
    RepoI --> RepoImpl[RepositoryImpl]
    RepoImpl --> Remote[RemoteDataSource]
    RepoImpl --> Local[LocalDataSource]
    Remote --> API[MuqApiService]
```

## Directory layout

```
app/src/main/java/com/example/muq/
├── MuqApplication.kt          # App entry + AppContainer
├── core/
│   ├── base/                  # BaseViewModel, BaseFragment
│   ├── common/                # Resource, Event
│   └── util/                  # Constants
├── di/
│   └── AppContainer.kt        # Manual DI
├── domain/
│   ├── model/                 # Domain models (no Android deps)
│   ├── repository/            # Repository interfaces
│   └── usecase/               # One use case per action
├── data/
│   ├── local/datasource/      # SharedPreferences / Room later
│   ├── remote/
│   │   ├── api/               # Retrofit interfaces
│   │   ├── dto/               # API models + mappers
│   │   └── datasource/
│   └── repository/            # Repository implementations
└── ui/
    ├── MainActivity.kt
    └── <feature>/             # Fragment + ViewModel + Factory
        ├── HomeFragment.kt
        ├── HomeViewModel.kt
        └── HomeViewModelFactory.kt
```

## Adding a new feature

1. **Domain** — Define models in `domain/model/`, repository methods in `domain/repository/`, and a use case in `domain/usecase/`.
2. **Data** — Implement repository in `data/repository/`, add DTOs and API methods if needed.
3. **DI** — Register dependencies in `AppContainer`.
4. **UI** — Create `ui/<feature>/` with Fragment (extend `BaseFragment`), ViewModel (extend `BaseViewModel`), and `ViewModelFactory`.
5. **Navigation** — Add destination to `res/navigation/mobile_navigation.xml`.

Use **Home** (`ui/home/`) as the reference implementation.

## Conventions

- **View** never calls repositories or use cases directly — only the ViewModel does.
- Expose UI state as `LiveData<Resource<T>>` or separate `LiveData`s for loading/error.
- Use `Event<T>` for one-time actions (navigation, snackbars).
- Map DTOs → domain models in the **data** layer, not in ViewModels.
- Replace `FakeMuqApiService` with Retrofit when you connect a real backend.

## Next steps (when you need them)

- **Retrofit** + **OkHttp** for networking
- **Room** for structured local DB
- **Hilt** or **Koin** instead of `AppContainer`
- **StateFlow** instead of `LiveData` if you prefer Kotlin Flow
