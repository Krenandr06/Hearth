# Spec Delta

## MODIFIED Requirements

### Requirement: No network and no extra permissions
Hearth's merged manifest SHALL request no permissions except `com.android.providers.tv.permission.READ_EPG_DATA` (read-only channel listing for the Live TV check). In particular it SHALL NOT request `INTERNET`, `WRITE_SECURE_SETTINGS`, location, `QUERY_ALL_PACKAGES`, `ACCESS_ALL_EPG_DATA`, or declare a notification listener or accessibility service. The project's check task SHALL fail when this is violated.

#### Scenario: A dependency adds INTERNET
- **WHEN** a library merged into the app adds `android.permission.INTERNET`
- **THEN** `./gradlew check` fails and names the permission

#### Scenario: Clean build
- **WHEN** `./gradlew check` runs on the unchanged project
- **THEN** the permission check passes, and the only requested permission is `READ_EPG_DATA`
