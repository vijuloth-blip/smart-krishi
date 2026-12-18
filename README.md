# Smart Krishi

Responsive farmer mobile web app and desktop FPO portal based on the Smart Krishi Platform Blueprint.

## Blueprint screens

- Farmer mobile home: multi-year revenue and expense summary, active crops, and market-trend entry point.
- Desktop dashboard: revenue, expenses, net profit, acreage, multi-year financial chart, mandi forecast panel, and long-term crop history.
- Crop history: multi-season crop records, land parcels, acreage, sowing and harvest dates.
- Expense & Revenue: crop-linked cost and harvest-sale records.
- Market Trends: AGMARKNET / e-NAM mandi prices and crop-demand forecast area.
- Soil & Weather: parcel soil profile, crop calendar, weather alert area, and scheme/advisory hub.
- Reports: multi-year revenue, expense, profit, and downloadable/printable statements.
- Farmer profile: land parcel and survey details with N-P-K, pH, soil type, and irrigation.
- FPO/admin oversight: aggregate farmer, farm, crop, expense, and sales totals.

## Run locally

- Backend: open `backend/` as a Maven project with Java 21 and run `com.smartkrishi.SmartKrishiApplication`.
- Frontend: from `frontend/`, run `npm install` then `npm start`; open `http://localhost:4200`.
- Configure database credentials through environment variables or local Spring settings. Never commit passwords or database URLs containing passwords.

## Administrator access

Set `SMARTKRISHI_ADMIN_EMAIL` and `SMARTKRISHI_ADMIN_PASSWORD` in the backend environment before startup. Use a unique password of at least 12 characters. Optional `SMARTKRISHI_ADMIN_NAME` and `SMARTKRISHI_ADMIN_PHONE` set the display name and phone. Startup creates an administrator when the email is unused, or resets the password for an existing administrator with that email. It will not promote a farmer account. While both bootstrap variables are set, startup removes past successful admin sign-in activity records; failed attempts are not recorded. Remove the bootstrap variables after confirming the administrator can sign in.

## Provider connections

The farmer portal contains Market & Mandi Trends and next-season crop guidance. Daily government prices require `DATA_GOV_IN_API_KEY` in the Render service after the dataset API is enabled. Advisory and local price records are published by authorized staff with source details; the interface does not insert sample prices or weather alerts.
# Sign-in and data provider setup

The farmer portal supports email OTP and SMS/WhatsApp OTP. Staff sign-in requires their password plus one of those OTP channels. Configure delivery secrets in the Render service environment; do not commit them to GitHub.

Email delivery variables: `SMTP_HOST`, `SMTP_PORT` (usually `587`), `SMTP_USERNAME`, `SMTP_PASSWORD`, `SMTP_AUTH=true`, `SMTP_STARTTLS=true`, and `SMARTKRISHI_MAIL_FROM`.

SMS/WhatsApp delivery variables: `TWILIO_ACCOUNT_SID`, `TWILIO_AUTH_TOKEN`, and `TWILIO_VERIFY_SERVICE_SID`. Enable the selected channels in the Twilio Verify service. Phone numbers should include country code (for example, `+91...`).

Market rates are shown only when the enabled AGMARKNET/data.gov.in API is configured using `DATA_GOV_IN_API_KEY`. Without the key, the market page says the feed is unavailable and does not insert sample prices. Advisories are published by authorized staff; crop guidance is labelled indicative and is not a live weather forecast.

The bootstrap administrator is provisioned from `SMARTKRISHI_ADMIN_EMAIL`, `SMARTKRISHI_ADMIN_PASSWORD`, and optionally `SMARTKRISHI_ADMIN_EMPLOYEE_ID` / `SMARTKRISHI_ADMIN_PHONE`. Use a new strong password and rotate any password previously exposed in logs or screenshots.
