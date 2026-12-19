# Smart Krishi

Responsive farmer mobile web app and desktop FPO portal based on the Smart Krishi Platform Blueprint.

## Blueprint screens

- Farmer mobile home: multi-year revenue and expense summary, active crops, and market-trend entry point.
- Desktop dashboard: revenue, expenses, net profit, acreage, multi-year financial chart, mandi forecast panel, and long-term crop history.
- Crop history: multi-season crop records, land parcels, acreage, sowing and harvest dates.
- Expense & Revenue: crop-linked cost and harvest-sale records.
- Market Trends: daily AGMARKNET mandi observations, with ₹/quintal values and converted ₹/kg values.
- Soil & Weather: parcel soil profile, crop calendar, weather alert area, and scheme/advisory hub.
- Reports: multi-year revenue, expense, profit, and downloadable/printable statements.
- Farmer profile: land parcel and survey details with N-P-K, pH, soil type, and irrigation.
- FPO/admin oversight: aggregate farmer, farm, crop, expense, and sales totals.

## Run locally

- Backend: open `backend/` as a Maven project with Java 21 and run `com.smartkrishi.SmartKrishiApplication`.
- Frontend: from `frontend/`, run `npm install` then `npm start`; open `http://localhost:4200`.
- Configure database credentials through environment variables or local Spring settings. Never commit passwords or database URLs containing passwords.

## Android app and updates

- The UI is JavaScript and the API is Spring Boot/Java. The Android app uses Capacitor to display the same responsive farmer/admin app at `https://namma-raitha-zspv.onrender.com`.
- Render deploys updates from `main`. The installed app loads the currently deployed site, so web changes appear the next time it opens online. Each push to `main` also builds an installable debug APK and an unsigned release AAB in GitHub Actions; download them from the run's Artifacts section. The AAB needs a signing key before it can be submitted to Google Play. See [`mobile/README.md`](mobile/README.md) for local build instructions.

## Administrator access

Set `SMARTKRISHI_ADMIN_EMAIL` and `SMARTKRISHI_ADMIN_PASSWORD` in the backend environment before startup. Use a unique password of at least 12 characters. Optional `SMARTKRISHI_ADMIN_NAME` and `SMARTKRISHI_ADMIN_PHONE` set the display name and phone. Startup creates an administrator when the email is unused, or resets the password for an existing administrator with that email. It will not promote a farmer account. While both bootstrap variables are set, startup removes past successful admin sign-in activity records; failed attempts are not recorded. Remove the bootstrap variables after confirming the administrator can sign in.

## Provider connections

The farmer portal contains Market & Mandi Trends and next-season crop guidance. Government mandi observations are daily, not live streaming quotes. Access requires the AGMARKNET dataset API to be enabled on data.gov.in and `DATA_GOV_IN_API_KEY` in the Render service. Each official price is shown per quintal and divided by 100 for a per-kilogram comparison. Mandi records cover reported agricultural commodities; retail planting-seed packet prices are not in this feed and must be added as sourced staff-verified local rates. Advisory and local price records are published by authorized staff with source details; the interface does not insert sample prices or weather alerts.

The market location picker uses the monthly Local Government Directory hierarchy for states, districts, sub-districts, villages, and listed PIN codes. Karnataka also shows hobli and village names from the Karnataka SUJALA location directory. AGMARKNET records are market/district observations and may not be available at village or PIN-code level.

## Site and app languages

The website and Android app offer English and all 22 languages in India's Eighth Schedule. A language choice is saved to the farmer's account and device, and the same interface translation is used in the web portal and installed app. Interface text is translated through BHASHINI's English-to-Indian-language service on the server; user-entered names, account details, and farm records are excluded from translation requests. Add `BHASHINI_INFERENCE_API_KEY` in the Render service's Environment settings to enable translation. The key must stay server-side and must not be put in the APK or source control. Without that provider key, language choices are retained but translated text remains in English.
# Sign-in and data provider setup

Farmers and staff sign in using the email address registered to their account and a password. OTP and two-factor sign-in are disabled. New farmer accounts choose a password of at least 12 characters during registration. Staff passwords are set when the Super Admin provisions the staff account. Existing farmers who cannot sign in because their account predates password registration can ask an administrator to reset it from **Admin → Farmer Accounts → Edit**, then sign in with the updated password. Failed sign-in attempts are rate-limited.

Market rates are shown only when the enabled AGMARKNET/data.gov.in API is configured using `DATA_GOV_IN_API_KEY`. The market page shows the latest returned daily records, their published date, and prices per quintal and per kilogram; it does not invent rates. If the API is unavailable or not enabled, the page reports that state. Advisories are published by authorized staff; crop guidance is labelled indicative and is not a live weather forecast.

The bootstrap administrator is provisioned from `SMARTKRISHI_ADMIN_EMAIL`, `SMARTKRISHI_ADMIN_PASSWORD`, and optionally `SMARTKRISHI_ADMIN_EMPLOYEE_ID` / `SMARTKRISHI_ADMIN_PHONE`. Use a new strong password and rotate any password previously exposed in logs or screenshots.
