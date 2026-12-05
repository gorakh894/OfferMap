# OfferMap Database Design (MongoDB)

## Overview
OfferMap uses **MongoDB** as its single primary database (local MongoDB or MongoDB Atlas via `MONGODB_URI`), configured through Spring Data MongoDB with `auto-index-creation: true` and startup index verification in `MongoConfig`.

## Collections
1. `users` — Customers, independent retailers, organization admins, branch managers, mall admins, platform admins (`email` unique index, `role`, `status`, `resetToken`).
2. `refresh_tokens` — Hashed refresh tokens (`tokenHash` unique index, `userId`).
3. `organizations` — Retail chains owned by `ORGANIZATION_ADMIN` (`slug` unique index, `ownerId`, `verificationStatus`).
4. `organization_members` — Organization team memberships and invitations (compound unique index on `organizationId` + `invitedEmail`).
5. `malls` — Shopping malls with GeoJSON `Point` field `location` (`2dsphere` index) and compound `city` + `area` index.
6. `shops` — Physical stores (`INDEPENDENT`, `BRANCH`, `MALL_STORE`) with GeoJSON `Point` field `location` (`2dsphere` index) and compound `city` + `area` + `verificationStatus` + `active` index.
7. `shop_staff` — Branch managers and store staff assigned to a specific physical shop (compound unique index on `shopId` + `invitedEmail`).
8. `categories` — Offer categories (`name` and `slug` unique indexes).
9. `offers` — Shop/branch-specific deals (`shopId`, `categoryId`, `status`, `moderationStatus`, `startDate`, `expiryDate` indexes).
10. `mall_offers` — Mall-wide promotions managed separately from individual shop offers.
11. `favorites` — Customer saved offers (compound unique index on `userId` + `offerId`).
12. `offer_views` — Engagement tracking (`VIEW`, `DIRECTIONS_CLICK`, `SHOW_IN_SHOP`), distinct from purchases.
13. `reports` — Customer/user flags against offers, shops, or malls.
14. `notifications` — User notifications (`userId` + `read` + `createdAt` compound index).
15. `audit_logs` — Immutable log of sensitive admin, verification, moderation, and security operations.

## Geospatial Indexing (`2dsphere`)
Both `shops.location` and `malls.location` store Spring Data `GeoJsonPoint(longitude, latitude)` indexed with `2dsphere` (`@GeoSpatialIndexed(type = GeoSpatialIndexType.GEO_2DSPHERE)`). Nearby shop and offer discovery executes MongoDB `$geoNear` (`spherical: true`, `Metrics.KILOMETERS`) for accurate Earth-surface distance calculation and server-side pagination.
