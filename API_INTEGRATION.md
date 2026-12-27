# Backend API Integration Audit

**Audit scope:** static inspection of the Spring sources, module properties, Maven dependencies, and `compose.yaml` in this repository. The Gateway invoice route, Gateway CORS policy, and request-assignment authorization were corrected and covered by focused tests. No database schema or port was changed. Runtime behavior can differ if running containers use environment overrides.

This repository contains **six business services**, a Gateway, and a Eureka Discovery server. It does not contain a Config Server.
Successful API responses are HTTP 200 unless an endpoint table explicitly lists another status (for example, 201 or 204).

## Service URLs and ports

Use the Gateway as the browser-facing API root. Paths are forwarded without a configured prefix rewrite.

| Service | Application name | Port | Direct local base URL | Compose URL |
| --- | --- | ---: | --- | --- |
| Gateway | `Gateway-Service` | 9999 | `http://localhost:9999` | `http://gateway-service:9999` |
| Users | `Users-Service` | 8080 | `http://localhost:8080` | `http://users-service:8080` |
| Request | `Request-Service` | 8081 | `http://localhost:8081` | `http://request-service:8081` |
| Project | `Project-Service` | 8082 | `http://localhost:8082` | `http://project-service:8082` |
| Commercial | `Commercial-Service` | **808** | `http://localhost:808` | `http://commercial-service:808` |
| Inventory | `Inventory-Service` | 8084 | `http://localhost:8084` | `http://inventory-service:8084` |
| Intervention | `Intervention-Service` | 8085 | `http://localhost:8085` | `http://intervention-service:8085` |
| Eureka Discovery | `Discovery-Service` | 8761 | `http://localhost:8761` | `http://discovery-service:8761` |

The Commercial service port is literally `808` in `application.properties` and matches the Compose service URL. It is not `8083`.

## Authentication and authorization

### Token contract

- `POST /api/auth/login` issues an RS256 signed JWT with `tokenType: "Bearer"`, `expiresIn: 1800` seconds, numeric user ID in `sub`, `issuer: "users-service"`, `roles` as a one-element array, and a string array of role-derived `permissions`.
- Authenticated calls use `Authorization: Bearer <accessToken>`.
- Users-Service exposes the public RSA key set at `GET /oauth2/jwks`. Its private and public PEM paths are configurable with `JWT_PRIVATE_KEY_PATH` and `JWT_PUBLIC_KEY_PATH`; Compose mounts them in the `users-jwt-keys` volume.
- Each business service is a resource server configured with the JWKS URL. The inspected decoder setup verifies the RSA signature; no explicit issuer or audience validator was found. Token refresh and logout/revocation endpoints were not found.
- Each service converts `roles` to `ROLE_<ROLE>` authorities and permissions to `PERM_<PERMISSION>`. The six business applications enable method security; request ownership/assignment checks also appear in service/controller code.

### Role grants in `RolePermissions`

`ADMIN` receives every permission in the enum. Other grants are:

| Role | Grants in source |
| --- | --- |
| `CLIENT` | `REQUEST_CREATE`, `REQUEST_READ_OWN`, `REQUEST_CANCEL_OWN`, `REQUEST_DOCUMENTS`, `QUOTE_READ_OWN`, `QUOTE_RESPOND`, `PAYMENT_CREATE`, `PAYMENT_READ_OWN`, `INVOICE_READ_OWN`, `PROJECT_READ_OWN` |
| `PROJECT_MANAGER` | `USER_DIRECTORY_READ`, `REQUEST_READ_ASSIGNED`, `REQUEST_ASSIGN_SELF`, `REQUEST_STUDY`, `REQUEST_STATUS_MANAGE`, `REQUEST_DOCUMENTS`, `QUOTE_CREATE`, `QUOTE_READ_ALL`, `QUOTE_MANAGE`, `PAYMENT_CREATE`, `PAYMENT_READ_ALL`, `PAYMENT_CONFIRM`, `INVOICE_READ_ALL`, `PROJECT_CREATE`, `PROJECT_READ_ASSIGNED`, `PROJECT_PLAN`, `PROJECT_TASK_UPDATE`, `PROJECT_ASSIGN_TECHNICIAN`, `PROJECT_CLOSE`, `INTERVENTION_CREATE`, `INTERVENTION_READ_ALL`, `INTERVENTION_UPDATE`, `INTERVENTION_STATUS_UPDATE`, `INTERVENTION_VALIDATE`, `INTERVENTION_PHOTO_UPLOAD`, `INVENTORY_READ`, `INVENTORY_MANAGE`, `MATERIAL_REQUEST_REVIEW`, `RESERVATION_CONSUME` |
| `TECHNICIAN` | `PROJECT_READ_ASSIGNED`, `PROJECT_TASK_UPDATE`, `INTERVENTION_READ_ASSIGNED`, `INTERVENTION_STATUS_UPDATE`, `INTERVENTION_COMPLETE`, `INTERVENTION_PHOTO_UPLOAD`, `INVENTORY_READ`, `MATERIAL_REQUEST_CREATE`, `RESERVATION_CONSUME` |

The tables below give each route's `PERM_*` method-security requirement. `Authenticated` means the service security filter requires a valid JWT but the controller has no additional `@PreAuthorize` requirement. Ownership/assignment is enforced separately where noted.

## Users-Service

### Endpoints

| Method and route | Request | Response | Access |
| --- | --- | --- | --- |
| `POST /api/auth/register` | `RegisterRequest` | `UserResponse`, 201 | Public; always registers a `CLIENT` |
| `POST /api/auth/login` | `LoginRequest` | `AuthResponse` | Public |
| `GET /api/auth/me` | — | `UserResponse` | Authenticated; token subject selects user |
| `PUT /api/auth/me` | `UpdateProfileRequest` | `UserResponse` | Authenticated; token subject selects user |
| `PATCH /api/auth/me/password` | `ChangePasswordRequest` | No body, 204 | Authenticated; token subject selects user |
| `GET /api/users` | — | `UserResponse[]` | `PERM_USER_MANAGE` |
| `GET /api/users/{id}` | — | `UserResponse` | `PERM_USER_MANAGE` |
| `POST /api/users` | `CreateManagedUserRequest` | `UserResponse`, 201 | `PERM_USER_MANAGE` |
| `PATCH /api/users/{id}/role` | `ChangeUserRoleRequest` | `UserResponse` | `PERM_USER_MANAGE` |
| `PATCH /api/users/{id}/active` | `ChangeUserActiveRequest` | `UserResponse` | `PERM_USER_MANAGE` |
| `GET /api/users/{id}/role` | — | `UserRoleResponse` | `PERM_USER_MANAGE` or `PERM_USER_DIRECTORY_READ` |
| `GET /oauth2/jwks` | — | JWK Set JSON | Public; used by resource servers |

No DELETE route is declared.

### DTOs

- `RegisterRequest`: required `name` (nonblank, max 150), `email` (email, max 180), `password` (8–72 chars); optional `phoneNumber` (max 20).
- `LoginRequest`: required `email` and `password`.
- `UpdateProfileRequest`: required `name` (max 150); optional `phoneNumber` (max 20). Email is not editable through this DTO.
- `ChangePasswordRequest`: required `currentPassword` (max 72) and `newPassword` (12–72 chars).
- `CreateManagedUserRequest`: required `name`, `email`, `password` (8–72), `role`; optional `phoneNumber` (max 20).
- `ChangeUserRoleRequest`: required enum `role` (`CLIENT`, `ADMIN`, `TECHNICIAN`, `PROJECT_MANAGER`). `ChangeUserActiveRequest`: required boolean `active`.
- `UserResponse`: `{ id, name, email, phoneNumber, role, active }`. `UserRoleResponse`: `{ id, role, active }`. `AuthResponse`: `{ accessToken, tokenType, expiresIn, user }`.

### Entity and IDs

`User.id` is a generated `Long`; email and optional phone number have unique constraints. Role and active state are stored with the user. Password hashes are stored; DTO responses omit them. No cross-service JPA relationship is used.

## Request-Service

### Endpoints

| Method and route | Request | Response | Access |
| --- | --- | --- | --- |
| `POST /api/requests` | `CreateCustomerRequest` | `CustomerRequestResponse`, 201 | `PERM_REQUEST_CREATE`; client ID comes from JWT |
| `GET /api/requests?status={RequestStatus}` | Optional `status` | `CustomerRequestResponse[]` | `PERM_REQUEST_READ_ALL`, `PERM_REQUEST_READ_ASSIGNED`, or `PERM_REQUEST_READ_OWN`; admin gets all, PM gets assigned plus submitted unassigned requests, client gets own |
| `GET /api/requests/{id}` | — | `CustomerRequestResponse` | Same read permissions; owner/assigned-manager check |
| `GET /api/requests/{id}/history` | — | `RequestStatusHistoryResponse[]` | Same read permissions; owner/assigned-manager check |
| `PATCH /api/requests/{id}/assignment` | `AssignProjectManagerRequest` | `CustomerRequestResponse` | `PERM_REQUEST_ASSIGN` may assign any active PM (Admin); `PERM_REQUEST_ASSIGN_SELF` may only assign the caller (Project Manager); calls Users-Service to verify active PM |
| `PUT /api/requests/{id}/technical-study` | `TechnicalStudyRequest` | `CustomerRequestResponse` | `PERM_REQUEST_STUDY`; assigned PM |
| `PUT /api/requests/{id}/site-visit` | `ScheduleSiteVisitRequest` | `CustomerRequestResponse` | `PERM_REQUEST_STUDY`; assigned PM |
| `POST /api/requests/{id}/documents` | `multipart/form-data`, part `file` | `RequestDocumentResponse`, 201 | `PERM_REQUEST_DOCUMENTS`; request access checked |
| `GET /api/requests/{id}/documents` | — | `RequestDocumentResponse[]` | `PERM_REQUEST_DOCUMENTS`; request access checked |
| `GET /api/requests/{id}/documents/{documentId}/content` | — | File bytes, attachment response | `PERM_REQUEST_DOCUMENTS`; request access checked |
| `PATCH /api/requests/{id}/status` | `ChangeRequestStatusRequest` | `CustomerRequestResponse` | `PERM_REQUEST_STATUS_MANAGE` or `PERM_REQUEST_CANCEL_OWN`; clients may only cancel their own request while status is `SUBMITTED` |

No DELETE route is declared. Document multipart limits are 12 MB per file/request in properties.

### DTOs and response

- `CreateCustomerRequest`: required `requestType` (`INSTALLATION` or `MAINTENANCE`), `city` (nonblank, max 100), `description` (nonblank, max 2000); optional `installationType`, `siteAddress` (max 255). Installation requests require `installationType` in service validation. Maintenance has no separate service subtype field.
- `AssignProjectManagerRequest`: required positive `projectManagerId`; optional `note` (max 1000).
- `TechnicalStudyRequest`: required nonblank `notes` (max 4000), `estimatedCapacityKw` > 0, `estimatedBudget` >= 0; optional nonnegative `availableRoofAreaSqm`, `monthlyConsumptionKwh`, `requestedBatteryCapacityKwh` (each max 10 integer/2 fractional digits), `gridConnectionAvailable`, `technicalConstraints` (max 2000).
- `ScheduleSiteVisitRequest`: required future `scheduledAt` and nonblank `address` (max 255); optional `notes` (max 2000).
- `ChangeRequestStatusRequest`: required enum `status`; optional `note` (max 1000).
- `CustomerRequestResponse`: `{ id, clientId, assignedProjectManagerId, requestType, installationType, city, siteAddress, description, status, technicalStudyNotes, estimatedCapacityKw, estimatedBudget, availableRoofAreaSqm, monthlyConsumptionKwh, requestedBatteryCapacityKwh, gridConnectionAvailable, technicalConstraints, technicalStudyCompletedAt, siteVisitScheduledAt, siteVisitAddress, siteVisitNotes, createdAt, updatedAt }`.
- `RequestStatusHistoryResponse`: `{ id, requestId, previousStatus, status, actorId, note, changedAt }`. `RequestDocumentResponse`: `{ id, requestId, fileName, contentType, size, uploadedById, createdAt, downloadUrl }`.
- `InstallationType` values: `SOLAR_GRID_INJECTION`, `HYBRID_WITH_BATTERIES`, `SOLAR_PUMPING`, `RESIDENTIAL_SOLAR`, `INDUSTRIAL_TERTIARY_SOLAR`, `SOLAR_EV_CHARGING_STATIONS`.
- `RequestStatus` values: `SUBMITTED`, `ASSIGNED_TO_PROJECT_MANAGER`, `TECHNICAL_STUDY_IN_PROGRESS`, `SITE_VISIT_SCHEDULED`, `TECHNICAL_STUDY_COMPLETED`, `CANCELLED`, `CONVERTED_TO_PROJECT`.

### Entity and IDs

`CustomerRequest.id` is a generated `Long`; `clientId` and `assignedProjectManagerId` are scalar identity-service IDs, not cross-database foreign keys. `RequestStatusHistory` is keyed by `Long` and stores scalar `requestId`/`actorId`. `RequestDocument` is keyed by `Long` and has a JPA many-to-one FK to `CustomerRequest`; stored file name is unique.

## Commercial-Service

### Endpoints

| Method and route | Request | Response | Access |
| --- | --- | --- | --- |
| `POST /api/quotes` | `CreateQuoteRequest` | `QuoteResponse`, 201 | `PERM_QUOTE_CREATE`; verifies Request-Service request is technically complete and assigned to caller (unless admin) |
| `GET /api/quotes/{id}` | — | `QuoteResponse` | `PERM_QUOTE_READ_ALL`, `PERM_QUOTE_READ_OWN`, or `PERM_QUOTE_MANAGE`; client ownership checked |
| `GET /api/quotes?clientId={id}` | Required `clientId` | `QuoteResponse[]` | Same read permissions; client ownership checked |
| `PATCH /api/quotes/{id}/status` | `ChangeQuoteStatusRequest` | `QuoteResponse` | `PERM_QUOTE_MANAGE` or `PERM_QUOTE_RESPOND`; client may set `ACCEPTED`, `REJECTED`, or `CANCELLED` on own quote |
| `GET /api/payments/{id}` | — | `PaymentResponse` | `PERM_PAYMENT_READ_ALL` or `PERM_PAYMENT_READ_OWN`; owner scope applied |
| `PATCH /api/payments/{id}/confirm` | Optional `ConfirmPaymentRequest` | `PaymentResponse` | `PERM_PAYMENT_CONFIRM` |
| `PATCH /api/payments/{id}/fail` | — | `PaymentResponse` | `PERM_PAYMENT_CONFIRM` |
| `GET /api/payment-terms/{termId}/payments` | — | `PaymentResponse[]` | `PERM_PAYMENT_READ_ALL` or `PERM_PAYMENT_READ_OWN`; owner scope applied |
| `POST /api/payment-terms/{termId}/payments` | `CreatePaymentRequest` | `PaymentResponse`, 201 | `PERM_PAYMENT_CREATE` or `PERM_PAYMENT_READ_ALL` |
| `GET /api/invoices` | — | `InvoiceResponse[]` | `PERM_INVOICE_READ_ALL` or `PERM_INVOICE_READ_OWN`; owner scope applied |
| `GET /api/invoices/{id}` | — | `InvoiceResponse` | Same invoice read permissions; owner scope applied |
| `GET /api/invoices/by-payment/{paymentId}` | — | `InvoiceResponse` | Same invoice read permissions; owner scope applied |
| `GET /api/invoices/{id}/pdf` | — | PDF bytes (`application/pdf`) | Same invoice read permissions; owner scope applied |

No DELETE route is declared. Payment-term routes are nested under a quote's returned `paymentTerms`; no standalone payment-term list/detail endpoint is declared. There is no general payment list endpoint: clients need payment-term IDs to call the nested route.

### DTOs and response

- `CreateQuoteRequest`: required positive `requestId`, 3-letter `currency`, `validUntil` today or later, nonempty `lines` (each validated); optional `maintenancePaymentTerms` (max 12 entries). `CreateQuoteLineRequest`: required nonblank `description` (max 300), positive `quantity`, `unitPrice` >= 0.
- Each `CreatePaymentTermRequest`: required nonblank `description` (max 200) and positive `amount`; optional `dueDate` today or later. Maintenance quote service requires at least one term and the term amounts must sum exactly to quote total. Installation terms are generated on acceptance.
- `ChangeQuoteStatusRequest`: required `status` (`DRAFT`, `SENT_TO_CLIENT`, `ACCEPTED`, `REJECTED`, `CANCELLED`). `CreatePaymentRequest`: required positive `amount` (max 10 integer/2 fractional digits) and `method` (`BANK_TRANSFER`, `CARD`, `CASH`, `CHECK`, `OTHER`); optional transaction reference (max 100). `ConfirmPaymentRequest`: optional transaction reference (max 100).
- `QuoteResponse`: `{ id, requestId, clientId, quoteNumber, currency, quoteType, totalAmount, status, validUntil, lines, paymentTerms, createdAt, updatedAt }`. Each line is `{ id, description, quantity, unitPrice, lineTotal }`. Each payment term is `{ id, trigger, description, percentage, amount, dueDate, status }`.
- `PaymentResponse`: `{ id, paymentTermId, amount, method, status, transactionReference, paidAt }`. `InvoiceResponse`: `{ id, invoiceNumber, paymentId, quoteId, clientId, amount, currency, paymentMethod, transactionReference, paidAt, issuedAt }`.
- Quote statuses: `DRAFT`, `SENT_TO_CLIENT`, `ACCEPTED`, `REJECTED`, `CANCELLED`. Payment statuses: `PENDING`, `CONFIRMED`, `FAILED`, `REFUNDED`. Term triggers: `QUOTE_ACCEPTANCE`, `PROJECT_COMPLETION`, `CUSTOM`; term statuses: `PENDING`, `PAID`, `CANCELLED`, `PARTIALLY_PAID`.

### Payment behavior and relationships

Installation quote acceptance creates a 20% `QUOTE_ACCEPTANCE` term and an 80% `PROJECT_COMPLETION` term. Maintenance uses custom terms. Payment records are created with an API method and then confirmed/failed through manager-authorized endpoints; no payment-provider integration or webhook contract was found. A confirmed payment can produce an invoice. `Quote.id` is generated; request/client IDs are scalar. A quote has one-to-many quote lines and payment terms; each payment term belongs to a quote; each payment belongs to a term; invoice has a unique one-to-one payment relationship. Invoice also stores scalar `quoteId` and `clientId`.

## Project-Service

### Endpoints

| Method and route | Request | Response | Access |
| --- | --- | --- | --- |
| `POST /api/projects` | `CreateProjectRequest` | `ProjectResponse`, 201 | `PERM_PROJECT_CREATE`; quote must be accepted; installation advance must already be paid |
| `GET /api/projects` | — | `ProjectResponse[]` | `PERM_PROJECT_READ_ALL`, `PERM_PROJECT_READ_ASSIGNED`, or `PERM_PROJECT_READ_OWN`; admin sees all, PM assigned, client own |
| `GET /api/projects/{id}` | — | `ProjectResponse` | Same read permissions; project scope checked |
| `PATCH /api/projects/{id}/status` | `ChangeProjectStatusRequest` | `ProjectResponse` | `PERM_PROJECT_CLOSE` or `PERM_PROJECT_PLAN`; transition rules applied |
| `POST /api/projects/{projectId}/tasks` | `CreateProjectTaskRequest` | `ProjectTaskResponse`, 201 | `PERM_PROJECT_PLAN` |
| `GET /api/projects/{projectId}/tasks` | — | `ProjectTaskResponse[]` | Project read permissions; scope checked for client, manager, technician |
| `PUT /api/projects/{projectId}/tasks/{taskId}` | `UpdateProjectTaskRequest` | `ProjectTaskResponse` | `PERM_PROJECT_PLAN` |
| `PATCH /api/projects/{projectId}/tasks/{taskId}/status` | `ChangeProjectTaskStatusRequest` | `ProjectTaskResponse` | `PERM_PROJECT_TASK_UPDATE`; assignment/role rules applied |
| `POST /api/projects/{projectId}/milestones` | `CreateProjectMilestoneRequest` | `ProjectMilestoneResponse`, 201 | `PERM_PROJECT_PLAN` |
| `GET /api/projects/{projectId}/milestones` | — | `ProjectMilestoneResponse[]` | Project read permissions; scope checked |
| `PUT /api/projects/{projectId}/milestones/{milestoneId}` | `UpdateProjectMilestoneRequest` | `ProjectMilestoneResponse` | `PERM_PROJECT_PLAN` |
| `PATCH /api/projects/{projectId}/milestones/{milestoneId}/status` | `ChangeProjectMilestoneStatusRequest` | `ProjectMilestoneResponse` | `PERM_PROJECT_PLAN` |
| `GET /api/projects/{projectId}/progress` | — | `ProjectProgressResponse` | Project read permissions; scope checked |

No DELETE route is declared.

### DTOs and response

- `CreateProjectRequest`: required positive `quoteId`, nonblank `name` (max 160), `plannedStartDate` and `plannedEndDate` (today or later). Service additionally requires end date not before start date.
- `CreateProjectTaskRequest` / `UpdateProjectTaskRequest`: required nonblank `title` (max 160), `plannedStartDate`, `dueDate` (today or later); optional `description` (max 3000), positive `technicianId`. `ChangeProjectTaskStatusRequest`: required task status enum.
- `CreateProjectMilestoneRequest` / `UpdateProjectMilestoneRequest`: required nonblank `title` (max 160) and `targetDate` (today or later); optional `description` (max 2000). `ChangeProjectMilestoneStatusRequest`: required milestone status enum. `ChangeProjectStatusRequest`: required project status enum.
- `ProjectResponse`: `{ id, quoteId, requestId, clientId, projectManagerId, name, projectType, budgetAmount, currency, status, plannedStartDate, plannedEndDate, startedAt, completedAt, createdAt, updatedAt }`.
- `ProjectTaskResponse`: `{ id, projectId, title, description, assignedTechnicianId, plannedStartDate, dueDate, status, completedAt, createdAt, updatedAt }`. `ProjectMilestoneResponse`: `{ id, projectId, title, description, targetDate, status, achievedAt, createdAt, updatedAt }`. `ProjectProgressResponse`: `{ projectId, totalTasks, completedTasks, totalMilestones, achievedMilestones, completionPercentage }`.

### Entity and flow

`Project.id` is a generated `Long`; `quoteId` is unique. `requestId`, `clientId`, and `projectManagerId` are scalar IDs from other services. Tasks and milestones have JPA many-to-one FKs to Project; assigned technician is a scalar ID.

Project creation synchronously reads Commercial quote details, requires `ACCEPTED`, and for `INSTALLATION` requires exactly one 20% acceptance-triggered term whose status is `PAID`. It then marks the Request `CONVERTED_TO_PROJECT`. Maintenance skips the 20% rule. Project status starts as `PLANNED`; it is not automatically activated by quote acceptance alone.

## Inventory-Service

### Endpoints

| Method and route | Request | Response | Access |
| --- | --- | --- | --- |
| `POST /api/inventory/items` | `CreateInventoryItemRequest` | `InventoryItemResponse`, 201 | `PERM_INVENTORY_CATALOG_MANAGE` |
| `GET /api/inventory/items?includeInactive=&lowStockOnly=` | Both optional booleans, default false | `InventoryItemResponse[]` | `PERM_INVENTORY_READ`; inactive items require admin |
| `GET /api/inventory/items/{itemId}` | — | `InventoryItemResponse` | `PERM_INVENTORY_READ` |
| `PUT /api/inventory/items/{itemId}` | `UpdateInventoryItemRequest` | `InventoryItemResponse` | `PERM_INVENTORY_CATALOG_MANAGE` |
| `POST /api/inventory/items/{itemId}/receipts` | `StockReceiptRequest` | `InventoryItemResponse`, 201 | `PERM_INVENTORY_MANAGE` |
| `GET /api/inventory/items/{itemId}/movements` | — | `InventoryMovementResponse[]` | `PERM_INVENTORY_READ` |
| `POST /api/inventory/reservations` | `CreateReservationRequest` | `ReservationResponse`, 201 | `PERM_INVENTORY_MANAGE`; verifies intervention/technician with Intervention-Service |
| `GET /api/inventory/interventions/{interventionId}/reservations` | — | `ReservationResponse[]` | `PERM_INVENTORY_READ`; admin/PM/assigned technician scope checks |
| `POST /api/inventory/reservations/{reservationId}/consume` | — | `ReservationResponse` | `PERM_RESERVATION_CONSUME`; ownership/assignment checks |
| `POST /api/inventory/reservations/{reservationId}/release` | — | `ReservationResponse` | `PERM_INVENTORY_MANAGE` |
| `POST /api/inventory/material-requests` | `CreateMaterialRequest` | `MaterialRequestResponse`, 201 | `PERM_MATERIAL_REQUEST_CREATE`; verifies technician assignment via Intervention-Service |
| `GET /api/inventory/material-requests?interventionId={id}` | Optional `interventionId` | `MaterialRequestResponse[]` | `PERM_INVENTORY_READ`; role-scoped in service |
| `PATCH /api/inventory/material-requests/{requestId}/approve` | — | `MaterialRequestResponse` | `PERM_MATERIAL_REQUEST_REVIEW`; creates reservation after approval |
| `PATCH /api/inventory/material-requests/{requestId}/reject` | `MaterialRequestDecision` | `MaterialRequestResponse` | `PERM_MATERIAL_REQUEST_REVIEW` |
| `GET /api/inventory/suppliers?includeInactive=` | Optional boolean, default false | `SupplierResponse[]` | `PERM_INVENTORY_MANAGE`; inactive suppliers require admin |
| `POST /api/inventory/suppliers` | `CreateSupplierRequest` | `SupplierResponse`, 201 | `PERM_INVENTORY_CATALOG_MANAGE` |
| `PUT /api/inventory/suppliers/{supplierId}` | `UpdateSupplierRequest` | `SupplierResponse` | `PERM_INVENTORY_CATALOG_MANAGE` |
| `GET /api/inventory/purchase-orders` | — | `PurchaseOrderResponse[]` | `PERM_INVENTORY_MANAGE` |
| `GET /api/inventory/purchase-orders/{orderId}` | — | `PurchaseOrderResponse` | `PERM_INVENTORY_MANAGE` |
| `POST /api/inventory/purchase-orders` | `CreatePurchaseOrderRequest` | `PurchaseOrderResponse`, 201 | `PERM_INVENTORY_MANAGE` |
| `PATCH /api/inventory/purchase-orders/{orderId}/status` | `ChangePurchaseOrderStatusRequest` | `PurchaseOrderResponse` | `PERM_INVENTORY_MANAGE` |
| `POST /api/inventory/purchase-orders/{orderId}/receipts` | `ReceivePurchaseOrderLineRequest` | `PurchaseOrderResponse` | `PERM_INVENTORY_MANAGE` |

No DELETE route is declared.

### DTOs and response

- `CreateInventoryItemRequest`: required SKU (max 60, `[A-Za-z0-9._-]+`), nonblank name (max 160), category, unit, nonnegative `minimumStock` (up to 11 integer/3 fractional digits); optional description (max 1000). `UpdateInventoryItemRequest` has the same fields plus required `active` boolean.
- `StockReceiptRequest`: required `quantity` >= 0.001 (up to 11 integer/3 fractional digits); optional `note` (max 500).
- `CreateReservationRequest`: required positive `interventionId`, nonempty `lines`; optional positive `technicianId`. Each `ReservationLineRequest` has positive `itemId` and `quantity` >= 0.001.
- `CreateMaterialRequest`: required positive `interventionId`, nonempty `lines` of `ReservationLineRequest`; optional note (max 2000). `MaterialRequestDecision`: required nonblank note (max 2000).
- `CreateSupplierRequest`: required nonblank `name` (max 180); optional `contactName`, valid `email`, `phoneNumber`, `address` with respective max lengths 150, 180, 30, 500. Update adds required `active`.
- `CreatePurchaseOrderRequest`: required positive `supplierId`, nonempty `lines`; optional notes (max 2000). Each line requires positive `itemId`, quantity >= 0.001, and unitCost >= 0. `ChangePurchaseOrderStatusRequest` requires status enum. `ReceivePurchaseOrderLineRequest` requires positive `lineId`, quantity >= 0.001; optional note (max 500).
- `InventoryItemResponse`: `{ id, sku, name, description, category, unit, quantityOnHand, quantityReserved, quantityAvailable, minimumStock, lowStock, active, createdAt, updatedAt }`. `InventoryMovementResponse`: `{ id, itemId, sku, type, quantity, referenceType, referenceId, performedById, note, createdAt }`.
- `ReservationResponse`: `{ id, interventionId, createdById, technicianId, status, lines, createdAt, updatedAt }`; each line has `{ itemId, sku, itemName, unit, quantity }`.
- `MaterialRequestResponse`: `{ id, interventionId, technicianId, projectManagerId, requestedById, status, requestNote, decisionNote, reviewedById, reviewedAt, reservationId, lines, createdAt, updatedAt }`; each line has `{ itemId, sku, itemName, unit, quantity }`.
- `SupplierResponse`: `{ id, name, contactName, email, phoneNumber, address, active, createdAt, updatedAt }`. `PurchaseOrderResponse`: `{ id, orderNumber, supplierId, supplierName, createdById, status, notes, orderedAt, lines, totalAmount, createdAt, updatedAt }`; each line includes ordered/received quantity, unit cost, and line total.

### Entity and IDs

Inventory item IDs are generated `Long`s and SKU is unique. Supplier is a JPA parent of purchase orders; purchase-order lines reference purchase order and inventory item. Inventory movement and reservation/material-request lines reference inventory items. Reservation and material-request rows hold scalar `interventionId`, user IDs, and `reservationId`; the intervention and user records live in other services.

## Intervention-Service

### Endpoints

| Method and route | Request | Response | Access |
| --- | --- | --- | --- |
| `POST /api/interventions` | `CreateInterventionRequest` | `InterventionResponse`, 201 | `PERM_INTERVENTION_CREATE`; verifies project and optional technician via other services |
| `GET /api/interventions?status={InterventionStatus}` | Optional status | `InterventionResponse[]` | `PERM_INTERVENTION_READ_ALL` or `PERM_INTERVENTION_READ_ASSIGNED`; admin, manager, and technician results are scoped |
| `GET /api/interventions/{id}` | — | `InterventionResponse` | Same read permissions; admin, assigned manager, or assigned technician |
| `PUT /api/interventions/{id}` | `UpdateInterventionRequest` | `InterventionResponse` | `PERM_INTERVENTION_UPDATE`; manager ownership/assignment checks |
| `PATCH /api/interventions/{id}/status` | `ChangeInterventionStatusRequest` | `InterventionResponse` | `PERM_INTERVENTION_STATUS_UPDATE`; role-specific transitions |
| `POST /api/interventions/{id}/photos` | `multipart/form-data`, part `file` | `InterventionPhotoResponse`, 201 | `PERM_INTERVENTION_PHOTO_UPLOAD`; scoped to admin/assigned manager/assigned technician |
| `GET /api/interventions/{id}/photos` | — | `InterventionPhotoResponse[]` | Intervention read permissions and scope checks |
| `GET /api/interventions/{id}/photos/{photoId}/content` | — | Image bytes, inline response | Intervention read permissions and scope checks |

No DELETE route is declared. Photo upload accepts JPEG, PNG, or WebP with signature checks and a 10 MB maximum.

### DTOs and response

- `CreateInterventionRequest`: required positive `projectId`, nonblank `title` (max 160), `type`, future-or-present `scheduledStartAt` and `scheduledEndAt`; optional `description` (max 3000), positive `technicianId`. Service additionally requires end after start and rejects technician schedule conflicts.
- `UpdateInterventionRequest`: same editable title/type/schedule fields, description, optional technician ID; no project ID in the body.
- `ChangeInterventionStatusRequest`: required status; optional `completionReport` (max 4000) and `correctionNote` (max 2000).
- `InterventionResponse`: `{ id, projectId, clientId, projectManagerId, assignedTechnicianId, title, type, description, scheduledStartAt, scheduledEndAt, status, completionReport, correctionNote, startedAt, completedAt, validatedById, validatedAt, createdAt, updatedAt }`.
- `InterventionPhotoResponse`: `{ id, interventionId, fileName, contentType, size, uploadedById, createdAt, downloadUrl }`.
- Types: `SITE_VISIT`, `INSTALLATION`, `MAINTENANCE`, `DIAGNOSTIC`, `REPAIR`, `COMMISSIONING`. Statuses: `PLANNED`, `SCHEDULED`, `IN_PROGRESS`, `PENDING_VALIDATION`, `CORRECTION_REQUESTED`, `VALIDATED`, `COMPLETED`, `CANCELLED`.

### Entity and IDs

`Intervention.id` is generated `Long`; project/client/manager/technician IDs are scalar cross-service IDs. `InterventionPhoto.id` is generated `Long`, with a JPA many-to-one FK to Intervention and a unique stored file name. No separate report entity or status-history endpoint is declared; report and correction text are fields on the intervention response.

## Gateway, Eureka, Config, CORS, and OpenAPI

### Gateway routes

Gateway listens on port 9999 and uses Eureka load-balanced route URIs. It forwards the original paths.

| Route ID | URI | Path predicates |
| --- | --- | --- |
| `users-service` | `lb://USERS-SERVICE` | `/api/auth/**`, `/api/users/**`, `/oauth2/jwks` |
| `request-service` | `lb://REQUEST-SERVICE` | `/api/requests/**` |
| `commercial-service` | `lb://COMMERCIAL-SERVICE` | `/api/quotes/**`, `/api/payments/**`, `/api/payment-terms/**`, `/api/invoices/**` |
| `project-service` | `lb://PROJECT-SERVICE` | `/api/projects/**` |
| `inventory-service` | `lb://INVENTORY-SERVICE` | `/api/inventory/**` |
| `intervention-service` | `lb://INTERVENTION-SERVICE` | `/api/interventions/**` |

### Eureka and service-to-service calls

- Discovery is an Eureka server at `http://localhost:8761`; it does not register with or fetch from itself. Gateway registers with Eureka. Business services have discovery disabled by default and Compose enables it and points them at `http://discovery-service:8761/eureka/`.
- The application names are the service IDs used in route URIs. Eureka dashboard is exposed by the server on port 8761.
- Synchronous `RestClient` calls pass the caller's bearer token. Source-configured call graph:
  - Request → Users `GET /api/users/{id}/role` to validate PM assignment.
  - Commercial → Request `GET /api/requests/{id}` to validate quote eligibility and derive request/client/type.
  - Project → Commercial `GET /api/quotes/{id}`; Project → Request `GET /api/requests/{id}` and `PATCH /api/requests/{id}/status`; Project → Users role lookup for technician validation.
  - Intervention → Project `GET /api/projects/{id}`; Intervention → Users role lookup; Intervention → Inventory reservation list/consume/release calls during intervention completion/cancellation.
  - Inventory → Intervention `GET /api/interventions/{id}` for reservation/material-request assignment checks.
- These RestClients use configured concrete base URLs, not a `@LoadBalanced` RestClient builder. In Compose they use service DNS names; the Gateway itself uses Eureka load balancing.

### Config Server

No Config Server application/module or Compose service was found. Business services include Spring Cloud Config client dependencies in their POMs, but each has `spring.cloud.config.enabled=false`. Their runtime properties are local files plus environment overrides, not remote config.

### Database configuration

- Compose starts one PostgreSQL 18 server on port 5432 and assigns separate databases: `users_db`, `request_db`, `commercial_db`, `project_db`, `inventory_db`, and `intervention_db`.
- Direct local defaults use in-memory H2 databases (one named DB per service) with the H2 console default enabled. Compose overrides the datasource URL to PostgreSQL and disables the H2 console.
- Business services use Flyway migrations and Hibernate `ddl-auto=validate`; source enables `baseline-on-migrate` with baseline version 0. Compose mounts persistent PostgreSQL data, Users JWT keys, Request documents, and Intervention photos.
- Cross-service IDs are application-level scalar IDs rather than cross-database foreign keys.

### CORS and Swagger/OpenAPI

- Gateway CORS is handled before route forwarding and allows the exact origin `http://localhost:5173` by default, configurable with `FRONTEND_ORIGIN`. It permits `GET`, `POST`, `PUT`, `PATCH`, and preflight `OPTIONS`, and only the `Authorization` and `Content-Type` request headers. Cross-origin credentials are disabled. `Content-Disposition` is exposed for attachment/PDF downloads. Browser calls should use Gateway port 9999; downstream services remain intended for internal/service-to-service access.
- No springdoc/OpenAPI/Swagger dependency or configuration was found. No generated OpenAPI endpoint is documented by source.
- Gateway explicitly exposes Actuator `health`, `info`, and `gateway`; Discovery explicitly exposes `health` and `info`. Business services include Actuator but do not define a custom exposure list in their application properties.

## Contract gaps and integration cautions

1. **Client report read API is absent:** Intervention endpoints require `INTERVENTION_READ_ALL` or `INTERVENTION_READ_ASSIGNED`; clients receive neither. No client-facing technician-report endpoint was found. The `InterventionResponse` fields could support report display for staff, but this is not a client report contract.
2. **Maintenance request subtype is not modeled:** maintenance is represented only by `requestType: MAINTENANCE`; the request DTO/entity has no maintenance category/type field. The installation type enum does contain six installation categories.
3. **Payment is an internal ledger flow, not a payment processor contract:** clients can create a payment record for a term; staff confirm or fail it. No gateway/provider callback, checkout session, or reconciliation API was found.
4. **No global payment list:** payment reads are by payment ID or nested under payment-term ID. The quote DTO supplies the term IDs; no dedicated client payment collection endpoint is declared.
5. **No DELETE or standard pagination:** no DELETE controller mappings were found; collection responses are plain arrays and no pageable parameters are declared.
6. **No common response envelope or custom error contract was found:** success responses are DTO records or bare arrays; exceptions use Spring `ResponseStatusException` and validation annotations. No `@ControllerAdvice`/`@RestControllerAdvice` contract was found, so clients should not assume a custom error JSON schema.
7. **`COMMERCIAL_SERVICE` uses port 808:** this is consistent between application properties, Compose, and Project-Service defaults, but differs from a likely expected 8083 and should be treated as the actual contract until deliberately changed.
8. **Runtime was not probed:** this document describes checked-in source and Compose defaults, not container health, current effective environment variables, actual database contents, or endpoint responses from running instances.

## Example payloads from source DTOs

Examples use illustrative IDs and values. They reflect record field names and enum spellings in source; nullable response fields may be `null`.

### Register and login

```http
POST /api/auth/register
Content-Type: application/json
```

```json
{
  "name": "Nadia El Amrani",
  "email": "nadia@example.ma",
  "password": "ExamplePass2026!",
  "phoneNumber": "+212600000000"
}
```

```json
{
  "id": 42,
  "name": "Nadia El Amrani",
  "email": "nadia@example.ma",
  "phoneNumber": "+212600000000",
  "role": "CLIENT",
  "active": true
}
```

`POST /api/auth/login` body is `{ "email": "nadia@example.ma", "password": "ExamplePass2026!" }`; response shape is `{ "accessToken": "<JWT>", "tokenType": "Bearer", "expiresIn": 1800, "user": { ...UserResponse } }`.

### Create an installation request

```json
{
  "requestType": "INSTALLATION",
  "installationType": "RESIDENTIAL_SOLAR",
  "city": "Casablanca",
  "siteAddress": "12 Example Street",
  "description": "Assess the roof for a residential PV system."
}
```

```json
{
  "id": 73,
  "clientId": 42,
  "assignedProjectManagerId": null,
  "requestType": "INSTALLATION",
  "installationType": "RESIDENTIAL_SOLAR",
  "city": "Casablanca",
  "siteAddress": "12 Example Street",
  "description": "Assess the roof for a residential PV system.",
  "status": "SUBMITTED",
  "technicalStudyNotes": null,
  "estimatedCapacityKw": null,
  "estimatedBudget": null,
  "availableRoofAreaSqm": null,
  "monthlyConsumptionKwh": null,
  "requestedBatteryCapacityKwh": null,
  "gridConnectionAvailable": null,
  "technicalConstraints": null,
  "technicalStudyCompletedAt": null,
  "siteVisitScheduledAt": null,
  "siteVisitAddress": null,
  "siteVisitNotes": null,
  "createdAt": "2026-12-20T10:15:00",
  "updatedAt": "2026-12-20T10:15:00"
}
```

### Create a maintenance quote

This example assumes a separate request (`id: 74`) whose `requestType` is `MAINTENANCE` and whose technical study is complete. It is not the installation request (`id: 73`) shown above.

```json
{
  "requestId": 74,
  "currency": "MAD",
  "validUntil": "2027-01-20",
  "lines": [
    { "description": "Inverter diagnostics visit", "quantity": 1, "unitPrice": 1650.00 },
    { "description": "DC connection inspection", "quantity": 1, "unitPrice": 620.00 }
  ],
  "maintenancePaymentTerms": [
    { "description": "Service closeout", "amount": 2270.00, "dueDate": "2027-01-20" }
  ]
}
```

The quote type/client ID are derived from Request-Service; maintenance term amount(s) must total the quote amount. Response structure:

```json
{
  "id": 91,
  "requestId": 73,
  "clientId": 42,
  "quoteNumber": "Q-2026-000091",
  "currency": "MAD",
  "quoteType": "MAINTENANCE",
  "totalAmount": 2270.00,
  "status": "DRAFT",
  "validUntil": "2027-01-20",
  "lines": [
    { "id": 131, "description": "Inverter diagnostics visit", "quantity": 1, "unitPrice": 1650.00, "lineTotal": 1650.00 },
    { "id": 132, "description": "DC connection inspection", "quantity": 1, "unitPrice": 620.00, "lineTotal": 620.00 }
  ],
  "paymentTerms": [
    { "id": 207, "trigger": "CUSTOM", "description": "Service closeout", "percentage": null, "amount": 2270.00, "dueDate": "2027-01-20", "status": "PENDING" }
  ],
  "createdAt": "2026-12-20T10:20:00",
  "updatedAt": "2026-12-20T10:20:00"
}
```

### Create a project

```json
{
  "quoteId": 91,
  "name": "Inverter service visit",
  "plannedStartDate": "2026-12-22",
  "plannedEndDate": "2026-12-24"
}
```

For installation quotes, the quote's acceptance-triggered 20% term must already be `PAID`. A project response is:

```json
{
  "id": 18,
  "quoteId": 91,
  "requestId": 74,
  "clientId": 42,
  "projectManagerId": 7,
  "name": "Inverter service visit",
  "projectType": "MAINTENANCE",
  "budgetAmount": 2270.00,
  "currency": "MAD",
  "status": "PLANNED",
  "plannedStartDate": "2026-12-22",
  "plannedEndDate": "2026-12-24",
  "startedAt": null,
  "completedAt": null,
  "createdAt": "2026-12-20T10:30:00",
  "updatedAt": "2026-12-20T10:30:00"
}
```

### Create a technician material request

```json
{
  "interventionId": 31,
  "lines": [
    { "itemId": 5, "quantity": 2 },
    { "itemId": 8, "quantity": 1 }
  ],
  "note": "Need replacement DC connectors for the inspection."
}
```

```json
{
  "id": 52,
  "interventionId": 31,
  "technicianId": 12,
  "projectManagerId": 7,
  "requestedById": 12,
  "status": "SUBMITTED",
  "requestNote": "Need replacement DC connectors for the inspection.",
  "decisionNote": null,
  "reviewedById": null,
  "reviewedAt": null,
  "reservationId": null,
  "lines": [
    { "itemId": 5, "sku": "DC-CONN-01", "itemName": "DC connector", "unit": "UNIT", "quantity": 2 }
  ],
  "createdAt": "2026-12-20T10:40:00",
  "updatedAt": "2026-12-20T10:40:00"
}
```

### Create an intervention

```json
{
  "projectId": 18,
  "title": "PV site installation",
  "type": "INSTALLATION",
  "description": "Mount modules and verify DC strings.",
  "scheduledStartAt": "2026-12-22T08:30:00",
  "scheduledEndAt": "2026-12-22T12:30:00",
  "technicianId": 12
}
```

```json
{
  "id": 31,
  "projectId": 18,
  "clientId": 42,
  "projectManagerId": 7,
  "assignedTechnicianId": 12,
  "title": "PV site installation",
  "type": "INSTALLATION",
  "description": "Mount modules and verify DC strings.",
  "scheduledStartAt": "2026-12-22T08:30:00",
  "scheduledEndAt": "2026-12-22T12:30:00",
  "status": "PLANNED",
  "completionReport": null,
  "correctionNote": null,
  "startedAt": null,
  "completedAt": null,
  "validatedById": null,
  "validatedAt": null,
  "createdAt": "2026-12-20T10:45:00",
  "updatedAt": "2026-12-20T10:45:00"
}
```
