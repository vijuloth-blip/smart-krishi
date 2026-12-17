# SMART KRISHI – Farmer Expense and Crop Management System

## Technology Stack
- **Backend**: Java 21, Spring Boot 3.3.4, Spring Data JPA, Maven (IntelliJ IDEA)
- **Frontend**: Node.js + Express, AngularJS 1.8.2, HTML5, CSS3 (Bootstrap 5), JavaScript, TypeScript (`models.ts`), Chart.js
- **Database**: MySQL 8.x (MySQL Workbench)

## How to Run
1. **Backend (IntelliJ IDEA)**:
   - Open `backend/` as a Maven project (Java 21).
   - Check MySQL username/password in `backend/src/main/resources/application.properties`.
   - Run `com.smartkrishi.SmartKrishiApplication` (port `8080`).
2. **Frontend (Node.js Command Line - Auto Opens Browser)**:
   ```powershell
   cd SMART_KRISHI\frontend
   npm.cmd install
   npm.cmd start
   ```
   Your browser will automatically open **`http://localhost:4200`**.

## Deploy to Render
The repository includes a Render Blueprint and Dockerfile. The Blueprint creates a Render project named **Namma Raitha**, serves the frontend and Spring Boot API together, and connects a PostgreSQL database.

To deploy it, connect the GitHub repository to Render and create a Blueprint from `render.yaml`. The included configuration uses Render's free web service and free Postgres plan for a demo. Free Postgres expires after 30 days; after the 14-day upgrade period, Render deletes its data. Do not use this plan for important farmer records. Choose a paid database plan for persistent data.

To use an external PostgreSQL provider such as Neon, set `SPRING_DATASOURCE_URL` on the Render web service to the provider's JDBC URL. Keep credentials in Render environment settings, not in the repository. The Render database settings remain as a fallback if this variable is removed.

