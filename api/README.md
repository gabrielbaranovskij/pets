# PetCare API

Spring Boot REST API for the PetCare Android app. It uses the same MySQL database (`PetCareJpa`) as the desktop app; the desktop app creates the tables and demo data, so start it once first.
The endpoints are described in `../docs/api-contract.md`.

## Run

1. Start MySQL (XAMPP), user `root`, no password.
2. `./mvnw spring-boot:run` (or run `PetCareApiApplication` in the IDE). It listens on port 8080.
3. Try the requests in `http/petcare-api.http` (log in first, e.g. `owner` / `owner`).

Tests (H2 in memory, no MySQL needed): `./mvnw test`

## Where things are (`src/main/java/com/petcare/api`)

| Folder | What |
|---|---|
| `controllers/` | one class per area: login, companies, comments, services, pets, reservations, messages, reports, reviews; `ErrorHandler` makes every error body `{"message": "..."}` |
| `logic/` | `TokenStore` (login tokens in memory), `FreeSlotCalculator` (free time slots), `ServiceSearch` + `ServiceFilter` (search), `ReservationRules` (who sees a reservation, allowed status changes) |
| `dto/` | JSON shapes sent to the app |
| `model/` | JPA entities, shared with the desktop app (do not change) |
| `repositories/` | Spring Data interfaces |
| `utils/` | `PasswordUtils` (BCrypt, same as desktop), `Format` (date and name text) |

Uploaded report photos are saved in `uploads/` (created in the working directory).
