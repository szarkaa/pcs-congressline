-- =====================================================================================================
-- PCS data migration: pcs_system_prod (old application) -> pcs_system_prod2 (current Liquibase schema)
--
-- Run ON THE DATABASE SERVER with the mariadb client, as a user with SELECT on pcs_system_prod and
-- full rights on pcs_system_prod2 (NOT the read-only MCP account). Do not add --force.
--     mariadb -u <admin> -p < migrate.sql
--
-- Before running: stop both applications, back up both schemas, and start the NEW application once on
-- pcs_system_prod2 so that Liquibase has created the schema (then stop it again).
--
-- All data is copied server side with INSERT ... SELECT; the script contains no production data.
-- Data is loaded in one transaction and committed only if the row counts verify. The DDL before it
-- (helper routines) is auto-committed by MariaDB and is safe to re-run.
-- See MIGRATION.md next to this file for the analysis behind every transformation.
-- =====================================================================================================
SET NAMES utf8mb4;
SET SESSION sql_mode = 'STRICT_ALL_TABLES,NO_AUTO_VALUE_ON_ZERO,NO_ENGINE_SUBSTITUTION';
SET SESSION foreign_key_checks = 1;
SET SESSION unique_checks = 1;
USE `pcs_system_prod2`;

-- ---------- 0. Pre-flight: refuse to run on an unexpected source or target ----------
DROP PROCEDURE IF EXISTS mig_preflight;
DELIMITER //
CREATE PROCEDURE mig_preflight()
BEGIN
  DECLARE msg TEXT;
  -- every source column must be one this script knows about (catches schema drift)
  CREATE OR REPLACE TEMPORARY TABLE mig_known (t VARCHAR(64), c VARCHAR(64), PRIMARY KEY (t, c)) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
  INSERT INTO mig_known VALUES
    ('currency','id'),
    ('currency','currency'),
    ('country','id'),
    ('country','code'),
    ('country','name'),
    ('hotel','id'),
    ('hotel','name'),
    ('hotel','code'),
    ('hotel','city'),
    ('hotel','street'),
    ('hotel','zip_code'),
    ('hotel','latitude'),
    ('hotel','longitude'),
    ('hotel','phone'),
    ('hotel','email'),
    ('hotel','contact_name'),
    ('hotel','fax'),
    ('congress','id'),
    ('congress','meeting_code'),
    ('congress','name'),
    ('congress','start_date'),
    ('congress','end_date'),
    ('congress','contact_person'),
    ('congress','contact_email'),
    ('congress','program_number'),
    ('congress','additional_billing_text_hu'),
    ('congress','additional_billing_text_en'),
    ('congress','default_country_id'),
    ('congress','uuid'),
    ('congress','archive'),
    ('congress','website'),
    ('congress','migrated_from_congress_code'),
    ('bank_account','id'),
    ('bank_account','name'),
    ('bank_account','bank_name'),
    ('bank_account','bank_account'),
    ('bank_account','swift_code'),
    ('bank_account','currency_id'),
    ('bank_account','bank_address'),
    ('congress_bank_account','bank_accounts_id'),
    ('congress_bank_account','congresses_id'),
    ('congress_currencies','currencies_id'),
    ('congress_currencies','congresses_id'),
    ('congress_online_reg_currencies','congresses_id'),
    ('congress_online_reg_currencies','currencies_id'),
    ('congress_hotel','id'),
    ('congress_hotel','congress_id'),
    ('congress_hotel','hotel_id'),
    ('vat_info','id'),
    ('vat_info','name'),
    ('vat_info','vat'),
    ('vat_info','szj'),
    ('vat_info','chargeable_item_type'),
    ('vat_info','congress_id'),
    ('vat_info','vat_rate_type'),
    ('vat_info','vat_exception_reason'),
    ('room','id'),
    ('room','room_type'),
    ('room','bed'),
    ('room','quantity'),
    ('room','price'),
    ('room','currency_id'),
    ('room','vat_info_id'),
    ('room','congress_hotel_id'),
    ('room','online_visibility'),
    ('room','online_label'),
    ('room','online_external_link'),
    ('room','online_external_email'),
    ('rate','id'),
    ('rate','valid'),
    ('rate','currency_id'),
    ('rate','rate'),
    ('registration_type','id'),
    ('registration_type','code'),
    ('registration_type','name'),
    ('registration_type','first_reg_fee'),
    ('registration_type','first_deadline'),
    ('registration_type','second_reg_fee'),
    ('registration_type','second_deadline'),
    ('registration_type','third_reg_fee'),
    ('registration_type','registration_type'),
    ('registration_type','currency_id'),
    ('registration_type','vat_info_id'),
    ('registration_type','congress_id'),
    ('registration_type','online_type'),
    ('registration_type','online_visibility'),
    ('registration_type','online_label'),
    ('registration_type','online_order'),
    ('registration_type','name2'),
    ('optional_service','id'),
    ('optional_service','code'),
    ('optional_service','name'),
    ('optional_service','start_date'),
    ('optional_service','end_date'),
    ('optional_service','price'),
    ('optional_service','max_person'),
    ('optional_service','currency_id'),
    ('optional_service','vat_info_id'),
    ('optional_service','congress_id'),
    ('optional_service','online_type'),
    ('optional_service','online_visibility'),
    ('optional_service','online_label'),
    ('optional_service','online_order'),
    ('optional_service','reserved'),
    ('optional_text','id'),
    ('optional_text','name'),
    ('optional_text','optional_text'),
    ('optional_text','congress_id'),
    ('misc_service','id'),
    ('misc_service','name'),
    ('misc_service','description'),
    ('misc_service','measure'),
    ('misc_service','price'),
    ('misc_service','vat_info_id'),
    ('misc_service','currency_id'),
    ('misc_service','congress_id'),
    ('workplace','id'),
    ('workplace','name'),
    ('workplace','vat_reg_number'),
    ('workplace','department'),
    ('workplace','zip_code'),
    ('workplace','city'),
    ('workplace','street'),
    ('workplace','phone'),
    ('workplace','email'),
    ('workplace','country_id'),
    ('workplace','congress_id'),
    ('workplace','fax'),
    ('registration','id'),
    ('registration','reg_id'),
    ('registration','last_name'),
    ('registration','first_name'),
    ('registration','short_name'),
    ('registration','title'),
    ('registration','position'),
    ('registration','other_data'),
    ('registration','department'),
    ('registration','zip_code'),
    ('registration','city'),
    ('registration','street'),
    ('registration','phone'),
    ('registration','email'),
    ('registration','date_of_app'),
    ('registration','remark'),
    ('registration','on_spot'),
    ('registration','cancelled'),
    ('registration','presenter'),
    ('registration','closed'),
    ('registration','etiquette'),
    ('registration','workplace_id'),
    ('registration','country_id'),
    ('registration','congress_id'),
    ('registration','invoice_address'),
    ('registration','invoice_city'),
    ('registration','invoice_country_id'),
    ('registration','invoice_name'),
    ('registration','invoice_zip_code'),
    ('registration','invoice_tax_number'),
    ('registration','fax'),
    ('paying_group','id'),
    ('paying_group','name'),
    ('paying_group','zip_code'),
    ('paying_group','city'),
    ('paying_group','street'),
    ('paying_group','contact_name'),
    ('paying_group','email'),
    ('paying_group','phone'),
    ('paying_group','country_id'),
    ('paying_group','currency_id'),
    ('paying_group','congress_id'),
    ('paying_group','tax_number'),
    ('paying_group','fax'),
    ('paying_group_item','id'),
    ('paying_group_item','name'),
    ('paying_group_item','amount_percentage'),
    ('paying_group_item','amount_value'),
    ('paying_group_item','hotel_date_from'),
    ('paying_group_item','hotel_date_to'),
    ('paying_group_item','chargeable_item_type'),
    ('paying_group_item','paying_group_id'),
    ('chargeable_item','item_type'),
    ('chargeable_item','id'),
    ('chargeable_item','date_of_group_payment'),
    ('registration_registration_type','id'),
    ('registration_registration_type','reg_fee'),
    ('registration_registration_type','currency'),
    ('registration_registration_type','created_date'),
    ('registration_registration_type','acc_people'),
    ('registration_registration_type','registration_type_id'),
    ('registration_registration_type','paying_group_item_id'),
    ('registration_registration_type','registration_id'),
    ('ordered_optional_service','id'),
    ('ordered_optional_service','participant'),
    ('ordered_optional_service','created_date'),
    ('ordered_optional_service','optional_service_id'),
    ('ordered_optional_service','paying_group_item_id'),
    ('ordered_optional_service','registration_id'),
    ('charged_service','id'),
    ('charged_service','payment_mode'),
    ('charged_service','payment_type'),
    ('charged_service','date_of_payment'),
    ('charged_service','amount'),
    ('charged_service','card_type'),
    ('charged_service','card_number'),
    ('charged_service','card_expiration_date'),
    ('charged_service','transaction_id'),
    ('charged_service','comment'),
    ('charged_service','registration_id'),
    ('charged_service','chargeable_item_id'),
    ('acc_people','id'),
    ('acc_people','title'),
    ('acc_people','last_name'),
    ('acc_people','first_name'),
    ('acc_people','registration_registration_type_id'),
    ('room_reservation','id'),
    ('room_reservation','shared'),
    ('room_reservation','arrival_date'),
    ('room_reservation','departure_date'),
    ('room_reservation','room_id'),
    ('room_reservation_registration','id'),
    ('room_reservation_registration','created_date'),
    ('room_reservation_registration','comment'),
    ('room_reservation_registration','room_reservation_id'),
    ('room_reservation_registration','registration_id'),
    ('room_reservation_registration','paying_group_item_id'),
    ('company','id'),
    ('company','name'),
    ('company','name_2'),
    ('company','address_2'),
    ('company','tax_number'),
    ('company','eu_tax_number'),
    ('company','phone'),
    ('company','licence_number'),
    ('company','invoice_number_prefix'),
    ('company','invoice_number'),
    ('company','building'),
    ('company','city'),
    ('company','country_code'),
    ('company','door'),
    ('company','floor'),
    ('company','number'),
    ('company','public_place_category'),
    ('company','staircase'),
    ('company','street_name'),
    ('company','zip_code'),
    ('company','annual_year_prefix'),
    ('company','payment_trx_id'),
    ('company','proforma_invoice_number'),
    ('company','fax'),
    ('invoice','id'),
    ('invoice','invoice_number'),
    ('invoice','storno_invoice_number'),
    ('invoice','optional_name'),
    ('invoice','vat_reg_number'),
    ('invoice','city'),
    ('invoice','zip_code'),
    ('invoice','street'),
    ('invoice','country'),
    ('invoice','optional_text'),
    ('invoice','start_date'),
    ('invoice','end_date'),
    ('invoice','payment_deadline'),
    ('invoice','billing_method'),
    ('invoice','bank_name'),
    ('invoice','bank_account'),
    ('invoice','swift_code'),
    ('invoice','print_locale'),
    ('invoice','storno'),
    ('invoice','stornired'),
    ('invoice','created_date'),
    ('invoice','date_of_fulfilment'),
    ('invoice','name1'),
    ('invoice','name2'),
    ('invoice','exchange_rate'),
    ('invoice','nav_status'),
    ('invoice','nav_trx_id'),
    ('invoice','bank_address'),
    ('invoice','country_code'),
    ('invoice','nav_vat_category'),
    ('invoice','invoice_type'),
    ('invoice','name3'),
    ('invoice_charge','id'),
    ('invoice_charge','amount'),
    ('invoice_charge','currency'),
    ('invoice_charge','item_desc'),
    ('invoice_charge','item_name'),
    ('invoice_charge','item_type'),
    ('invoice_charge','invoice'),
    ('invoice_item','id'),
    ('invoice_item','currency'),
    ('invoice_item','item_desc'),
    ('invoice_item','item_name'),
    ('invoice_item','item_type'),
    ('invoice_item','szj'),
    ('invoice_item','total'),
    ('invoice_item','unit_price'),
    ('invoice_item','vat'),
    ('invoice_item','vat_base'),
    ('invoice_item','vat_value'),
    ('invoice_item','invoice'),
    ('invoice_item','vat_name'),
    ('invoice_item','unit'),
    ('invoice_item','unit_of_measure'),
    ('invoice_item','vat_rate_type'),
    ('invoice_item','vat_exception_reason'),
    ('invoice_nav_validation','id'),
    ('invoice_nav_validation','error_code'),
    ('invoice_nav_validation','message'),
    ('invoice_nav_validation','validation_severity'),
    ('invoice_nav_validation','validation_type'),
    ('invoice_nav_validation','invoice'),
    ('invoice_registration','id'),
    ('invoice_registration','invoice_id'),
    ('invoice_registration','registration_id'),
    ('invoice_registration','date_of_payment'),
    ('invoice_paying_group','id'),
    ('invoice_paying_group','date_of_group_payment'),
    ('invoice_paying_group','invoice_id'),
    ('invoice_paying_group','paying_group_id'),
    ('invoice_congress','id'),
    ('invoice_congress','congress_id'),
    ('invoice_congress','invoice_id'),
    ('invoice_congress','date_of_payment'),
    ('chargeable_item_invoice_history','id'),
    ('chargeable_item_invoice_history','chargeable_item'),
    ('chargeable_item_invoice_history','invoice'),
    ('charged_service_invoice_history','id'),
    ('charged_service_invoice_history','charged_service'),
    ('charged_service_invoice_history','invoice'),
    ('group_discount_payment','id'),
    ('group_discount_payment','payment_type'),
    ('group_discount_payment','date_of_payment'),
    ('group_discount_payment','amount'),
    ('group_discount_payment','currency_id'),
    ('group_discount_payment','congress_id'),
    ('group_discount_payment','paying_group_id'),
    ('group_discount_invoice_history','id'),
    ('group_discount_invoice_history','invoice_id'),
    ('group_discount_invoice_history','chargeable_item_id'),
    ('misc_invoice_item','id'),
    ('misc_invoice_item','item_quantity'),
    ('misc_invoice_item','misc_service_id'),
    ('misc_invoice_item','invoice_id'),
    ('misc_invoice_item','date_of_payment'),
    ('online_reg_config','id'),
    ('online_reg_config','city_required'),
    ('online_reg_config','city_visible'),
    ('online_reg_config','closed'),
    ('online_reg_config','color_code'),
    ('online_reg_config','department_required'),
    ('online_reg_config','department_visible'),
    ('online_reg_config','email_required'),
    ('online_reg_config','email_visible'),
    ('online_reg_config','fax_required'),
    ('online_reg_config','fax_visible'),
    ('online_reg_config','first_name_required'),
    ('online_reg_config','first_name_visible'),
    ('online_reg_config','last_name_required'),
    ('online_reg_config','last_name_visible'),
    ('online_reg_config','phone_required'),
    ('online_reg_config','phone_visible'),
    ('online_reg_config','position_required'),
    ('online_reg_config','position_visible'),
    ('online_reg_config','street_required'),
    ('online_reg_config','street_visible'),
    ('online_reg_config','title_required'),
    ('online_reg_config','title_visible'),
    ('online_reg_config','zip_code_required'),
    ('online_reg_config','zip_code_visible'),
    ('online_reg_config','congress_id'),
    ('online_reg_config','country_required'),
    ('online_reg_config','country_visible'),
    ('online_reg_config','other_data_required'),
    ('online_reg_config','other_data_visible'),
    ('online_reg_config','header_normal_content_type'),
    ('online_reg_config','header_normal_name'),
    ('online_reg_config','billing_remark_en'),
    ('online_reg_config','billing_remark_hu'),
    ('online_reg_config','browser_remark_en'),
    ('online_reg_config','browser_remark_hu'),
    ('online_reg_config','gdpr_remark_en'),
    ('online_reg_config','gdpr_remark_hu'),
    ('online_reg_config','marketing_remark_en'),
    ('online_reg_config','marketing_remark_hu'),
    ('online_reg_config','optional_service_remark_en'),
    ('online_reg_config','optional_service_remark_hu'),
    ('online_reg_config','other_data_label_en'),
    ('online_reg_config','other_data_label_hu'),
    ('online_reg_config','personal_data_remark_en'),
    ('online_reg_config','personal_data_remark_hu'),
    ('online_reg_config','position_label_en'),
    ('online_reg_config','position_label_hu'),
    ('online_reg_config','reg_type_first_fee_label_en'),
    ('online_reg_config','reg_type_first_fee_label_hu'),
    ('online_reg_config','reg_type_remark_en'),
    ('online_reg_config','reg_type_remark_hu'),
    ('online_reg_config','reg_type_second_fee_label_en'),
    ('online_reg_config','reg_type_second_fee_label_hu'),
    ('online_reg_config','reg_type_third_fee_label_en'),
    ('online_reg_config','reg_type_third_fee_label_hu'),
    ('online_reg_config','room_remark_en'),
    ('online_reg_config','room_remark_hu'),
    ('online_reg_config','terms_and_conditions_remark_en'),
    ('online_reg_config','terms_and_conditions_remark_hu'),
    ('online_reg_config','workplace_required'),
    ('online_reg_config','workplace_visible'),
    ('online_reg_config','header_normal'),
    ('online_reg_config','bank_transfer_info_en'),
    ('online_reg_config','bank_transfer_info_hu'),
    ('online_reg_config','bank_transfer_visible'),
    ('online_reg_config','check_visible'),
    ('online_reg_config','credit_card_visible'),
    ('online_reg_config','conditions_and_granting_remark_en'),
    ('online_reg_config','conditions_and_granting_remark_hu'),
    ('online_reg_config','optional_service_extra_title_en'),
    ('online_reg_config','optional_service_extra_title_hu'),
    ('online_reg_config','reg_type_extra_title_en'),
    ('online_reg_config','reg_type_extra_title_hu'),
    ('online_reg_config','default_country_id'),
    ('online_reg_config','no_payment_required'),
    ('online_reg_config','title_selectable'),
    ('online_reg_config','payment_supplier'),
    ('online_reg_config','stripe_secret_key'),
    ('online_reg_config','stripe_public_key'),
    ('online_reg_config','browser_remark_es'),
    ('online_reg_config','position_label_es'),
    ('online_reg_config','other_data_label_es'),
    ('online_reg_config','reg_type_first_fee_label_es'),
    ('online_reg_config','reg_type_second_fee_label_es'),
    ('online_reg_config','reg_type_third_fee_label_es'),
    ('online_reg_config','reg_type_extra_title_es'),
    ('online_reg_config','optional_service_extra_title_es'),
    ('online_reg_config','personal_data_remark_es'),
    ('online_reg_config','reg_type_remark_es'),
    ('online_reg_config','room_remark_es'),
    ('online_reg_config','optional_service_remark_es'),
    ('online_reg_config','billing_remark_es'),
    ('online_reg_config','bank_transfer_info_es'),
    ('online_reg_config','terms_and_conditions_remark_es'),
    ('online_reg_config','gdpr_remark_es'),
    ('online_reg_config','marketing_remark_es'),
    ('online_reg_config','conditions_and_granting_remark_es'),
    ('online_reg_config','browser_remark_pt'),
    ('online_reg_config','position_label_pt'),
    ('online_reg_config','other_data_label_pt'),
    ('online_reg_config','reg_type_first_fee_label_pt'),
    ('online_reg_config','reg_type_second_fee_label_pt'),
    ('online_reg_config','reg_type_third_fee_label_pt'),
    ('online_reg_config','reg_type_extra_title_pt'),
    ('online_reg_config','optional_service_extra_title_pt'),
    ('online_reg_config','personal_data_remark_pt'),
    ('online_reg_config','reg_type_remark_pt'),
    ('online_reg_config','room_remark_pt'),
    ('online_reg_config','optional_service_remark_pt'),
    ('online_reg_config','billing_remark_pt'),
    ('online_reg_config','bank_transfer_info_pt'),
    ('online_reg_config','terms_and_conditions_remark_pt'),
    ('online_reg_config','gdpr_remark_pt'),
    ('online_reg_config','marketing_remark_pt'),
    ('online_reg_config','conditions_and_granting_remark_pt'),
    ('online_reg_config','roommate_required_visible'),
    ('online_reg_config','special_booking_request_visible'),
    ('online_reg_config_other_data_en_values','online_reg_config_id'),
    ('online_reg_config_other_data_en_values','value'),
    ('online_reg_config_other_data_es_values','online_reg_config_id'),
    ('online_reg_config_other_data_es_values','value'),
    ('online_reg_config_other_data_hu_values','online_reg_config_id'),
    ('online_reg_config_other_data_hu_values','value'),
    ('online_reg_config_other_data_pt_values','online_reg_config_id'),
    ('online_reg_config_other_data_pt_values','value'),
    ('online_reg_config_position_en_values','online_reg_config_id'),
    ('online_reg_config_position_en_values','value'),
    ('online_reg_config_position_es_values','online_reg_config_id'),
    ('online_reg_config_position_es_values','value'),
    ('online_reg_config_position_hu_values','online_reg_config_id'),
    ('online_reg_config_position_hu_values','value'),
    ('online_reg_config_position_pt_values','online_reg_config_id'),
    ('online_reg_config_position_pt_values','value'),
    ('online_reg_config_workplace_en_values','online_reg_config_id'),
    ('online_reg_config_workplace_en_values','value'),
    ('online_reg_config_workplace_es_values','online_reg_config_id'),
    ('online_reg_config_workplace_es_values','value'),
    ('online_reg_config_workplace_hu_values','online_reg_config_id'),
    ('online_reg_config_workplace_hu_values','value'),
    ('online_reg_config_workplace_pt_values','online_reg_config_id'),
    ('online_reg_config_workplace_pt_values','value'),
    ('online_reg_custom_question','id'),
    ('online_reg_custom_question','congress_id'),
    ('online_reg_custom_question','question'),
    ('online_reg_custom_question','question_order'),
    ('online_reg_custom_question','required'),
    ('online_reg_custom_question','currency_id'),
    ('online_reg_custom_question','online_visibility'),
    ('online_reg_custom_question_answers','online_reg_custom_question_id'),
    ('online_reg_custom_question_answers','value'),
    ('online_reg_discount_code','id'),
    ('online_reg_discount_code','code'),
    ('online_reg_discount_code','discount_type'),
    ('online_reg_discount_code','discount_percentage'),
    ('online_reg_discount_code','congress_id'),
    ('online_registation','id'),
    ('online_registation','arrival_date'),
    ('online_registation','check_address'),
    ('online_registation','check_name'),
    ('online_registation','city'),
    ('online_registation','department'),
    ('online_registation','departure_date'),
    ('online_registation','email'),
    ('online_registation','first_name'),
    ('online_registation','invoice_address'),
    ('online_registation','invoice_name'),
    ('online_registation','invoice_reference_number'),
    ('online_registation','invoice_tax_number'),
    ('online_registation','last_name'),
    ('online_registation','newsletter'),
    ('online_registation','other_data'),
    ('online_registation','payment_method'),
    ('online_registation','phone'),
    ('online_registation','position'),
    ('online_registation','roommate'),
    ('online_registation','street'),
    ('online_registation','title'),
    ('online_registation','zip_code'),
    ('online_registation','congress_id'),
    ('online_registation','country_id'),
    ('online_registation','registration_type_id'),
    ('online_registation','room_id'),
    ('online_registation','room_remark'),
    ('online_registation','card_expiry_month'),
    ('online_registation','card_expiry_year'),
    ('online_registation','card_holder_address'),
    ('online_registation','card_holder_name'),
    ('online_registation','card_number'),
    ('online_registation','workplace'),
    ('online_registation','card_type'),
    ('online_registation','payment_trx_auth_code'),
    ('online_registation','payment_trx_id'),
    ('online_registation','payment_trx_result_code'),
    ('online_registation','invoice_city'),
    ('online_registation','invoice_country_id'),
    ('online_registation','invoice_zip_code'),
    ('online_registation','payment_trx_date'),
    ('online_registation','date_of_app'),
    ('online_registation','bank_auth_number'),
    ('online_registation','payment_trx_result_message'),
    ('online_registation','currency'),
    ('online_registation','discount_code'),
    ('online_registation','discount_percentage'),
    ('online_registation','discount_type'),
    ('online_registation','payment_trx_status'),
    ('online_registation','payment_order_number'),
    ('online_registration_registration_type','id'),
    ('online_registration_registration_type','registration_id'),
    ('online_registration_registration_type','registration_type_id'),
    ('acc_people_online','id'),
    ('acc_people_online','first_name'),
    ('acc_people_online','last_name'),
    ('acc_people_online','title'),
    ('acc_people_online','online_registration_registration_type_id'),
    ('online_registration_optional_service','id'),
    ('online_registration_optional_service','participant'),
    ('online_registration_optional_service','registration_id'),
    ('online_registration_optional_service','optional_service_id'),
    ('online_registration_custom_answer','id'),
    ('online_registration_custom_answer','answer'),
    ('online_registration_custom_answer','registration_id'),
    ('online_registration_custom_answer','online_registration_id'),
    ('online_registration_custom_answer','question_id'),
    ('online_registration_custom_answer','created_date'),
    ('payment_transaction','id'),
    ('payment_transaction','transaction_id'),
    ('payment_transaction','payment_trx_auth_code'),
    ('payment_transaction','payment_trx_result_code'),
    ('payment_transaction','payment_trx_result_message'),
    ('payment_transaction','payment_trx_date'),
    ('payment_transaction','bank_auth_number'),
    ('payment_transaction','merchant_id'),
    ('payment_transaction','amount'),
    ('payment_transaction','currency'),
    ('payment_transaction','congress_id'),
    ('payment_transaction','title'),
    ('payment_transaction','last_name'),
    ('payment_transaction','first_name'),
    ('payment_transaction','email'),
    ('payment_transaction','payment_trx_status'),
    ('payment_transaction','payment_order_number'),
    ('payment_refund_transaction','id'),
    ('payment_refund_transaction','transaction_id'),
    ('payment_refund_transaction','payment_trx_auth_code'),
    ('payment_refund_transaction','payment_trx_result_code'),
    ('payment_refund_transaction','payment_trx_result_message'),
    ('payment_refund_transaction','payment_trx_date'),
    ('payment_refund_transaction','amount'),
    ('payment_refund_transaction','currency'),
    ('payment_refund_transaction','bank_auth_number'),
    ('payment_refund_transaction','payment_trx_status'),
    ('jhi_authority','name'),
    ('jhi_user','id'),
    ('jhi_user','login'),
    ('jhi_user','password_hash'),
    ('jhi_user','first_name'),
    ('jhi_user','last_name'),
    ('jhi_user','email'),
    ('jhi_user','activated'),
    ('jhi_user','lang_key'),
    ('jhi_user','activation_key'),
    ('jhi_user','reset_key'),
    ('jhi_user','created_by'),
    ('jhi_user','created_date'),
    ('jhi_user','reset_date'),
    ('jhi_user','last_modified_by'),
    ('jhi_user','last_modified_date'),
    ('jhi_user_authority','user_id'),
    ('jhi_user_authority','authority_name'),
    ('jhi_user_congress','user_id'),
    ('jhi_user_congress','congress_id');
  SELECT LEFT(GROUP_CONCAT(CONCAT(x.TABLE_NAME, '.', x.COLUMN_NAME) SEPARATOR ', '), 100) INTO msg
    FROM information_schema.COLUMNS x
    LEFT JOIN mig_known k ON k.t = CONVERT(x.TABLE_NAME USING utf8mb4) COLLATE utf8mb4_general_ci
                        AND k.c = CONVERT(x.COLUMN_NAME USING utf8mb4) COLLATE utf8mb4_general_ci
   WHERE x.TABLE_SCHEMA = 'pcs_system_prod' AND k.t IS NULL
     AND x.TABLE_NAME NOT LIKE 'QRTZ\_%' AND x.TABLE_NAME NOT IN ('DATABASECHANGELOG', 'DATABASECHANGELOGLOCK', 'jhi_persistent_audit_event', 'jhi_persistent_audit_evt_data', 'jhi_persistent_token', 'room_reservation_entry');
  IF msg IS NOT NULL THEN
    SET msg = CONCAT('Unhandled source columns: ', msg);
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = msg;
  END IF;
  IF ((SELECT COUNT(*) FROM `pcs_system_prod2`.`currency`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`country`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`hotel`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`congress`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`bank_account`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`congress_bank_account`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`congress_currencies`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`congress_online_reg_currencies`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`congress_hotel`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`vat_info`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`room`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`rate`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`registration_type`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`optional_service`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`optional_text`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`misc_service`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`workplace`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`registration`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`paying_group`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`paying_group_item`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`chargeable_item`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`registration_registration_type`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`ordered_optional_service`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`charged_service`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`acc_people`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`room_reservation`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`room_reservation_registration`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`company`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`invoice`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`invoice_charge`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`invoice_item`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`invoice_nav_validation`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`invoice_registration`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`invoice_paying_group`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`invoice_congress`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`chargeable_item_invoice_history`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`charged_service_invoice_history`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`group_discount_payment`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`group_discount_invoice_history`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`misc_invoice_item`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_config`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_config_other_data_en_values`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_config_other_data_es_values`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_config_other_data_hu_values`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_config_other_data_pt_values`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_config_position_en_values`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_config_position_es_values`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_config_position_hu_values`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_config_position_pt_values`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_config_workplace_en_values`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_config_workplace_es_values`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_config_workplace_hu_values`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_config_workplace_pt_values`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_custom_question`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_custom_question_answers`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_discount_code`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_registration`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_registration_registration_type`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`acc_people_online`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_registration_optional_service`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_registration_custom_answer`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`payment_transaction`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`payment_refund_transaction`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_config_custom1_data_en_values`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_config_custom1_data_es_values`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_config_custom1_data_hu_values`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_config_custom1_data_pt_values`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_config_custom2_data_en_values`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_config_custom2_data_es_values`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_config_custom2_data_hu_values`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_config_custom2_data_pt_values`) +
      (SELECT COUNT(*) FROM `pcs_system_prod2`.`pcs_file`)) <> 0 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Target schema already contains business data - aborting';
  END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod`.`country` WHERE code = 'HU') = 0 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Country HU not found in source (needed for hotel.country_id)';
  END IF;
  IF EXISTS (SELECT 1 FROM `pcs_system_prod`.`jhi_user` o JOIN `pcs_system_prod2`.`jhi_user` n
              ON CONVERT(n.email USING utf8mb4) COLLATE utf8mb4_general_ci = CONVERT(o.email USING utf8mb4) COLLATE utf8mb4_general_ci
             WHERE CONVERT(n.login USING utf8mb4) COLLATE utf8mb4_general_ci <> CONVERT(o.login USING utf8mb4) COLLATE utf8mb4_general_ci) THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'A source user shares an e-mail with a different target user';
  END IF;
END//
DELIMITER ;
CALL mig_preflight();

-- ---------- 1. Rich text: raw HTML -> gzip + Base64 (format of RichTextHtmlCodec.decodeFromDb) ----------
DROP FUNCTION IF EXISTS mig_rich;
DELIMITER //
CREATE FUNCTION mig_rich(v LONGTEXT CHARACTER SET utf8mb4) RETURNS LONGTEXT CHARACTER SET ascii DETERMINISTIC NO SQL
BEGIN
  DECLARE x, c LONGBLOB;
  DECLARE i INT DEFAULT 0;
  IF v IS NULL OR TRIM(REPLACE(REPLACE(REPLACE(v, '\r', ''), '\n', ''), '\t', '')) = '' THEN RETURN NULL; END IF;
  IF v REGEXP '^H4sI[A-Za-z0-9+/]+=*$' THEN RETURN v; END IF;          -- already encoded
  SET x = CAST(REPLACE(v, '\r\n', '\n') AS BINARY);
  SET c = COMPRESS(x);
  -- COMPRESS() appends '.' when its output ends with a space, which would corrupt the slice below;
  -- in that (rare) case add a harmless newline to the HTML and compress again.
  WHILE RIGHT(c, 2) = X'202E' AND i < 5 DO
    SET x = CONCAT(x, X'0A'); SET c = COMPRESS(x); SET i = i + 1;
  END WHILE;
  -- COMPRESS() = 4 byte length + 2 byte zlib header + raw deflate + 4 byte adler32
  -- gzip       = 10 byte header + raw deflate + CRC32 (LE) + length (LE)
  RETURN REPLACE(TO_BASE64(CONCAT(
      X'1F8B08000000000000FF',
      SUBSTRING(c, 7, LENGTH(c) - 10),
      REVERSE(UNHEX(LPAD(HEX(CRC32(x)), 8, '0'))),
      REVERSE(UNHEX(LPAD(HEX(LENGTH(x)), 8, '0'))))), '\n', '');
END//
DELIMITER ;

-- ---------- 2. Legacy duplicate invoice numbers ----------
-- The old data holds a few invoice numbers twice, while the new schema requires them to be unique. The invoice
-- issued first (created_date, then id) keeps its number; each later one gets a " (duplicated)" suffix
-- (" (duplicated 3)", ... should a number occur more than twice). The schema itself is not changed.
CREATE OR REPLACE TEMPORARY TABLE mig_dup_invoice (id BIGINT PRIMARY KEY, new_number VARCHAR(64) NOT NULL)
  CHARACTER SET utf8mb4;
INSERT INTO mig_dup_invoice
SELECT x.id, CONCAT(x.invoice_number, IF(x.rn = 2, ' (duplicated)', CONCAT(' (duplicated ', x.rn, ')')))
  FROM (SELECT id, invoice_number,
               ROW_NUMBER() OVER (PARTITION BY invoice_number ORDER BY created_date, id) AS rn
          FROM `pcs_system_prod`.invoice WHERE invoice_number IS NOT NULL) x
 WHERE x.rn > 1;

-- Storno invoices point at the cancelled invoice by number, so a reference to a duplicated number has to follow
-- the invoice it really cancels: same number, cancelled (stornired), same registration / paying group / congress and
-- the opposite total. Identical candidates are paired with their stornos in issue order.
CREATE OR REPLACE TEMPORARY TABLE mig_cancelled (id BIGINT PRIMARY KEY, num VARCHAR(64), link VARCHAR(512),
  total DECIMAL(14,2), created DATE) CHARACTER SET utf8mb4;
INSERT INTO mig_cancelled
SELECT i.id, i.invoice_number,
       CONCAT_WS('|',
           IFNULL((SELECT GROUP_CONCAT(r.registration_id ORDER BY r.registration_id) FROM `pcs_system_prod`.invoice_registration r WHERE r.invoice_id = i.id), ''),
           IFNULL((SELECT GROUP_CONCAT(g.paying_group_id ORDER BY g.paying_group_id) FROM `pcs_system_prod`.invoice_paying_group g WHERE g.invoice_id = i.id), ''),
           IFNULL((SELECT GROUP_CONCAT(c.congress_id ORDER BY c.congress_id) FROM `pcs_system_prod`.invoice_congress c WHERE c.invoice_id = i.id), '')),
       IFNULL((SELECT SUM(t.total) FROM `pcs_system_prod`.invoice_item t WHERE t.invoice = i.id), 0), i.created_date
  FROM `pcs_system_prod`.invoice i
 WHERE i.stornired = 1 AND i.invoice_number IN (SELECT invoice_number FROM `pcs_system_prod`.invoice WHERE invoice_number IS NOT NULL GROUP BY invoice_number HAVING COUNT(*) > 1);

CREATE OR REPLACE TEMPORARY TABLE mig_storno (id BIGINT PRIMARY KEY, num VARCHAR(64), link VARCHAR(512),
  total DECIMAL(14,2), created DATE) CHARACTER SET utf8mb4;
INSERT INTO mig_storno
SELECT i.id, i.storno_invoice_number,
       CONCAT_WS('|',
           IFNULL((SELECT GROUP_CONCAT(r.registration_id ORDER BY r.registration_id) FROM `pcs_system_prod`.invoice_registration r WHERE r.invoice_id = i.id), ''),
           IFNULL((SELECT GROUP_CONCAT(g.paying_group_id ORDER BY g.paying_group_id) FROM `pcs_system_prod`.invoice_paying_group g WHERE g.invoice_id = i.id), ''),
           IFNULL((SELECT GROUP_CONCAT(c.congress_id ORDER BY c.congress_id) FROM `pcs_system_prod`.invoice_congress c WHERE c.invoice_id = i.id), '')),
       -IFNULL((SELECT SUM(t.total) FROM `pcs_system_prod`.invoice_item t WHERE t.invoice = i.id), 0), i.created_date
  FROM `pcs_system_prod`.invoice i
 WHERE i.storno = 1 AND i.storno_invoice_number IN (SELECT invoice_number FROM `pcs_system_prod`.invoice WHERE invoice_number IS NOT NULL GROUP BY invoice_number HAVING COUNT(*) > 1);

CREATE OR REPLACE TEMPORARY TABLE mig_storno_ref (id BIGINT PRIMARY KEY, new_ref VARCHAR(64) NOT NULL)
  CHARACTER SET utf8mb4;
INSERT INTO mig_storno_ref
SELECT s.id, IFNULL(d.new_number, c.num)
  FROM (SELECT id, num, link, total, ROW_NUMBER() OVER (PARTITION BY num, link, total ORDER BY created, id) rn
          FROM mig_storno) s
  JOIN (SELECT id, num, link, total, ROW_NUMBER() OVER (PARTITION BY num, link, total ORDER BY created, id) rn
          FROM mig_cancelled) c
    ON c.num = s.num AND c.link = s.link AND c.total = s.total AND c.rn = s.rn
  LEFT JOIN mig_dup_invoice d ON d.id = c.id;

-- ---------- 3. Data ----------
START TRANSACTION;
INSERT INTO `pcs_system_prod2`.`currency`
  (`id`, `currency`)
SELECT s.`id`, s.`currency`
  FROM `pcs_system_prod`.`currency` s;
INSERT INTO `pcs_system_prod2`.`country`
  (`id`, `code`, `name`)
SELECT s.`id`, s.`code`, s.`name`
  FROM `pcs_system_prod`.`country` s;
INSERT INTO `pcs_system_prod2`.`hotel`
  (`id`, `name`, `code`, `city`, `street`, `zip_code`, `latitude`, `longitude`, `phone`, `email`, `contact_name`, `country_id`)
SELECT s.`id`, s.`name`, s.`code`, s.`city`, s.`street`, s.`zip_code`, s.`latitude`, s.`longitude`, s.`phone`, s.`email`, s.`contact_name`, (SELECT c.id FROM country c WHERE c.code = 'HU' ORDER BY c.id LIMIT 1)
  FROM `pcs_system_prod`.`hotel` s;
INSERT INTO `pcs_system_prod2`.`congress`
  (`id`, `meeting_code`, `name`, `start_date`, `end_date`, `contact_person`, `contact_email`, `program_number`, `additional_billing_text_hu`, `additional_billing_text_en`, `default_country_id`, `uuid`, `archive`, `website`, `migrated_from_congress_code`)
SELECT s.`id`, s.`meeting_code`, s.`name`, s.`start_date`, s.`end_date`, s.`contact_person`, s.`contact_email`, s.`program_number`, s.`additional_billing_text_hu`, s.`additional_billing_text_en`, s.`default_country_id`, s.`uuid`, s.`archive`, s.`website`, s.`migrated_from_congress_code`
  FROM `pcs_system_prod`.`congress` s;
INSERT INTO `pcs_system_prod2`.`bank_account`
  (`id`, `name`, `bank_name`, `bank_account`, `swift_code`, `currency_id`, `bank_address`)
SELECT s.`id`, s.`name`, s.`bank_name`, s.`bank_account`, s.`swift_code`, s.`currency_id`, s.`bank_address`
  FROM `pcs_system_prod`.`bank_account` s;
INSERT INTO `pcs_system_prod2`.`congress_bank_account`
  (`bank_accounts_id`, `congresses_id`)
SELECT s.`bank_accounts_id`, s.`congresses_id`
  FROM `pcs_system_prod`.`congress_bank_account` s;
INSERT INTO `pcs_system_prod2`.`congress_currencies`
  (`currencies_id`, `congresses_id`)
SELECT s.`currencies_id`, s.`congresses_id`
  FROM `pcs_system_prod`.`congress_currencies` s;
INSERT INTO `pcs_system_prod2`.`congress_online_reg_currencies`
  (`congresses_id`, `currencies_id`)
SELECT s.`congresses_id`, s.`currencies_id`
  FROM `pcs_system_prod`.`congress_online_reg_currencies` s;
INSERT INTO `pcs_system_prod2`.`congress_hotel`
  (`id`, `congress_id`, `hotel_id`)
SELECT s.`id`, s.`congress_id`, s.`hotel_id`
  FROM `pcs_system_prod`.`congress_hotel` s;
INSERT INTO `pcs_system_prod2`.`vat_info`
  (`id`, `name`, `vat`, `szj`, `chargeable_item_type`, `congress_id`, `vat_rate_type`, `vat_exception_reason`)
SELECT s.`id`, s.`name`, s.`vat`, s.`szj`, s.`chargeable_item_type`, s.`congress_id`, s.`vat_rate_type`, s.`vat_exception_reason`
  FROM `pcs_system_prod`.`vat_info` s;
INSERT INTO `pcs_system_prod2`.`room`
  (`id`, `room_type`, `bed`, `quantity`, `price`, `currency_id`, `vat_info_id`, `congress_hotel_id`, `online_visibility`, `online_label`, `online_external_link`, `online_external_email`)
SELECT s.`id`, s.`room_type`, s.`bed`, s.`quantity`, s.`price`, s.`currency_id`, s.`vat_info_id`, s.`congress_hotel_id`, s.`online_visibility`, s.`online_label`, s.`online_external_link`, s.`online_external_email`
  FROM `pcs_system_prod`.`room` s;
INSERT INTO `pcs_system_prod2`.`rate`
  (`id`, `valid`, `currency_id`, `rate`)
SELECT s.`id`, s.`valid`, s.`currency_id`, s.`rate`
  FROM `pcs_system_prod`.`rate` s;
INSERT INTO `pcs_system_prod2`.`registration_type`
  (`id`, `code`, `name`, `first_reg_fee`, `first_deadline`, `second_reg_fee`, `second_deadline`, `third_reg_fee`, `registration_type`, `currency_id`, `vat_info_id`, `congress_id`, `online_type`, `online_visibility`, `online_label`, `online_order`, `name2`)
SELECT s.`id`, s.`code`, s.`name`, s.`first_reg_fee`, s.`first_deadline`, s.`second_reg_fee`, s.`second_deadline`, s.`third_reg_fee`, s.`registration_type`, s.`currency_id`, s.`vat_info_id`, s.`congress_id`, s.`online_type`, s.`online_visibility`, s.`online_label`, s.`online_order`, s.`name2`
  FROM `pcs_system_prod`.`registration_type` s;
INSERT INTO `pcs_system_prod2`.`optional_service`
  (`id`, `code`, `name`, `start_date`, `end_date`, `price`, `max_person`, `currency_id`, `vat_info_id`, `congress_id`, `online_type`, `online_visibility`, `online_label`, `online_order`)
SELECT s.`id`, s.`code`, s.`name`, s.`start_date`, s.`end_date`, s.`price`, s.`max_person`, s.`currency_id`, s.`vat_info_id`, s.`congress_id`, s.`online_type`, s.`online_visibility`, s.`online_label`, s.`online_order`
  FROM `pcs_system_prod`.`optional_service` s;
INSERT INTO `pcs_system_prod2`.`optional_text`
  (`id`, `name`, `optional_text`, `congress_id`)
SELECT s.`id`, s.`name`, s.`optional_text`, s.`congress_id`
  FROM `pcs_system_prod`.`optional_text` s;
INSERT INTO `pcs_system_prod2`.`misc_service`
  (`id`, `name`, `description`, `measure`, `price`, `vat_info_id`, `currency_id`, `congress_id`)
SELECT s.`id`, s.`name`, s.`description`, s.`measure`, s.`price`, s.`vat_info_id`, s.`currency_id`, s.`congress_id`
  FROM `pcs_system_prod`.`misc_service` s;
INSERT INTO `pcs_system_prod2`.`workplace`
  (`id`, `name`, `vat_reg_number`, `department`, `zip_code`, `city`, `street`, `phone`, `email`, `country_id`, `congress_id`)
SELECT s.`id`, s.`name`, s.`vat_reg_number`, s.`department`, s.`zip_code`, s.`city`, s.`street`, s.`phone`, s.`email`, s.`country_id`, s.`congress_id`
  FROM `pcs_system_prod`.`workplace` s;
INSERT INTO `pcs_system_prod2`.`registration`
  (`id`, `reg_id`, `last_name`, `first_name`, `short_name`, `title`, `position`, `other_data`, `department`, `zip_code`, `city`, `street`, `phone`, `email`, `date_of_app`, `remark`, `on_spot`, `cancelled`, `presenter`, `closed`, `etiquette`, `workplace_id`, `country_id`, `congress_id`, `invoice_address`, `invoice_city`, `invoice_country_id`, `invoice_name`, `invoice_zip_code`, `invoice_tax_number`, `no_show`)
SELECT s.`id`, s.`reg_id`, s.`last_name`, s.`first_name`, s.`short_name`, s.`title`, s.`position`, s.`other_data`, s.`department`, s.`zip_code`, s.`city`, s.`street`, s.`phone`, s.`email`, s.`date_of_app`, s.`remark`, s.`on_spot`, s.`cancelled`, s.`presenter`, s.`closed`, s.`etiquette`, s.`workplace_id`, s.`country_id`, s.`congress_id`, s.`invoice_address`, s.`invoice_city`, s.`invoice_country_id`, s.`invoice_name`, s.`invoice_zip_code`, s.`invoice_tax_number`, b'0'
  FROM `pcs_system_prod`.`registration` s;
INSERT INTO `pcs_system_prod2`.`paying_group`
  (`id`, `name`, `zip_code`, `city`, `street`, `contact_name`, `email`, `phone`, `country_id`, `currency_id`, `congress_id`, `tax_number`)
SELECT s.`id`, s.`name`, s.`zip_code`, s.`city`, s.`street`, s.`contact_name`, s.`email`, s.`phone`, s.`country_id`, s.`currency_id`, s.`congress_id`, s.`tax_number`
  FROM `pcs_system_prod`.`paying_group` s;
INSERT INTO `pcs_system_prod2`.`paying_group_item`
  (`id`, `name`, `amount_percentage`, `amount_value`, `hotel_date_from`, `hotel_date_to`, `chargeable_item_type`, `paying_group_id`)
SELECT s.`id`, s.`name`, s.`amount_percentage`, s.`amount_value`, s.`hotel_date_from`, s.`hotel_date_to`, s.`chargeable_item_type`, s.`paying_group_id`
  FROM `pcs_system_prod`.`paying_group_item` s;
INSERT INTO `pcs_system_prod2`.`chargeable_item`
  (`item_type`, `id`, `date_of_group_payment`)
SELECT s.`item_type`, s.`id`, s.`date_of_group_payment`
  FROM `pcs_system_prod`.`chargeable_item` s;
INSERT INTO `pcs_system_prod2`.`registration_registration_type`
  (`id`, `reg_fee`, `currency`, `created_date`, `acc_people`, `registration_type_id`, `paying_group_item_id`, `registration_id`)
SELECT s.`id`, s.`reg_fee`, s.`currency`, s.`created_date`, s.`acc_people`, s.`registration_type_id`, s.`paying_group_item_id`, s.`registration_id`
  FROM `pcs_system_prod`.`registration_registration_type` s;
INSERT INTO `pcs_system_prod2`.`ordered_optional_service`
  (`id`, `participant`, `created_date`, `optional_service_id`, `paying_group_item_id`, `registration_id`)
SELECT s.`id`, s.`participant`, s.`created_date`, s.`optional_service_id`, s.`paying_group_item_id`, s.`registration_id`
  FROM `pcs_system_prod`.`ordered_optional_service` s;
INSERT INTO `pcs_system_prod2`.`charged_service`
  (`id`, `payment_mode`, `payment_type`, `date_of_payment`, `amount`, `card_type`, `card_number`, `card_expiration_date`, `transaction_id`, `comment`, `registration_id`, `chargeable_item_id`)
SELECT s.`id`, s.`payment_mode`, s.`payment_type`, s.`date_of_payment`, s.`amount`, s.`card_type`, s.`card_number`, s.`card_expiration_date`, s.`transaction_id`, s.`comment`, s.`registration_id`, s.`chargeable_item_id`
  FROM `pcs_system_prod`.`charged_service` s;
INSERT INTO `pcs_system_prod2`.`acc_people`
  (`id`, `title`, `last_name`, `first_name`, `registration_registration_type_id`)
SELECT s.`id`, s.`title`, s.`last_name`, s.`first_name`, s.`registration_registration_type_id`
  FROM `pcs_system_prod`.`acc_people` s;
INSERT INTO `pcs_system_prod2`.`room_reservation`
  (`id`, `shared`, `arrival_date`, `departure_date`, `room_id`)
SELECT s.`id`, s.`shared`, s.`arrival_date`, s.`departure_date`, s.`room_id`
  FROM `pcs_system_prod`.`room_reservation` s;
INSERT INTO `pcs_system_prod2`.`room_reservation_registration`
  (`id`, `created_date`, `comment`, `room_reservation_id`, `registration_id`, `paying_group_item_id`)
SELECT s.`id`, s.`created_date`, s.`comment`, s.`room_reservation_id`, s.`registration_id`, s.`paying_group_item_id`
  FROM `pcs_system_prod`.`room_reservation_registration` s;
INSERT INTO `pcs_system_prod2`.`company`
  (`id`, `name`, `name_2`, `address_2`, `tax_number`, `eu_tax_number`, `phone`, `licence_number`, `invoice_number_prefix`, `invoice_number`, `building`, `city`, `country_code`, `door`, `floor`, `number`, `public_place_category`, `staircase`, `street_name`, `zip_code`, `annual_year_prefix`, `payment_trx_id`, `proforma_invoice_number`)
SELECT s.`id`, s.`name`, s.`name_2`, s.`address_2`, s.`tax_number`, s.`eu_tax_number`, s.`phone`, s.`licence_number`, s.`invoice_number_prefix`, s.`invoice_number`, s.`building`, s.`city`, s.`country_code`, s.`door`, s.`floor`, s.`number`, s.`public_place_category`, s.`staircase`, s.`street_name`, s.`zip_code`, s.`annual_year_prefix`, s.`payment_trx_id`, s.`proforma_invoice_number`
  FROM `pcs_system_prod`.`company` s;
INSERT INTO `pcs_system_prod2`.`invoice`
  (`id`, `invoice_number`, `storno_invoice_number`, `optional_name`, `vat_reg_number`, `city`, `zip_code`, `street`, `country`, `optional_text`, `start_date`, `end_date`, `payment_deadline`, `billing_method`, `bank_name`, `bank_account`, `swift_code`, `print_locale`, `storno`, `stornired`, `created_date`, `date_of_fulfilment`, `name1`, `name2`, `exchange_rate`, `nav_status`, `nav_trx_id`, `bank_address`, `country_code`, `nav_vat_category`, `invoice_type`, `name3`)
SELECT s.`id`, IFNULL(d.new_number, s.`invoice_number`), IFNULL(sr.new_ref, s.`storno_invoice_number`), s.`optional_name`, s.`vat_reg_number`, s.`city`, s.`zip_code`, s.`street`, s.`country`, s.`optional_text`, s.`start_date`, s.`end_date`, s.`payment_deadline`, s.`billing_method`, s.`bank_name`, s.`bank_account`, s.`swift_code`, s.`print_locale`, s.`storno`, s.`stornired`, s.`created_date`, s.`date_of_fulfilment`, s.`name1`, s.`name2`, s.`exchange_rate`, s.`nav_status`, s.`nav_trx_id`, s.`bank_address`, s.`country_code`, s.`nav_vat_category`, s.`invoice_type`, s.`name3`
  FROM `pcs_system_prod`.`invoice` s
  LEFT JOIN mig_dup_invoice d ON d.id = s.id
  LEFT JOIN mig_storno_ref sr ON sr.id = s.id;
INSERT INTO `pcs_system_prod2`.`invoice_charge`
  (`id`, `amount`, `currency`, `item_desc`, `item_name`, `item_type`, `invoice`)
SELECT s.`id`, s.`amount`, s.`currency`, s.`item_desc`, s.`item_name`, s.`item_type`, s.`invoice`
  FROM `pcs_system_prod`.`invoice_charge` s;
INSERT INTO `pcs_system_prod2`.`invoice_item`
  (`id`, `currency`, `item_desc`, `item_name`, `item_type`, `szj`, `total`, `unit_price`, `vat`, `vat_base`, `vat_value`, `invoice`, `vat_name`, `unit`, `unit_of_measure`, `vat_rate_type`, `vat_exception_reason`)
SELECT s.`id`, s.`currency`, s.`item_desc`, s.`item_name`, s.`item_type`, s.`szj`, s.`total`, s.`unit_price`, s.`vat`, s.`vat_base`, s.`vat_value`, s.`invoice`, s.`vat_name`, s.`unit`, s.`unit_of_measure`, s.`vat_rate_type`, s.`vat_exception_reason`
  FROM `pcs_system_prod`.`invoice_item` s;
INSERT INTO `pcs_system_prod2`.`invoice_nav_validation`
  (`id`, `error_code`, `message`, `validation_severity`, `validation_type`, `invoice`)
SELECT s.`id`, s.`error_code`, s.`message`, s.`validation_severity`, s.`validation_type`, s.`invoice`
  FROM `pcs_system_prod`.`invoice_nav_validation` s;
INSERT INTO `pcs_system_prod2`.`invoice_registration`
  (`id`, `invoice_id`, `registration_id`, `date_of_payment`)
SELECT s.`id`, s.`invoice_id`, s.`registration_id`, s.`date_of_payment`
  FROM `pcs_system_prod`.`invoice_registration` s;
INSERT INTO `pcs_system_prod2`.`invoice_paying_group`
  (`id`, `date_of_group_payment`, `invoice_id`, `paying_group_id`)
SELECT s.`id`, s.`date_of_group_payment`, s.`invoice_id`, s.`paying_group_id`
  FROM `pcs_system_prod`.`invoice_paying_group` s;
-- invoice_congress.workplace_id is new and NOT NULL. Derive it from the invoice payer:
--   1) same congress and same name, 2) same congress and same VAT number, 3) create a workplace from the invoice.
CREATE OR REPLACE TEMPORARY TABLE mig_ic_workplace (ic_id BIGINT PRIMARY KEY, workplace_id BIGINT NULL);
INSERT INTO mig_ic_workplace
SELECT ic.id,
       (SELECT w.id FROM `pcs_system_prod`.workplace w
         WHERE w.congress_id = ic.congress_id AND TRIM(w.name) = TRIM(i.name1)
         ORDER BY (w.vat_reg_number <=> i.vat_reg_number) DESC, (w.zip_code <=> i.zip_code) DESC, w.id LIMIT 1)
  FROM `pcs_system_prod`.invoice_congress ic LEFT JOIN `pcs_system_prod`.invoice i ON i.id = ic.invoice_id;

UPDATE mig_ic_workplace m
  JOIN `pcs_system_prod`.invoice_congress ic ON ic.id = m.ic_id
  JOIN `pcs_system_prod`.invoice i ON i.id = ic.invoice_id
   SET m.workplace_id = (SELECT w.id FROM `pcs_system_prod`.workplace w
                          WHERE w.congress_id = ic.congress_id AND w.vat_reg_number = i.vat_reg_number
                          ORDER BY (w.zip_code <=> i.zip_code) DESC, w.id LIMIT 1)
 WHERE m.workplace_id IS NULL AND TRIM(IFNULL(i.vat_reg_number, '')) <> '';

CREATE OR REPLACE TEMPORARY TABLE mig_unmatched (ic_id BIGINT PRIMARY KEY, k CHAR(32), INDEX (k));
INSERT INTO mig_unmatched
SELECT m.ic_id, MD5(CONCAT_WS('|', ic.congress_id, IFNULL(i.name1,''), IFNULL(i.vat_reg_number,''), IFNULL(i.zip_code,''),
                              IFNULL(i.city,''), IFNULL(i.street,''), IFNULL(i.country_code,'')))
  FROM mig_ic_workplace m JOIN `pcs_system_prod`.invoice_congress ic ON ic.id = m.ic_id
  LEFT JOIN `pcs_system_prod`.invoice i ON i.id = ic.invoice_id
 WHERE m.workplace_id IS NULL;

SELECT IFNULL(MAX(id), 0) INTO @wp_base FROM `pcs_system_prod`.workplace;
CREATE OR REPLACE TEMPORARY TABLE mig_new_workplace (k CHAR(32) PRIMARY KEY, id BIGINT, ic_id BIGINT);
INSERT INTO mig_new_workplace
SELECT k, @wp_base + ROW_NUMBER() OVER (ORDER BY MIN(ic_id)), MIN(ic_id) FROM mig_unmatched GROUP BY k;

INSERT INTO `pcs_system_prod2`.workplace (id, name, vat_reg_number, zip_code, city, street, country_id, congress_id)
SELECT n.id, i.name1, i.vat_reg_number, i.zip_code, i.city, i.street,
       (SELECT c.id FROM `pcs_system_prod`.country c WHERE c.code = i.country_code ORDER BY c.id LIMIT 1), ic.congress_id
  FROM mig_new_workplace n JOIN `pcs_system_prod`.invoice_congress ic ON ic.id = n.ic_id
  LEFT JOIN `pcs_system_prod`.invoice i ON i.id = ic.invoice_id;

UPDATE mig_ic_workplace m JOIN mig_unmatched u ON u.ic_id = m.ic_id JOIN mig_new_workplace n ON n.k = u.k
   SET m.workplace_id = n.id;

INSERT INTO `pcs_system_prod2`.`invoice_congress`
  (`id`, `congress_id`, `invoice_id`, `date_of_payment`, `workplace_id`)
SELECT s.`id`, s.`congress_id`, s.`invoice_id`, s.`date_of_payment`, m.workplace_id
  FROM `pcs_system_prod`.`invoice_congress` s
  JOIN mig_ic_workplace m ON m.ic_id = s.id;
INSERT INTO `pcs_system_prod2`.`chargeable_item_invoice_history`
  (`id`, `chargeable_item`, `invoice`)
SELECT s.`id`, s.`chargeable_item`, s.`invoice`
  FROM `pcs_system_prod`.`chargeable_item_invoice_history` s;
INSERT INTO `pcs_system_prod2`.`charged_service_invoice_history`
  (`id`, `charged_service`, `invoice`)
SELECT s.`id`, s.`charged_service`, s.`invoice`
  FROM `pcs_system_prod`.`charged_service_invoice_history` s;
INSERT INTO `pcs_system_prod2`.`group_discount_payment`
  (`id`, `payment_type`, `date_of_payment`, `amount`, `currency_id`, `congress_id`, `paying_group_id`)
SELECT s.`id`, s.`payment_type`, s.`date_of_payment`, s.`amount`, s.`currency_id`, s.`congress_id`, s.`paying_group_id`
  FROM `pcs_system_prod`.`group_discount_payment` s;
INSERT INTO `pcs_system_prod2`.`group_discount_invoice_history`
  (`id`, `invoice_id`, `chargeable_item_id`)
SELECT s.`id`, s.`invoice_id`, s.`chargeable_item_id`
  FROM `pcs_system_prod`.`group_discount_invoice_history` s;
INSERT INTO `pcs_system_prod2`.`misc_invoice_item`
  (`id`, `item_quantity`, `misc_service_id`, `invoice_id`, `date_of_payment`)
SELECT s.`id`, s.`item_quantity`, s.`misc_service_id`, s.`invoice_id`, s.`date_of_payment`
  FROM `pcs_system_prod`.`misc_invoice_item` s;
INSERT INTO `pcs_system_prod2`.`online_reg_config`
  (`id`, `city_required`, `city_visible`, `closed`, `color_code`, `department_required`, `department_visible`, `email_required`, `email_visible`, `fax_required`, `fax_visible`, `first_name_required`, `first_name_visible`, `last_name_required`, `last_name_visible`, `phone_required`, `phone_visible`, `position_required`, `position_visible`, `street_required`, `street_visible`, `title_required`, `title_visible`, `zip_code_required`, `zip_code_visible`, `congress_id`, `country_required`, `country_visible`, `other_data_required`, `other_data_visible`, `header_normal_content_type`, `header_normal_name`, `billing_remark_en`, `billing_remark_hu`, `browser_remark_en`, `browser_remark_hu`, `gdpr_remark_en`, `gdpr_remark_hu`, `marketing_remark_en`, `marketing_remark_hu`, `optional_service_remark_en`, `optional_service_remark_hu`, `other_data_label_en`, `other_data_label_hu`, `personal_data_remark_en`, `personal_data_remark_hu`, `position_label_en`, `position_label_hu`, `reg_type_first_fee_label_en`, `reg_type_first_fee_label_hu`, `reg_type_remark_en`, `reg_type_remark_hu`, `reg_type_second_fee_label_en`, `reg_type_second_fee_label_hu`, `reg_type_third_fee_label_en`, `reg_type_third_fee_label_hu`, `room_remark_en`, `room_remark_hu`, `terms_and_conditions_remark_en`, `terms_and_conditions_remark_hu`, `workplace_required`, `workplace_visible`, `header_normal`, `bank_transfer_info_en`, `bank_transfer_info_hu`, `bank_transfer_visible`, `check_visible`, `credit_card_visible`, `conditions_and_granting_remark_en`, `conditions_and_granting_remark_hu`, `optional_service_extra_title_en`, `optional_service_extra_title_hu`, `reg_type_extra_title_en`, `reg_type_extra_title_hu`, `default_country_id`, `no_payment_required`, `title_selectable`, `payment_supplier`, `stripe_secret_key`, `stripe_public_key`, `browser_remark_es`, `position_label_es`, `other_data_label_es`, `reg_type_first_fee_label_es`, `reg_type_second_fee_label_es`, `reg_type_third_fee_label_es`, `reg_type_extra_title_es`, `optional_service_extra_title_es`, `personal_data_remark_es`, `reg_type_remark_es`, `room_remark_es`, `optional_service_remark_es`, `billing_remark_es`, `bank_transfer_info_es`, `terms_and_conditions_remark_es`, `gdpr_remark_es`, `marketing_remark_es`, `conditions_and_granting_remark_es`, `browser_remark_pt`, `position_label_pt`, `other_data_label_pt`, `reg_type_first_fee_label_pt`, `reg_type_second_fee_label_pt`, `reg_type_third_fee_label_pt`, `reg_type_extra_title_pt`, `optional_service_extra_title_pt`, `personal_data_remark_pt`, `reg_type_remark_pt`, `room_remark_pt`, `optional_service_remark_pt`, `billing_remark_pt`, `bank_transfer_info_pt`, `terms_and_conditions_remark_pt`, `gdpr_remark_pt`, `marketing_remark_pt`, `conditions_and_granting_remark_pt`, `custom1_data_required`, `custom1_data_visible`, `custom2_data_required`, `custom2_data_visible`, `attachment_required`, `attachment_visible`)
SELECT s.`id`, s.`city_required`, s.`city_visible`, s.`closed`, s.`color_code`, s.`department_required`, s.`department_visible`, s.`email_required`, s.`email_visible`, s.`fax_required`, s.`fax_visible`, s.`first_name_required`, s.`first_name_visible`, s.`last_name_required`, s.`last_name_visible`, s.`phone_required`, s.`phone_visible`, s.`position_required`, s.`position_visible`, s.`street_required`, s.`street_visible`, s.`title_required`, s.`title_visible`, s.`zip_code_required`, s.`zip_code_visible`, s.`congress_id`, s.`country_required`, s.`country_visible`, s.`other_data_required`, s.`other_data_visible`, s.`header_normal_content_type`, s.`header_normal_name`, mig_rich(s.`billing_remark_en`), mig_rich(s.`billing_remark_hu`), mig_rich(s.`browser_remark_en`), mig_rich(s.`browser_remark_hu`), mig_rich(s.`gdpr_remark_en`), mig_rich(s.`gdpr_remark_hu`), mig_rich(s.`marketing_remark_en`), mig_rich(s.`marketing_remark_hu`), mig_rich(s.`optional_service_remark_en`), mig_rich(s.`optional_service_remark_hu`), s.`other_data_label_en`, s.`other_data_label_hu`, mig_rich(s.`personal_data_remark_en`), mig_rich(s.`personal_data_remark_hu`), s.`position_label_en`, s.`position_label_hu`, s.`reg_type_first_fee_label_en`, s.`reg_type_first_fee_label_hu`, mig_rich(s.`reg_type_remark_en`), mig_rich(s.`reg_type_remark_hu`), s.`reg_type_second_fee_label_en`, s.`reg_type_second_fee_label_hu`, s.`reg_type_third_fee_label_en`, s.`reg_type_third_fee_label_hu`, mig_rich(s.`room_remark_en`), mig_rich(s.`room_remark_hu`), mig_rich(s.`terms_and_conditions_remark_en`), mig_rich(s.`terms_and_conditions_remark_hu`), s.`workplace_required`, s.`workplace_visible`, s.`header_normal`, mig_rich(s.`bank_transfer_info_en`), mig_rich(s.`bank_transfer_info_hu`), s.`bank_transfer_visible`, s.`check_visible`, s.`credit_card_visible`, mig_rich(s.`conditions_and_granting_remark_en`), mig_rich(s.`conditions_and_granting_remark_hu`), s.`optional_service_extra_title_en`, s.`optional_service_extra_title_hu`, s.`reg_type_extra_title_en`, s.`reg_type_extra_title_hu`, s.`default_country_id`, s.`no_payment_required`, s.`title_selectable`, s.`payment_supplier`, s.`stripe_secret_key`, s.`stripe_public_key`, mig_rich(s.`browser_remark_es`), s.`position_label_es`, s.`other_data_label_es`, s.`reg_type_first_fee_label_es`, s.`reg_type_second_fee_label_es`, s.`reg_type_third_fee_label_es`, s.`reg_type_extra_title_es`, s.`optional_service_extra_title_es`, mig_rich(s.`personal_data_remark_es`), mig_rich(s.`reg_type_remark_es`), mig_rich(s.`room_remark_es`), mig_rich(s.`optional_service_remark_es`), mig_rich(s.`billing_remark_es`), mig_rich(s.`bank_transfer_info_es`), mig_rich(s.`terms_and_conditions_remark_es`), mig_rich(s.`gdpr_remark_es`), mig_rich(s.`marketing_remark_es`), mig_rich(s.`conditions_and_granting_remark_es`), mig_rich(s.`browser_remark_pt`), s.`position_label_pt`, s.`other_data_label_pt`, s.`reg_type_first_fee_label_pt`, s.`reg_type_second_fee_label_pt`, s.`reg_type_third_fee_label_pt`, s.`reg_type_extra_title_pt`, s.`optional_service_extra_title_pt`, mig_rich(s.`personal_data_remark_pt`), mig_rich(s.`reg_type_remark_pt`), mig_rich(s.`room_remark_pt`), mig_rich(s.`optional_service_remark_pt`), mig_rich(s.`billing_remark_pt`), mig_rich(s.`bank_transfer_info_pt`), mig_rich(s.`terms_and_conditions_remark_pt`), mig_rich(s.`gdpr_remark_pt`), mig_rich(s.`marketing_remark_pt`), mig_rich(s.`conditions_and_granting_remark_pt`), b'0', b'0', b'0', b'0', b'0', b'0'
  FROM `pcs_system_prod`.`online_reg_config` s;
INSERT INTO `pcs_system_prod2`.`online_reg_config_other_data_en_values`
  (`online_reg_config_id`, `value`)
SELECT s.`online_reg_config_id`, s.`value`
  FROM `pcs_system_prod`.`online_reg_config_other_data_en_values` s;
INSERT INTO `pcs_system_prod2`.`online_reg_config_other_data_es_values`
  (`online_reg_config_id`, `value`)
SELECT s.`online_reg_config_id`, s.`value`
  FROM `pcs_system_prod`.`online_reg_config_other_data_es_values` s;
INSERT INTO `pcs_system_prod2`.`online_reg_config_other_data_hu_values`
  (`online_reg_config_id`, `value`)
SELECT s.`online_reg_config_id`, s.`value`
  FROM `pcs_system_prod`.`online_reg_config_other_data_hu_values` s;
INSERT INTO `pcs_system_prod2`.`online_reg_config_other_data_pt_values`
  (`online_reg_config_id`, `value`)
SELECT s.`online_reg_config_id`, s.`value`
  FROM `pcs_system_prod`.`online_reg_config_other_data_pt_values` s;
INSERT INTO `pcs_system_prod2`.`online_reg_config_position_en_values`
  (`online_reg_config_id`, `value`)
SELECT s.`online_reg_config_id`, s.`value`
  FROM `pcs_system_prod`.`online_reg_config_position_en_values` s;
INSERT INTO `pcs_system_prod2`.`online_reg_config_position_es_values`
  (`online_reg_config_id`, `value`)
SELECT s.`online_reg_config_id`, s.`value`
  FROM `pcs_system_prod`.`online_reg_config_position_es_values` s;
INSERT INTO `pcs_system_prod2`.`online_reg_config_position_hu_values`
  (`online_reg_config_id`, `value`)
SELECT s.`online_reg_config_id`, s.`value`
  FROM `pcs_system_prod`.`online_reg_config_position_hu_values` s;
INSERT INTO `pcs_system_prod2`.`online_reg_config_position_pt_values`
  (`online_reg_config_id`, `value`)
SELECT s.`online_reg_config_id`, s.`value`
  FROM `pcs_system_prod`.`online_reg_config_position_pt_values` s;
INSERT INTO `pcs_system_prod2`.`online_reg_config_workplace_en_values`
  (`online_reg_config_id`, `value`)
SELECT s.`online_reg_config_id`, s.`value`
  FROM `pcs_system_prod`.`online_reg_config_workplace_en_values` s;
INSERT INTO `pcs_system_prod2`.`online_reg_config_workplace_es_values`
  (`online_reg_config_id`, `value`)
SELECT s.`online_reg_config_id`, s.`value`
  FROM `pcs_system_prod`.`online_reg_config_workplace_es_values` s;
INSERT INTO `pcs_system_prod2`.`online_reg_config_workplace_hu_values`
  (`online_reg_config_id`, `value`)
SELECT s.`online_reg_config_id`, s.`value`
  FROM `pcs_system_prod`.`online_reg_config_workplace_hu_values` s;
INSERT INTO `pcs_system_prod2`.`online_reg_config_workplace_pt_values`
  (`online_reg_config_id`, `value`)
SELECT s.`online_reg_config_id`, s.`value`
  FROM `pcs_system_prod`.`online_reg_config_workplace_pt_values` s;
INSERT INTO `pcs_system_prod2`.`online_reg_custom_question`
  (`id`, `congress_id`, `question`, `question_order`, `required`, `currency_id`, `online_visibility`)
SELECT s.`id`, s.`congress_id`, s.`question`, s.`question_order`, s.`required`, s.`currency_id`, s.`online_visibility`
  FROM `pcs_system_prod`.`online_reg_custom_question` s;
INSERT INTO `pcs_system_prod2`.`online_reg_custom_question_answers`
  (`online_reg_custom_question_id`, `value`)
SELECT s.`online_reg_custom_question_id`, s.`value`
  FROM `pcs_system_prod`.`online_reg_custom_question_answers` s;
INSERT INTO `pcs_system_prod2`.`online_reg_discount_code`
  (`id`, `code`, `discount_type`, `discount_percentage`, `congress_id`)
SELECT s.`id`, s.`code`, s.`discount_type`, s.`discount_percentage`, s.`congress_id`
  FROM `pcs_system_prod`.`online_reg_discount_code` s;
INSERT INTO `pcs_system_prod2`.`online_registration`
  (`id`, `arrival_date`, `check_address`, `check_name`, `city`, `department`, `departure_date`, `email`, `first_name`, `invoice_address`, `invoice_name`, `invoice_reference_number`, `invoice_tax_number`, `last_name`, `newsletter`, `other_data`, `payment_method`, `phone`, `position`, `roommate`, `street`, `title`, `zip_code`, `congress_id`, `country_id`, `registration_type_id`, `room_id`, `room_remark`, `card_expiry_month`, `card_expiry_year`, `card_holder_address`, `card_holder_name`, `card_number`, `workplace`, `card_type`, `payment_trx_auth_code`, `payment_trx_id`, `payment_trx_result_code`, `invoice_city`, `invoice_country_id`, `invoice_zip_code`, `payment_trx_date`, `date_of_app`, `bank_auth_number`, `payment_trx_result_message`, `currency`, `discount_code`, `discount_percentage`, `discount_type`, `payment_trx_status`, `payment_order_number`)
SELECT s.`id`, s.`arrival_date`, s.`check_address`, s.`check_name`, s.`city`, s.`department`, s.`departure_date`, s.`email`, s.`first_name`, s.`invoice_address`, s.`invoice_name`, s.`invoice_reference_number`, s.`invoice_tax_number`, s.`last_name`, s.`newsletter`, s.`other_data`, s.`payment_method`, s.`phone`, s.`position`, s.`roommate`, s.`street`, s.`title`, s.`zip_code`, s.`congress_id`, s.`country_id`, s.`registration_type_id`, s.`room_id`, s.`room_remark`, s.`card_expiry_month`, s.`card_expiry_year`, s.`card_holder_address`, s.`card_holder_name`, s.`card_number`, s.`workplace`, s.`card_type`, s.`payment_trx_auth_code`, s.`payment_trx_id`, s.`payment_trx_result_code`, s.`invoice_city`, s.`invoice_country_id`, s.`invoice_zip_code`, s.`payment_trx_date`, s.`date_of_app`, s.`bank_auth_number`, s.`payment_trx_result_message`, s.`currency`, s.`discount_code`, s.`discount_percentage`, s.`discount_type`, s.`payment_trx_status`, s.`payment_order_number`
  FROM `pcs_system_prod`.`online_registation` s;
INSERT INTO `pcs_system_prod2`.`online_registration_registration_type`
  (`id`, `registration_id`, `registration_type_id`)
SELECT s.`id`, s.`registration_id`, s.`registration_type_id`
  FROM `pcs_system_prod`.`online_registration_registration_type` s;
INSERT INTO `pcs_system_prod2`.`acc_people_online`
  (`id`, `first_name`, `last_name`, `title`, `online_registration_registration_type_id`)
SELECT s.`id`, s.`first_name`, s.`last_name`, s.`title`, s.`online_registration_registration_type_id`
  FROM `pcs_system_prod`.`acc_people_online` s;
INSERT INTO `pcs_system_prod2`.`online_registration_optional_service`
  (`id`, `participant`, `registration_id`, `optional_service_id`)
SELECT s.`id`, s.`participant`, s.`registration_id`, s.`optional_service_id`
  FROM `pcs_system_prod`.`online_registration_optional_service` s;
INSERT INTO `pcs_system_prod2`.`online_registration_custom_answer`
  (`id`, `answer`, `registration_id`, `online_registration_id`, `question_id`, `created_date`)
SELECT s.`id`, s.`answer`, s.`registration_id`, s.`online_registration_id`, s.`question_id`, s.`created_date`
  FROM `pcs_system_prod`.`online_registration_custom_answer` s;
INSERT INTO `pcs_system_prod2`.`payment_transaction`
  (`id`, `transaction_id`, `payment_trx_auth_code`, `payment_trx_result_code`, `payment_trx_result_message`, `payment_trx_date`, `bank_auth_number`, `merchant_id`, `amount`, `currency`, `congress_id`, `title`, `last_name`, `first_name`, `email`, `payment_trx_status`, `payment_order_number`)
SELECT s.`id`, s.`transaction_id`, s.`payment_trx_auth_code`, s.`payment_trx_result_code`, s.`payment_trx_result_message`, s.`payment_trx_date`, s.`bank_auth_number`, s.`merchant_id`, s.`amount`, s.`currency`, s.`congress_id`, s.`title`, s.`last_name`, s.`first_name`, s.`email`, s.`payment_trx_status`, s.`payment_order_number`
  FROM `pcs_system_prod`.`payment_transaction` s;
INSERT INTO `pcs_system_prod2`.`payment_refund_transaction`
  (`id`, `transaction_id`, `payment_trx_auth_code`, `payment_trx_result_code`, `payment_trx_result_message`, `payment_trx_date`, `amount`, `currency`, `bank_auth_number`, `payment_trx_status`)
SELECT s.`id`, s.`transaction_id`, s.`payment_trx_auth_code`, s.`payment_trx_result_code`, s.`payment_trx_result_message`, s.`payment_trx_date`, s.`amount`, s.`currency`, s.`bank_auth_number`, s.`payment_trx_status`
  FROM `pcs_system_prod`.`payment_refund_transaction` s;

-- ---------- 4. Users ----------
INSERT IGNORE INTO `pcs_system_prod2`.jhi_authority (name) SELECT name FROM `pcs_system_prod`.jhi_authority;

-- Users missing from the target (matched by login) are created with the password 'changeit' (BCrypt).
-- Old password hashes are deliberately not copied.
INSERT INTO `pcs_system_prod2`.jhi_user (password_hash, activated, login, first_name, last_name, email, lang_key, created_by, created_date, last_modified_by, last_modified_date)
SELECT '$2a$10$7XSec7fP0Luj9sYeYhfW.exuejAMpQiWW4GrCmvxBv38Aa7XSgD8a', o.activated + 0, o.login, o.first_name, o.last_name, o.email, o.lang_key, o.created_by, o.created_date, o.last_modified_by, o.last_modified_date
  FROM `pcs_system_prod`.jhi_user o
 WHERE NOT EXISTS (SELECT 1 FROM `pcs_system_prod2`.jhi_user n
                    WHERE CONVERT(n.login USING utf8mb4) COLLATE utf8mb4_general_ci = CONVERT(o.login USING utf8mb4) COLLATE utf8mb4_general_ci)
 ORDER BY o.id;

-- user ids differ between the schemas: map old -> new by login
CREATE OR REPLACE TEMPORARY TABLE mig_user_map (old_id BIGINT PRIMARY KEY, new_id BIGINT NOT NULL);
INSERT INTO mig_user_map
SELECT o.id, n.id FROM `pcs_system_prod`.jhi_user o
  JOIN `pcs_system_prod2`.jhi_user n ON CONVERT(n.login USING utf8mb4) COLLATE utf8mb4_general_ci = CONVERT(o.login USING utf8mb4) COLLATE utf8mb4_general_ci;

INSERT IGNORE INTO `pcs_system_prod2`.jhi_user_authority (user_id, authority_name)
SELECT m.new_id, a.authority_name FROM `pcs_system_prod`.jhi_user_authority a JOIN mig_user_map m ON m.old_id = a.user_id;

INSERT INTO `pcs_system_prod2`.jhi_user_congress (user_id, congress_id)
SELECT m.new_id, s.congress_id FROM `pcs_system_prod`.jhi_user_congress s JOIN mig_user_map m ON m.old_id = s.user_id;

-- ---------- 5. Verify, then COMMIT (or ROLLBACK) ----------
DROP PROCEDURE IF EXISTS mig_verify;
DELIMITER //
CREATE PROCEDURE mig_verify()
BEGIN
  DECLARE msg TEXT DEFAULT '';
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`currency`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`currency`) THEN SET msg = CONCAT(msg, ' currency'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`country`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`country`) THEN SET msg = CONCAT(msg, ' country'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`hotel`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`hotel`) THEN SET msg = CONCAT(msg, ' hotel'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`congress`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`congress`) THEN SET msg = CONCAT(msg, ' congress'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`bank_account`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`bank_account`) THEN SET msg = CONCAT(msg, ' bank_account'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`congress_bank_account`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`congress_bank_account`) THEN SET msg = CONCAT(msg, ' congress_bank_account'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`congress_currencies`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`congress_currencies`) THEN SET msg = CONCAT(msg, ' congress_currencies'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`congress_online_reg_currencies`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`congress_online_reg_currencies`) THEN SET msg = CONCAT(msg, ' congress_online_reg_currencies'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`congress_hotel`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`congress_hotel`) THEN SET msg = CONCAT(msg, ' congress_hotel'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`vat_info`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`vat_info`) THEN SET msg = CONCAT(msg, ' vat_info'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`room`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`room`) THEN SET msg = CONCAT(msg, ' room'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`rate`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`rate`) THEN SET msg = CONCAT(msg, ' rate'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`registration_type`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`registration_type`) THEN SET msg = CONCAT(msg, ' registration_type'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`optional_service`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`optional_service`) THEN SET msg = CONCAT(msg, ' optional_service'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`optional_text`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`optional_text`) THEN SET msg = CONCAT(msg, ' optional_text'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`misc_service`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`misc_service`) THEN SET msg = CONCAT(msg, ' misc_service'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`workplace`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`workplace`) + (SELECT COUNT(*) FROM mig_new_workplace) THEN SET msg = CONCAT(msg, ' workplace'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`registration`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`registration`) THEN SET msg = CONCAT(msg, ' registration'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`paying_group`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`paying_group`) THEN SET msg = CONCAT(msg, ' paying_group'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`paying_group_item`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`paying_group_item`) THEN SET msg = CONCAT(msg, ' paying_group_item'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`chargeable_item`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`chargeable_item`) THEN SET msg = CONCAT(msg, ' chargeable_item'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`registration_registration_type`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`registration_registration_type`) THEN SET msg = CONCAT(msg, ' registration_registration_type'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`ordered_optional_service`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`ordered_optional_service`) THEN SET msg = CONCAT(msg, ' ordered_optional_service'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`charged_service`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`charged_service`) THEN SET msg = CONCAT(msg, ' charged_service'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`acc_people`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`acc_people`) THEN SET msg = CONCAT(msg, ' acc_people'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`room_reservation`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`room_reservation`) THEN SET msg = CONCAT(msg, ' room_reservation'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`room_reservation_registration`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`room_reservation_registration`) THEN SET msg = CONCAT(msg, ' room_reservation_registration'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`company`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`company`) THEN SET msg = CONCAT(msg, ' company'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`invoice`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`invoice`) THEN SET msg = CONCAT(msg, ' invoice'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`invoice_charge`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`invoice_charge`) THEN SET msg = CONCAT(msg, ' invoice_charge'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`invoice_item`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`invoice_item`) THEN SET msg = CONCAT(msg, ' invoice_item'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`invoice_nav_validation`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`invoice_nav_validation`) THEN SET msg = CONCAT(msg, ' invoice_nav_validation'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`invoice_registration`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`invoice_registration`) THEN SET msg = CONCAT(msg, ' invoice_registration'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`invoice_paying_group`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`invoice_paying_group`) THEN SET msg = CONCAT(msg, ' invoice_paying_group'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`invoice_congress`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`invoice_congress`) THEN SET msg = CONCAT(msg, ' invoice_congress'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`chargeable_item_invoice_history`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`chargeable_item_invoice_history`) THEN SET msg = CONCAT(msg, ' chargeable_item_invoice_history'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`charged_service_invoice_history`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`charged_service_invoice_history`) THEN SET msg = CONCAT(msg, ' charged_service_invoice_history'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`group_discount_payment`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`group_discount_payment`) THEN SET msg = CONCAT(msg, ' group_discount_payment'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`group_discount_invoice_history`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`group_discount_invoice_history`) THEN SET msg = CONCAT(msg, ' group_discount_invoice_history'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`misc_invoice_item`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`misc_invoice_item`) THEN SET msg = CONCAT(msg, ' misc_invoice_item'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_config`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`online_reg_config`) THEN SET msg = CONCAT(msg, ' online_reg_config'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_config_other_data_en_values`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`online_reg_config_other_data_en_values`) THEN SET msg = CONCAT(msg, ' online_reg_config_other_data_en_values'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_config_other_data_es_values`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`online_reg_config_other_data_es_values`) THEN SET msg = CONCAT(msg, ' online_reg_config_other_data_es_values'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_config_other_data_hu_values`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`online_reg_config_other_data_hu_values`) THEN SET msg = CONCAT(msg, ' online_reg_config_other_data_hu_values'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_config_other_data_pt_values`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`online_reg_config_other_data_pt_values`) THEN SET msg = CONCAT(msg, ' online_reg_config_other_data_pt_values'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_config_position_en_values`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`online_reg_config_position_en_values`) THEN SET msg = CONCAT(msg, ' online_reg_config_position_en_values'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_config_position_es_values`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`online_reg_config_position_es_values`) THEN SET msg = CONCAT(msg, ' online_reg_config_position_es_values'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_config_position_hu_values`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`online_reg_config_position_hu_values`) THEN SET msg = CONCAT(msg, ' online_reg_config_position_hu_values'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_config_position_pt_values`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`online_reg_config_position_pt_values`) THEN SET msg = CONCAT(msg, ' online_reg_config_position_pt_values'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_config_workplace_en_values`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`online_reg_config_workplace_en_values`) THEN SET msg = CONCAT(msg, ' online_reg_config_workplace_en_values'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_config_workplace_es_values`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`online_reg_config_workplace_es_values`) THEN SET msg = CONCAT(msg, ' online_reg_config_workplace_es_values'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_config_workplace_hu_values`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`online_reg_config_workplace_hu_values`) THEN SET msg = CONCAT(msg, ' online_reg_config_workplace_hu_values'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_config_workplace_pt_values`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`online_reg_config_workplace_pt_values`) THEN SET msg = CONCAT(msg, ' online_reg_config_workplace_pt_values'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_custom_question`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`online_reg_custom_question`) THEN SET msg = CONCAT(msg, ' online_reg_custom_question'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_custom_question_answers`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`online_reg_custom_question_answers`) THEN SET msg = CONCAT(msg, ' online_reg_custom_question_answers'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_reg_discount_code`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`online_reg_discount_code`) THEN SET msg = CONCAT(msg, ' online_reg_discount_code'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_registration`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`online_registation`) THEN SET msg = CONCAT(msg, ' online_registration'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_registration_registration_type`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`online_registration_registration_type`) THEN SET msg = CONCAT(msg, ' online_registration_registration_type'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`acc_people_online`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`acc_people_online`) THEN SET msg = CONCAT(msg, ' acc_people_online'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_registration_optional_service`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`online_registration_optional_service`) THEN SET msg = CONCAT(msg, ' online_registration_optional_service'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`online_registration_custom_answer`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`online_registration_custom_answer`) THEN SET msg = CONCAT(msg, ' online_registration_custom_answer'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`payment_transaction`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`payment_transaction`) THEN SET msg = CONCAT(msg, ' payment_transaction'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.`payment_refund_transaction`) <> (SELECT COUNT(*) FROM `pcs_system_prod`.`payment_refund_transaction`) THEN SET msg = CONCAT(msg, ' payment_refund_transaction'); END IF;
  IF (SELECT COUNT(*) FROM `pcs_system_prod2`.jhi_user_congress) < (SELECT COUNT(*) FROM `pcs_system_prod`.jhi_user_congress)
     OR (SELECT COUNT(*) FROM mig_user_map) <> (SELECT COUNT(*) FROM `pcs_system_prod`.jhi_user) THEN
    SET msg = CONCAT(msg, ' users');
  END IF;
  IF msg <> '' THEN
    ROLLBACK;
    SET msg = LEFT(CONCAT('Row counts differ, rolled back:', msg), 128);
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = msg;
  END IF;
  COMMIT;
END//
DELIMITER ;
CALL mig_verify();

SELECT 'migration committed' AS result,
       (SELECT COUNT(*) FROM mig_new_workplace) AS workplaces_created_for_misc_invoices,
       (SELECT COUNT(*) FROM mig_dup_invoice) AS invoice_numbers_suffixed,
       (SELECT COUNT(*) FROM mig_storno_ref r JOIN `pcs_system_prod`.invoice i ON i.id = r.id
         WHERE CONVERT(i.storno_invoice_number USING utf8mb4) COLLATE utf8mb4_bin <> r.new_ref COLLATE utf8mb4_bin) AS storno_references_updated,
       (SELECT COUNT(*) FROM mig_storno m LEFT JOIN mig_storno_ref r ON r.id = m.id WHERE r.id IS NULL) AS storno_references_unmatched;

DROP PROCEDURE mig_preflight;
DROP PROCEDURE mig_verify;
DROP FUNCTION mig_rich;
