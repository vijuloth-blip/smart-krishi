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

## Create the first administrator

Set `SMARTKRISHI_ADMIN_EMAIL` and `SMARTKRISHI_ADMIN_PASSWORD` in the backend environment before startup. Use a unique password of at least 12 characters. Optional `SMARTKRISHI_ADMIN_NAME` and `SMARTKRISHI_ADMIN_PHONE` set the display name and phone. Startup creates an admin only when that email is unused and stores a BCrypt hash. It will not promote a farmer account. Remove the bootstrap variables after the account is created.

## Provider connections

The screens require official provider configuration before they can show live information. AGMARKNET / e-NAM rates and forecast, local weather and pest alerts, government scheme updates, SMS/OTP, multilingual content, receipt storage, and offline edit synchronization are not connected in this repository. The interface labels unavailable feeds and does not display sample figures as live data.
