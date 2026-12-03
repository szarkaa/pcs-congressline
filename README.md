# Congressline PCS ("PCS+")

Congressline PCS is a congress/conference registration, accommodation, optional-service and
invoicing management system built for a Hungarian conference organizer. One deployment manages
many independent **congresses** (events); each congress has its own registration types, hotel
room allotments, optional services, pricing, discount/sponsor setup and financial reports.

This document describes the application **from a user/functional perspective** — what each menu
does and how the pieces fit together into end-to-end workflows. It is meant to be useful both to a
new human user and to an agent that needs to drive the app through a full registration → payment →
invoicing cycle without reading the source code first.

For build/run commands and codebase/architecture notes for developers, see `CLAUDE.md`.

## Logging in and selecting a congress

- The app is a single-page admin console (login screen first). Dev-profile seed data (`faker`
  Liquibase context) ships two default accounts: `admin`/`admin` (full `ROLE_ADMIN`) and
  `user`/`user` (`ROLE_USER`).
- After login, the header shows a **congress selector** dropdown, listing only the congresses the
  logged-in user has been assigned to (see System / User Management). Nothing happens picking a
  congress wipes any previously open registration context (selected congress is kept in session
  storage, not the server session).
- **Administration** and **Report** menus only appear once a congress is selected — most of the
  app's functionality is scoped to "the currently selected congress". **System** and most of
  **Maintenance** are congress-independent and visible without a selection.

### Roles

Four roles exist (`hu.congressline.pcs.security.AuthoritiesConstants`); access is additive —
`ROLE_ADMIN` can do everything below it:

| Role | Can access |
|---|---|
| `ROLE_USER` | Administration menu only (registrations, online reg approval, congress setup items) |
| `ROLE_ACCOUNTANT` | Maintenance / Invoice report |
| `ROLE_ADVANCED_USER` | Administration + Report menus; Maintenance: Hotel, Currency rate, Partner |
| `ROLE_ADMIN` | Everything, including System (user management, currencies), Congress/Country/Company/Bank account maintenance, Credit card report, KH payment report |

A user is assigned both a role and a set of congresses (System / User Management) — a non-admin
user only sees the congresses they've been explicitly granted.

## System menu

- **Currency** — manage the currencies the application can work with globally (e.g. HUF, EUR).
  A congress later picks which of these currencies it actually accepts.
- **User Management** — create/edit application users, assign their role and which congress(es)
  they can select and work on.

## Maintenance menu

Congress-independent setup required before any congress can be managed, plus a few cross-congress
reports:

- **Company profile** — the organizer's own company data (name, address, tax number, bank info)
  used as the "seller" on generated invoices.
- **Country** — country master list, used throughout the app for addresses (registrations,
  workplaces, hotels, partners).
- **Partner** — permanent business partners of the company (not congress attendees); reusable
  billing contacts.
- **VAT info** — VAT types/rates the company can invoice with globally (a congress can add its own
  VAT types too, see Administration / VAT info).
- **Bank account** — the company's own bank accounts, selectable per congress/invoice for payment
  instructions.
- **Currency rate** — manual HUF exchange rate entries per currency/date, used to value non-HUF
  charges in HUF-based reports when a congress sells in multiple currencies.
- **Hotel** — master list of hotels the company partners with (name, address, rooms are added per
  hotel). A hotel is later "selected" into a specific congress under Administration / Selected
  hotel.
- **Congress** — create/edit congresses (name, meeting code, dates, default country/currency,
  accepted currencies). From an existing congress's edit screen you also reach:
  - **Online registration config** — turn on the public online registration form for this
    congress, pick the payment gateway (Stripe or KH Bank) or mark it free/no-payment-required,
    and set the header image/branding shown on the public form.
  - **Online reg custom questions** — define a custom questionnaire shown on the public form;
    answers are collected per registration and visible later in Report / Online custom answer
    report.
  - **Online reg discount codes** — define promo codes attendees can enter on the public form to
    get a discount on purchased items.
  - **Delete congress** — only possible if the congress has no dependent data yet (registrations,
    invoices, etc.) — the delete is rejected with a constraint-violation error otherwise.
- **Invoice report** — cross-congress list of all invoices generated in the system and their
  upload status to **NAV** (the Hungarian tax authority's mandatory online e-invoice API). A
  background job polls NAV periodically and updates each invoice's reported status.
- **Credit card report** — cross-congress snapshot of card payments taken through the online
  registration form.
- **KH payment report** — cross-congress snapshot of payment status/results from the KH Bank
  card payment gateway specifically.

## Administration menu (per selected congress)

Everything here is scoped to the congress currently selected in the header.

### One-time congress setup

- **Registration type** — the sellable "entrance fee" items for this congress (e.g. early-bird,
  full price, one-day, accompanying-person fee), each with its own price/currency.
- **Selected hotel** — which hotels (from the global Hotel list) and which of their rooms are
  actually offered for this congress, with congress-specific pricing.
- **Optional service** — extra purchasable items beyond registration and accommodation (e.g. gala
  dinner, guided tour), with price and participant limits.
- **Workplace** — the institutions (hospitals, companies, etc.) attendees belong to. Has a
  **merge** function to fold duplicate workplace entries into one canonical workplace.
- **VAT info** (congress-specific) — extra VAT types that only apply to this congress.
- **Optional text** — reusable text blocks selectable as a footer/hint on confirmation letters and
  invoices for this congress.
- **Paying group** ("Group registration") — sponsors/companies that subsidize attendees (name,
  address, contact, tax number, currency). Created once per sponsor per congress; the actual
  subsidy amount/percentage is attached per chargeable item when editing a registration.

### Sponsor billing cycle

- **Group financial** (`group-discount-item`) — pick a paying group, see every chargeable item
  (registration/room/optional service) across all registrations that used that group's subsidy,
  and select which of them to bill now.
- **Group invoice** (`group-discount-invoice`) — generates/lists the actual invoices billed to a
  paying group for the items selected in Group financial; supports download, email, storno
  (cancel), and recording a payment date.
- **Group payment** (`group-discount-payment`) — records money received directly from a paying
  group (independent of a specific invoice), with amount/currency/date.

### Miscellaneous (non-attendee) billing

- **Misc service** — catalog of items not tied to any registration, that can still be billed
  during the congress (e.g. exhibition space, extra services for a company).
- **Misc invoice** — create an invoice to a partner for misc service items; supports setup/
  download/email, storno, setting a payment date, and bulk "send financial notice to selected"
  emailing.

### Online registration intake

- **Online Reg** (`backend-online-reg`) — inbox of submissions made via the public online
  registration form (one row per pending submission, with its attached custom-question answers
  and any uploaded attachment). From here an organizer can:
  - Open/download a single submission's generated PDF or attachment.
  - **Accept** one submission (or accept several selected at once) to turn it into a real
    **Registration**, with all its selected registration types/rooms/optional services carried
    over.
  - Delete one or several selected submissions outright (e.g. spam/duplicate/abandoned, rejected
    before being accepted).
  - Bulk-download the PDFs of several selected submissions as a single zip.

### Registrations — the core workflow

A **Registration** represents one attendee at the selected congress. It is created either:
- directly by staff (Administration / Registration → New), or
- via **Bulk registration upload** — an Excel (`.xlsx`) file following the fixed column schema in
  `RegistrationUploadHeader` (title, family_name, first_name, position, other_data, department,
  country, zip_code, city, street, phone, email, fax, invoice_name/country/zip_code/city/address/
  tax_number, workplace_name/vat_reg_number/department/zip_code/city/street/phone/fax/email/
  country), or
- by **accepting** a public online-form submission (see above).

Once a Registration exists, its detail screen (toolbar: first/prev/next/last, Summary, Upload,
Edit, Delete, Invoice, Confirmation, New, Search) lets staff attach chargeable items:

1. **Registration types** — one or more entrance-fee items; if the type is an "accompanying fee",
   the accompanying person's name can be recorded.
2. **Room reservations** — one or more hotel rooms, with arrival/departure dates and a
   shared/not-shared flag. A "shared room selection" screen lets a second attendee join a room
   someone else already booked as shared.
3. **Optional services** — one or more optional services with a participant count.

Rules that apply across all three:
- Every chargeable item can optionally carry a **paying group** discount (fixed amount or
  percentage subsidy from a sponsor — see Paying group above).
- If the congress supports multiple currencies, once the *first* chargeable item on a registration
  is picked in a given currency, every subsequent item on that same registration must be in that
  same currency.
- Once a chargeable item has *any* payment recorded against it (even partial), it can no longer be
  deleted while that payment stands; once it has been invoiced, it can never be deleted.

**Payments** are recorded per registration under "Charged service": pick a payment mode (`CARD`,
`CHECK`, `CASH`, `BANK_TRANSFER`), a payment type/debited item (which chargeable item type —
registration/hotel/optional-service — the money applies to), an amount, and a date; full or
partial payment is allowed.

**Toolbar actions on a registration:**
- **Summary** — totals of the properties/amounts across *all* registrations in the congress.
- **Confirmation** — generate a confirmation letter PDF for this registration's current state,
  downloadable or emailable to the attendee.
- **Invoice** — generate an invoice PDF covering the paid/payable chargeable items, downloadable
  or emailable; invoices also get queued for NAV e-invoice reporting (see Maintenance / Invoice
  report). An invoice can be stornoed (cancelled) and its payment date edited.

### Public online registration form (external, not part of this admin app)

This repo does not contain the public-facing form itself — it is a separate frontend that talks to
the `/api/registration/online/**` REST endpoints using a congress's public `uuid`. The flow it
drives is: fetch congress + currency-filtered registration types/hotel rooms/optional services +
custom questions by `uuid` → attendee fills the form and optionally enters a discount code →
submit → if the congress requires payment, redirect to Stripe Checkout or the KH Bank card payment
page; on return, payment status is recorded and the submission lands in Administration / Online Reg
for staff to accept or reject.

## Report menu (per selected congress)

All reports below reflect the live state of the currently selected congress and are downloadable:

- **Registration report** — ad-hoc report builder over registrations using selectable criteria.
- **Financial report** — snapshot of selected/charged/paid amounts, grouped by Personal, Group
  (sponsor) and Total.
- **Hotel general report** — accommodation snapshot for the whole congress.
- **Reservation by participants** / **Reservation by rooms** / **Hotel summary** — accommodation
  snapshots scoped to a specific hotel.
- **Ordered service by applicants** / **Optional service** — snapshots from the optional-services
  perspective.
- **Payment summary** — payments received, grouped by currency.
- **Regfee by participant** — registration-fee payments grouped by registration.
- **Regfee details** — registration-fee payments grouped by early/medium/late price tier.
- **Online custom answer report** — every custom question + the answers attendees gave via the
  online form.

## External integrations to be aware of when testing payment/invoicing flows

- **Stripe** — online-form card payments (`OnlinePaymentService`, Stripe Checkout redirect).
- **KH Bank** — Hungarian bank card payment gateway, an alternative to Stripe for the online form
  (signed request/response API).
- **NAV online invoicing** — every invoice issued (attendee or group/misc) is reported to the
  Hungarian tax authority; dev points at NAV's test endpoint, and a scheduled job polls and
  updates each invoice's reported status.

## Suggested end-to-end smoke test

1. Log in as `admin`/`admin`. Create/verify Company profile, a Country, a Currency, a Bank account.
2. Create a Congress; add a Registration type, select a Hotel + room, add an Optional service.
3. Select the congress from the header. Create a Registration manually; attach one of each
   chargeable item type; record a partial payment; generate a Confirmation and an Invoice PDF.
4. Enable Online registration config for the congress (no-payment mode is simplest to test without
   live gateway credentials); submit via the public API/form; accept it from Administration /
   Online Reg and confirm it becomes a Registration.
5. Create a Paying group, attach its subsidy to a chargeable item, then run it through Group
   financial → Group invoice.
6. Check Maintenance / Invoice report shows the invoices created above and their NAV status, and
   spot-check a couple of Report-menu reports reflect the data entered.
