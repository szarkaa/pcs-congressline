# Data migration `pcs_system_prod` -> `pcs_system_prod2`

Script: [`migrate.sql`](migrate.sql). Both schemas must be on the same MariaDB server (if not, restore a dump of the
old schema next to the new one first).

## How to run

1. Stop both applications and back up both schemas.
2. Start the new application once against an empty `pcs_system_prod2` (Liquibase creates the schema), then stop it.
3. `mariadb -u <admin> -p < migrate.sql` - an account with `SELECT` on the old and full rights on the new schema,
   not the read-only MCP account. Do not use `--force`, and use the `mariadb` client rather than a GUI.
4. Rehearse on a copy of production first.

The script copies with `INSERT ... SELECT`, so it contains no production data. It refuses to run if the target already
has business data or the source has a column it does not know. Data is committed only if row counts match.

## Basis of the comparison

The repository's first commit holds only `pom.xml`, so there is no "first commit" schema or code to compare against.
The old side is the live structure of `pcs_system_prod`; the new side is the schema Liquibase builds from HEAD (`eb3c562`).
Code changes were judged from the current code and git history.

## Table analysis

Every table not listed here is copied as is, with the same ids.

| Table / column | Change | What the script does |
| --- | --- | --- |
| `online_registation` | renamed to `online_registration`; adds `custom1_data`, `custom2_data`, `discount_amount` | renames; new columns stay NULL |
| `online_reg_config`, 44 rich-text columns | stored as gzip + Base64 (`RichTextHtmlCodec`), old: raw HTML | encodes in SQL; blank becomes NULL |
| `online_reg_config` | drops `roommate_required_visible`, `special_booking_request_visible`; adds custom data, attachment and extra-day fields | drops the values; new flags = false, labels and extra days NULL |
| `invoice_congress.workplace_id` | new, NOT NULL | match by congress + name, then congress + VAT number, else **create a workplace** from the invoice payer |
| `hotel` | adds `country_id` (NOT NULL), `state`; drops `fax` | `country_id` = HU, as the Liquibase changeset does |
| `registration` | adds `no_show`; drops `fax` | `no_show` = false |
| `company`, `paying_group`, `workplace` | drop `fax` | **fax values are not migrated** |
| `optional_service.reserved` | dropped, now computed | not migrated |
| `room_reservation_entry` | table dropped, availability is computed | **not migrated** |
| `invoice` | new unique index on `invoice_number` | later-issued duplicates get a suffix, see below |
| `jhi_user` | `activated` bit -> tinyint; new key columns | only users missing by login are created, password `changeit`; ids remapped by login |
| `jhi_user_authority`, `jhi_user_congress` | - | copied through the id mapping |
| `online_reg_discount_code`, `online_registation` discount type `REGISTRATION` | new types `NORMAL_REGISTRATION` / `EXTRA_REGISTRATION` added | copied as is; the code still handles `REGISTRATION` |
| `online_reg_config_custom*_values`, `pcs_file` | new | stay empty |

Skipped as requested: `DATABASECHANGELOG*`, `jhi_persistent_*`, `QRTZ_*`.

## Decisions you should check

- **Duplicate invoice numbers.** Production has 11 numbers issued twice. The schema stays exactly as Liquibase defines
  it. The invoice issued first (`created_date`, then `id`) keeps its number and the later one is stored as
  `<number> (duplicated)`. The stored number then differs from the printed invoice (and, for `CL` numbers, from what
  was sent to NAV). Stripping the suffix gives the original back.
- **Storno references follow the cancelled invoice.** A `storno_invoice_number` pointing at a duplicated number is set
  to the new number of the invoice it cancels (same number, cancelled, same registration / paying group / congress,
  opposite total). In production: 9870 gets `2022/CL/00836 (duplicated)`; 56262 stays unchanged; 20670 and 20673 cancel
  two identical invoices (20655, 20658) and are paired in issue order, so one of them gets the suffix. That pairing is
  a convention - the data does not record which storno cancels which. The script prints how many references it
  updated and how many it could not match (left unchanged).
- **Workplaces for miscellaneous invoices.** Of 10,625 rows in production, 6,205 match a workplace by exact name.
  The other (up to 4,420) rows go to VAT-number matching, then to newly created workplaces (one per distinct payer).
  Those show up in workplace lists. The script prints how many it created. A VAT-number match can pick a differently
  named workplace of the same company.
- **Default passwords.** `admin`, `user`, `system` and `anonymoususer` already exist in the new database and keep its
  seeded passwords, not the production ones. **Change `admin` and `user` immediately**, and have migrated users change
  `changeit`.
- **Invoice counters** in `company` (3397 regular, 737 pro forma, year 2026) match the highest issued numbers, so
  numbering continues.

## What was tested

On a local MariaDB 11.7 with the new schema built by Liquibase and a replica of the old structure holding a few
synthetic rows per table: the script commits; a second run is refused; rich text decodes with the application's own
codec (20,000 generated inputs); workplace matching, user id mapping and the duplicate-number suffixes (ordered by issue date) behave as above;
Liquibase has nothing further to run afterwards.

**Not tested:** real production data (value lengths, orphan references, speed), the server's MariaDB version, and the
application running on the migrated database.
