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
- Bookings must be between 08:00 and 22:00, and a room can not be double booked (see Sprint 5). <!-- Claude (AI) 2026-12-15 added the sprint 5 rules -->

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

<!-- Claude (AI) 2026-12-15 Added the review and testing section (sprint 5) -->
### Sprint 5 – Review and Testing

**Search by booking name** (a field other than id)
- Booking list page: type part of a booking name and click **Search** (not case sensitive, e.g. `ella`
  finds "Ella Pineau"). The search text stays in the box and a message shows
  "N bookings found for '<text>'" or "No bookings found for '<text>'". **Clear** (or a blank search) shows
  all bookings.
- URL: `GET /booking?bookingName=<text>` (e.g. `http://localhost:8080/booking?bookingName=pineau`).
- Repository method (Spring Data JPA query derivation) in `BookingRepository`:
  `findByBookingNameContainingIgnoreCaseOrderByBookingDateAscStartTimeAscIdAsc(String bookingName)`,
  used by `BookingController.list`.

**Business rules** (in `BookingValidationBO`, enforced on add and edit by the MVC form, the REST service and
the GraphQL `addBooking` mutation)

| Rule | Field | Message |
|------|-------|---------|
| The booking date must be a real date (e.g. not 2027-02-30) | bookingDate | Booking date must be a real date (yyyy-mm-dd) |
| A new booking must be for today or later (an edit can keep a past date) | bookingDate | Booking date can not be in the past for a new booking |
| The end time must be after the start time | endTime | End time must be after the start time |
| Operating hours: start at or after 08:00 and end at or before 22:00 (`OPENING_TIME`, `CLOSING_TIME`) | startTime / endTime | Bookings must be between 08:00 and 22:00 |
| No double booking: the same room can not be booked for overlapping times on the same date | startTime | e.g. Gym is already booked from 18:00 to 20:00 on 2026-10-05 (booking #2) |

Two bookings overlap when new start < existing end **and** new end > existing start, so back to back bookings
(10:00-12:00 then 12:00-14:00) are allowed. When a booking is edited it is not compared with itself (same id).
The bookings for the room and date are found with the repository method
`findByRoomTypeAndBookingDate(String roomType, String bookingDate)`; the overlap check itself
(`findOverlappingBooking` / `validateNoDoubleBooking`) works on a list so it is unit tested without a database.
The REST service returns the errors as 400 `fieldErrors` and GraphQL as an error with `fieldErrors` in its
extensions. All 195 sample bookings in `createDatabase.sql` were checked and already follow both new rules,
so no sample rows were changed.

**The four required unit tests** (`mvn test`; each has a javadoc and `@DisplayName` starting with
"Sprint 5 required test n/4")

| # | Type | Class#method | What it checks |
|---|------|--------------|----------------|
| 1 | Calculation | `BookingBOTest#calculatePricesMatchesSampleRowJaneDoe` | Party Room + birthday: 150.00 + 75.00 + 33.75 tax = 258.75 |
| 2 | Calculation | `BookingBOTest#calculatePricesRoomOnlyMatchesSampleRowBookClub` | Room only: Small Rec Room 60.00 + 9.00 tax = 69.00 |
| 3 | REST API | `BookingRestServiceTest#create_valid_returns201WithLocationAndCalculatedTotal` | Valid POST: 201, Location header, calculated total 258.75 |
| 4 | REST API | `BookingRestServiceTest#create_invalid_returns400WithFieldErrorsAndDoesNotSave` | Invalid POST: 400 with field errors, nothing saved |

The other tests are kept as extra tests, including the new ones for sprint 5: operating hours, overlap
(back to back allowed, edit does not clash with itself) in `BookingValidationBOTest`, double booking / operating
hours through REST in `BookingRestServiceTest` and GraphQL in `BookingGraphQLControllerTest`, and the search
and form submit in `BookingControllerTest`.

**Formatting**
- List: Add button and the search form on their own lines, aligned search box and buttons, readable column
  headers (Total Price, Actions) with a divider line, totals as `$0.00` right aligned, Yes/No for equipment and
  birthday, dates/times/buttons kept on one line, consistent small Details / Edit / Delete buttons.
- Add/edit: labels lined up with inputs of the same width, help text for the date and time formats and the
  operating hours / double booking rules, each error shown in red under its field, Submit and Back buttons side
  by side. The time pickers show 08:00-22:00 (`min`/`max`); the server still checks every rule.
- The booking pages still render and work if the CDN styles and scripts (Bulma, Font Awesome, jQuery) are
  blocked.

<!-- Claude (AI) 2026-12-16 Added the Open-Meteo weather section (API assignment) -->
### Open-Meteo Weather (API assignment)
The **Weather** page shows the daily weather forecast for the facility from the free
[Open-Meteo](https://open-meteo.com/) forecast API (no API key). The API is called **from Java on the server**
(not from the browser), the JSON is processed in Java and the result is shown with Thymeleaf.

**Where:** main menu > **Weather** (top level item), or `http://localhost:8080/weather`. There is also a
"Weather Forecast" quick link on the home page.

**What it does**
- The user enters the **number of days** (1-16, default 7) and clicks **Show forecast**. The form is sent with
  GET, e.g. `/weather?forecastDays=10`. The value is checked with Spring validation on `WeatherForecastForm`
  (`@NotNull`, `@Min(1)`, `@Max(16)`); an empty, out of range or non-numeric value shows the message in red
  under the field and Open-Meteo is not called.
- The location is fixed: the Sport and Rec Rentals facility, latitude 46.3912, longitude -63.7887, time zone
  America/New_York (constants in `WeatherForecastBO`).
- The page shows the location (and the grid point/elevation Open-Meteo used), a **summary** panel and a
  **daily table**: date, weather (text), high / low, chance of rain (%), precipitation, max wind, sunrise and
  sunset, with the units from the response. It ends with the "Weather data from Open-Meteo.com" attribution.

**Request URL** (built by `WeatherForecastBO.buildForecastUrl`; the base URL is `openmeteo.forecast.url` in
`application.properties` so it can be pointed at a test server, e.g.
`mvn spring-boot:run -Dspring-boot.run.arguments=--openmeteo.forecast.url=http://127.0.0.1:8099/v1/forecast`):

```
https://api.open-meteo.com/v1/forecast?latitude=46.3912&longitude=-63.7887&timezone=America%2FNew_York&forecast_days=7&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,precipitation_sum,sunrise,sunset,wind_speed_10m_max
```

**JSON processed** (`OpenMeteoForecastParser`, org.json). This is more complex than the pirate translator
example (one nested string): the response has nested objects, units and eight parallel arrays.

```json
{"latitude":46.395,"longitude":-63.79,"elevation":31.0,"timezone":"America/New_York","timezone_abbreviation":"EST",
 "daily_units":{"temperature_2m_max":"°C","precipitation_probability_max":"%","precipitation_sum":"mm","wind_speed_10m_max":"km/h",...},
 "daily":{"time":["2026-12-16","2026-12-17",...],
          "weather_code":[3,71,...],"temperature_2m_max":[-1.2,-0.4,...],"temperature_2m_min":[-6.8,-5.1,...],
          "precipitation_probability_max":[10,65,...],"precipitation_sum":[0.0,2.3,...],
          "sunrise":["2026-12-16T06:57",...],"sunset":["2026-12-16T15:13",...],"wind_speed_10m_max":[18.4,22.7,...]}}
```

- Top level: `latitude`, `longitude`, `elevation`, `timezone`, `timezone_abbreviation` (grid point shown on the page).
- `daily_units`: the units shown with the values (defaults °C, %, mm, km/h if a unit is missing).
- `daily`: **parallel arrays**. The `time` array decides the number of days; for each index `i` the parser
  reads index `i` of every other array into one `DailyForecast` (date, weatherCode, weatherDescription,
  maxTemp, minTemp, precipitationProbability, precipitationSum, sunrise, sunset, windSpeedMax). A JSON
  `null`, a missing array, an array shorter than `time` or a value that is not a number gives a null value
  (shown as "n/a") and a warning in the log instead of an error; a day whose date can not be read is skipped.
- Dates are formatted as `Wed Dec 16` and the ISO sunrise/sunset date-times (`2026-12-16T06:57`) as `6:57 AM`.
- **Weather code to text:** the WMO `weather_code` is converted by the `WeatherCode` enum (full WMO table):
  0 Clear sky, 1 Mainly clear, 2 Partly cloudy, 3 Overcast, 45/48 Fog / Depositing rime fog,
  51/53/55 Light/Moderate/Dense drizzle, 56/57 Light/Dense freezing drizzle, 61/63/65 Slight/Moderate/Heavy rain,
  66/67 Light/Heavy freezing rain, 71/73/75 Slight/Moderate/Heavy snow fall, 77 Snow grains,
  80/81/82 Slight/Moderate/Violent rain showers, 85/86 Slight/Heavy snow showers, 95 Thunderstorm,
  96/99 Thunderstorm with slight/heavy hail (null = "Not available", other codes = "Unknown weather (code n)").

**Summary** (`WeatherForecastBO.calculateSummary`, nulls skipped, ties go to the earlier day)

| Item | Calculation |
|------|-------------|
| Warmest day | day with the highest `temperature_2m_max` |
| Coldest day | day with the lowest `temperature_2m_min` |
| Wettest day | highest `precipitation_probability_max`, then the highest `precipitation_sum` ("No precipitation expected" if every day is 0) |
| Average high | average of the daily highs, 1 decimal |
| Rainy days | number of days with a chance of precipitation of 50% or more ("n of 7") |
| Total precipitation | sum of `precipitation_sum`, 1 decimal |

**Errors** (no stack trace on the page; each one is logged by `OpenMeteoService`): Open-Meteo can not be
reached (connection refused, time out), an HTTP status other than 200, an Open-Meteo error response
(`{"error":true,"reason":"..."}`, the reason is shown), a response that is not JSON or has no daily data.
The page shows a friendly message in a red box, e.g. "The weather service (Open-Meteo) could not be reached.
Please try again later."

**Classes**

| Class | Purpose |
|-------|---------|
| `controllers/WeatherController` | `GET /weather`: validates the form, calls the service, puts the forecast or the error message in the model |
| `service/OpenMeteoService` | builds the URL, sends the GET with `java.net.http.HttpClient` (time outs; gives the status and error body, which `CisUtilityNetwork.connectToApi` does not), parses, adds the summary |
| `bo/OpenMeteoForecastParser` | reads the JSON (nested objects, units, parallel arrays, nulls, error responses) |
| `bo/WeatherForecastBO` | facility constants, URL, days validation, date/time formats, summary calculations |
| `bo/WeatherCode` | WMO weather code to text |
| `entity/WeatherForecast`, `DailyForecast`, `ForecastSummary`, `WeatherForecastForm` | forecast, one day, summary, page input |
| `exception/WeatherForecastException` | friendly error message (+ technical cause for the log) |
| `templates/weather/forecast.html` | the page (works without the CDN styles/scripts) |

**Unit tests** (`mvn test`, no internet needed): `OpenMeteoForecastParserTest` (parses the saved realistic
sample `src/test/resources/openmeteo/forecast_7_days.json`: number of days, values matched by index, weather
text, date/sunrise formats, units; `forecast_with_nulls.json` for nulls/short/missing arrays; error, malformed
and empty responses), `WeatherCodeTest` (every WMO code), `WeatherForecastBOTest` (URL, days 1-16, formats,
summary calculations), `WeatherForecastFormValidationTest`, `OpenMeteoServiceTest` (a small local JDK HTTP
server stands in for Open-Meteo: request query, 200, 400 with reason, 500, malformed JSON, closed port) and
`WeatherControllerTest` (MockMvc with a mocked service: default 7 days, validation errors, friendly error).
`android-json` is excluded from `spring-boot-starter-test` in `pom.xml` so the tests use the same `org.json`
library as the application.

The existing browser (JavaScript) Open-Meteo call on the Booking API Client page (Sprint 4) is separate and
unchanged.
