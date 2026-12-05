# OfferMap Production Operations, Monitoring & Disaster Recovery Runbook

## 1. Environment & Secret Management
- Required backend secrets (never commit `.env` or set in Dockerfile):
  - `SPRING_PROFILES_ACTIVE=prod`
  - `MONGODB_URI` (MongoDB Atlas SRV connection string with TLS enabled and least-privilege DB user)
  - `JWT_SECRET` (cryptographically random >= 32 bytes; must differ from dev secret or startup aborts via `ProductionConfigValidator`)
  - `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET`
  - `CORS_ALLOWED_ORIGINS` (exact production Vercel/custom domains only)
  - `FRONTEND_URL`
  - `ADMIN_BOOTSTRAP_EMAIL`, `ADMIN_BOOTSTRAP_PASSWORD` (rotate/unset after initial `PLATFORM_ADMIN` bootstrap)
- Seed Safety:
  - `app.seed.dev-data` defaults to `false`. `ProductionConfigValidator` aborts startup if `app.seed.dev-data=true` under the `prod` profile.

## 2. Database Backup & Recovery (MongoDB Atlas)
- **Automated Backups**: Enable Atlas Continuous Cloud Backup (M10+) or scheduled daily snapshots on M0/M2/M5 before promotion to paid traffic, retaining >= 7 daily snapshots.
- **Logical Export (Pre-Migration / Ad-hoc Backup)**:
  ```bash
  mongodump --uri="$MONGODB_URI" --archive=offermap-$(date +%Y%m%d-%H%M).gz --gzip
  ```
- **Point-in-Time / Archive Restore**:
  ```bash
  mongorestore --uri="$TARGET_MONGODB_URI" --archive=offermap-YYYYMMDD-HHMM.gz --gzip --nsInclude="offermap.*"
  ```
- **Index Verification**: After restore, verify all `2dsphere` (`shops.geoLocation`, `malls.geoLocation`) and compound indexes exist (`auto-index-creation: true` creates missing code-defined indexes on boot).

## 3. Health Checks, Observability & Alerting
- **Liveness / DB Readiness Probe**: `GET /api/v1/health` (returns HTTP `200` `UP` when MongoDB `ping` succeeds; HTTP `503` `DOWN` otherwise, without exposing internal exceptions).
- **Actuator**: `GET /actuator/health` and `GET /actuator/info` (`show-details: never`).
- **Correlation Tracing**: Every HTTP request receives/propagates `X-Request-Id` (`MdcCorrelationFilter`), included in structured backend logs as `requestId=<id>`.
- **Recommended Alerts**:
  - `GET /api/v1/health` non-200 for >= 2 consecutive checks (1 min)
  - 5xx response rate > 1% over 5 min window
  - Auth 429 burst spikes (`RateLimitingFilter`) or `REFRESH_TOKEN_REUSE_DETECTED` entries in `audit_logs`

## 4. Deployment Rollback & Incident Response
1. **Frontend (Vercel)**: Roll back to previous immutable deployment from Vercel Deployments dashboard in < 30s.
2. **Backend (Render)**: Trigger Instant Rollback in Render to prior verified Docker image tag. Ensure `server.shutdown: graceful` allows up to 20s for in-flight requests to drain cleanly.
3. **JWT Secret Compromise**:
   - Rotate `JWT_SECRET` in Render environment and redeploy (invalidates all active access & refresh JWTs).
   - Revoke stored tokens in `refresh_tokens` collection (`db.refresh_tokens.updateMany({}, { $set: { revoked: true } })`).
4. **Cloudinary / SMTP Credential Leak**: Rotate API key/secret in provider dashboard, update Render env vars, and restart service.
