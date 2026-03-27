# Render Backend Deployment

## Recommended Service Type
Use a **Docker Web Service** on Render with the backend repository root set to the project root of this repo.

## Root Directory
`backend`

## Port Binding
The application binds to Render's `PORT` environment variable automatically through:
- `server.port=${PORT:${APP_SERVER_PORT:8080}}`

## Build / Start Strategy
If you deploy with Docker, Render uses:
- `backend/Dockerfile`

No separate Render build command or start command is required for Docker deployment.

## Required Environment Variables
Set these in Render before the first deploy:
- `APP_DB_URL`
- `APP_DB_USERNAME`
- `APP_DB_PASSWORD`
- `APP_JWT_SECRET`
- `ADMIN_BASIC_AUTH_USERNAME`
- `ADMIN_BASIC_AUTH_PASSWORD`

## Recommended Environment Variables
- `APP_ALLOWED_ORIGINS`
- `APP_OTP_STORE_TYPE=in-memory`
- `APP_LOG_LEVEL=INFO`
- `FIREBASE_PROJECT_ID`
- `FIREBASE_SERVICE_ACCOUNT_JSON_BASE64`

## Firebase on Render
Preferred approach:
1. Download the Firebase Admin SDK JSON file
2. Base64 encode the file contents
3. Store the encoded value in Render as `FIREBASE_SERVICE_ACCOUNT_JSON_BASE64`
4. Optionally set `FIREBASE_PROJECT_ID`

This avoids mounting an untracked credentials file in the Render container.

## Supabase Notes
Use the pooled or direct PostgreSQL connection string supplied by Supabase. Ensure SSL requirements are included in `APP_DB_URL` when needed.

## Health Check
Suggested health path:
- `/api/health`

## Internal Admin Endpoints
Internal admin APIs under `/api/internal/**` use Basic Auth. Make sure the admin frontend or internal tooling uses the same `ADMIN_BASIC_AUTH_USERNAME` and `ADMIN_BASIC_AUTH_PASSWORD` values configured in Render.
