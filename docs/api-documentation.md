# OfferMap API Documentation

Base URL: `/api/v1`  
Interactive Swagger UI: `/swagger-ui.html` (OpenAPI JSON at `/v3/api-docs`)

## Authentication
- `POST /auth/register` — Register (`CUSTOMER`, `INDEPENDENT_RETAILER`, `ORGANIZATION_ADMIN`, `MALL_ADMIN`)
- `POST /auth/login` — Email & password login, returns JWT access & refresh tokens
- `POST /auth/refresh` — Rotate refresh token
- `POST /auth/logout` — Revoke refresh token
- `GET /auth/me` — Current authenticated user profile
- `POST /auth/forgot-password` / `POST /auth/reset-password` — Password recovery

## Locations & Categories
- `GET /locations/cities` — Supported cities and Nashik area coordinates
- `GET /categories` — Active offer categories
- `POST /categories`, `PUT /categories/{id}` — Admin category management

## Shops, Organizations & Branches
- `GET /shops/nearby?latitude=&longitude=&radius=5&city=&area=&page=0&size=12` — MongoDB `$geoNear` nearby verified shops
- `POST /shops`, `GET /shops/my`, `GET /shops/{id}`, `PUT /shops/{id}`, `POST /shops/{id}/submit-verification`
- `POST /organizations`, `GET /organizations/my`, `GET /organizations/{id}`, `PUT /organizations/{id}`
- `POST /organizations/{id}/branches`, `GET /organizations/{id}/branches`
- `POST /organizations/{id}/members`, `GET /organizations/{id}/members`
- `GET /branches/my`, `GET /branches/{id}`, `PUT /branches/{id}`
- `POST /branches/{id}/managers`, `GET /branches/{id}/managers`, `DELETE /branches/{id}/managers/{staffId}`
- `POST /branches/invitations/accept`

## Offers & MongoDB Geospatial Discovery
- `GET /offers/nearby?latitude=&longitude=&radius=5&category=&discountType=&q=&sort=nearest&page=0&size=12`
- `GET /offers`, `GET /offers/featured`, `GET /offers/{id}`, `POST /offers/{id}/track`
- `POST /shops/{id}/offers`, `POST /branches/{id}/offers`, `GET /shops/{id}/offers`, `GET /branches/{id}/offers`
- `GET /offers/my`, `PUT /offers/{id}`, `PATCH /offers/{id}/status`

## Malls & Mall-Wide Promotions
- `POST /malls`, `GET /malls`, `GET /malls/my`, `GET /malls/{id}`, `PUT /malls/{id}`
- `POST /malls/{id}/shops`, `GET /malls/{id}/shops`
- `POST /malls/{id}/offers`, `GET /malls/{id}/offers`

## Favorites, Reports, Analytics & Admin
- `POST /favorites`, `GET /favorites`, `DELETE /favorites/{offerId}`
- `POST /reports`
- `GET /analytics/retailer`, `GET /analytics/organization/{orgId}`, `GET /analytics/mall/{mallId}`
- `GET /admin/dashboard`, `GET /admin/verification/pending`
- `PATCH /admin/shops/{id}/verify`, `PATCH /admin/organizations/{id}/verify`, `PATCH /admin/malls/{id}/verify`
- `GET /admin/offers`, `PATCH /admin/offers/{id}/moderate`
- `GET /admin/users`, `PATCH /admin/users/{id}/status`
- `GET /admin/reports`, `PATCH /admin/reports/{id}`, `GET /admin/audit-logs`
