# API Documentation (Swagger / OpenAPI)

The current list of endpoints is generated from the code (springdoc-openapi) and is not repeated in this file.

| Address | Content |
|---|---|
| `/swagger-ui.html` | Swagger interface |
| `/v3/api-docs` | OpenAPI document (JSON) |
| `/v3/api-docs.yaml` | OpenAPI document (YAML) |

These addresses are open to every signed-in user. Locally, sign in at `/login` with one of the demo users
(e.g. `zeynep.kaya` / `password123`) and open the interface.

## What to know
- The application is not a JSON REST API. GET requests return an HTML page; POST requests take form data
  and redirect to another page (302).
- Every POST request must include the `_csrf` value; a request without it gets 403. For this reason
  **Try it out** is enabled only for GET requests in the Swagger interface.
- Business rule errors (invalid status transition, insufficient role) are not returned as HTTP error codes.
  They are shown as an error message on the page the user is redirected to.

## Turning it on and off
`API_DOCS_ENABLED=false` turns off the interface and the document (404). It is always off in the production
settings (`docker-compose.prod.yml`).

## Adding a new endpoint (team rule)
1. Add `@Tag(name = "...")` to the controller class and `@Operation(summary = "...")` to the method.
   An endpoint without `@Operation` does not appear in the document.
2. If there is an undocumented endpoint, `OpenApiDocsTest` fails and names it.
3. Form fields, CSRF, 302/403 responses and the session requirement are added automatically by `OpenApiConfig`.
4. If you add a new page that does not require sign-in, update the `PUBLIC_PATHS` list in `OpenApiConfig`
   together with `SecurityConfig`.
