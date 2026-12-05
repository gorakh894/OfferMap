# OfferMap Architecture

## Architectural Style
OfferMap is structured as a **modular monolith** using Spring Boot 3 (Java 21) on the backend and a React + TypeScript + Vite PWA on the frontend, backed by **MongoDB** (with MongoDB Atlas support for cloud deployments).

## Backend Modules (`com.offermap`)
- `config` — Security, CORS, OpenAPI, MongoDB `2dsphere` index setup, Cloudinary/local image storage services, and dev seeding.
- `auth` — Registration, login, JWT access tokens, refresh token rotation, logout, and password reset.
- `user` — User profile management, preferences, and account status.
- `organization` — Retail chain management and organization member invitations.
- `branch` — Branch creation, editing, and branch manager assignments.
- `shop` — Independent retailers, mall stores, verification submission, GeoJSON location, and nearby shop discovery.
- `mall` — Shopping mall profiles, internal stores, and mall-wide promotions (`mall_offers`).
- `offer` — Shop/branch offer lifecycle (`DRAFT`, `ACTIVE`, `PAUSED`, `EXPIRED`, `REJECTED`), scheduled expiry, and MongoDB `$geoNear` nearby discovery.
- `category` — Marketplace categories, default startup initialization, and admin management.
- `location` — City/area metadata and coordinate presets.
- `analytics` — Retailer, organization, mall, and platform engagement metrics (views & directions clicks; never mislabeled as confirmed sales).
- `favorite` — Customer saved offers.
- `notification` — In-app notifications and dev-friendly SMTP email service.
- `admin` — Verification workflows, offer moderation, reports, user suspension, and audit logs.
- `common` / `exception` — Standardized `ApiResponse<T>`, `PageResponse<T>`, and global exception handling.
