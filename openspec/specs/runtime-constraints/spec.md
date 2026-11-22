# runtime-constraints Specification

## Purpose

Keeps Hearth provably local-only and light enough for a 2 GB, 32-bit Android TV 9 set, and makes the build fail when those promises are broken.

## Requirements

### Requirement: No network and no extra permissions
Hearth's merged manifest SHALL request no permissions except `com.android.providers.tv.permission.READ_EPG_DATA` (read-only channel listing for the Live TV check). In particular it SHALL NOT request `INTERNET`, `WRITE_SECURE_SETTINGS`, location, `QUERY_ALL_PACKAGES`, `ACCESS_ALL_EPG_DATA`, or declare a notification listener or accessibility service. The project's check task SHALL fail when this is violated.

#### Scenario: A dependency adds INTERNET
- **WHEN** a library merged into the app adds `android.permission.INTERNET`
- **THEN** `./gradlew check` fails and names the permission

#### Scenario: Clean build
- **WHEN** `./gradlew check` runs on the unchanged project
- **THEN** the permission check passes, and the only requested permission is `READ_EPG_DATA`

### Requirement: Runs on Android 9 and 32-bit ARM
Hearth SHALL install and run on Android 9 (API 28) and later, and the APK SHALL contain no native libraries, so it runs on `armeabi-v7a`-only devices.

#### Scenario: APK contents
- **WHEN** the release APK is built
- **THEN** its minimum SDK is 28 or lower and it contains no `lib/` directory

### Requirement: Light on memory
Hearth SHALL keep at most one downscaled copy of each app banner in memory, SHALL release cached images when the system signals memory pressure, and SHALL stay under 60 MB proportional set size while idle on the home screen at 1080p.

#### Scenario: Idle memory
- **WHEN** Hearth is idle on the home screen with about 25 apps on a 1080p device
- **THEN** its PSS is below 60 MB

#### Scenario: Memory pressure
- **WHEN** the system asks Hearth to trim memory while it is in the background
- **THEN** cached banners are released and reloaded the next time they are shown

### Requirement: Fast to appear
After pressing Home from another app, Hearth SHALL show tiles with labels or banners, not a blank screen, within 1 second on the target TV. Banners MAY finish loading just after.

#### Scenario: Cold start
- **WHEN** Hearth's process was killed and the viewer presses Home
- **THEN** the top row and grid are on screen within 1 second, with banners filling in as they load

### Requirement: No ads, tracking or background work
Hearth SHALL show only the viewer's installed apps, SHALL NOT collect or send usage data, and SHALL run no services, jobs or alarms when not on screen.

#### Scenario: Hearth in background
- **WHEN** another app is in the foreground
- **THEN** Hearth has no running service and schedules no work
