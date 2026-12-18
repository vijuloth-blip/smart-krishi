# Smart Krishi / Namma Raitha

Farmer crop, farm, expense, sales, and profitability management for phone and desktop browsers. The same responsive web app provides the mobile-friendly interface; this repository does not contain a separate native Android or iOS application.

## Run locally

- Backend: open `backend/` as a Maven project with Java 21 and run `com.smartkrishi.SmartKrishiApplication`.
- Frontend: from `frontend/`, run `npm install` then `npm start`; open `http://localhost:4200`.
- Configure the database and credentials through local environment variables or the Spring configuration files. Never commit passwords or database URLs containing passwords.

## Create the first administrator

The public registration flow is for farmer accounts. Set `SMARTKRISHI_ADMIN_EMAIL` and `SMARTKRISHI_ADMIN_PASSWORD` in the backend environment before startup. Use a unique password of at least 12 characters. Optional `SMARTKRISHI_ADMIN_NAME` and `SMARTKRISHI_ADMIN_PHONE` values set the display name and phone. Startup creates an admin only when that email is unused and stores a BCrypt password hash. It will not promote a farmer account. Remove the bootstrap variables after the account is created.

## Blueprint features

Farm plots support survey numbers, soil N-P-K and pH, irrigation, and location details. Crop, expense, and sales screens have relevant search and filters. Sales track grade and payment status; dashboards and reports summarize revenue, expenses, profit, and profit per acre over five calendar years. Reports can be printed or saved as PDF from the browser. Crop choices cover millets, pulses, oilseeds, spices, specialty grains, horticulture, and medicinal/aromatic crops.

Live mandi prices, weather alerts, SMS/OTP delivery, and government scheme data require provider/API configuration. The current project records farm, crop, and financial history but does not include live integrations or offline synchronization.
