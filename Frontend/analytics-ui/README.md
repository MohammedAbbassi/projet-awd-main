# Analytics Frontend

Independent Next.js application for the Analytics microservice.

- Browser URL: http://localhost:3002
- API base URL: http://localhost:8080 (shared API Gateway)
- Analytics routes: /analytics/**, /reports/**, /dashboards/**, /metrics/**
- Authentication: uses the platform session and forwards the Keycloak access token through the shared API client. Demo tokens are not accepted for live Analytics data.

Run locally with npm ci, then set NEXT_PUBLIC_API_URL=http://localhost:8080 and run npm run dev.

The root route redirects to /app/analytics. This app is separate from
Frontend/startup-builder-ui; both frontends call the same Gateway and do not
call backend service ports directly.
