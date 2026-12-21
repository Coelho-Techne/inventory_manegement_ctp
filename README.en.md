<div align="center">

[Português](README.md) | **English**

#  Inventory Management

### Inventory, product and supplier management for your business

![Java](https://img.shields.io/badge/Java_17-ED8B00?style=flat-square&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot_4.1-6DB33F?style=flat-square&logo=springboot&logoColor=white)
![Hibernate](https://img.shields.io/badge/Hibernate-59666C?style=flat-square&logo=hibernate&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169E1?style=flat-square&logo=postgresql&logoColor=white)
![Status](https://img.shields.io/badge/status-in%20development-yellow?style=flat-square)

</div>

---

##  About the project

**Inventory Management** is the API of a **SaaS** ERP for small and medium-sized Brazilian businesses (shops and manufacturers) that need to control stock, purchases, sales, production and tax invoices. Each registered company can only access its own data. This repository contains the backend; the frontend is a separate application.

Brazilian terms used in this document:

| Term | Meaning |
|---|---|
| CNPJ / CPF | Company / individual taxpayer number |
| NF-e / NFC-e | Electronic invoice / electronic consumer receipt |
| SEFAZ | State tax authority that authorizes the invoices |
| ICP-Brasil | Brazil's national public key infrastructure; ITI is the agency that runs it |
| e-CNPJ | A company's digital certificate: A1 is a file, A3 is a token or smart card |
| LGPD | Brazilian data protection law |

##  Features

- **Products and stock:** variants with SKU and barcode, multiple locations, transfers, stock counts, lots and expiry dates (FEFO)
- **Purchases:** purchase orders and NF-e XML import, with digital signature verification
- **Sales:** stock deduction, multiple payments per sale, average cost and margin
- **Card machines:** Mercado Pago Point, Stone and Cielo Smart, with fees and receivables
- **Tax invoices:** NF-e and NFC-e through Focus NFe, with cancellation, correction letters, number voiding and contingency
- **Production:** bills of materials and production orders
- **Customers and suppliers:** CPF/CNPJ validation and customer anonymization (LGPD)
- **Reports:** sales, ABC curve, stock turnover and stock position, with CSV export
- **Pending items panel:** what needs action, with a daily e-mail digest
- **Access:** two-step login, sessions with refresh tokens, administrator and user roles

##  Technical decisions

- **Tenant isolation:** business entities extend `TenantEntity`, and Hibernate filters queries by the company in the token.
- **`ProductSupplier` association entity:** models the many-to-many relationship between products and suppliers with its own attributes (negotiated price, lead time, supplier product code). For now the API only shows these links when you read a supplier; there is no route to create them.
- **Dedicated DTOs:** routes receive and return DTOs, which avoids Hibernate serialization problems (proxies, lazy loading) and decouples the domain model from the API.
- **Mapping inside transactional services:** entities are converted to DTOs inside the transaction, while *lazy* relationships are still accessible.
- **Schema owned by Flyway:** Hibernate only validates the tables (`ddl-auto=validate`).

## Technologies

- **Java 17** + **Spring Boot 4.1** (Web MVC, Validation, Security with OAuth2 Resource Server, Mail, Actuator)
- **Spring Data JPA / Hibernate**
- **PostgreSQL** + **Flyway** (migrations)
- **ShedLock** (scheduled jobs run on one instance at a time)
- **springdoc-openapi** (OpenAPI 3 and Swagger UI)
- **Micrometer** with optional export to Datadog
- **Lombok** and **Jackson**
- **JUnit** with in-memory **H2** for tests
- **Docker**, **Caddy** and **GitHub Actions**

##  Project structure

```text
src/main/java/.../modules/   one package per module (auth, product, stock, sale, fiscal, ...)
  globalClass/               shared base: entities, encryption, ICP-Brasil, limits, errors
src/main/resources/
  db/migration/              Flyway migrations
  icp-brasil/                ICP-Brasil roots and CAs
src/test/                    automated tests
deploy/homolog/              staging environment with Docker Compose
```

##  Getting started

Requirements: JDK 17 or newer, PostgreSQL (staging uses 16), OpenSSL and an SMTP server with authentication and STARTTLS. The wrapper downloads Maven. The commands are for bash (on Windows, use Git Bash).

```bash
# Clone the repository
git clone https://github.com/Coelho-Techne/inventory_manegement_ctp.git
cd inventory_manegement_ctp

# Create the PostgreSQL database (Flyway creates the tables)
createdb -U postgres inventory_management_ctp
export DB_PASSWORD=your_password

# RSA key pair for the JWT (private signs, public verifies), outside the repository. Generate it only once
mkdir -p ~/.erp
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:3072 -out ~/.erp/jwt-private.pem
openssl pkey -in ~/.erp/jwt-private.pem -pubout -out ~/.erp/jwt-public.pem
export JWT_PRIVATE_KEY_LOCATION=file:/path/to/.erp/jwt-private.pem   # absolute path (Windows: file:C:/Users/you/.erp/...)
export JWT_PUBLIC_KEY_LOCATION=file:/path/to/.erp/jwt-public.pem

# AES-256 and HMAC keys for personal data, different from each other. Generate each one ONCE with
# "openssl rand -base64 32", store them in a vault and reuse them: with another key, existing data becomes unreadable
export DATA_ENCRYPTION_KEY=...
export BLIND_INDEX_KEY=...

# E-mail: a sign-up is only activated through the link sent by e-mail
export SPRING_MAIL_HOST=smtp.example.com SPRING_MAIL_USERNAME=... SPRING_MAIL_PASSWORD=... ALERTS_FROM=no-reply@example.com

# Only for development over http
export SESSION_COOKIE_SECURE=false

bash ./mvnw spring-boot:run
```

The API starts at `http://localhost:8080`; check it with `curl http://localhost:8080/actuator/health`. Without `SPRING_MAIL_HOST` the application starts, but the confirmation link is not sent (nor written to the log) and no new company can log in.

### Tests

```bash
bash ./mvnw verify
```

The tests use in-memory H2 and their own test keys: they need neither PostgreSQL nor environment variables.

### Environment variables

These are the main ones; the others are commented (in Portuguese) in `src/main/resources/application.properties`.

| Variable | Default | Purpose |
|---|---|---|
| `DB_PASSWORD` | required | Database password |
| `DB_URL` | `jdbc:postgresql://localhost:5432/inventory_management_ctp` | Database address |
| `DB_USERNAME` | `postgres` | Database user |
| `JWT_PRIVATE_KEY_LOCATION`, `JWT_PUBLIC_KEY_LOCATION` | required | RSA keys for the token (PEM) |
| `DATA_ENCRYPTION_KEY`, `BLIND_INDEX_KEY` | required | Encryption and search index for personal data |
| `PUBLIC_BASE_URL` | `http://localhost:8080` | Public address of the API, used in links and notifications |
| `SPRING_MAIL_HOST`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD` | empty | SMTP server |
| `CORS_ALLOWED_ORIGINS` | empty | Frontend origins |
| `SSL_ENABLED`, `SSL_KEYSTORE`, `SSL_KEYSTORE_PASSWORD` | `false` | HTTPS in the API itself (PKCS12); the alternative is a reverse proxy |
| `SPRINGDOC_ENABLED` | `false` | API documentation |
| `DATADOG_ENABLED`, `DATADOG_API_KEY` | `false` | Datadog metrics |

##  Authentication

| Method | Route | Access |
|---|---|---|
| POST | `/api/v1/auth/signup` | Public: creates the company and its first administrator, inactive until the e-mail is confirmed (`202`, no token) |
| GET/POST | `/api/v1/auth/verify-email?token=` | Public: link sent by e-mail; activates the company |
| POST | `/api/v1/auth/verify-email/resend` | Public: resends the link (`{"email":...}`, always `202`) |
| POST | `/api/v1/auth/login` | Public: e-mail and password. Correct password: `202` with a `challengeId`, and a 6-digit code sent by e-mail |
| POST | `/api/v1/auth/login/verify` | Public: `{"challengeId":...,"code":"123456"}`. `200` with the access token in the body and the refresh token in the httpOnly cookie; wrong, expired or used code: `400` |
| POST | `/api/v1/auth/refresh` | Cookie: new access token (the refresh token is also rotated). `401` and cookie cleared: log in again |
| POST | `/api/v1/auth/logout` | Cookie: ends the session of this login and clears the cookie (always `204`) |
| POST | `/api/v1/auth/password/forgot` | Public: "forgot my password" (`{"email":...}`, always `202`) |
| POST | `/api/v1/auth/password/reset` | Public: new password with the token from the link (`{"token":...,"newPassword":...}`, `204`; invalid, expired or used link: `400`) |
| GET | `/api/v1/auth/cnpj-claims/challenge?cnpj=` | Public: challenge (XML) for claiming a CNPJ |
| POST | `/api/v1/auth/cnpj-claims` | Public: sign-up with the CNPJ proven by the e-CNPJ (`{"company":{...sign-up...},"proof":{...}}`, `202`) |
| GET | `/api/v1/company` | `ROLE_ADMIN`: company data and CNPJ proof status |
| GET/POST | `/api/v1/company/cnpj-proof/challenge` and `/api/v1/company/cnpj-proof` | `ROLE_ADMIN`: proves the CNPJ with the e-CNPJ certificate |
| GET/POST | `/api/v1/users` | `ROLE_ADMIN` |
| PUT | `/api/v1/users/{id}` | `ROLE_ADMIN`: role and status (`{"role":"ROLE_USER","active":false}` when someone leaves) |
| POST | `/api/v1/users/{id}/password` | `ROLE_ADMIN`: sets a new password (`newPassword`) |
| GET | `/api/v1/users/me` | Any user: data of the logged-in user (`id`, `username`, `email`, `role`) and of the company (`company`) |
| POST | `/api/v1/users/me/password` | Any user: changes their own password (`currentPassword`, `newPassword`) and receives a new session; their other sessions end |
| POST/PUT | Products, variants, stock locations, suppliers, bills of materials, card machines and fees | `ROLE_ADMIN` |
| POST | `/api/v1/purchases/nfe` and `/api/v1/purchases/{id}/receive` | `ROLE_ADMIN` (stock entries from purchases) |
| All | `/api/v1/fiscal/**`, `/api/v1/pending/**`, `/api/v1/reports/**`, `/api/v1/payment-integrations/**` and `/api/v1/payments/receivables` | `ROLE_ADMIN` |
| POST | Stock counts, cancelling a sale, purchase or production order, confirming a refund, cancelling or correcting an invoice | `ROLE_ADMIN` |
| GET | Other `/api/**` routes | Any authenticated user |
| POST/PUT | Other routes (sales, customers, purchase orders, stock movements, production) | `ROLE_ADMIN` and `ROLE_USER` |
| DELETE | `/api/**` | `ROLE_ADMIN` |

**Sign-up.** The given e-mail receives a link (`AUTH_VERIFY_URL`, default `PUBLIC_BASE_URL` + `/api/v1/auth/verify-email`) that is valid for 48 hours and can be used once. Until it is confirmed, logging in with the correct password returns `403`; if it is not confirmed in time, the company and the user are deleted and the CNPJ and e-mail become available again. Signing up with an e-mail that already has an account returns the same `202` as a new sign-up and creates nothing: the owner of the address receives a notice (or the link again, if their own sign-up is still pending). Each address receives at most one account e-mail every 10 minutes. A CNPJ that is already registered returns `409`. The confirmed e-mail starts receiving the pending item alerts without another link.

**Login and session.** Login has two steps: the correct password generates a 6-digit code sent to the account's e-mail (valid for 10 minutes, once; 5 errors invalidate the code and the password must be entered again; a new login invalidates the previous code). The correct code opens the session:
- **Access token** (JWT, 15 minutes, `JWT_EXPIRATION`) in the response body. The frontend keeps it **in memory only** and sends it in `Authorization: Bearer`.
- **Refresh token** in the `erp_refresh` cookie: `HttpOnly` (JavaScript cannot read it), `Secure`, `SameSite=Strict`, sent only to `/api/v1/auth`. The frontend calls `POST /api/v1/auth/refresh` with `credentials: 'include'` when the page opens and when the access token expires (or it receives a `401`).
- The refresh token is rotated on every use. The session lasts 7 days from login (`SESSION_VALIDITY`); refreshing does not extend it. After that, password and code again.
- Reusing a refresh token that was already rotated (a sign of theft) ends the whole session. Two tabs refreshing together do not: within 10 seconds only the second request is refused.
- The session also ends on logout, when the password is changed or reset, and when the user or the company is deactivated.
- `refresh` and `logout` only accept the API's own domain or the origins in `CORS_ALLOWED_ORIGINS` (`403` for other sites). With `SameSite=Strict`, the frontend and the API must be on the same site (e.g. `app.yourdomain.com` and `api.yourdomain.com`; in development, `localhost` with different ports works, with `SESSION_COOKIE_SECURE=false` over http).
- The code requires a mail server (`SPRING_MAIL_HOST`); without one, login returns `503`. `LOGIN_EMAIL_CODE=false` turns the second step off (development only).

**Forgot my password.** The request always returns `202`, in the same time, whether or not the e-mail has an account: the account lookup and the e-mail are handled in the background. Only an active account of an active, confirmed company receives the link (`PASSWORD_RESET_URL`, default `PUBLIC_BASE_URL` + `/reset-password`: a **frontend page** that reads `?token=` and sends the new password to `POST /api/v1/auth/password/reset`). The link is valid for 1 hour (`PASSWORD_RESET_VALIDITY`) and can be used once, and it stops working if the password changes some other way. Each address receives at most one link every 10 minutes. The reset ends open sessions and notifies the owner by e-mail. It does **not** shorten the block caused by wrong passwords: the person waits until it ends (or an administrator resets their password, which lifts the account lock).

**Proving the CNPJ.** The owner of a CNPJ is whoever holds the company's e-CNPJ digital certificate, issued by an ICP-Brasil CA, valid and not revoked today, and with the same CNPJ root (first 8 characters: headquarters and branches). There are three forms of proof (`proof`):
- A1 file (`certificateBase64` with the `.pfx`/`.p12`, and `password`): the system checks the password, the chain and whether the private key matches the certificate. The file and the password are not stored;
- signed challenge (`signedXml`), which also works for A3 certificates on a token or card: download the challenge, sign `infComprovacao` following the NF-e standard (enveloped, `#Id` reference) with any XML signing program and send the signed XML. The challenge is valid for 30 minutes, is specific to the CNPJ and to the purpose (the logged-in company or a claim) and cannot be tampered with;
- registering the A1 certificate to issue invoices (`PUT /api/v1/fiscal/certificate`): if the certificate is from ICP-Brasil, it proves the CNPJ automatically.

**CNPJ registered by someone else.** If the CNPJ already has an account but that account never proved ownership, the sign-up's `409` points to the claim. A claim creates a sign-up with the CNPJ already proven. When the e-mail is confirmed, it takes the CNPJ and the previous account is deactivated (its data is kept and nobody from the other account can see it), with an e-mail notice to its administrators. An account that has already proven the CNPJ cannot be displaced. Among pending claims, the first to confirm the e-mail gets the CNPJ; the others are not activated (`409` on the link). Proof is not required to use the system: it protects against someone taking over the CNPJ. Accounts deactivated this way can only be restored by platform support, directly in the database (`tenant.displaced_at`).

**Using the token.** Send the token in `Authorization: Bearer <accessToken>`. It identifies the company, and each company can only access its own data. On every request the token is checked against the database: a user who was deactivated, has a different role, changed their password after the token was issued or belongs to an inactive company receives `401` immediately, without waiting for the token to expire. Administrators cannot remove their own access, so a company is never left without an administrator.

### Frontend integration

- **CORS:** `CORS_ALLOWED_ORIGINS` takes the frontend origins separated by commas (e.g. `https://app.yourdomain.com,http://localhost:5173`). Empty (default): no external origin, for when the frontend is served from the same domain as the API. The access token goes in the `Authorization` header and the refresh token in the `erp_refresh` cookie, accepted only from the listed origins; the `Content-Disposition` header of the CSV files is visible to the browser.
- **API contract:** off by default and also in staging (Caddy blocks the routes). Run the API locally with `SPRINGDOC_ENABLED=true`: OpenAPI 3 is served at `/v3/api-docs` (to generate types and clients, e.g. `npx openapi-typescript http://localhost:8080/v3/api-docs -o api.d.ts`) and the browsable documentation at `/swagger-ui.html`.
- **Errors:** always `application/problem+json` (RFC 9457) with `status`, `title` and `detail`. Validation errors (`400`) also include `errors`: `[{"field":"email","message":"..."}]`, with the field path (e.g. `items[0].quantity`) so the form can highlight it.

> New business entities must extend `TenantEntity`. Native SQL does not get the company filter automatically.

##  Stock

| Method | Route | Description |
|---|---|---|
| GET/POST/PUT | `/api/v1/products` | Products with their attributes and variants |
| POST/PUT | `/api/v1/products/{id}/variants` | Variants: each with its own SKU, barcode (EAN), price and minimum stock |
| GET | `/api/v1/products/variants/lookup?code=` | Finds a variant by SKU or barcode |
| GET/POST/PUT | `/api/v1/warehouses` | Stock locations: `STORE`, `WAREHOUSE` or `FACTORY` (deactivate with `active: false`) |
| POST | `/api/v1/stock/entries` | Entry |
| POST | `/api/v1/stock/exits` | Exit: refused with 422 if the balance would become negative |
| POST | `/api/v1/stock/transfers` | Transfer between locations |
| POST | `/api/v1/stock/adjustments` | Stock count: send the counted quantity (`ROLE_ADMIN`) |
| GET | `/api/v1/stock/balances` | Balances, filtered by `productId`, `variantId`, `warehouseId` and `belowMinimum=true` |
| GET | `/api/v1/stock/lots` | Lots with a balance, by expiry date (`expiringWithinDays` also shows expired ones) |
| GET | `/api/v1/stock/movements` | Paginated history (`page`, `size` up to 100) |

Stock is controlled by **variant**. Example: the product "iPhone 08 Case", with the attribute `Color`, has the variants SKU `01` (Blue) and SKU `02` (Red). Each variant's description is generated from the name and the attributes ("iPhone 08 Case Blue"). A product without attributes has a single variant.

The balance only changes through movements, and every movement is recorded in the history, which cannot be edited. To correct a mistake, record a new movement.

##  Lots and expiry dates

Products with `lotControlled: true` require a lot (and an expiry date, when there is one) on every entry. Exits without a given lot (sales, production consumption, transfers) follow **FEFO** (first expired, first out): the lot that expires first leaves first, and expired lots never leave automatically. To discard an expired lot, give its `lotCode` on the exit.

##  Suppliers

| Method | Route | Description |
|---|---|---|
| GET/POST | `/api/v1/supplier` | Lists (`?q=` name or CNPJ, paginated) and creates |
| GET/PUT | `/api/v1/supplier/{id}` | Reads and updates |
| DELETE | `/api/v1/supplier/{id}` | Deletes (`ROLE_ADMIN`) |

##  Production (manufacturing)

| Method | Route | Description |
|---|---|---|
| GET/PUT | `/api/v1/production/boms/{variantId}` | Bill of materials of a finished good: materials for `outputQuantity` units |
| GET/POST | `/api/v1/production/orders` | Production orders: materials are calculated from the bill of materials |
| POST | `/api/v1/production/orders/{id}/complete` | Consumes the materials and adds the finished good to stock (all or nothing) |
| POST | `/api/v1/production/orders/{id}/cancel` | Cancels a planned order |

The cost of the finished good is calculated from the average cost of the materials consumed.

##  Customers

| Method | Route | Description |
|---|---|---|
| GET/POST | `/api/v1/customers` | Lists (`?name=` or `?document=`) and creates; CPF/CNPJ validated and unique per company |
| GET/PUT | `/api/v1/customers/{id}` | Reads and updates |
| DELETE | `/api/v1/customers/{id}` | Anonymizes personal data (LGPD), keeping the sales history (`ROLE_ADMIN`) |

A sale accepts an optional `customerId`, and `GET /api/v1/sales?customerId=` lists the customer's purchases.

##  Purchase NF-e import

`POST /api/v1/purchases/nfe` with `warehouseId` and the authorized XML (`nfeProc`) creates a draft purchase order; stock is added through `/receive`, as with any purchase.

- The access key is checked (check digit, CNPJ, series and number), and the invoice must be authorized (cStat 100) and addressed to the company; the same invoice is not imported twice.
- The supplier is created automatically from the issuer's CNPJ if it does not exist yet.
- Items are linked to stock through the saved mapping, the barcode or the `mappings` sent (with `factor` for conversion, e.g. 1 box = 12 units). Unlinked items are returned in `unmatchedItems`.
- The cost includes freight, insurance, other expenses, and the IPI and ICMS ST taxes, minus the discount. Lots and expiry dates come from the `rastro` group.

**XML digital signature.** Only XML signed by the issuer is accepted:
- the signature must cover exactly the `infNFe` (`#NFe...` reference, enveloped + C14N transforms, RSA-SHA1 or RSA-SHA256), and any change after signing causes the invoice to be refused;
- the certificate must have been issued by an ICP-Brasil CA and be valid on the issue date (`dhEmi`);
- the certificate's CNPJ must have the same root (first 8 characters) as the issuer's CNPJ.

**Revocation (CRL).** Every certificate in the chain, except the root, is checked against the certificate revocation list published by its issuing CA, at the HTTP address given in the certificate itself:
- a CRL is only used if the name and signature are those of the issuing CA (a list swapped in transit is rejected) and if it is in force. It is kept in memory until the next update it announces;
- for NF-e, a certificate revoked after the invoice was issued does not invalidate it (replacing certificates is common). If it was revoked before the issue date, or revoked for key compromise on any date, the invoice is refused (`422`);
- for CNPJ proof, any revocation causes a refusal;
- if the CA is down, a copy that expired up to 12 hours ago is still accepted (`ICP_BRASIL_CRL_STALE_GRACE`). Without a usable copy, the response is `503` with `Retry-After`, and the same CRL is only tried again after 1 minute;
- `ICP_BRASIL_CRL_FAIL_OPEN=true` accepts the certificate when the CRL cannot be downloaded (a warning is logged); `ICP_BRASIL_CRL_ENABLED=false` turns the check off.

The server needs outbound HTTP access to the CA repositories (each CA has its own). The CRLs of CAs that issue e-CNPJ certificates range from tens of KB to a few MB (50 MB limit). The same roots and the same check are used for CNPJ proof (see Authentication). The roots and CAs are in `src/main/resources/icp-brasil/` (`roots.pem` with roots v5, v6, v10, v11 and v12; `intermediates.pem` with the CAs in force) and can be replaced through `ICP_BRASIL_TRUST_ROOTS` and `ICP_BRASIL_INTERMEDIATES` (e.g. `file:/etc/erp/icp/roots.pem`). To update them when ITI accredits new CAs: download `https://acraiz.icpbrasil.gov.br/credenciadas/CertificadosAC-ICP-Brasil/ACcompactado.zip`, check the SHA-512 in `hashsha512.txt` at the same address, split the roots (self-signed) and intermediates into PEM files and run `IcpBrasilBundleTest`, which checks that every CA chains up to a root.

| Root | SHA-256 |
|---|---|
| v5 | `CAA53FC6091C6951887C976E378F6EF89AA6377C55D97B6475422B71ED7E9B17` |
| v6 | `3BDB9B509352F1D3D71C2BF64D9A38A4E6CEBDA27809D77F7AC476CBDE6E314A` |
| v10 | `6E0BFF069A26994C15DE2C4888CC54AF84882E5495B7FBF66BE9CCFFEC7489F6` |
| v11 | `1406710058180FA4081AAB3F246F1702429C552A11FA3143B84C88CB3AB8E5E7` |
| v12 | `D8478E37CE19C690CF657381E68FE600E4E1A042536830F06847E03E554C4B01` |

##  Card machines

Each shop connects its own acquirer account; the system validates the credentials by calling the acquirer before saving, and stores everything encrypted (AES-256-GCM).

| Acquirer | Integration |
|---|---|
| Mercado Pago Point | Charge sent to the chosen card machine (Orders API); imports the machines of the account |
| Stone (Connect 2.0) | Charge sent by the machine's serial number (Pagar.me Core v5 API) |
| Cielo Smart (LIO) | Order released on the merchant's Cielo Smart machines (Order Manager) |
| PagBank, Rede, Getnet, Safrapay | No public cloud API for card machines: record the receipt data (brand, installments, NSU) in the sale's payment |

| Method | Route | Description |
|---|---|---|
| GET | `/api/v1/payment-integrations/providers` | Acquirers and the credential fields of each one |
| PUT | `/api/v1/payment-integrations/{acquirer}` | Connects/updates the account (validated with the acquirer); returns the notification URL |
| GET | `/api/v1/payment-integrations` | Connected accounts |
| POST | `/api/v1/payment-integrations/{acquirer}/validate` | Checks the saved credentials again |
| POST | `/api/v1/payment-integrations/{acquirer}/terminals/sync` | Imports the card machines (Mercado Pago) |
| GET/POST/PUT | `/api/v1/payment-terminals` | The shop's card machines |
| GET | `/api/v1/sales/{id}/payment` | Status of the payment on the card machine |
| POST | `/api/v1/sales/{id}/payment/cancel` | Cancels the charge and undoes the sale |
| GET/POST/PUT/DELETE | `/api/v1/payment-fees` | Fees (MDR) and settlement period per acquirer |
| GET | `/api/v1/payments/receivables?from=&to=` | Expected receivables by date, for reconciliation |

A sale with a `terminalId` in the payment stays `AWAITING_PAYMENT` (stock reserved) until the acquirer approves it; if it is declined, cancelled or expires (`PAYMENT_CHARGE_TIMEOUT`, default 15 min), the sale is undone. The acquirer's notification only triggers a status query to the acquirer itself. Set `PUBLIC_BASE_URL` to the public address of the API and, for Stone, `STONE_SERVICE_REFERER_NAME` (the partner identifier from Stone's approval process).

##  Docker and staging

- `Dockerfile` in the root: image with JRE 17, an unprivileged user, a layered jar and a built-in health check.
- `deploy/homolog/`: complete staging environment (API, PostgreSQL 16, automatic HTTPS and daily backups), with step-by-step instructions in `deploy/homolog/README.md` (in Portuguese).
- `FISCAL_ALLOW_PRODUCTION=false` prevents any shop from issuing production invoices on that server.

##  CI and dependencies

- `.github/workflows/ci.yml`: builds and runs the tests on every push to `main` and on every PR; on PRs, blocks new dependencies with high or critical vulnerabilities; on pushes, sends the full dependency graph (including transitive ones) to GitHub.
- `.github/dependabot.yml`: every Monday at 6 a.m. (São Paulo time), one grouped PR with Maven minor/patch updates and another with CI action updates. Major versions (e.g. Spring Boot 5) are left out and done manually.
- On GitHub, under Settings → Code security, turn on Dependency graph, Dependabot alerts and Dependabot security updates.

##  Operational security

- Limits per IP: 30 logins per minute (`LOGIN_RATE_LIMIT_PER_MINUTE`; size it for the largest number of employees logging in together behind the same shop IP), 30 login code submissions per minute, 120 session refreshes (or logouts) per minute, 5 company sign-ups, 5 password reset requests and 5 confirmation link resends or CNPJ claims (combined) per hour, 120 acquirer notifications per minute, 10 changes of one's own password per minute (`PASSWORD_CHANGE_RATE_LIMIT_PER_MINUTE`), 30 password resets per minute, and 30 requests per minute, combined, to the confirmation links (sign-up and alerts) and the CNPJ claim challenge (`429` with `Retry-After`). Counting is per instance: with several instances, also set limits at the proxy/WAF.
- Wrong password: 3 attempts on the same e-mail from the same IP block that IP for 3 hours (`LOGIN_MAX_FAILURES`, `LOGIN_BLOCK_DURATION`; the account owner can still log in from elsewhere). The count is kept in memory: restarting the API clears the blocks. 20 attempts from several IPs lock the account for 15 minutes. The response is always `401 Invalid credentials`.
- Request body limited to 2 MB (`MAX_REQUEST_SIZE`, `413` response).
- Behind a reverse proxy/load balancer, set `FORWARD_HEADERS_STRATEGY=native` to get the client's real IP and HSTS.
- Headers: `Content-Security-Policy: default-src 'none'; frame-ancestors 'none'`, `Referrer-Policy: no-referrer`, `X-Content-Type-Options`, `X-Frame-Options`, and HSTS over HTTPS.
- Cancelling a purchase or production order requires `ROLE_ADMIN`, as does cancelling a sale.
- Connection pool: `DB_POOL_SIZE` (default 10). Login checks the password (BCrypt) without holding a database connection: a wave of logins does not leave the rest of the API waiting for one.
- Several instances: scheduled jobs (alert digest, stock snapshot, invoice and charge monitoring, sign-up cleanup) run on one instance at a time, with a lock in the `shedlock` table (ShedLock, database time). If the instance goes down midway, the lock expires on its own.
- Public health check, status only: `GET /actuator/health`, `/actuator/health/liveness` (process alive) and `/actuator/health/readiness` (ready for traffic, includes the database). The other actuator endpoints are not exposed.
- `GET /api/v1/products` is paginated (`page`, `size` up to 100) and accepts `q` (part of the name, or the exact SKU/barcode).
- `GET /api/v1/supplier` is paginated in the same way; `q` searches part of the name or the CNPJ, with or without punctuation.

##  Reports

`ROLE_ADMIN`; parameters `from` and `to` (ISO dates, up to 2 years) and an optional `warehouseId`. Completed sales only. `format=csv` downloads the spreadsheet (`;` separator, decimal comma, headers in Portuguese) for `sales`, `products` and `stock-turnover`. In `sales`, grouping by day accepts up to 366 days.

| Route | Content |
|---|---|
| `GET /api/v1/reports/overview` | totals for the period compared with the previous period of the same length, top 5 products by revenue and stock value |
| `GET /api/v1/reports/sales?groupBy=DAY\|WEEK\|MONTH` | sales, gross, discounts, revenue, cost, margin and average ticket per period; payments by method and acquirer with fees and net amount |
| `GET /api/v1/reports/products` | quantity, revenue (with the sale discount apportioned), cost and margin per variant, with ABC curve (A up to 80% of cumulative revenue, B up to 95%, C the rest) |
| `GET /api/v1/reports/stock-turnover` | stock balance and value (current average cost), cost of sales, turnover (cost of sales ÷ stock value), days of coverage and products with no sales |

###  Daily stock snapshot

At 00:15 (`app.snapshots.cron`, São Paulo time) the system records the balance, average cost and value of each variant at each location at the end of the previous day; it recovers up to 7 days if the server was down and keeps 3 years (`app.snapshots.retention-days`).

- `GET /api/v1/reports/stock-position?date=`: stock on a given date (`LIVE` for today, `SNAPSHOT` from the snapshot, `LEDGER` rebuilt from the movements).
- `GET /api/v1/reports/stock-value-history?from&to`: stock value day by day, and the days without a snapshot.
- `POST /api/v1/reports/stock-snapshots/backfill` `{"from","to"}`: creates snapshots of past days. The quantity is exact (rebuilt from the movements); the cost uses the current average cost and is marked `costEstimated`. Up to 400 days per request.
- Turnover uses the average daily stock value for the period (`stockBasis: AVERAGE`) when there are snapshots.

##  Pending items panel

`GET /api/v1/pending` (`ROLE_ADMIN`) lists what needs action, from critical to informational, and where to resolve it (`resource` + `resourceId`):

| Severity | Pending items |
|---|---|
| Critical | expired certificate, invalid connection to the invoice issuer, refund to be made on the card machine, acquirer account refusing credentials, expired lot with a balance, NFC-e in contingency for more than 24 h |
| Warning | certificate about to expire (30 days), invoice issuer not connected, invoice without a response for more than 15 min, sale with a rejected invoice that was not reissued, charge stuck on the card machine, lot about to expire |
| Informational | recent NFC-e in contingency, stock below the minimum |

- Refund made on the card machine: `POST /api/v1/sales/{id}/payment/refund-done`.
- Daily e-mail digest (8 a.m., `ALERTS_CRON`, São Paulo time) to active administrators and up to 5 extra recipients, only with critical or warning items and without repeating the same content for 3 days. Configured through `GET/PUT /api/v1/pending/alert-settings`; `POST /api/v1/pending/alerts/send` sends it immediately (at most once every 10 minutes per company, `429` before that).
- Each address only receives alerts after confirming through the link sent by e-mail: the confirmation e-mail has fixed text, with nothing written by the company. Saving the settings sends the link to new addresses; `POST /api/v1/pending/alert-settings/confirmations` resends it to the pending ones (one per address every 24 h, up to 20 per company every 24 h). The response shows `recipients` (confirmed) and `pendingRecipients`. The link (`ALERTS_CONFIRM_URL`, default `PUBLIC_BASE_URL` + `/api/v1/alert-recipients/confirm`) is valid for 7 days and can be used once.
- SMTP: `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT` (default 587), `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD`, `ALERTS_FROM` (STARTTLS required). Without `SPRING_MAIL_HOST` the digest is only recorded in the log.

##  NF-e and NFC-e

Each shop connects its own invoice issuer; the issuing itself (XML, signature, SEFAZ, contingency, the printable DANFE) is done by the cloud issuer.

1. `PUT /api/v1/fiscal/settings`: environment (staging/production), tax regime, state registration, address and the NFC-e security code (CSC).
2. `PUT /api/v1/fiscal/certificate`: A1 certificate (`.pfx` in Base64 + password). The system checks the password, private key, validity, signing usage and whether the e-CNPJ belongs to the company; the file and password are stored encrypted.
3. Issuer (Focus NFe):
   - the shop's own account: `PUT /api/v1/fiscal/emitter` with the tokens (validated with the issuer);
   - or the platform's reseller account (`FOCUS_NFE_MASTER_TOKEN`): `POST /api/v1/fiscal/emitter/register` registers the company and the certificate with the issuer.
4. `POST /api/v1/sales/{id}/fiscal-document`: issues an NFC-e (or an NF-e for a business customer). `GET /api/v1/fiscal-documents/{id}` tracks it; `POST /api/v1/fiscal-documents/{id}/cancel` cancels it with a justification (`ROLE_ADMIN`).

Additional features (`ROLE_ADMIN`):
- `GET /api/v1/fiscal/status`: what is missing before invoices can be issued, plus warnings; the certificate is flagged 30 days before it expires and, once expired, blocks issuing.
- `POST /api/v1/fiscal-documents/{id}/correction`: NF-e correction letter (15 to 1000 characters, up to 20 per invoice; the last one prevails).
- `POST /api/v1/fiscal/number-voids`: voids skipped numbers (NF-e or NFC-e), up to 10,000 per request.
- NFC-e contingency: when SEFAZ is down, the issuer issues offline (`offlineContingency`) and submits it later; the system tracks it until `contingencyConfirmed`. With the shop's own account, turn on offline contingency in the Focus NFe panel.

Products need an NCM (product classification code); origin, CFOP (default 5102, 6xxx for other states), CEST and CSOSN/CST go in `fiscal` in the product data. A sale with an authorized invoice can only be cancelled after the invoice is cancelled.

##  Purchases and sales

| Method | Route | Description |
|---|---|---|
| GET/POST | `/api/v1/purchases` | Purchase orders (draft) |
| POST | `/api/v1/purchases/{id}/receive` | Receives: adds to stock and recalculates the average cost |
| POST | `/api/v1/purchases/{id}/cancel` | Cancels a draft |
| GET/POST | `/api/v1/sales` | Sales: deducts stock; the payments must add up to the total |
| POST | `/api/v1/sales/{id}/cancel` | Cancels and returns items to stock (`ROLE_ADMIN`, reason required) |

Purchases and sales are numbered sequentially per company (1, 2, 3...). Each sale stores the average cost at that moment to calculate the margin.

##  Security

- **Transport:** HTTPS only with TLS 1.3/1.2 and AES-GCM ciphers with ephemeral key exchange (ECDHE/X25519).
- **Login:** RS256 JWT, signed with the private key and verified with the public key; tokens using another algorithm are refused.
- **Personal data:** the CPF and contact details of individuals are stored with AES-256-GCM (new IV on every write) and indexed with HMAC-SHA256 for search and uniqueness.
- **Randomness:** IVs and password salts come from a Hash_DRBG/SHA-512 `SecureRandom` (NIST SP 800-90A); passwords use BCrypt with cost 12.

##  Roadmap

- [x] Multi-tenancy (data isolation per customer)
- [x] Purchases, sales, lots and production
- [x] NF-e / NFC-e through an issuer connected by the shop (Focus NFe)
- [ ] Desktop version (evaluating Electron, Tauri, PWA or .NET MAUI/WebView2)
- [x] Sales and stock reports, with CSV export
- [ ] Stock dashboards in the frontend
- [ ] Linking products to suppliers through the API
- [ ] QR code scanning at checkout: the code must carry only the SKU, never the price (lookup by SKU or barcode already exists at `/api/v1/products/variants/lookup`)

##  License

License not defined yet.

##  Contact

Developed by **[Coelho Techne](https://github.com/Coelho-Techne)**
✉️ coelhotechne@outlook.com.br
