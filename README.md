# ShopSphere – Advanced E-commerce Platform

A full-stack Java E-commerce web application built with **Java 17, Spring Boot 3.2, Spring Security (JWT + RBAC), Spring Data JPA, MySQL 8, ReactJS (Vite + Bootstrap 5), Redis Caching, Docker, and GitHub Actions CI/CD**.

## Default Demo Accounts (Auto-Seeded on First Launch)
- **Admin**: `admin@shopsphere.com` / `Admin@123`
- **Customer**: `customer@shopsphere.com` / `Customer@123`
- **Demo Coupons**: `WELCOME10` (10% off above Rs. 1,000) and `SAVE500` (Rs. 500 flat off above Rs. 2,500)

## Quick Start (Local Development)
1. Ensure **Java 17+**, **Maven 3.9+**, **Node.js 18+**, and **MySQL 8** are installed.
2. Update MySQL username/password in `backend/src/main/resources/application.properties` (defaults: `root` / `root`).
3. Start the backend:
   ```bash
   cd backend
   mvn spring-boot:run
   ```
   Spring Boot automatically creates the `shopsphere` database, tables, demo users, categories, products, and coupons.
4. Start the frontend in a second terminal:
   ```bash
   cd frontend
   npm install
   npm run dev
   ```
5. Open `http://localhost:5173` in your browser.

## Quick Start (Docker Compose - Includes MySQL & Redis)
```bash
docker compose up --build
```
Then open `http://localhost:3000`.
