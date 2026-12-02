/**
 * Base path for every backend call.
 *
 * In development, `ng serve` forwards /api to http://localhost:8080 through
 * proxy.conf.json, so the browser sees one origin and no CORS setup is needed.
 *
 * In production, either serve the built app from the same host as the API
 * (and keep this as '/api'), or change this to the full API address, for
 * example 'https://lams.example.gov.in/api', and enable CORS on the backend.
 */
export const API = '/api';
