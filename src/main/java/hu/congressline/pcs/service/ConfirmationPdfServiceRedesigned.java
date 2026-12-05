package hu.congressline.pcs.service;

import org.openpdf.text.Chunk;
import org.openpdf.text.Document;
import org.openpdf.text.DocumentException;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.Image;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Rectangle;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.IntStream;

import hu.congressline.pcs.domain.ChargeableItem;
import hu.congressline.pcs.domain.Hotel;
import hu.congressline.pcs.domain.OptionalService;
import hu.congressline.pcs.domain.OrderedOptionalService;
import hu.congressline.pcs.domain.PayingGroupItem;
import hu.congressline.pcs.domain.Registration;
import hu.congressline.pcs.domain.RegistrationRegistrationType;
import hu.congressline.pcs.domain.Room;
import hu.congressline.pcs.domain.RoomReservationRegistration;
import hu.congressline.pcs.domain.enumeration.ChargeableItemType;
import hu.congressline.pcs.repository.InvoiceChargeRepository;
import hu.congressline.pcs.repository.InvoiceItemRepository;
import hu.congressline.pcs.repository.OrderedOptionalServiceRepository;
import hu.congressline.pcs.repository.RegistrationRegistrationTypeRepository;
import hu.congressline.pcs.repository.RoomReservationRegistrationRepository;
import hu.congressline.pcs.service.pdf.ConfirmationHeaderFooterRedesigned;
import hu.congressline.pcs.service.pdf.ConfirmationPdfContext;
import hu.congressline.pcs.service.pdf.ConfirmationPdfHeaderFooterTextContext;
import hu.congressline.pcs.service.pdf.PcsPdfFont;
import hu.congressline.pcs.service.pdf.PdfContext;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class ConfirmationPdfServiceRedesigned extends AbstractPdfService implements ConfirmationPdfRenderer {

    private static final String MESSAGE_SOURCE_PREFIX = "confirmation.pdf.";
    private static final String PERSON_KEY = "person";
    private static final String PARTICIPATION_FEE_KEY = "participationFee";
    private static final String RESERVATION_KEY = "reservation";
    private static final String PROGRAMS_KEY = "programs";
    private static final String COMMA_SEPARATOR = ", ";
    private static final String SLASH_SEPARATOR = " / ";
    private static final String DASH_SLASH_SEPARATOR = "- / ";
    private static final String PIPE_SEPARATOR = "   |   ";
    private static final float CHROME_INSET = 32f;
    // Same distance is used for: stripe-to-text gap, panel-top-to-name gap, and panel-bottom-to-regNumber gap.
    private static final float PARTICIPANT_PADDING = 12f;
    private static final float PARTICIPANT_NAME_SPACING_AFTER = 4f;
    // OpenPDF falls back to 1.5x font size for a Paragraph's line height whenever setLeading() isn't called -
    // used below to predict the text column's rendered height so the QR can be sized to match it exactly.
    private static final float DEFAULT_LEADING_MULTIPLIER = 1.5f;
    // Tiny safety margin so float rounding in OpenPDF's own layout can never make the QR a hair taller
    // than the row it sits in (which would clip it against the grey panel's edges).
    private static final float PARTICIPANT_QR_SAFETY_MARGIN = 1f;
    // Same padding is used before "Szolgáltatás" (first column) and after "Összesen" (last column).
    private static final float ORDER_TABLE_EDGE_PADDING = 5f;
    // Same gap is used above an order row's text, below it down to the divider line, and - as extra leading -
    // between wrapped lines within a single multi-line service cell, so the vertical rhythm stays uniform.
    private static final float ORDER_ROW_PADDING = 4f;

    private static final Color ORANGE = new Color(0xF5, 0xA0, 0x00);
    private static final Color DARK = new Color(0x24, 0x28, 0x2B);
    private static final Color GRAY = new Color(0x62, 0x69, 0x70);
    private static final Color PANEL_BG = new Color(0xF3, 0xF4, 0xF5);
    private static final Color DIVIDER_COLOR = new Color(0xDA, 0xDD, 0xE0);

    private final Font brandCongressFont;
    private final Font brandLineFont;
    private final Font websiteFont;
    private final Font titleFont;
    private final Font nameFont;
    private final Font regNumberFont;
    private final Font sectionTitleFont;
    private final Font congressNameFont;
    private final Font metaFont;
    private final Font greetingBoldFont;
    private final Font greetingNormalFont;
    private final Font tableHeaderFont;
    private final Font valueCellFont;
    private final Font totalPanelLabelFont;
    private final Font payedByTitleFont;
    private final Font payedByBodyFont;
    private final Font optionalTextFont;
    private final Font regardsFont;
    private final Font signatureNameFont;
    private final Font signatureEmailFont;
    private final float participantQrSize;

    private final RoomReservationRegistrationRepository rrrRepository;
    private final RegistrationRegistrationTypeRepository rrtRepository;
    private final OrderedOptionalServiceRepository oosRepository;
    private final PriceService priceService;

    @SuppressWarnings("ParameterNumber")
    public ConfirmationPdfServiceRedesigned(InvoiceItemRepository invoiceItemRepository, InvoiceChargeRepository invoiceChargeRepository, DiscountService discountService,
                                  RoomReservationRegistrationRepository rrrRepository, RegistrationRegistrationTypeRepository rrtRepository,
                                  OrderedOptionalServiceRepository oosRepository, PriceService priceService, MessageSource messageSource) {
        super(invoiceItemRepository, invoiceChargeRepository, discountService, messageSource);
        this.rrrRepository = rrrRepository;
        this.rrtRepository = rrtRepository;
        this.oosRepository = oosRepository;
        this.priceService = priceService;

        final var baseFont = PcsPdfFont.getBaseFont();
        brandCongressFont = new Font(baseFont, 19, Font.BOLD, DARK);
        brandLineFont = new Font(baseFont, 19, Font.BOLD, ORANGE);
        websiteFont = new Font(baseFont, 9, Font.NORMAL, GRAY);
        titleFont = new Font(baseFont, 27, Font.BOLD, DARK);
        nameFont = new Font(baseFont, 17, Font.BOLD, DARK);
        regNumberFont = new Font(baseFont, 10, Font.NORMAL, DARK);
        sectionTitleFont = new Font(baseFont, 11, Font.BOLD, DARK);
        congressNameFont = new Font(baseFont, 10, Font.BOLD, DARK);
        metaFont = new Font(baseFont, 8.5f, Font.NORMAL, GRAY);
        greetingBoldFont = new Font(baseFont, 10, Font.BOLD, DARK);
        greetingNormalFont = new Font(baseFont, 10, Font.NORMAL, DARK);
        tableHeaderFont = new Font(baseFont, 8, Font.BOLD, GRAY);
        valueCellFont = new Font(baseFont, 8, Font.NORMAL, DARK);
        totalPanelLabelFont = new Font(baseFont, 11, Font.BOLD, Color.WHITE);
        payedByTitleFont = new Font(baseFont, 10, Font.BOLD, DARK);
        payedByBodyFont = new Font(baseFont, 10, Font.NORMAL, DARK);
        optionalTextFont = new Font(baseFont, 8.5f, Font.NORMAL, GRAY);
        regardsFont = new Font(baseFont, 8.5f, Font.NORMAL, GRAY);
        signatureNameFont = new Font(baseFont, 10, Font.BOLD, DARK);
        signatureEmailFont = new Font(baseFont, 8.5f, Font.NORMAL, GRAY);

        // Predicts the participant panel's rendered height (2x padding + the name/regNumber text column's
        // height) so the QR code can be scaled to fill the grey block as fully as possible without overflowing it.
        final float textColumnHeight = nameFont.getSize() * DEFAULT_LEADING_MULTIPLIER + PARTICIPANT_NAME_SPACING_AFTER
                + regNumberFont.getSize() * DEFAULT_LEADING_MULTIPLIER;
        participantQrSize = (2 * PARTICIPANT_PADDING) + textColumnHeight - PARTICIPANT_QR_SAFETY_MARGIN;
    }

    @Override
    @SuppressWarnings("IllegalCatch")
    public byte[] generatePdf(PdfContext context) {
        ConfirmationPdfContext pdfContext = (ConfirmationPdfContext) context;

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, CHROME_INSET, CHROME_INSET, 28, 130);
            PdfWriter writer = PdfWriter.getInstance(document, baos);

            final ConfirmationPdfHeaderFooterTextContext footerTextContext =
                    new ConfirmationPdfHeaderFooterTextContext(messageSource, pdfContext.getLocale(), pdfContext.getContactEmail());
            writer.setPageEvent(new ConfirmationHeaderFooterRedesigned(footerTextContext));
            writer.setBoxSize("art", new Rectangle(36, 54, 559, 788));

            document.open();
            addMetaData(document, pdfContext);
            createHeaderBar(document);
            createContentTitle(document, pdfContext);
            createParticipantPanel(document, pdfContext);
            createEventSection(document, pdfContext);
            createGreeting(document, pdfContext);
            createOrdersSection(document, pdfContext);
            createPaymentsPanel(document, pdfContext);
            createTotalPanel(document, pdfContext);
            createPayedByPanel(document, pdfContext);
            createOptionalText(document, pdfContext);
            createSignatureBlock(document, pdfContext);
            document.close();
            writer.flush();

            return baos.toByteArray();
        } catch (Exception e) {
            log.error("Error while creating confirmation pdf", e);
        }
        return null;
    }

    @SuppressWarnings("MultipleStringLiterals")
    private void addMetaData(Document document, ConfirmationPdfContext pdfContext) {
        document.addTitle(getStaticMessage("confirmation", pdfContext.getLocale()));
        document.addSubject(getStaticMessage("confirmation", pdfContext.getLocale()));
        document.addKeywords("");
        document.addAuthor("PCS System");
        document.addCreator("PCS System");
    }

    private String getStaticMessage(String messageKey, Locale locale) {
        return messageSource.getMessage(MESSAGE_SOURCE_PREFIX + messageKey, new Object[]{}, locale);
    }

    private String getFullName(Registration registration, boolean lastNameUppercase, Locale locale) {
        String fullName;
        final String title = registration.getTitle();
        final String firstName = registration.getFirstName();
        final String lastName = registration.getLastName();
        if (locale.getLanguage().equals("hu")) {
            fullName = (title != null ? title + " " : "")
                    + (lastName != null ? (lastNameUppercase ? lastName.toUpperCase() : lastName) + " " : "") + firstName;
        } else {
            fullName = (title != null ? title + " " : "")
                    + firstName
                    + (lastName != null ? " " + (lastNameUppercase ? lastName.toUpperCase() : lastName) : "");
        }

        return fullName;
    }

    private void createHeaderBar(Document document) throws DocumentException {
        PdfPTable table = createTable(2, 100, new float[]{1, 1});
        table.setSpacingAfter(8);

        Paragraph brand = new Paragraph();
        brand.add(new Chunk("Congress", brandCongressFont));
        brand.add(new Chunk("Line", brandLineFont));
        PdfPCell left = createCell(brand);

        PdfPCell right = createCell(createRightParagraph("www.congressline.hu", websiteFont));
        right.setHorizontalAlignment(Element.ALIGN_RIGHT);

        table.addCell(left);
        table.addCell(right);
        document.add(table);
    }

    private void createContentTitle(Document document, ConfirmationPdfContext pdfContext) throws DocumentException {
        String title = switch (pdfContext.getConfirmationTitleType()) {
            case CONFIRMATION -> "confirmationCapital";
            case PRO_FORMA_INVOICE -> "proFormaInvoiceCapital";
        };
        Paragraph p = new Paragraph(getStaticMessage(title, pdfContext.getLocale()), titleFont);
        p.setSpacingAfter(8);
        document.add(p);
    }

    private void createParticipantPanel(Document document, ConfirmationPdfContext pdfContext) throws DocumentException {
        final Registration registration = pdfContext.getRegistration();
        final Locale locale = pdfContext.getLocale();

        PdfPTable outer = createTable(2, 100, new float[]{0.6f, 99.4f});
        outer.setSpacingAfter(8);

        PdfPCell accent = new PdfPCell();
        accent.setBorder(Rectangle.NO_BORDER);
        accent.setBackgroundColor(ORANGE);
        outer.addCell(accent);

        PdfPCell textCell = new PdfPCell();
        textCell.setBorder(Rectangle.NO_BORDER);
        textCell.setBackgroundColor(PANEL_BG);
        textCell.setPaddingLeft(PARTICIPANT_PADDING);
        textCell.setPaddingTop(PARTICIPANT_PADDING);
        textCell.setPaddingBottom(PARTICIPANT_PADDING);
        Paragraph namePar = new Paragraph(getFullName(registration, true, locale), nameFont);
        namePar.setSpacingAfter(PARTICIPANT_NAME_SPACING_AFTER);
        textCell.addElement(namePar);
        textCell.addElement(new Paragraph(getStaticMessage("registrationNumber", locale) + " " + registration.getRegId(), regNumberFont));

        Image codeQrImage = createQrImage("REG-" + new DecimalFormat("00000").format(registration.getId()));
        codeQrImage.scaleAbsolute(participantQrSize, participantQrSize);
        PdfPCell qrCell = new PdfPCell(codeQrImage);
        qrCell.setBackgroundColor(PANEL_BG);
        qrCell.setBorder(Rectangle.NO_BORDER);
        // No paddingRight here: the QR image already carries its own quiet-zone margin (see
        // createQrBufferedImage), so adding cell padding on top of it just doubles the gap to the panel edge.
        qrCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        qrCell.setVerticalAlignment(Element.ALIGN_MIDDLE);

        PdfPTable inner = createTable(2, 100, new float[]{5, 1});
        inner.addCell(textCell);
        inner.addCell(qrCell);

        PdfPCell innerWrapper = new PdfPCell();
        innerWrapper.setBorder(Rectangle.NO_BORDER);
        innerWrapper.setPadding(0);
        innerWrapper.addElement(inner);
        outer.addCell(innerWrapper);

        document.add(outer);
    }

    @SuppressWarnings("MultipleStringLiterals")
    private void createEventSection(Document document, ConfirmationPdfContext pdfContext) throws DocumentException {
        final Locale locale = pdfContext.getLocale();
        addSectionHeader(document, getStaticMessage("event", locale));

        // progNumber's translated label already ends with ':' in some locales (e.g. hu) but not others (e.g. en) -
        // strip it first so the separator below is never duplicated or missing depending on locale.
        final String progNumberLabel = getStaticMessage("progNumber", locale).replaceFirst(":$", "");
        final String progNumber = progNumberLabel + ": " + pdfContext.getRegistration().getCongress().getProgramNumber();

        PdfPTable nameRow = createTable(2, 100, new float[]{3, 1});
        nameRow.setSpacingBefore(2);
        PdfPCell nameCell = createCell(createParagraph(pdfContext.getRegistration().getCongress().getName(), congressNameFont));
        PdfPCell progNumberCell = createCell(createRightParagraph(progNumber, metaFont));
        nameCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        progNumberCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        addTableCell(nameRow, nameCell, progNumberCell);
        document.add(nameRow);

        final String congressDate = getStaticMessage("date", locale) + ": "
                + pdfContext.getRegistration().getCongress().getStartDate().format(pdfContext.getFormatter()) + " – "
                + pdfContext.getRegistration().getCongress().getEndDate().format(pdfContext.getFormatter());
        Paragraph datePar = new Paragraph(congressDate, metaFont);
        datePar.setSpacingBefore(2);
        datePar.setSpacingAfter(6);
        document.add(datePar);
    }

    private void createGreeting(Document document, ConfirmationPdfContext pdfContext) throws DocumentException {
        final Registration registration = pdfContext.getRegistration();
        final Locale locale = pdfContext.getLocale();

        Paragraph greeting = new Paragraph(getStaticMessage("dear", locale) + " " + getFullName(registration, false, locale) + "!", greetingBoldFont);
        greeting.setSpacingAfter(1);
        document.add(greeting);

        Paragraph thanks = new Paragraph(getStaticMessage("thanksMessage", locale) + ":", greetingNormalFont);
        thanks.setSpacingAfter(8);
        document.add(thanks);
    }

    private void createOrdersSection(Document document, ConfirmationPdfContext pdfContext) throws DocumentException {
        final Locale locale = pdfContext.getLocale();
        addSectionHeader(document, getStaticMessage("section.confirmedServices", locale));

        PdfPTable table = createTable(6, 100, new float[]{5, 1, 1, 1, 0.7f, 1});
        table.setSplitRows(true);

        addOrderHeaderRow(table, locale);
        addRegistrationRows(table, pdfContext);
        addHotelRows(table, pdfContext);
        addOptionalServiceRows(table, pdfContext);

        document.add(table);
    }

    @SuppressWarnings("MultipleStringLiterals")
    private void addOrderHeaderRow(PdfPTable table, Locale locale) {
        PdfPCell c1 = createCell(createParagraph(getStaticMessage("service", locale), tableHeaderFont));
        PdfPCell c2 = createCell(createRightParagraph(getStaticMessage("unit", locale), tableHeaderFont));
        PdfPCell c3 = createCell(createRightParagraph(getStaticMessage("unitPrice", locale), tableHeaderFont));
        PdfPCell c4 = createCell(createRightParagraph(getStaticMessage("vatBase", locale), tableHeaderFont));
        PdfPCell c5 = createCell(createRightParagraph(getStaticMessage("vat", locale), tableHeaderFont));
        PdfPCell c6 = createCell(createRightParagraph(getStaticMessage("sum", locale), tableHeaderFont));
        for (PdfPCell cell : new PdfPCell[]{c1, c2, c3, c4, c5, c6}) {
            cell.setBackgroundColor(PANEL_BG);
            cell.setPaddingTop(6);
            cell.setPaddingBottom(6);
            cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            // A Paragraph's default 1.5x leading reserves most of its slack above the cap-height rather than
            // below the baseline, so without these the header text still looks bottom-heavy inside the grey
            // bar no matter what verticalAlignment is set to - these make the cell measure/center using the
            // font's actual ascent/descent instead of the full leading box.
            cell.setUseAscender(true);
            cell.setUseDescender(true);
        }
        c1.setPaddingLeft(ORDER_TABLE_EDGE_PADDING);
        c6.setPaddingRight(ORDER_TABLE_EDGE_PADDING);
        addTableCell(table, c1, c2, c3, c4, c5, c6);
    }

    private void addCategoryLabelRow(PdfPTable table, String label) {
        PdfPCell cell = createCell(createParagraph(label, tableHeaderFont));
        cell.setColspan(6);
        cell.setPaddingLeft(ORDER_TABLE_EDGE_PADDING);
        cell.setPaddingTop(ORDER_ROW_PADDING);
        cell.setPaddingBottom(ORDER_ROW_PADDING);
        cell.setUseAscender(true);
        cell.setUseDescender(true);
        cell.setBorder(Rectangle.BOTTOM);
        cell.setBorderColor(DIVIDER_COLOR);
        cell.setBorderWidth(0.5f);
        table.addCell(cell);
    }

    @SuppressWarnings("MethodLength")
    private void addRegistrationRows(PdfPTable table, ConfirmationPdfContext pdfContext) {
        final Registration registration = pdfContext.getRegistration();
        final Locale locale = pdfContext.getLocale();
        final List<RegistrationRegistrationType> rrtList = rrtRepository.findAllByRegistrationId(registration.getId());
        if (!hasAnyNonIgnoredItem(rrtList, pdfContext.getIgnoredChargeableItemIdList())) {
            return;
        }

        final List<RegistrationRegistrationType> filtered = rrtList.stream()
                .filter(rrt -> !pdfContext.getIgnoredChargeableItemIdList().contains(rrt.getId())).toList();
        addCategoryLabelRow(table, getStaticMessage(PARTICIPATION_FEE_KEY, locale));
        IntStream.range(0, filtered.size()).forEach(idx -> {
            final RegistrationRegistrationType rrt = filtered.get(idx);
            addActivePayingGroupItemToSummary(pdfContext.getActivePayingGroups(), rrt.getPayingGroupItem(), rrt);

            final List<String> serviceLines = List.of(rrt.getChargeableItemName());
            final String unit = rrt.getAccPeople() + " " + getStaticMessage(PERSON_KEY, locale);
            final String unitPrice = formatter.format(formatter.formatByCurrency(rrt.getRegFee(), rrt.getChargeableItemCurrency()), locale);
            final String value = formatter.format(formatter.formatByCurrency(rrt.getChargeableItemPrice(), rrt.getChargeableItemCurrency()), locale);
            final String vat = rrt.getChargeableItemVAT() + "%";
            final String total = formatter.format(formatter.formatByCurrency(discountService.getPriceWithDiscount(rrt), rrt.getChargeableItemCurrency()), locale)
                    + " " + rrt.getChargeableItemCurrency();
            addOrderRow(table, serviceLines, unit, unitPrice, value, vat, total);

            if (pdfContext.getCurrency() == null || pdfContext.getCurrency().isEmpty()) {
                pdfContext.setCurrency(rrt.getChargeableItemCurrency());
            }
        });
    }

    @SuppressWarnings("MethodLength")
    private void addHotelRows(PdfPTable table, ConfirmationPdfContext pdfContext) {
        final Registration registration = pdfContext.getRegistration();
        final Locale locale = pdfContext.getLocale();
        final List<RoomReservationRegistration> rrrList = rrrRepository.findAllByRegistrationId(registration.getId());
        final List<RoomReservationRegistration> filtered = rrrList.stream()
                .filter(rrr -> !pdfContext.getIgnoredChargeableItemIdList().contains(rrr.getId())).toList();
        if (filtered.isEmpty()) {
            return;
        }

        addCategoryLabelRow(table, getStaticMessage(RESERVATION_KEY, locale));
        IntStream.range(0, filtered.size()).forEach(idx -> {
            final RoomReservationRegistration rrr = filtered.get(idx);
            final PayingGroupItem payingGroupItem = rrr.getPayingGroupItem();
            final Room room = rrr.getRoomReservation().getRoom();
            final Hotel hotel = room.getCongressHotel().getHotel();
            final LocalDate arrivalDate = rrr.getRoomReservation().getArrivalDate();
            final LocalDate departureDate = rrr.getRoomReservation().getDepartureDate();
            addActivePayingGroupItemToSummary(pdfContext.getActivePayingGroups(), payingGroupItem, rrr);

            String hotelAddress = hotel.getCity().isEmpty() ? hotel.getZipCode() + " " + hotel.getStreet()
                    : hotel.getZipCode() + " " + hotel.getCity() + COMMA_SEPARATOR + hotel.getStreet();
            String arrDeptDate;
            if (arrivalDate != null && departureDate != null) {
                arrDeptDate = arrivalDate.format(pdfContext.getFormatter()) + SLASH_SEPARATOR + departureDate.format(pdfContext.getFormatter()) + " " + room.getRoomType();
            } else if (arrivalDate != null) {
                arrDeptDate = arrivalDate.format(pdfContext.getFormatter()) + " / - " + room.getRoomType();
            } else if (departureDate != null) {
                arrDeptDate = DASH_SLASH_SEPARATOR + departureDate.format(pdfContext.getFormatter()) + " " + room.getRoomType();
            } else {
                arrDeptDate = "- / - " + room.getRoomType();
            }

            final var serviceLinesBuilder = new ArrayList<String>();
            serviceLinesBuilder.add(hotel.getName());
            serviceLinesBuilder.add(hotelAddress);
            serviceLinesBuilder.add(arrDeptDate);
            final String roommates = rrr.getRoomMatesWithoutRegistration(registration, locale);
            if (!roommates.isEmpty()) {
                serviceLinesBuilder.add("(" + getStaticMessage("roommate", locale) + roommates + ")");
            }

            final String unit = ChronoUnit.DAYS.between(arrivalDate, departureDate) + " " + getStaticMessage("night", locale);
            final String unitPrice = formatter.format(formatter.formatByCurrency(rrr.getSharedPricePerNight(), rrr.getChargeableItemCurrency()), locale);
            final String value = formatter.format(formatter.formatByCurrency(rrr.getChargeableItemPrice(), rrr.getChargeableItemCurrency()), locale);
            final String vat = rrr.getChargeableItemVAT() + "%";
            final String total = formatter.format(formatter.formatByCurrency(discountService.getPriceWithDiscount(rrr), rrr.getChargeableItemCurrency()), locale)
                    + " " + rrr.getChargeableItemCurrency();
            addOrderRow(table, serviceLinesBuilder, unit, unitPrice, value, vat, total);

            if (pdfContext.getCurrency() == null || pdfContext.getCurrency().isEmpty()) {
                pdfContext.setCurrency(room.getCurrency().getCurrency());
            }
        });
    }

    @SuppressWarnings("MethodLength")
    private void addOptionalServiceRows(PdfPTable table, ConfirmationPdfContext pdfContext) {
        final Registration registration = pdfContext.getRegistration();
        final Locale locale = pdfContext.getLocale();
        final List<OrderedOptionalService> oosList = oosRepository.findAllByRegistrationId(registration.getId());
        final List<OrderedOptionalService> filtered = oosList.stream()
                .filter(oos -> !pdfContext.getIgnoredChargeableItemIdList().contains(oos.getId())).toList();
        if (filtered.isEmpty()) {
            return;
        }

        addCategoryLabelRow(table, getStaticMessage(PROGRAMS_KEY, locale));
        IntStream.range(0, filtered.size()).forEach(idx -> {
            final OrderedOptionalService oos = filtered.get(idx);
            final OptionalService optionalService = oos.getOptionalService();
            addActivePayingGroupItemToSummary(pdfContext.getActivePayingGroups(), oos.getPayingGroupItem(), oos);

            String optServiceInfo;
            if (optionalService.getStartDate() != null && optionalService.getEndDate() != null) {
                optServiceInfo = optionalService.getStartDate().equals(optionalService.getEndDate())
                        ? optionalService.getStartDate().format(pdfContext.getFormatter())
                        : optionalService.getStartDate().format(pdfContext.getFormatter()) + SLASH_SEPARATOR + optionalService.getEndDate().format(pdfContext.getFormatter());
            } else if (optionalService.getStartDate() != null) {
                optServiceInfo = optionalService.getStartDate().format(pdfContext.getFormatter());
            } else if (optionalService.getEndDate() != null) {
                optServiceInfo = DASH_SLASH_SEPARATOR + optionalService.getEndDate().format(pdfContext.getFormatter());
            } else {
                optServiceInfo = optionalService.getName();
            }

            final List<String> serviceLines = List.of(optionalService.getName(), optServiceInfo);
            final String unit = oos.getParticipant() + " " + getStaticMessage(PERSON_KEY, locale);
            final String unitPrice = formatter.format(formatter.formatByCurrency(optionalService.getPrice(), oos.getChargeableItemCurrency()), locale);
            final String value = formatter.format(formatter.formatByCurrency(oos.getChargeableItemPrice(), oos.getChargeableItemCurrency()), locale);
            final String vat = oos.getChargeableItemVAT() + "%";
            final String total = formatter.format(formatter.formatByCurrency(discountService.getPriceWithDiscount(oos), oos.getChargeableItemCurrency()), locale)
                    + " " + oos.getChargeableItemCurrency();
            addOrderRow(table, serviceLines, unit, unitPrice, value, vat, total);

            if (pdfContext.getCurrency() == null || pdfContext.getCurrency().isEmpty()) {
                pdfContext.setCurrency(optionalService.getCurrency().getCurrency());
            }
        });
    }

    private void addOrderRow(PdfPTable table, List<String> serviceLines, String unit, String unitPrice, String value, String vat, String total) {
        Paragraph serviceParagraph = new Paragraph();
        // Fixed leading (rather than the default 1.5x-font-size leading) so the gap between wrapped lines
        // matches ORDER_ROW_PADDING exactly, instead of whatever the font's default multiplier happens to produce.
        serviceParagraph.setLeading(valueCellFont.getSize() + ORDER_ROW_PADDING);
        IntStream.range(0, serviceLines.size()).forEach(i -> {
            if (i > 0) {
                serviceParagraph.add(Chunk.NEWLINE);
            }
            serviceParagraph.add(new Chunk(serviceLines.get(i), valueCellFont));
        });

        PdfPCell c1 = createCell(serviceParagraph);
        PdfPCell c2 = createCell(createRightParagraph(unit, valueCellFont));
        PdfPCell c3 = createCell(createRightParagraph(unitPrice, valueCellFont));
        PdfPCell c4 = createCell(createRightParagraph(value, valueCellFont));
        PdfPCell c5 = createCell(createRightParagraph(vat, valueCellFont));
        PdfPCell c6 = createCell(createRightParagraph(total, valueCellFont));

        c1.setPaddingLeft(ORDER_TABLE_EDGE_PADDING);
        c6.setPaddingRight(ORDER_TABLE_EDGE_PADDING);
        for (PdfPCell cell : new PdfPCell[]{c1, c2, c3, c4, c5, c6}) {
            cell.setPaddingTop(ORDER_ROW_PADDING);
            cell.setPaddingBottom(ORDER_ROW_PADDING);
            cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            // See addOrderHeaderRow: without these, the padding above/below is numerically equal but the text's
            // own leading still makes it look bottom-heavy inside the row.
            cell.setUseAscender(true);
            cell.setUseDescender(true);
            cell.setBorder(Rectangle.BOTTOM);
            cell.setBorderColor(DIVIDER_COLOR);
            cell.setBorderWidth(0.5f);
        }
        addTableCell(table, c1, c2, c3, c4, c5, c6);
    }

    @SuppressWarnings("MethodLength")
    private void createPaymentsPanel(Document document, ConfirmationPdfContext pdfContext) throws DocumentException {
        final List<RegistrationRegistrationType> rrtList = rrtRepository.findAllByRegistrationId(pdfContext.getRegistration().getId());
        final List<RoomReservationRegistration> rrrList = rrrRepository.findAllByRegistrationId(pdfContext.getRegistration().getId());
        final List<OrderedOptionalService> oosList = oosRepository.findAllByRegistrationId(pdfContext.getRegistration().getId());
        final Locale locale = pdfContext.getLocale();
        final Map<ChargeableItemType, BigDecimal> chargedServiceAmountsMap = pdfContext.getChargedServiceAmountsMap();

        BigDecimal chargedServiceAmount = chargedServiceAmountsMap.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        if (chargedServiceAmount.compareTo(BigDecimal.ZERO) == 0) {
            return;
        }

        PdfPCell panelCell = new PdfPCell();
        panelCell.setBorder(Rectangle.NO_BORDER);
        panelCell.setBackgroundColor(PANEL_BG);
        panelCell.setPadding(7);

        Paragraph totalParagraph = new Paragraph();
        totalParagraph.add(new Chunk(getStaticMessage("servicesTotal", locale) + ": ", payedByTitleFont));
        totalParagraph.add(new Chunk(formatter.format(sumPricesWithDiscounts(pdfContext.getIgnoredChargeableItemIdList(), rrtList, rrrList, oosList), locale)
                + " " + pdfContext.getCurrency(), payedByBodyFont));
        totalParagraph.setSpacingAfter(4);
        panelCell.addElement(totalParagraph);

        StringBuilder paymentsLine = new StringBuilder(getStaticMessage("payments", locale)).append(": ");
        boolean first = true;
        final ChargeableItemType[] itemTypesInOrder = {ChargeableItemType.REGISTRATION, ChargeableItemType.HOTEL,
            ChargeableItemType.OPTIONAL_SERVICE, ChargeableItemType.MISCELLANEOUS};
        for (ChargeableItemType itemType : itemTypesInOrder) {
            BigDecimal amount = chargedServiceAmountsMap.get(itemType);
            if (amount.compareTo(BigDecimal.ZERO) == 0) {
                continue;
            }
            String labelKey = switch (itemType) {
                case REGISTRATION -> PARTICIPATION_FEE_KEY;
                case HOTEL -> RESERVATION_KEY;
                case OPTIONAL_SERVICE -> PROGRAMS_KEY;
                default -> "miscellaneous";
            };
            if (!first) {
                paymentsLine.append(PIPE_SEPARATOR);
            }
            paymentsLine.append(getStaticMessage(labelKey, locale)).append(" (-").append(formatter.format(amount, locale)).append(" ")
                    .append(pdfContext.getCurrency()).append(")");
            first = false;
        }
        panelCell.addElement(new Paragraph(paymentsLine.toString(), payedByBodyFont));

        PdfPTable table = createTable(1, 100, new float[]{1});
        table.setSpacingAfter(6);
        table.addCell(panelCell);
        document.add(table);
    }

    private void createTotalPanel(Document document, ConfirmationPdfContext pdfContext) throws DocumentException {
        final List<RegistrationRegistrationType> rrtList = rrtRepository.findAllByRegistrationId(pdfContext.getRegistration().getId());
        final List<RoomReservationRegistration> rrrList = rrrRepository.findAllByRegistrationId(pdfContext.getRegistration().getId());
        final List<OrderedOptionalService> oosList = oosRepository.findAllByRegistrationId(pdfContext.getRegistration().getId());
        final Locale locale = pdfContext.getLocale();

        BigDecimal sumChargedService = pdfContext.getChargedServiceAmountsMap().values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal sumAmount = sumPricesWithDiscounts(pdfContext.getIgnoredChargeableItemIdList(), rrtList, rrrList, oosList).add(sumChargedService.negate());
        int total = sumAmount.compareTo(BigDecimal.ZERO);

        String titleKey = "balance";
        if (total < 0) {
            titleKey = "credit";
        } else if (total > 0) {
            titleKey = "payable";
        }

        final String totalText = total > 0 && StringUtils.hasText(pdfContext.getCurrency())
                ? formatter.format(formatter.formatByCurrency(sumAmount, pdfContext.getCurrency()), locale) + " " + pdfContext.getCurrency() : "";

        PdfPTable table = createTable(2, 100, new float[]{1, 1});
        table.setSpacingBefore(0);
        table.setSpacingAfter(8);
        PdfPCell cell1 = createCell(createParagraph(getStaticMessage(titleKey, locale).toUpperCase(locale), totalPanelLabelFont));
        PdfPCell cell2 = createCell(createRightParagraph(totalText, totalPanelLabelFont));
        for (PdfPCell cell : new PdfPCell[]{cell1, cell2}) {
            cell.setBackgroundColor(DARK);
            cell.setPaddingTop(7);
            cell.setPaddingBottom(7);
            cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            // Without this, OpenPDF centers using the font's abstract leading rather than the glyphs'
            // actual ascent/descent, which visibly pushes text above true center - especially noticeable
            // when label and value use very different font sizes, as they do here.
            cell.setUseAscender(true);
            cell.setUseDescender(true);
        }
        cell1.setPaddingLeft(10);
        cell2.setPaddingRight(10);
        addTableCell(table, cell1, cell2);
        document.add(table);
    }

    private void createPayedByPanel(Document document, ConfirmationPdfContext pdfContext) throws DocumentException {
        final Locale locale = pdfContext.getLocale();
        Map<String, List<PayingGroupItem>> activePayingGroupItemsByPayingGroupName = getActivePayingGroupItemsByPayingGroupName(pdfContext.getActivePayingGroups());
        if (activePayingGroupItemsByPayingGroupName.isEmpty()) {
            return;
        }

        PdfPCell panelCell = new PdfPCell();
        panelCell.setBorder(Rectangle.NO_BORDER);
        panelCell.setBackgroundColor(PANEL_BG);
        panelCell.setPadding(7);

        for (String groupName : activePayingGroupItemsByPayingGroupName.keySet()) {
            Paragraph title = new Paragraph(getStaticMessage("section.payedByPreface", locale) + " " + groupName, payedByTitleFont);
            title.setSpacingAfter(4);
            panelCell.addElement(title);

            List<PayingGroupItem> payingGroupItemList = activePayingGroupItemsByPayingGroupName.get(groupName);
            StringBuilder itemsLine = new StringBuilder();
            for (int i = 0; i < payingGroupItemList.size(); i++) {
                PayingGroupItem payingGroupItem = payingGroupItemList.get(i);
                BigDecimal discount = pdfContext.getActivePayingGroups().get(payingGroupItem);
                final String payingGroupCurrency = payingGroupItem.getPayingGroup().getCurrency().getCurrency();
                String prePayedValue = formatter.format(formatter.formatByCurrency(discount, payingGroupCurrency), locale) + " " + payingGroupCurrency;
                if (i > 0) {
                    itemsLine.append(PIPE_SEPARATOR);
                }
                itemsLine.append(payingGroupItem.getName()).append(" (").append(prePayedValue).append(")");
            }
            panelCell.addElement(new Paragraph(itemsLine.toString(), payedByBodyFont));
        }

        PdfPTable table = createTable(1, 100, new float[]{1});
        table.setSpacingAfter(6);
        table.addCell(panelCell);
        document.add(table);
    }

    private void createOptionalText(Document document, ConfirmationPdfContext pdfContext) throws DocumentException {
        if (!StringUtils.hasText(pdfContext.getOptionalText())) {
            return;
        }
        Paragraph p = new Paragraph(pdfContext.getOptionalText(), optionalTextFont);
        p.setSpacingAfter(4);
        document.add(p);
    }

    private void createSignatureBlock(Document document, ConfirmationPdfContext pdfContext) throws DocumentException {
        final Registration registration = pdfContext.getRegistration();
        final Locale locale = pdfContext.getLocale();

        Paragraph regards = new Paragraph(getStaticMessage("regards", locale), regardsFont);
        regards.setSpacingAfter(4);
        document.add(regards);

        Paragraph signature = new Paragraph(registration.getCongress().getContactPerson() + COMMA_SEPARATOR + getStaticMessage("companyName", locale), signatureNameFont);
        signature.setSpacingAfter(2);
        document.add(signature);

        document.add(new Paragraph(registration.getCongress().getContactEmail(), signatureEmailFont));
    }

    private void addSectionHeader(Document document, String title) throws DocumentException {
        Paragraph titleParagraph = new Paragraph(title, sectionTitleFont);
        PdfPCell cell = createCell(titleParagraph);
        cell.setPaddingBottom(5);
        cell.setBorder(Rectangle.BOTTOM);
        cell.setBorderColor(ORANGE);
        cell.setBorderWidth(1.5f);

        PdfPTable table = createTable(1, 100, new float[]{1});
        table.setSpacingAfter(5);
        table.addCell(cell);
        document.add(table);
    }

    private void addActivePayingGroupItemToSummary(Map<PayingGroupItem, BigDecimal> activePayingGroups, PayingGroupItem payingGroupItem, ChargeableItem chargeableItem) {
        BigDecimal priceWithDiscount;
        if (payingGroupItem == null) {
            return;
        }

        if (chargeableItem instanceof RoomReservationRegistration) {
            priceWithDiscount = discountService.getRoomReservationPriceWithDiscount(payingGroupItem, (RoomReservationRegistration) chargeableItem);
        } else {
            priceWithDiscount = discountService.getPriceWithDiscount(payingGroupItem, chargeableItem.getChargeableItemPrice(), priceService.getScale(chargeableItem));
        }
        BigDecimal discount = chargeableItem.getChargeableItemPrice().subtract(priceWithDiscount);

        activePayingGroups.merge(payingGroupItem, discount, (a, b) -> b.add(a));
    }

    private Map<String, List<PayingGroupItem>> getActivePayingGroupItemsByPayingGroupName(Map<PayingGroupItem, BigDecimal> activePayingGroups) {
        Map<String, List<PayingGroupItem>> retVal = new HashMap<>();
        for (PayingGroupItem payingGroupItem : activePayingGroups.keySet()) {
            String groupName = payingGroupItem.getPayingGroup().getName();
            List<PayingGroupItem> payingGroupItems = retVal.get(groupName) == null ? new ArrayList<>() : retVal.get(groupName);
            payingGroupItems.add(payingGroupItem);
            retVal.put(groupName, payingGroupItems);
        }

        return retVal;
    }

}
