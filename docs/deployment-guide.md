# OfferMap Production Deployment Guide

## 1. MongoDB Atlas Setup
1. Create a free or dedicated cluster in **MongoDB Atlas**.
2. Under **Database Access**, create a dedicated app user with `readWrite` permissions on the `offermap` database.
3. Under **Network Access**, allow access from your Render outbound IPs (or `0.0.0.0/0` if using dynamic Render free/starter IPs).
4. Copy the SRV connection string:
   ```
   mongodb+srv://<username>:<password>@<cluster>.mongodb.net/offermap?retryWrites=true&w=majority
   ```
5. `2dsphere` geospatial indexes and default marketplace categories are created automatically on first backend startup.

## 2. Cloudinary Setup (Image Uploads)
1. Create a Cloudinary account and obtain `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, and `CLOUDINARY_API_SECRET`.
2. Configure these on Render so uploaded shop logos and offer banners persist across container restarts.

## 3. Backend Deployment on Render
1. Push the repository to GitHub (`.env` is gitignored — never commit `.env`).
2. Create a **Web Service** on Render from the GitHub repo (or import `render.yaml` as a Blueprint).
   - **Root Directory:** `backend`
   - **Runtime:** Docker (`backend/Dockerfile`)
   - **Health Check Path:** `/api/v1/health`
3. Set required environment variables in Render:
   - `SPRING_PROFILES_ACTIVE=prod`
   - `MONGODB_URI=<your MongoDB Atlas SRV URI>`
   - `MONGO_INITDB_DATABASE=offermap`
   - `JWT_SECRET=<cryptographically random >=32-char secret>`
   - `CORS_ALLOWED_ORIGINS=https://your-app.vercel.app`
   - `FRONTEND_URL=https://your-app.vercel.app`
   - `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET`
   - Optional initial admin bootstrap (runs only once if no `PLATFORM_ADMIN` exists): `ADMIN_BOOTSTRAP_EMAIL`, `ADMIN_BOOTSTRAP_PASSWORD`
4. Verify deployment at `https://<your-render-service>.onrender.com/api/v1/health`.

## 4. Frontend Deployment on Vercel
1. Import the GitHub repo into **Vercel**.
2. Set **Root Directory** to `frontend`.
3. Framework preset: **Vite** (`npm run build`, output directory `dist`).
4. Add Environment Variable in Vercel:
   - `VITE_API_BASE_URL=https://<your-render-service>.onrender.com/api/v1`
5. Deploy — `frontend/vercel.json` handles SPA client routing rewrites, security headers, and static asset caching.

## 5. Post-Deploy Verification
1. Open your Vercel URL and verify categories load on the landing page.
2. Sign in with your bootstrapped `PLATFORM_ADMIN` account (remove `ADMIN_BOOTSTRAP_PASSWORD` after initial login if desired).
3. Register a test shop, verify it from `/admin/dashboard`, publish an offer, and confirm it appears on `/explore` and `/map`.
