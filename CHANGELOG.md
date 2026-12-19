# Changelog

**Author:** SAYARI Mohamed
**Copyright:** © 2026 SAYARI Mohamed

## [4.0.0] — 2026-01-15

### Added
- Room database
- DataStore settings
- Hilt DI
- ViewModels + StateFlow
- RecyclerView + DiffUtil
- Coil image loading
- Bottom Sheets (NowPlaying, Queue, SleepTimer)
- Audio Focus Manager
- Search History Manager
- Queue Manager
- YouTube audio extraction (background, no video, no WebView)
- YouTube playlist support
- YouTube cache (1 hour)
- YouTube quality selection (128/192/256/BEST)
- Unit tests (Lyrics, YtParser, DurationClass, Fx, Result, SongData, Tr)
- CI/CD (GitHub Actions)
- Documentation (README, UPGRADE, SECURITY, PRIVACY, ARCHITECTURE, CONTRIBUTING)

### Security
- WebView removed (no longer needed)
- Services exported=false
- USLT max 500KB
- URI validation
- allowBackup=false
- usesCleartextTraffic=false

### Fixed
- Memory leak in onDestroy
- onStart tick duplication
- onMediaItemTransition REPEAT counting
- sync() notifyDataSetChanged condition
- MusicService release order

## [3.4.0] — 2025-12-01
Last version before refactor.
