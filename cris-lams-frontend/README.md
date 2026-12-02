# CRIS Land Asset Management: Angular frontend

Frontend for the LAMS Spring Boot backend. It covers sign-in, an overview dashboard, Land Assets,
Vacant Land, Encroachments, Acquisitions, Documents (upload, preview, download) and Employee management.

## Run it

You need Node 20.19 or newer (Node 22 is fine) and your backend running on port 8080.

```bash
npm install
npm start
```

Open http://localhost:4200 and sign in with `crisadmin`.

`npm start` forwards every `/api` call to `http://localhost:8080` through `proxy.conf.json`,
so you do not need to set up CORS on the backend while developing.

## Build for production

```bash
npm run build
```

The output is in `dist/cris-lams-frontend/browser`. Serve it from the same host as the API, or change
`API` in `src/app/core/api-base.ts` to the full API address and enable CORS on the backend.

## Where things are

```
src/app/
  core/       auth, JWT interceptor, route guards, API helper, formatting
    resources.ts   field lists for Land Assets, Encroachments, Vacant Land, Acquisitions
  layout/     sidebar and top bar
  pages/      login, dashboard, resource-page (shared list/form screen), documents, employees
  shared/     icons, toast messages
```

## Matching it to your backend

Four modules (Land Assets, Encroachments, Vacant Land, Acquisitions) share one screen that is driven by
`src/app/core/resources.ts`. The field names there follow your entity fields. If your request DTOs use
different names, edit the `key` of the field. Set `canUpdate` or `canDelete` to `false` for a module
whose backend has no PUT or DELETE yet, and those buttons disappear.

Things the app assumes, and where to change them:

| Assumption | Where |
| --- | --- |
| Login returns a token as `token`, `accessToken`, `access_token` or `jwt` | `core/auth.service.ts` |
| Roles come from the login response or the token, as `ADMIN`, `OFFICER`, `VIEWER` (with or without `ROLE_`) | `core/auth.service.ts` |
| Related records are sent as `landAssetId`, `landAcquisitionId`, `encroachmentId` | `core/resources.ts`, `pages/documents.ts` |
| New employees are posted with `username, password, fullName, email, designationId` plus the role sent as `role`, `roleName` and `roles` | `pages/employees.ts` |
| Employee status is changed with `PATCH /api/users/{id}/status` and `{ "status": "ACTIVE" or "INACTIVE" }` | `pages/employees.ts` |
| The status, unit and category values are free text with suggestions, because your backend decides the accepted values | `core/resources.ts` |

If a role cannot be found in the login response, every screen stays visible and your backend still
allows or refuses each call.

The sidebar lists Wayleaves, GIS and boundaries, and LSPS reports as "Coming next". When you build those
modules, add a route in `app.routes.ts` and, for a standard list screen, one entry in `resources.ts`.

The token is kept in `sessionStorage`, so closing the tab signs the user out.

## Map and boundaries (GIS)

Page: `/gis-map` (menu: Map and boundaries). Needs the GIS backend module and PostGIS.
After copying the files, run `npm install` once (adds Leaflet), then `npm start`.
Map tiles load from OpenStreetMap (Street) and Esri (Satellite), so the browser needs internet access.

## Wayleaves and LSPS reports

- `/wayleaves`: list, add, edit, delete wayleaves. A filter shows active wayleaves expiring in 30, 60 or 90 days.
- `/lsps-reports`: the four LSPS reports. View, search, sort, and download Excel or PDF. Every action calls the backend, which calls LSPS fresh.
- Documents can now be linked to a wayleave, and filtered by wayleave.
