# PetCare REST API contract

Shared between `api/` (Spring Boot) and `android/` (Android app). Both sides must match this file exactly.

- Base URL: `http://<pc-ip>:8080` (Android emulator: `http://10.0.2.2:8080`)
- Body format: JSON, UTF-8. Dates as strings: date `2026-12-10`, time `10:00`, date-time `2026-12-10T10:00`.
- Errors: non-2xx status, body `{"message": "text for the user"}`.
- Login style follows the lecturer's template: `POST /validateUser` with `login` and `password`.

## Authentication

After login, every other request sends the header `Authorization: <token>`.
The server keeps tokens in memory (`Map<String, Integer>` token -> user id), so a server restart means logging in again.
Missing/unknown token -> 401. Blocked user -> 403 on login and on every request.

### POST /validateUser
Request: `{"login": "owner", "password": "owner"}`
Response 200:
```json
{"token": "uuid", "id": 5, "username": "owner", "name": "Ona", "surname": "Onaite", "role": "PET_OWNER"}
```
`role` is one of `PET_OWNER`, `CARETAKER`, `COMPANY_MANAGER`, `ADMINISTRATOR`.
The Android app only lets `PET_OWNER` and `CARETAKER` in (others use the desktop app).
Wrong credentials -> 401, blocked -> 403.

## Who sees what (requirement 3)
- PET_OWNER: only own pets and own reservations (and their messages/report/reviews).
- CARETAKER: only reservations where they are the assigned caretaker.
- COMPANY_MANAGER: only reservations of their company's services.
- ADMINISTRATOR: everything.
Anything else -> 403.

## Companies (provider profiles)

### GET /companies
`[CompanyDto]` where CompanyDto =
```json
{"id": 1, "name": "Happy Paws", "companyCode": "123", "website": "...", "description": "...", "city": "Vilnius", "rating": 4.5}
```
`rating` = average of active reviews (0 if none).

### GET /companies/{id}
`CompanyDto`

### GET /companies/{id}/services
`[ServiceDto]`, only active services.

### GET /companies/{id}/comments
Comment tree, top-level comments with nested replies (any depth):
```json
[{"id": 1, "authorId": 5, "authorName": "Ona Onaite", "text": "...", "dateCreated": "2026-12-01T10:00", "edited": false,
  "replies": [{"id": 2, "authorId": 3, "authorName": "...", "text": "...", "dateCreated": "...", "edited": false, "replies": []}]}]
```

### POST /companies/{id}/comments
`{"text": "...", "parentId": null}` (parentId = id of the comment being answered). Response 201: the created comment.

### PUT /comments/{id}
`{"text": "..."}`. Only the author. Sets `dateEdited`. Response 200: comment.

### DELETE /comments/{id}
Only ADMINISTRATOR. Deletes the comment and its replies. Response 204.

## Services

ServiceDto =
```json
{"id": 3, "title": "Dog walk 1h", "description": "...", "serviceType": "WALKING", "location": "OUTDOORS",
 "price": 15.0, "durationMinutes": 60, "allowedSpecies": ["DOG"], "allowedSizes": ["SMALL","MEDIUM"],
 "available": true, "companyId": 1, "companyName": "Happy Paws", "city": "Vilnius",
 "rating": 4.5, "reservationCount": 12, "distanceKm": 2.3}
```
`available` = active and not temporarily unavailable. `distanceKm` is null unless `lat`/`lon` were sent.

### GET /services/search
All query parameters optional (requirement 6):

| Param | Example | Meaning |
|---|---|---|
| type | WALKING | ServiceType |
| minPrice, maxPrice | 10, 30 | price interval |
| city | Vilnius | company address city (case-insensitive) |
| lat, lon, maxDistanceKm | 54.68, 25.27, 5 | distance from the user to the company |
| date | 2026-12-10 | must have a free slot that day |
| time | 10:00 | with `date`: a free slot starting at that time |
| species | DOG | must be in allowedSpecies |
| size | LARGE | must be in allowedSizes |
| maxDuration | 90 | durationMinutes <= value |
| minRating | 4 | company rating >= value |
| location | AT_CLIENT_HOME | ServiceLocation |
| availableOnly | true | only available services (default true) |
| sort | price / distance / rating / popularity | price ascending, the others descending except distance ascending |

Response: `[ServiceDto]`

### GET /services/{id}
`ServiceDto`

### GET /services/{id}/free-slots?date=2026-12-10
Free calendar slots for that day (requirement 8):
```json
[{"start": "2026-12-10T09:00", "end": "2026-12-10T10:00", "caretakerId": 4, "caretakerName": "Petras Petraitis"}]
```
Slot rules: for every caretaker of the service, take the WorkDay for that day of week; skip the day if a TimeOff covers it;
cut the work hours into slots of `durationMinutes`; drop slots overlapping a WorkBreak or already in the past;
drop slots where the caretaker already has `maxConcurrentPets` (minimum 1) overlapping reservations that are not CANCELLED/REJECTED.

## Pets (owner only)

PetDto = `{"id": 7, "name": "Rex", "species": "DOG", "size": "LARGE", "breed": "...", "birthDate": "2020-05-01", "notes": "..."}`

- `GET /pets`: my pets
- `POST /pets`: body PetDto without id -> 201 PetDto
- `PUT /pets/{id}`: body PetDto -> PetDto
- `DELETE /pets/{id}`: 204; 409 if the pet has reservations

## Reservations

ReservationDto =
```json
{"id": 10, "startTime": "2026-12-10T09:00", "endTime": "2026-12-10T10:00", "price": 15.0, "status": "PENDING",
 "comment": "...", "petId": 7, "petName": "Rex", "ownerId": 5, "ownerName": "Ona Onaite",
 "serviceId": 3, "serviceTitle": "Dog walk 1h", "companyId": 1, "companyName": "Happy Paws",
 "caretakerId": 4, "caretakerName": "Petras Petraitis", "unreadMessages": 2}
```
`unreadMessages` = messages from other people with `readAt == null`.

- `GET /reservations`: mine (by role, see "Who sees what"), newest first
- `GET /reservations/{id}`: ReservationDto
- `POST /reservations` (PET_OWNER): `{"serviceId": 3, "petId": 7, "startTime": "2026-12-10T09:00", "caretakerId": 4, "comment": "..."}`
  -> 201 ReservationDto. Checks: service available, pet is mine and its species/size allowed, the slot is in free-slots for that caretaker. Price and endTime come from the service.
- `PUT /reservations/{id}/status` `{"status": "CONFIRMED"}` -> ReservationDto. Allowed changes (requirement 9), each saved as a StatusChange:

| From | To | Who |
|---|---|---|
| PENDING | CONFIRMED, REJECTED | caretaker, manager |
| PENDING, CONFIRMED | CANCELLED | owner, caretaker, manager |
| CONFIRMED | IN_PROGRESS | caretaker |
| IN_PROGRESS | COMPLETED | caretaker |

Anything else -> 409.

## Messages (requirement 10)

MessageDto = `{"id": 1, "senderId": 5, "senderName": "Ona Onaite", "text": "...", "sentAt": "...", "readAt": null, "edited": false}`

- `GET /reservations/{id}/messages`: all messages, oldest first. The response shows the read state *before* this call; after building it, the server sets `readAt = now` on messages from other people.
- `POST /reservations/{id}/messages` `{"text": "..."}` -> 201 MessageDto
- `PUT /messages/{id}` `{"text": "..."}`: only the sender, sets `edited = true` -> MessageDto

Participants: the owner, the assigned caretaker, and managers of the service's company.

## Service report (requirement 11, caretaker of the reservation; owner may read)

ReportDto =
```json
{"actualStart": "2026-12-10T09:02", "actualEnd": null, "actionsDescription": "...", "wasFed": true, "distanceWalkedKm": 3.2,
 "photos": [{"id": 1, "uploadedAt": "..."}],
 "incidents": [{"id": 1, "description": "...", "status": "CREATED", "regDate": "..."}]}
```
- `GET /reservations/{id}/report`: ReportDto (empty fields when not created yet)
- `PUT /reservations/{id}/report` with the ReportDto fields except photos/incidents -> ReportDto (created on first call)
- `POST /reservations/{id}/report/photos` `{"base64": "..."}` (JPEG) -> 201 `{"id": 1, "uploadedAt": "..."}`. The server saves the file to `uploads/` and stores its path.
- `GET /photos/{id}`: raw image bytes (`image/jpeg`)
- `POST /reservations/{id}/report/incidents` `{"description": "..."}` -> 201 incident

## Reviews (requirement 12)

ReviewDto = `{"id": 1, "authorId": 5, "authorName": "...", "target": "COMPANY", "rating": 5, "petBehaviorRating": null, "comment": "...", "dateCreated": "..."}`

- `GET /reservations/{id}/reviews`: [ReviewDto]
- `POST /reservations/{id}/reviews` `{"target": "COMPANY", "rating": 5, "comment": "...", "petBehaviorRating": null}`
  - owner: target `COMPANY` (reviewedCompany) or `CARETAKER` (reviewedUser = caretaker)
  - caretaker: target `OWNER` (reviewedUser = owner) and `petBehaviorRating` 1-5 required
  - rating 1-5; only when status COMPLETED; only participants; one review per author per reservation (409 otherwise)

## Demo data (created by the desktop app on an empty database)

| Login / password | Role |
|---|---|
| admin / admin | ADMINISTRATOR |
| manager / manager | COMPANY_MANAGER of "Happy Paws" |
| caretaker / caretaker | CARETAKER of "Happy Paws", works Mon-Fri 09:00-17:00, break 12:00-13:00, max 2 pets |
| owner / owner | PET_OWNER with a dog "Rex" (LARGE) and a cat "Murka" (SMALL) |
| blocked / blocked | PET_OWNER, blocked |
