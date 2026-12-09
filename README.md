# cis2232_f26_project_fendyur_alexander
## Sports and Rec Rentals

### Project Group
BA / Business Client	Julian
Developer	Alex
Project Manager / QA	Chandler

### Description
This web application will allow a user to book a room at a recreational facility and keep track of booking details. It allows the user to enter information like room type, date, time, and number of people after selecting a room. A booking may also include equipment rental or birthday party add-ons such as decorations and cake. The application will calculate the total cost and track the status of each booking based on the information entered.

### Project Base Color
Steel Blue
(#4682B4)

### Fields
Name:	(Data Type)	Description


id:	(int)	Unique Identifier 


groupNum:	(int)	How many people are attending


isBirthday:	(bool)	Is it someone’s birthday decoration and cake cost


equipmentNeeded:	(bool)	Do they need equipment


roomType:	(String)	Room type(party room, gym, small rec room)


bookingDate:	(String)	Date of the booking (yyyy-mm-dd)


startTime:	(String)	Booking start time


endTime:	(String)	Booking end time


bookingName:	(String)	Name for the booking


phone:	(String)	Phone number for the booking


email:	(String)	Email information for the booking


basePrice:	(double)	Cost of the room


tax:	(double)	Standard tax fee (15%)


totalPrice:	(double)	The price for what has been booked


birthdayCost:	(double)	Birthday cost

### Calculation
When a user enters a new booking, the application will calculate the total cost of the booking. The entry will be analyzed to check whether equipment rental is needed and whether the booking is marked as a birthday, and the corresponding costs will be added to the base room price. The final total cost will be added to the row of the database.

### Report
**Name:** Monthly Room Bookings

**Purpose:** Show how many times each room was booked in a month, split by the add-ons that were booked with the room.

**Inputs**
- Year (yyyy, 2000-2100)
- Month (1-12)
- The day is ignored. Every booking whose booking date is in the entered year and month is included.
- Invalid or missing input is shown as an error message on the input form.

**Displayed results**
- A table and a horizontal bar chart of the number of bookings for each of the 12 variations: 3 rooms (Party Room, Gym, Small Rec Room) x 4 options (Room only, Room + Equipment, Room + Birthday decorations, Room + Equipment + Birthday decorations).
- The total number of bookings for the month.
- By default, variations with 0 bookings are hidden. A "Show variations with no bookings" checkbox shows all 12 variations in both the table and the chart.
- If there are no bookings in the month, the message "No bookings found for that month" is shown.
- The location of the saved report file (or an error if it could not be written).

**File output**
- Folder: `c:\cis2232\` (created if it does not exist)
- File name: report type + current date/time (`yyyyMMddHHmm`, 24 hour clock), for example `MonthlyRoomBookings202610291537.txt`
- Content: report title, the year/month, generated date/time, all 12 variations with their booking counts (zero rows included) and the total.

**Access:** Reports menu > Monthly Room Bookings, or `/report/booking/monthly`.

<!-- Claude (AI) 2026-11-19 Added the booking CRUD section (sprint 3) -->
### Booking CRUD (Sprint 3)
Spring MVC crud for the `booking` table using Spring Data JPA and Spring Validation.

**Access:** Bookings menu > List / Add, or `/booking`.

| Action  | URL                          | Notes |
|---------|------------------------------|-------|
| List    | `GET /booking`               | All bookings sorted by date and start time, with Details, Edit and Delete for each row |
| Add     | `GET /booking/add`           | Form for the room, date, start/end time, group size, name, phone, email and the equipment/birthday add-ons |
| Edit    | `GET /booking/edit/{id}`     | Same form filled in with the booking |
| Save    | `POST /booking/submit`       | Validates, calculates the prices, saves and shows the details page |
| Details | `GET /booking/details/{id}`  | Saved booking with the base price, birthday cost, tax and total |
| Delete  | `POST /booking/delete/{id}`  | The user confirms first, then goes back to the list with a message |

**Price calculation** (done when the booking is added or edited; prices are not entered)
- Base price by room: Party Room $150.00, Gym $200.00, Small Rec Room $60.00
- Birthday (decorations and cake): $75.00
- Equipment: included with the room (no extra cost)
- Tax: 15% of (base price + birthday cost)
- Total: base price + birthday cost + tax (tax and total rounded to the cent)

**Validation**
- Required: room type, booking date, start time, end time, group size, booking name, phone and email.
- Room type must be Party Room, Gym or Small Rec Room. Group size 1-200.
- Formats: date `yyyy-mm-dd`, times `hh:mm` (24 hour), phone 10 digits (e.g. `902-555-1234`), valid email.
- The booking date must be a real date. A new booking must be for today or later; an existing booking can be edited with any date.
- The end time must be after the start time.

<!-- Claude (AI) 2026-12-09 Added the web services section (sprint 4) -->
### Sprint 4 – Web Services
JSON web services for the bookings (REST and GraphQL), documented with Swagger, plus an OAuth 2 secured
get all, a JavaScript client page and a Postman collection. The REST and GraphQL services use the same
validation as the booking form (annotations on `Booking` + `BookingValidationBO`) and always calculate the
prices with `BookingBO` (any id or prices sent by the client are ignored on add).

**REST endpoints** (base url `http://localhost:8080`)

| Method | URL | Success | Errors |
|--------|-----|---------|--------|
| GET    | `/api/BookingService/v1/bookings`      | 200 list of bookings (204 if there are none) | |
| GET    | `/api/BookingService/v1/bookings/{id}` | 200 booking | 404 not found, 400 id not a number |
| POST   | `/api/BookingService/v1/bookings`      | 201 Created + `Location` header + saved booking | 400 validation failed / malformed JSON |
| PUT    | `/api/BookingService/v1/bookings/{id}` | 200 updated booking (POST to `/{id}` also updates) | 400 validation failed, 404 not found |
| DELETE | `/api/BookingService/v1/bookings/{id}` | 204 No Content | 404 not found |
| GET    | `/apisecure/BookingService/v1/bookings` | 200 list of bookings (OAuth secured) | 401 no/invalid/expired token, 403 email not allowed |

Add uses the add rules (the date must be today or later); update uses the edit rules (any real date).
Invalid data is not saved and returns 400 with the message for each field, for example:

```json
{"status":400,"error":"Validation failed",
 "message":"Validation failed: bookingName - Booking name is required; bookingDate - Booking date can not be in the past for a new booking",
 "path":"/api/BookingService/v1/bookings",
 "fieldErrors":{"bookingName":"Booking name is required",
                "bookingDate":"Booking date can not be in the past for a new booking"}}
```

Example add request body (id and prices are calculated):

```json
{"bookingName":"Jane Doe","roomType":"Party Room","bookingDate":"2026-12-20","startTime":"13:00","endTime":"16:00",
 "groupNum":12,"equipmentNeeded":false,"birthday":true,"phone":"902-555-1234","email":"jane@example.com"}
```

**Swagger:** `http://localhost:8080/swagger-ui/index.html` (or `/swagger-ui.html`); OpenAPI JSON at `/v3/api-docs`.
The "Bookings" and "Bookings (secured)" sections list every endpoint with its response codes and can be
tried with "Try it out". For the secured endpoint click **Authorize** and paste the Google ID token.

**OAuth secured get all:** `GET /apisecure/BookingService/v1/bookings` needs a Google ID token
(`SecurityConfig` verifies it against Google's keys) and `@PreAuthorize` checks the email with
`SecurityHelper` (currently any `@gmail.com` address).
1. Open the Google OAuth 2.0 Playground (`https://developers.google.com/oauthplayground`).
2. In "Input your own scopes" enter `openid email`, click Authorize APIs and sign in with a Gmail account.
3. Click "Exchange authorization code for tokens" and copy the `id_token` (not the access token). It expires after about 1 hour.
4. Send it as a header: `Authorization: Bearer <id_token>`, e.g.
   `curl -H "Authorization: Bearer <id_token>" http://localhost:8080/apisecure/BookingService/v1/bookings`
   (or paste it on the API client page, in Swagger "Authorize", or in the Postman `googleIdToken` variable).

Without a token or with an invalid/expired token the response is 401 Unauthorized; a valid token for an
email that is not allowed gives 403 Forbidden.

**GraphQL:** GraphiQL at `http://localhost:8080/graphiql`, endpoint `POST /graphql`
(schema `src/main/resources/graphql/booking.graphqls`).

```graphql
query {
  bookings { id bookingName roomType bookingDate totalPrice }
  booking(id: 1) { id bookingName basePrice birthdayCost tax totalPrice }
}

mutation {
  addBooking(input: {bookingName: "GraphQL Test", roomType: "Party Room", bookingDate: "2026-12-20",
                     startTime: "13:00", endTime: "15:00", groupNum: 15, equipmentNeeded: false,
                     birthday: true, phone: "902-555-0000", email: "gq@example.com"}) {
    id basePrice birthdayCost tax totalPrice
  }
}
```

Invalid input returns a GraphQL error (classification `BAD_REQUEST`) whose message lists the field errors
(also in `extensions.fieldErrors`) and nothing is saved.

**API client page:** Bookings menu > API Client, or `http://localhost:8080/booking/apiclient`. The page uses
JavaScript `fetch` to call Get All (table), Get One, Add (POST), Update (PUT), Delete and the secured Get All
(paste a token), and shows the HTTP status code and the response JSON (including the 400 field errors next to
the form fields). Click a row in the table to show that booking.

**Weather:** when one booking is shown (Get One, a row click, or after Add/Update) the page calls the
Open-Meteo forecast API from the browser for the booking date at the facility (latitude 46.3912, longitude
-63.7887):
`https://api.open-meteo.com/v1/forecast?latitude=46.3912&longitude=-63.7887&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max&timezone=America%2FNew_York&start_date=<bookingDate>&end_date=<bookingDate>`
and shows the high and low (°C) and the maximum chance of precipitation (%). Forecasts only go about 16 days
ahead, so for a later date (or if Open-Meteo returns an error or can not be reached) the page shows
"Forecast not available for <date> (forecasts are only available up to 16 days ahead)".

**Postman:** `Project/Sport and Rec Rentals/postman/SportAndRecRentals.postman_collection.json` (import into
Postman). Requests: get all, get one, get one missing (404), add valid (201), add invalid (400), update,
update missing (404), delete (204), delete missing (404), secured get all (bearer `{{googleIdToken}}`) and the
Open-Meteo forecast. Variables: `{{baseUrl}}` (`http://localhost:8080`), `{{googleIdToken}}`; add sets
`{{bookingId}}` for update/delete, so run the requests in order. Each request has tests for the status code.

**Unit tests** (`mvn test`): `BookingRestServiceTest` (MockMvc with a mocked repository: 200/204/404/400/201
responses, field errors, nothing saved when invalid, price calculation), `BookingSecureRestServiceTest` and
`BookingGraphQLControllerTest`.
