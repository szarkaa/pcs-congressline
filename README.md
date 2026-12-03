# README.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project overview

Congressline PCS ("Pcs") is a congress organizer application, aim to provide management and report functionalities for the company. 

## System menu point

At System / Currency, administrator can manage the available currencies in the application.
At System / User Management, administrator can manage the users of the application with different roles, and assigned congresses.

## Maintenance menu point
At Maintenance / Company profile company has to fill out the company related informations essential for the usage of the application.
At Maintenance / Country, administrator can manage the available countries in the application.
At Maintenance / Partner, administrator can manage the permanent partners of the company.
At Maintenance / VAT info, administrator can manage the available VAT types the company works with.
At Maintenance / Bank account, administrator can manage the permanent partners of the company.
At Maintenance / Currency rate, administrator can manage actual currency rate vs. HUF. For congresses that has more currencies beyond HUF.
At Maintenance / Hotel, administrator can manage the hotels, company partners with.
At Maintenance / Congress, administrator can manage the congresses/events. Created congresses could be assigned to users, and available to select as the congress user is actually working on.

Some report are under Maintenance menu because provide report on not selected congress related data.
At Maintenance / Invoice report, provides an overall report about generated invoices in the application and the status of the upload to the Hungarian tax agency called NAV.
At Maintenance / Credit card report, provides an overall snapshot of the used credit cards by the attendee's registration.
At Maintenance / KH payment report, provides an overall snapshot of the payments status via KH payment gateway by the attendee's registration.

After creating a congress the following functionalities are available:
Edit congress: Edit a congress's data
Edit online registration config: Enabling the online form function congress organizer can create an online form dynamically for congress attendees to register to the congress via a published external online form url.
Edit online reg custom questions: On an online registration form there is a functionality, to set up a custom questionnaire, and collecting answers.
Edit online reg discount codes: On an online form, organizer can set up possible discount code on purchased items.
Delete congress: Delete a congress on certain conditions.

Above the items that are specific congress independent, and required to set up correctly to start to manage specific congresses.

## Administration menu point

A specific congress related functionalities.

At Administration / VAT info, administrator can manage congress specific VAT types, if a special one is required to apply in the selected congress.
At Administration / Optional text, predefined text can be managed, later selected as a bottom hint on confirmation letters, and invoices.
At Administration / Workplace, organizer can manage workplaces attendees from, typical i.e. medical facilities, hospitals, etc., Avoiding duplicated workplaces, it has a merging function

At Administration / Online Reg, registrations submitted via public online forms by attendees, arrives into this menu point for approval by the organizer. 
At Administration / Misc Service, organizer can manage miscellaneous item, not related to a registration can be purchased and invoiced during the congress.
At Administration / Misc Invoice, organizer can create in invoice, billing miscellaneous items, to a partner.
At Administration / Group payment, organizer can manage paying groups, companies that subsidize attendees of the specific congress, with fixed amount, or % based subsidies, etc.
At Administration / Group financial, organizer can make group invoices by selected the utilized subsidies in the Registration menu point
At Administration / Group invoice, listing the invoices created in the Group financial menu point

After a congress selected 3 different chargeable items, a registered attendee can purchase.

At Administration / Registration type, organizer can manage the available registration types to the congress, with price types, early bird, full price, etc.
At Administration / Selected hotel, organizer can manage the congress specific accommodations available for the attendees.
At Administration / Optional service, organizer can manage optional service, beyond registration/entrance fee, and accommodations, like special dinners, guided tours, etc.

At Administration / Registration
A registration can be made via an online form by the attendee, or organizer adding a new one in the registration menu point, can opt for chargeable items from the above 3 above.
Bulk registration upload also available, via a predefined xls schema.
After creating a registration, the following features, available and rules are applied:

Registration types: selecting one or more reg types, with subsidy item. If reg type is accompanying fee, accompaniment's name can be added as well.
Room reservations: selecting one or more rooms with subsidy item, arrival/departure date, set a room is shared or not.
Shared room selection: Option to select a room that, previously an attendee added with the shared option.
Optional services: selecting one or more optional services, with subsidy item, and set the participant numbers.
If a congress has multi currencies, once a registration selects the first chargeable item, the following selectable items can only be in the same currency as the first selected one.

Payment type - Service type: Any of the selected chargeable items above, can be picked and pay fully or partially for the selected service.
Once an item is even partially paid, it can not be deleted, until this payment stands.

On the toolbar summary feature, summarized the fields from properties block of all registrations of the selected congress.
On the toolbar confirmation feature at the actual state of the registration a confirmation letter can be generated, with download or sent by mail option.
On the toolbar invoice button at the actual state of the registration an invoice can be generated, with download or sent by mail option.
Once an item is invoice from a registration, it can not be deleted anymore.

At Report / Registration report, organizer can create variety of reports using available criteria, and download the result.
At Report / Financial report, provides an actual financial snapshot of the congress. Selected, charged, and already paid items, collected by registrations and grouped by Personal, Group, and Total.
At Report / Hotel General Report, provides an actual snapshot of the congress from the accommodation perspective.
At Report / Reservations by participants, provides an actual snapshot of the congress from the accommodation perspective to a specific hotel.
At Report / Reservations by rooms, provides an actual snapshot of the congress from the accommodation perspective to a specific hotel.
At Report / Hotel summary, provides an actual snapshot of the congress from the accommodation perspective to a specific hotel.
At Report / Ordered services by applicants, provides an actual snapshot of the congress from the ordered services perspective.
At Report / Optional service, provides an actual snapshot of the congress from the ordered services perspective.
At Report / Payment summary, provides an actual snapshot of the congress from the payments done grouped by used currency.
At Report / Regfee by participant, provides an actual snapshot of the congress from the available registration fees payments selected by the registrations. 
At Report / Regfee details, provides an actual snapshot of the congress from the available registration fees payments grouped by early, medium and late price perspective.
At Report / Online custom answer report, an actual snapshot of the available custom questions and answers available in the online form config in the congress, and clicked by the attendees, using the online form of the congress.













