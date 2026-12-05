# India Explorer

**Discover · Explore · Plan**

An India-exclusive tourism and trip-planning Android application built with modern Kotlin, Jetpack Compose, Material 3, and Clean MVVM architecture. India Explorer brings together curated heritage destinations, an interactive OpenStreetMap atlas, live weather, real Wikimedia photography, offline on-device storage, and an AI travel concierge.

---

## Features

- **Discover Feed (Home)**: Curated showcase of 32+ iconic Indian destinations across regions and categories (*Historical, Forts & Palaces, Religious, Nature, Beaches, Museums, Hill Stations, Wildlife*), with distance-sorted *Near You* highlights.
- **Interactive India Map**: Real-world OpenStreetMap (`osmdroid`) bounded to India with custom category-colored pins, smooth zoom/pan, GPS *My Location* centering, *Nearby Attractions* sheet, and live India search powered by OpenStreetMap Nominatim (`countrycodes=in`).
- **On-Map Directions & Routing**: Calculates road routes across India via OSRM with distance and travel time summaries, rendered directly as map polylines alongside a one-tap launch into external turn-by-turn navigation.
- **Rich Place Details**: Multi-photo galleries and historical summaries enriched via Wikipedia/Wikimedia REST APIs, opening timings, Indian & foreign visitor entry fees, best travel seasons, nearby attractions, and live current conditions plus 5-day forecasts via Open-Meteo.
- **AI Travel Concierge & Trip Planner**:
  - **Friendly Emoji AI Guide**: Streaming multi-turn travel Q&A in plain, approachable language grounded in verified destination details and live weather.
  - **Day-Wise Itinerary Builder**: Generates structured Morning, Afternoon, and Evening schedules with regional food and local etiquette tips tailored to trip duration, traveler style, budget, and interests.
  - **Personalized Recommendations**: Suggests tailored Indian destinations linked directly to in-app place guides.
- **Offline Travel Journal (Room Database)**: Zero sign-in required. Save favorite places, full day-by-day itineraries, individual bookmarked AI replies, and full trip chat sessions locally on-device for offline reading.
- **Adaptive Warm Heritage Editorial UI**: Custom light and dark Material 3 themes (*sandstone, terracotta, deep teal, and marigold*) paired with *Playfair Display* and *Plus Jakarta Sans* typography, full edge-to-edge inset support, and adaptive navigation (`NavigationBar` on phones, `NavigationRail` on tablets/foldables).

---

## Tech Stack & Architecture

- **Language & UI**: Kotlin, Jetpack Compose, Material Design 3, Navigation Compose
- **Architecture**: Clean MVVM with Repository Pattern, `StateFlow`, and Kotlin Coroutines
- **Local Persistence**: Room Database (KSP) — curated places, favorites, weather cache, saved itineraries, chat history, and bookmarked AI chat plans
- **Maps & Location**: `osmdroid-android` (OpenStreetMap), Google Play Services Location (`ACCESS_COARSE_LOCATION`)
- **Networking & Media**: Retrofit 2, OkHttp, Moshi (KSP codegen), Coil (custom Wikimedia-compliant `ImageLoader` with disk & memory caching)
- **Live Open APIs (No API Key Required)**:
  - [Open-Meteo](https://open-meteo.com/) — Live current weather & 5-day forecasts
  - [OpenStreetMap Nominatim](https://nominatim.openstreetmap.org/) — India-only location search
  - [OSRM](https://project-osrm.org/) — Driving routes & polylines
  - [Wikipedia / Wikimedia REST API](https://en.wikipedia.org/api/rest_v1/) — Destination photo galleries & summaries
- **AI Integration**: Firebase AI Logic with App Check

```text
Presentation (Jetpack Compose M3 + Navigation Compose)
  ├── DiscoverScreen · MapScreen · PlaceDetailScreen · AiPlannerScreen · SavedScreen
  └── ViewModels (ExplorerViewModel · PlaceDetailViewModel · AiPlannerViewModel)
          │
          ▼
Repositories
  ├── TourismRepository ──► Room DB (Offline Storage & Cache) + Live REST APIs
  └── AiTourismRepository ─► Firebase AI Logic (Streaming Chat & Structured JSON)
```

---

## Project Structure

```text
app/src/main/java/com/example/
├── MainActivity.kt               # App Check initialization, edge-to-edge setup & Compose entry
├── core/                         # AppContainer, AppCheckConfig, GeoUtils (Haversine & India bounds)
├── data/
│   ├── local/                    # Room Entities, DAO, AppDatabase & curated India seed dataset
│   ├── remote/                   # Retrofit services & Wikimedia-compliant Coil/OkHttp NetworkModule
│   └── repository/               # TourismRepository & AiTourismRepository
├── domain/model/                 # Domain models (TouristPlace, WeatherInfo, RouteInfo, TripItinerary, etc.)
└── ui/
    ├── IndiaExplorerApp.kt       # Adaptive NavigationBar / NavigationRail & NavHost
    ├── components/               # Reusable editorial cards, category filters, photo loader & chat formatter
    ├── screens/                  # Discover, Map, PlaceDetail, AiPlanner, and Saved screens
    ├── theme/                    # Warm Heritage Editorial Color, Typography & Material 3 Theme
    └── viewmodel/                # StateFlow-driven ViewModels
```

---

## Getting Started

### Prerequisites

- Android Studio (Ladybug or newer) with JDK 11+
- Android SDK 36 (`minSdk = 24`, `targetSdk = 36`)
- A Firebase project with **Firebase AI Logic** and **App Check** enabled (for AI chat, recommendations, and itinerary generation)

### Setup & Run

1. **Clone the repository**
   ```bash
   git clone <your-repo-url>
   cd <repo-folder>
   ```
2. **Firebase Configuration**
   - Ensure `app/google-services.json` matches the project's `applicationId` (`com.aistudio.indiatourism.vrmkpx`) and your debug/release signing SHA-1/SHA-256 certificates.
   - For release builds, set `recaptcha_site_key` in your Android string resources for App Check attestation.
3. **Build & Run**
   - Open the project in Android Studio and run the `:app` configuration on an emulator or physical device, or build via Gradle:
   ```bash
   gradle :app:assembleDebug
   ```

---

## Permissions

India Explorer follows least-privilege Android permission practices:

- `INTERNET` & `ACCESS_NETWORK_STATE` — OpenStreetMap tiles, live weather, Wikimedia photos, routing, and AI features.
- `ACCESS_COARSE_LOCATION` *(optional runtime permission)* — Centers the map near you and sorts nearby Indian attractions; falls back gracefully to New Delhi if declined.
