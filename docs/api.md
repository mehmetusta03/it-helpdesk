# API Documentation (Swagger / OpenAPI)

The up-to-date list of endpoints is generated from the code (springdoc-openapi) and is not repeated in this document.

| Address | Content |
|---|---|
| `/swagger-ui.html` | Swagger UI |
| `/v3/api-docs` | OpenAPI document (JSON) |
| `/v3/api-docs.yaml` | OpenAPI document (YAML) |

These addresses are accessible to any authenticated user. In local development, sign in through the `/login` page with one of the demo users (e.g. `zeynep.kaya` / `password123`) and open the UI.

## Important Notes
- The application is not a JSON REST API. GET requests return HTML pages, POST requests accept form data
  and redirect (302) to another page.
- Every POST request must include a `_csrf` value; requests without it receive a 403 error. Because of this,
  **Try it out** in the Swagger UI is available only for GET requests.
- Business rule errors (invalid status transition, insufficient role) are not returned as HTTP error codes
  but are displayed as error messages on the redirected page.

## Enabling and Disabling
`API_DOCS_ENABLED=false` disables the UI and the documentation (returns 404). In production settings
(`docker-compose.prod.yml`) it is always disabled.

## Adding a New Endpoint (Team Rule)
1. Add `@Tag(name = "...")` to the controller class and `@Operation(summary = "...")` to the method.
   Endpoints without `@Operation` do not appear in the documentation.
2. `OpenApiDocsTest` will fail and report which endpoint is undocumented.
3. Form fields, CSRF, 302/403 responses, and session requirements are added automatically by `OpenApiConfig`.
4. If you add a new page that does not require authentication, update the `PUBLIC_PATHS` list in
   `OpenApiConfig` alongside `SecurityConfig`.
