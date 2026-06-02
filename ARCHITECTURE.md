# MUQ — MVVM Architecture

This project follows **MVVM** with a layered structure. The app entry point is the **splash screen** (`ui/splash/`).

## Layers

| Layer | Package | Responsibility |
|-------|---------|----------------|
| **View** | `ui/` | Activities, Fragments, layouts. Observes ViewModel state only. |
| **ViewModel** | `ui/<feature>/` | UI state, calls use cases, survives configuration changes. |
| **Domain** | `domain/` | Business rules, use cases, repository interfaces, domain models. |
| **Data** | `data/` | Repository implementations, API, local storage, DTOs. |
| **Core** | `core/` | Shared base classes, `Resource`, `Event`, utilities. |
| **DI** | `di/` | Dependency wiring (`AppContainer` until you adopt Hilt/Koin). |

## Directory layout

```
app/src/main/java/com/example/muq/
├── MuqApplication.kt
├── core/
├── di/
├── domain/
├── data/
└── ui/
    ├── splash/          # Launcher — SplashActivity + SplashViewModel
    ├── devicesearch/    # Bluetooth scan screen (mock data for now)
    └── MainActivity.kt  # Hosts DeviceSearchFragment
```

## Adding a new feature

1. **Domain** — models, repository interface, use case
2. **Data** — repository implementation, API/DTOs if needed
3. **DI** — register in `AppContainer`
4. **UI** — Fragment + ViewModel under `ui/<feature>/`

Use **Splash** (`ui/splash/`) as the reference for Activity-based MVVM.
