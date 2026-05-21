# Frontend Architecture & ADRs

## ADR-001: JWT Storage Strategy
**Context:** The application receives a stateless JWT upon successful authentication. To secure the app against broad XSS persistence vectors, the token cannot be stored in `localStorage`.
**Decision:** We use `sessionStorage` for the JWT token.
**Rationale:** `sessionStorage` strictly isolates the context to the active tab. It avoids persisting credentials after the user closes the tab, satisfying the architectural security constraints for this SPA.

## ADR-002: Standalone Components and Material
**Decision:** The application is built entirely using Angular 17 Standalone Components (no `NgModule`) and exclusively utilizes Angular Material. No utility CSS frameworks (e.g., Tailwind) or heavy code editors (Monaco) are introduced, ensuring a lightweight bundle.
