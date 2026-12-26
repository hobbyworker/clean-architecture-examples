# Changelog

Releases are tagged by date as `YEAR.MONTH.N` (see the [README](README.md#versions)).

## 2026.12.3 — 2026-12-26

- Four Linux apps, in Python: GTK 4 and Qt 6 (MVVM), each on SQLite with SQL and on SQLAlchemy.

## 2026.12.2 — 2026-12-24

- Android apps (four): a to-do changed again while it was being sent, within the same millisecond as the change being sent, lost its pending mark, so the new change never reached the server. Clearing the mark now compares the whole to-do with what was sent, not only `updatedAt`, as the iOS, macOS and Windows apps already did.
- The spec says so in [Sync](spec/README.md#sync) and scenario A9, and all sixteen apps test it.
- `spec/openapi.yaml`: `Todo` did not allow the `revision` it requires, so no real response could match it. It now lists its six fields. The API itself did not change.

## 2026.12.1 — 2026-12-09

- iOS, macOS and Windows apps (twelve): reworded a garbled comment in `OfflineFirstTodoRepository`. It now reads "What one push cannot carry goes out in several." No code changed.
- README translations: the link to the first blog post shows that post's title in each language.

## 2026.12.0 — 2026-12-04

The first release.

- The spec: the app, the to-do and its title rule, the use cases, the roles and their names, the layers, the sync rules, the API and the scenarios (S1–S11 for servers, A1–A12 for apps), with the HTTP tests every server runs.
- Three servers: Python with FastAPI, TypeScript with Express, Java with Spring Boot, all on SQLite.
- Sixteen apps: iOS and macOS with SwiftUI (MVVM and MV) on Core Data and SwiftData; Android with Jetpack Compose (MVVM and MVI) on Room and SQLDelight; Windows with WinUI 3 and WPF (MVVM) on EF Core and on SQLite with SQL.
