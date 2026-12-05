# OfferMap Setup Guide

## Prerequisites

- Java 21+ (`java -version`)
- Maven 3.9+ (`mvn -version`)
- Node.js 20+ & npm (`node -v`)
- MongoDB 7+ locally (`mongodb://localhost:27017/offermap`) or a MongoDB Atlas cluster (`MONGODB_URI`)

## 1. Environment Variables

Copy `.env.example` to `.env` in the repository root and set `MONGODB_URI` (local or Atlas), `JWT_SECRET`, and optional Cloudinary/SMTP settings.

## 2. Start MongoDB (if using Docker)

```bash
docker compose up -d
```

Or use your local MongoDB Windows/Linux service listening on port `27017`.

## 3. Start Backend

```bash
cd backend
mvn spring-boot:run
```

The backend runs on `http://localhost:8080`, creates MongoDB indexes automatically, initializes default categories, and seeds Nashik pilot data when `SPRING_PROFILES_ACTIVE=dev`.

## 4. Start Frontend

```bash
cd frontend
npm install
npm run dev
```

The frontend runs on `http://localhost:5173` and proxies `/api` requests to `http://localhost:8080`.

## 5. Run Tests

Backend:
```bash
cd backend
mvn test
```

Frontend:
```bash
cd frontend
npm test
```
