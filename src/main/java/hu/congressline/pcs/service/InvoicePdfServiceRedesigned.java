package hu.congressline.pcs.service;

import org.openpdf.text.Chunk;
import org.openpdf.text.Document;
import org.openpdf.text.DocumentException;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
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
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import hu.congressline.pcs.domain.InvoiceCharge;
import hu.congressline.pcs.domain.InvoiceItem;
import hu.congressline.pcs.domain.enumeration.ChargeableItemType;
import hu.congressline.pcs.domain.enumeration.VatRateType;
import hu.congressline.pcs.repository.InvoiceChargeRepository;
import hu.congressline.pcs.repository.InvoiceItemRepository;
import hu.congressline.pcs.service.pdf.InvoiceHeaderFooterRedesigned;
import hu.congressline.pcs.service.pdf.InvoicePdfContext;
import hu.congressline.pcs.service.pdf.InvoicePdfHeaderFooterTextContext;
import hu.congressline.pcs.service.pdf.PcsPdfFont;
import hu.congressline.pcs.service.pdf.PdfContext;
import hu.congressline.pcs.service.util.ServiceUtil;
import lombok.extern.slf4j.Slf4j;

import static hu.congressline.pcs.domain.enumeration.Currency.HUF;

@Slf4j
@Service
public class InvoicePdfServiceRedesigned extends AbstractPdfService implements InvoicePdfRenderer {

    private static final String MESSAGE_KEY_PREFIX = "invoice.pdf.";
    private static final float CHROME_INSET = 32f;
    private static final float ORDER_TABLE_EDGE_PADDING = 5f;
    // Same gap is used above an order row's text, below it down to the divider line, and - as extra leading -
    // between wrapped lines within a single multi-line service cell, so the vertical rhythm stays uniform.
    private static final float ORDER_ROW_PADDING = 4f;
    private static final float PARTY_PADDING = 12f;
    private static final String OPEN_PARENTHESIS = " (";
    private static final String COLON_SEPARATOR = ": ";
    private static final String MESSAGE_KEY_VAT = "vat";
    private static final String MESSAGE_KEY_SUM = "sum";
    private static final String MESSAGE_KEY_STORNO_NUMBER = "invoiceStornoNumber";

    private static final Color ORANGE = new Color(0xF5, 0xA0, 0x00);
    private static final Color DARK = new Color(0x24, 0x28, 0x2B);
    private static final Color GRAY = new Color(0x62, 0x69, 0x70);
    private static final Color PANEL_BG = new Color(0xF3, 0xF4, 0xF5);
    private static final Color DIVIDER_COLOR = new Color(0xDA, 0xDD, 0xE0);

    private final Font titleFont;
    private final Font invoiceNumberLabelFont;
    private final Font invoiceNumberValueFont;
    private final Font sectionTitleFont;
    private final Font panelLabelFont;
    private final Font partyNameFont;
    private final Font partyBodyFont;
    private final Font congressNameFont;
    private final Font metaFont;
    private final Font datesPanelValueFont;
    private final Font valueCellFont;
    private final Font valueCellBoldFont;
    private final Font totalPanelFont;

    private final CurrencyService currencyService;

    public InvoicePdfServiceRedesigned(InvoiceItemRepository invoiceItemRepository, InvoiceChargeRepository invoiceChargeRepository, DiscountService discountService,
                                        CurrencyService currencyService, MessageSource messageSource) {
        super(invoiceItemRepository, invoiceChargeRepository, discountService, messageSource);
        this.currencyService = currencyService;

        final var baseFont = PcsPdfFont.getBaseFont();
        titleFont = new Font(baseFont, 27, Font.BOLD, DARK);
        invoiceNumberLabelFont = new Font(baseFont, 11, Font.NORMAL, GRAY);
        invoiceNumberValueFont = new Font(baseFont, 16, Font.BOLD, DARK);
        sectionTitleFont = new Font(baseFont, 11, Font.BOLD, DARK);
        panelLabelFont = new Font(baseFont, 8, Font.BOLD, GRAY);
        partyNameFont = new Font(baseFont, 10, Font.BOLD, DARK);
        partyBodyFont = new Font(baseFont, 10, Font.NORMAL, DARK);
        congressNameFont = new Font(baseFont, 10, Font.BOLD, DARK);
        metaFont = new Font(baseFont, 8.5f, Font.NORMAL, GRAY);
        datesPanelValueFont = new Font(baseFont, panelLabelFont.getSize(), Font.BOLD, DARK);
        valueCellFont = new Font(baseFont, 8, Font.NORMAL, DARK);
        valueCellBoldFont = new Font(baseFont, 8, Font.BOLD, DARK);
        totalPanelFont = new Font(baseFont, 11, Font.BOLD, Color.WHITE);
    }

    @Override
    @SuppressWarnings("IllegalCatch")
    public byte[] generatePdf(PdfContext context) {
        InvoicePdfContext pdfContext = (InvoicePdfContext) context;

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, CHROME_INSET, CHROME_INSET, 28, 130);
            PdfWriter writer = PdfWriter.getInstance(document, baos);

            final InvoicePdfHeaderFooterTextContext textContext = new InvoicePdfHeaderFooterTextContext(messageSource, pdfContext);
            writer.setPageEvent(new InvoiceHeaderFooterRedesigned(textContext));
            writer.setBoxSize("art", new Rectangle(36, 54, 559, 788));

            document.open();
            addMetaData(document, pdfContext, textContext);
            createTitleRow(document, pdfContext, textContext);
            createPartiesPanel(document, textContext);
            createEventSection(document, pdfContext);
            createDatesPanel(document, pdfContext);
            createOrdersSection(document, pdfContext);
            createChargedServiceSection(document, pdfContext);
            createVatSummarySection(document, pdfContext);
            createTotalPanel(document, pdfContext);
            createOptionalTextSection(document, pdfContext);
            document.close();
            writer.flush();

            return baos.toByteArray();
        } catch (Exception e) {
            log.error("Error while creating invoice pdf", e);
        }
        return null;
    }

    private void addMetaData(Document document, InvoicePdfContext pdfContext, InvoicePdfHeaderFooterTextContext textContext) {
        document.addTitle(textContext.getMainTitleLabel());
        document.addSubject(textContext.getMainTitleLabel());
        document.addKeywords("");
        final String pcsSystem = "PCS System";
        document.addAuthor(pcsSystem);
        document.addCreator(pcsSystem);
    }

    private String getMessage(String messageKey, Locale locale) {
        return messageSource.getMessage(MESSAGE_KEY_PREFIX + messageKey, new Object[]{}, locale);
    }

    private void createTitleRow(Document document, InvoicePdfContext pdfContext, InvoicePdfHeaderFooterTextContext textContext) throws DocumentException {
        PdfPTable table = createTable(2, 100, new float[]{1, 1});
        table.setSpacingAfter(8);

        Paragraph title = new Paragraph(textContext.getMainTitleLabel(), titleFont);
        PdfPCell left = createCell(title);
        left.setVerticalAlignment(Element.ALIGN_BOTTOM);

        Paragraph numberPar = new Paragraph();
        numberPar.setAlignment(Element.ALIGN_RIGHT);
        numberPar.add(new Chunk(getMessage("invoiceNumber", pdfContext.getLocale()).toUpperCase(pdfContext.getLocale()), invoiceNumberLabelFont));
        numberPar.add(Chunk.NEWLINE);
        numberPar.add(new Chunk(pdfContext.getInvoiceNumber(), invoiceNumberValueFont));
        if (Boolean.TRUE.equals(pdfContext.getStorno())) {
            numberPar.add(Chunk.NEWLINE);
            numberPar.add(new Chunk(getMessage(MESSAGE_KEY_STORNO_NUMBER, pdfContext.getLocale()) + COLON_SEPARATOR + pdfContext.getStornoInvoiceNumber(), invoiceNumberLabelFont));
        }
        PdfPCell right = createCell(numberPar);
        right.setVerticalAlignment(Element.ALIGN_BOTTOM);

        addTableCell(table, left, right);
        document.add(table);
    }

    private void createPartiesPanel(Document document, InvoicePdfHeaderFooterTextContext textContext) throws DocumentException {
        PdfPTable outer = createTable(2, 100, new float[]{0.6f, 99.4f});
        outer.setSpacingAfter(8);

        PdfPCell accent = new PdfPCell();
        accent.setBorder(Rectangle.NO_BORDER);
        accent.setBackgroundColor(ORANGE);
        outer.addCell(accent);

        PdfPCell customerCell = createCell(createPartyParagraph(textContext.getCustomerLabel(),
                List.of(textContext.getCustomerName1Value(), textContext.getCustomerVatRegNumberLabel() + COLON_SEPARATOR + textContext.getCustomerVatRegNumberValue(),
                        joinAddress(textContext.getCustomerZipCodeValue(), textContext.getCustomerCityValue(), textContext.getCustomerStreetValue()),
                        textContext.getCustomerCountryValue())));
        customerCell.setPaddingLeft(PARTY_PADDING);

        PdfPCell supplierCell = createCell(createPartyParagraph(textContext.getSupplierNameLabel(),
                List.of(textContext.getSupplierNameValue(), textContext.getSupplierAddressValue(),
                        textContext.getSupplierPhoneLabel() + COLON_SEPARATOR + textContext.getSupplierPhoneValue(),
                        textContext.getSupplierTaxNumberLabel() + COLON_SEPARATOR + textContext.getSupplierTaxNumberValue(),
                        textContext.getSupplierManagerLabel() + COLON_SEPARATOR + textContext.getSupplierManagerValue(),
                        textContext.getSupplierEmailValue())));
        supplierCell.setPaddingLeft(PARTY_PADDING);

        for (PdfPCell cell : new PdfPCell[]{customerCell, supplierCell}) {
            cell.setBackgroundColor(PANEL_BG);
            cell.setPaddingTop(PARTY_PADDING);
            cell.setPaddingBottom(PARTY_PADDING);
        }
        // Thin white rule between the two columns, like the gap in the reference template - drawn as a border
        // on the shared edge rather than a hairline-width third column, which PdfPTable can't size reliably.
        customerCell.setBorder(Rectangle.RIGHT);
        customerCell.setBorderColor(Color.WHITE);
        customerCell.setBorderWidth(2f);

        PdfPTable inner = createTable(2, 100, new float[]{1, 1});
        inner.addCell(customerCell);
        inner.addCell(supplierCell);

        PdfPCell innerWrapper = new PdfPCell();
        innerWrapper.setBorder(Rectangle.NO_BORDER);
        innerWrapper.setPadding(0);
        innerWrapper.addElement(inner);
        outer.addCell(innerWrapper);

        document.add(outer);
    }

    private Paragraph createPartyParagraph(String label, List<String> lines) {
        Paragraph p = new Paragraph();
        p.add(new Chunk(label.toUpperCase(Locale.ROOT), panelLabelFont));
        p.setLeading(panelLabelFont.getSize() + ORDER_ROW_PADDING);
        p.add(Chunk.NEWLINE);
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (!StringUtils.hasText(line) || line.endsWith(COLON_SEPARATOR) || line.endsWith(":")) {
                continue;
            }
            p.add(new Chunk(line, i == 0 ? partyNameFont : partyBodyFont));
            p.add(Chunk.NEWLINE);
        }
        return p;
    }

    private String joinAddress(String zipCode, String city, String street) {
        String cityLine = StringUtils.hasText(zipCode) || StringUtils.hasText(city) ? (zipCode + " " + city).trim() : "";
        return StringUtils.hasText(cityLine) ? cityLine + (StringUtils.hasText(street) ? ", " + street : "") : street;
    }

    private void createEventSection(Document document, InvoicePdfContext pdfContext) throws DocumentException {
        final Locale locale = pdfContext.getLocale();

        PdfPTable nameRow = createTable(2, 100, new float[]{3, 1});
        nameRow.setSpacingBefore(2);
        PdfPCell nameCell = createCell(createParagraph(pdfContext.getRegistration().getCongress().getName(), congressNameFont));
        PdfPCell progNumberCell = createCell(createRightParagraph(
                getMessage("workNo", locale) + COLON_SEPARATOR + pdfContext.getRegistration().getCongress().getProgramNumber(), metaFont));
        nameCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        progNumberCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        addTableCell(nameRow, nameCell, progNumberCell);
        document.add(nameRow);

        final String congressDate = getMessage("date", locale) + COLON_SEPARATOR + pdfContext.getStartDate().format(pdfContext.getFormatter())
                + " - " + pdfContext.getEndDate().format(pdfContext.getFormatter());
        Paragraph datePar = new Paragraph(congressDate, metaFont);
        datePar.setSpacingBefore(2);
        datePar.setSpacingAfter(2);
        document.add(datePar);

        PdfPTable paymentRow = createTable(2, 100, new float[]{1, 1});
        paymentRow.setSpacingAfter(Boolean.TRUE.equals(pdfContext.getStorno()) ? 2 : 10);
        final String paymentMethod = getMessage("payment", locale) + COLON_SEPARATOR + getMessage("payment." + pdfContext.getBillingMethod(), locale);
        final String regNumber = getMessage("regNumber", locale) + COLON_SEPARATOR + pdfContext.getRegistration().getRegId();
        PdfPCell paymentCell = createCell(createParagraph(paymentMethod, metaFont));
        PdfPCell regNumberCell = createCell(createRightParagraph(regNumber, metaFont));
        addTableCell(paymentRow, paymentCell, regNumberCell);
        document.add(paymentRow);

        if (Boolean.TRUE.equals(pdfContext.getStorno())) {
            final String stornoLine = getMessage(MESSAGE_KEY_STORNO_NUMBER, locale) + COLON_SEPARATOR + pdfContext.getStornoInvoiceNumber();
            Paragraph stornoPar = new Paragraph(stornoLine, metaFont);
            stornoPar.setSpacingAfter(10);
            document.add(stornoPar);
        }
    }

    private void createDatesPanel(Document document, InvoicePdfContext pdfContext) throws DocumentException {
        final Locale locale = pdfContext.getLocale();
        PdfPTable table = createTable(3, 100, new float[]{1, 1, 1});
        table.setSpacingAfter(10);

        PdfPCell issuedCell = createDatesPanelCell(getMessage("issued", locale), pdfContext.getCreatedDate().format(pdfContext.getFormatter()),
                Element.ALIGN_LEFT);
        PdfPCell fulfilmentCell = createDatesPanelCell(getMessage("dateOfFulfilment", locale), pdfContext.getDateOfFulfilment().format(pdfContext.getFormatter()),
                Element.ALIGN_CENTER);
        PdfPCell deadlineCell = createDatesPanelCell(getMessage("deadLine", locale), pdfContext.getPaymentDeadlineDate().format(pdfContext.getFormatter()),
                Element.ALIGN_RIGHT);

        issuedCell.setPaddingLeft(PARTY_PADDING);
        deadlineCell.setPaddingRight(PARTY_PADDING);
        addTableCell(table, issuedCell, fulfilmentCell, deadlineCell);
        document.add(table);
    }

    private PdfPCell createDatesPanelCell(String label, String value, int alignment) {
        Paragraph p = new Paragraph();
        p.add(new Chunk(label.toUpperCase(Locale.ROOT) + COLON_SEPARATOR, panelLabelFont));
        p.add(new Chunk(value, datesPanelValueFont));
        p.setAlignment(alignment);
        PdfPCell cell = createCell(p);
        cell.setBackgroundColor(PANEL_BG);
        cell.setPaddingTop(PARTY_PADDING);
        cell.setPaddingBottom(PARTY_PADDING);
        cell.setUseAscender(true);
        cell.setUseDescender(true);
        return cell;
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

    @SuppressWarnings("MethodLength")
    private void createOrdersSection(Document document, InvoicePdfContext pdfContext) throws DocumentException {
        final Locale locale = pdfContext.getLocale();
        addSectionHeader(document, getMessage("section.billedServices", locale));

        PdfPTable table = createTable(7, 100, new float[]{5, 0.3f, 1, 1, 0.7f, 1, 1});
        table.setSplitRows(true);

        addOrderHeaderRow(table, locale);

        addChargeableItemGroup(table, pdfContext, ChargeableItemType.REGISTRATION, getMessage("registrationFee", locale));
        addChargeableItemGroup(table, pdfContext, ChargeableItemType.HOTEL, getMessage("accomodation", locale));
        addChargeableItemGroup(table, pdfContext, ChargeableItemType.OPTIONAL_SERVICE, getMessage("programs", locale));

        document.add(table);
    }

    private void addOrderHeaderRow(PdfPTable table, Locale locale) {
        PdfPCell c1 = createCell(createParagraph(getMessage("service", locale), panelLabelFont));
        PdfPCell c2 = createCell(createRightParagraph(getMessage("unit", locale), panelLabelFont));
        PdfPCell c3 = createCell(createRightParagraph(getMessage("unitPrice", locale), panelLabelFont));
        PdfPCell c4 = createCell(createRightParagraph(getMessage("vatBase", locale), panelLabelFont));
        PdfPCell c5 = createCell(createRightParagraph(getMessage(MESSAGE_KEY_VAT, locale), panelLabelFont));
        PdfPCell c6 = createCell(createRightParagraph(getMessage("vatValue", locale), panelLabelFont));
        PdfPCell c7 = createCell(createRightParagraph(getMessage(MESSAGE_KEY_SUM, locale), panelLabelFont));
        for (PdfPCell cell : new PdfPCell[]{c1, c2, c3, c4, c5, c6, c7}) {
            cell.setBackgroundColor(PANEL_BG);
            cell.setPaddingTop(6);
            cell.setPaddingBottom(6);
            cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            cell.setUseAscender(true);
            cell.setUseDescender(true);
        }
        c1.setPaddingLeft(ORDER_TABLE_EDGE_PADDING);
        c7.setPaddingRight(ORDER_TABLE_EDGE_PADDING);
        addTableCell(table, c1, c2, c3, c4, c5, c6, c7);
    }

    private void addChargeableItemGroup(PdfPTable table, InvoicePdfContext pdfContext, ChargeableItemType itemType, String categoryLabel) {
        final Locale locale = pdfContext.getLocale();
        Map<String, List<InvoiceItem>> itemsByKey = getSortedChargeableItemRows(itemType, pdfContext.getInvoiceItemList());
        itemsByKey.keySet().stream()
                .filter(key -> containsNonPrePayedItem(itemsByKey.get(key)))
                .forEach(key -> {
                    String label = categoryLabel + (StringUtils.hasText(key) ? OPEN_PARENTHESIS + key + ")" : "");
                    addCategoryLabelRow(table, label);
                    itemsByKey.get(key).forEach(item -> addOrderRow(table, item, locale));
                });
    }

    private void addCategoryLabelRow(PdfPTable table, String label) {
        PdfPCell cell = createCell(createParagraph(label, panelLabelFont));
        cell.setColspan(7);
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

    private void addOrderRow(PdfPTable table, InvoiceItem item, Locale locale) {
        final String unit = item.getUnit() != null ? item.getUnit() + " " + getMessage(unitSuffixKey(item.getItemType()), locale) : "";
        final String unitPrice = formatter.format(formatter.formatByCurrency(item.getUnitPrice(), item.getCurrency()), locale);
        final String vatBase = formatter.format(formatter.formatByCurrency(item.getVatBase(), item.getCurrency()), locale);
        final String vat = VatRateType.REGULAR.equals(item.getVatRateType()) ? item.getVat() + "%" : item.getVatRateType().toString();
        final String vatValue = formatter.format(formatter.formatByCurrency(item.getVatValue(), item.getCurrency()), locale);
        final String total = formatter.format(formatter.formatByCurrency(item.getTotal(), item.getCurrency()), locale) + " " + item.getCurrency();

        Paragraph serviceParagraph = new Paragraph();
        serviceParagraph.setLeading(valueCellFont.getSize() + ORDER_ROW_PADDING);
        serviceParagraph.add(new Chunk(itemDisplayName(item), valueCellFont));

        PdfPCell c1 = createCell(serviceParagraph);
        PdfPCell c2 = createCell(createRightParagraph(unit, valueCellFont));
        PdfPCell c3 = createCell(createRightParagraph(unitPrice, valueCellFont));
        PdfPCell c4 = createCell(createRightParagraph(vatBase, valueCellFont));
        PdfPCell c5 = createCell(createRightParagraph(vat, valueCellFont));
        PdfPCell c6 = createCell(createRightParagraph(vatValue, valueCellFont));
        PdfPCell c7 = createCell(createRightParagraph(total, valueCellFont));

        c1.setPaddingLeft(ORDER_TABLE_EDGE_PADDING);
        c7.setPaddingRight(ORDER_TABLE_EDGE_PADDING);
        for (PdfPCell cell : new PdfPCell[]{c1, c2, c3, c4, c5, c6, c7}) {
            cell.setPaddingTop(ORDER_ROW_PADDING);
            cell.setPaddingBottom(ORDER_ROW_PADDING);
            cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            cell.setUseAscender(true);
            cell.setUseDescender(true);
            cell.setBorder(Rectangle.BOTTOM);
            cell.setBorderColor(DIVIDER_COLOR);
            cell.setBorderWidth(0.5f);
        }
        addTableCell(table, c1, c2, c3, c4, c5, c6, c7);
    }

    private String unitSuffixKey(ChargeableItemType itemType) {
        return ChargeableItemType.HOTEL.equals(itemType) ? "night" : "pax";
    }

    private String itemDisplayName(InvoiceItem item) {
        // Hotel item names are pre-built as "Hotel, room type (arrival-departure)" - break the parenthetical
        // onto its own line so it reads as a second detail line rather than a single long line.
        return item.getItemName().replace(OPEN_PARENTHESIS.trim(), "\n(");
    }

    @SuppressWarnings("MethodLength")
    private void createVatSummarySection(Document document, InvoicePdfContext pdfContext) throws DocumentException {
        final Locale locale = pdfContext.getLocale();
        addSectionHeader(document, getMessage("section.vatSummary", locale));

        final boolean isForeignCurrency = !HUF.toString().equalsIgnoreCase(pdfContext.getCurrency());

        PdfPTable table = createTable(4, 100, new float[]{1, 1, 1, 1});
        table.setSpacingAfter(10);

        PdfPCell c1 = createCell(createParagraph(getMessage(MESSAGE_KEY_VAT, locale), panelLabelFont));
        PdfPCell c2 = createCell(createRightParagraph(getMessage("netto", locale), panelLabelFont));
        PdfPCell c3 = createCell(createRightParagraph(getMessage("tax", locale), panelLabelFont));
        PdfPCell c4 = createCell(createRightParagraph(getMessage(MESSAGE_KEY_SUM, locale), panelLabelFont));
        for (PdfPCell cell : new PdfPCell[]{c1, c2, c3, c4}) {
            cell.setBackgroundColor(PANEL_BG);
            cell.setPaddingTop(6);
            cell.setPaddingBottom(6);
            cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            cell.setUseAscender(true);
            cell.setUseDescender(true);
        }
        c1.setPaddingLeft(ORDER_TABLE_EDGE_PADDING);
        c4.setPaddingRight(ORDER_TABLE_EDGE_PADDING);
        addTableCell(table, c1, c2, c3, c4);

        Map<String, ServiceUtil.ItemRowByVat> itemRowsByVat = ServiceUtil.getItemRowsByVat(pdfContext.getInvoiceItemList());
        ServiceUtil.ItemRowByVat grandTotalRow = new ServiceUtil.ItemRowByVat();
        for (String key : itemRowsByVat.keySet()) {
            ServiceUtil.ItemRowByVat row = itemRowsByVat.get(key);
            grandTotalRow.setVatBase(grandTotalRow.getVatBase().add(row.getVatBase()));
            grandTotalRow.setVatValue(grandTotalRow.getVatValue().add(row.getVatValue()));
            grandTotalRow.setTotal(grandTotalRow.getTotal().add(row.getTotal()));

            final String itemName = row.getVat().equals(0) ? key : key + "% " + getMessage(MESSAGE_KEY_VAT, locale);
            addVatSummaryRow(table, itemName, row, pdfContext.getCurrency(), locale, valueCellFont, false);
            if (isForeignCurrency) {
                addVatSummaryRow(table, "", toHuf(row, pdfContext.getCurrencyExchangeRate()), HUF.toString(), locale, valueCellFont, false);
            }
        }

        addVatSummaryRow(table, getMessage(MESSAGE_KEY_SUM, locale), grandTotalRow, pdfContext.getCurrency(), locale, valueCellBoldFont, true);
        if (isForeignCurrency) {
            addVatSummaryRow(table, "", toHuf(grandTotalRow, pdfContext.getCurrencyExchangeRate()), HUF.toString(), locale, valueCellFont, false);
        }

        document.add(table);
    }

    private void addVatSummaryRow(PdfPTable table, String label, ServiceUtil.ItemRowByVat row, String currency, Locale locale, Font font, boolean highlight) {
        PdfPCell c1 = createCell(createParagraph(label, font));
        PdfPCell c2 = createCell(createRightParagraph(formatter.format(formatter.formatByCurrency(row.getVatBase(), currency), locale) + " " + currency, font));
        PdfPCell c3 = createCell(createRightParagraph(formatter.format(formatter.formatByCurrency(row.getVatValue(), currency), locale) + " " + currency, font));
        PdfPCell c4 = createCell(createRightParagraph(formatter.format(formatter.formatByCurrency(row.getTotal(), currency), locale) + " " + currency, font));
        for (PdfPCell cell : new PdfPCell[]{c1, c2, c3, c4}) {
            cell.setPaddingTop(ORDER_ROW_PADDING);
            cell.setPaddingBottom(ORDER_ROW_PADDING);
            cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            cell.setUseAscender(true);
            cell.setUseDescender(true);
            if (highlight) {
                cell.setBackgroundColor(PANEL_BG);
            }
        }
        c1.setPaddingLeft(ORDER_TABLE_EDGE_PADDING);
        c4.setPaddingRight(ORDER_TABLE_EDGE_PADDING);
        addTableCell(table, c1, c2, c3, c4);
    }

    private ServiceUtil.ItemRowByVat toHuf(ServiceUtil.ItemRowByVat row, BigDecimal exchangeRate) {
        ServiceUtil.ItemRowByVat converted = new ServiceUtil.ItemRowByVat();
        converted.setVatBase(convert(row.getVatBase(), exchangeRate));
        converted.setVatValue(convert(row.getVatValue(), exchangeRate));
        converted.setTotal(convert(row.getTotal(), exchangeRate));
        return converted;
    }

    private BigDecimal convert(BigDecimal amount, BigDecimal exchangeRate) {
        return amount.multiply(exchangeRate).setScale(0, RoundingMode.HALF_UP);
    }

    private List<InvoiceItem> getAllOrderedItems(InvoicePdfContext pdfContext) {
        List<InvoiceItem> list = new ArrayList<>();
        getSortedChargeableItemRows(ChargeableItemType.REGISTRATION, pdfContext.getInvoiceItemList()).values().forEach(list::addAll);
        getSortedChargeableItemRows(ChargeableItemType.HOTEL, pdfContext.getInvoiceItemList()).values().forEach(list::addAll);
        getSortedChargeableItemRows(ChargeableItemType.OPTIONAL_SERVICE, pdfContext.getInvoiceItemList()).values().forEach(list::addAll);
        return list;
    }

    private void createChargedServiceSection(Document document, InvoicePdfContext pdfContext) throws DocumentException {
        if (pdfContext.getInvoiceChargeList().isEmpty()) {
            return;
        }
        final Locale locale = pdfContext.getLocale();

        PdfPTable table = createTable(2, 100, new float[]{2, 1});
        table.setSpacingAfter(10);

        final String totalWithCurrency = formatter.format(sumPricesWithDiscounts(getAllOrderedItems(pdfContext)), locale) + " " + pdfContext.getCurrency();
        PdfPCell totalLabelCell = createCell(createParagraph(getMessage("servicesTotal", locale), valueCellBoldFont));
        PdfPCell totalValueCell = createCell(createRightParagraph(totalWithCurrency, valueCellBoldFont));
        for (PdfPCell cell : new PdfPCell[]{totalLabelCell, totalValueCell}) {
            cell.setBackgroundColor(PANEL_BG);
            cell.setPaddingTop(ORDER_ROW_PADDING);
            cell.setPaddingBottom(ORDER_ROW_PADDING);
            cell.setUseAscender(true);
            cell.setUseDescender(true);
        }
        totalLabelCell.setPaddingLeft(ORDER_TABLE_EDGE_PADDING);
        totalValueCell.setPaddingRight(ORDER_TABLE_EDGE_PADDING);
        addTableCell(table, totalLabelCell, totalValueCell);

        PdfPCell paymentsLabelCell = createCell(createParagraph(getMessage("payments", locale), panelLabelFont));
        paymentsLabelCell.setColspan(2);
        paymentsLabelCell.setPaddingLeft(ORDER_TABLE_EDGE_PADDING);
        paymentsLabelCell.setPaddingTop(ORDER_ROW_PADDING);
        paymentsLabelCell.setPaddingBottom(ORDER_ROW_PADDING);
        paymentsLabelCell.setUseAscender(true);
        paymentsLabelCell.setUseDescender(true);
        paymentsLabelCell.setBorder(Rectangle.BOTTOM);
        paymentsLabelCell.setBorderColor(DIVIDER_COLOR);
        paymentsLabelCell.setBorderWidth(0.5f);
        addTableCell(table, paymentsLabelCell);

        pdfContext.getInvoiceChargeList().sort(getInvoiceChargeComparator());
        pdfContext.getInvoiceChargeList().stream()
                .filter(charge -> !charge.getAmount().equals(BigDecimal.ZERO))
                .forEach(charge -> {
                    PdfPCell c1 = createCell(createParagraph(charge.getItemName(), valueCellFont));
                    PdfPCell c2 = createCell(createRightParagraph(
                            formatter.format(charge.getAmount(), locale) + " " + charge.getCurrency(), valueCellFont));
                    c1.setPaddingLeft(ORDER_TABLE_EDGE_PADDING);
                    c2.setPaddingRight(ORDER_TABLE_EDGE_PADDING);
                    for (PdfPCell cell : new PdfPCell[]{c1, c2}) {
                        cell.setPaddingTop(ORDER_ROW_PADDING);
                        cell.setPaddingBottom(ORDER_ROW_PADDING);
                        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
                        cell.setUseAscender(true);
                        cell.setUseDescender(true);
                        cell.setBorder(Rectangle.BOTTOM);
                        cell.setBorderColor(DIVIDER_COLOR);
                        cell.setBorderWidth(0.5f);
                    }
                    addTableCell(table, c1, c2);
                });

        document.add(table);
    }

    private Comparator<InvoiceCharge> getInvoiceChargeComparator() {
        return (InvoiceCharge o1, InvoiceCharge o2) -> {
            if (o1.getItemType().equals(ChargeableItemType.REGISTRATION)) {
                return -1;
            } else if (o1.getItemType().equals(ChargeableItemType.OPTIONAL_SERVICE)) {
                return 1;
            } else if (o1.getItemType().equals(ChargeableItemType.HOTEL) && o2.getItemType().equals(ChargeableItemType.REGISTRATION)) {
                return 1;
            } else if (o1.getItemType().equals(ChargeableItemType.HOTEL) && o2.getItemType().equals(ChargeableItemType.OPTIONAL_SERVICE)) {
                return -1;
            } else {
                return 0;
            }
        };
    }

    private void createTotalPanel(Document document, InvoicePdfContext pdfContext) throws DocumentException {
        final Locale locale = pdfContext.getLocale();
        BigDecimal payable = sumPricesWithDiscounts(getAllOrderedItems(pdfContext)).add(getChargedServicesSumAmount(pdfContext.getInvoiceChargeList()));

        PdfPTable table = createTable(2, 100, new float[]{1, 1});
        table.setSpacingBefore(0);
        table.setSpacingAfter(4);
        PdfPCell cell1 = createCell(createParagraph(getMessage("payable", locale).toUpperCase(locale), totalPanelFont));
        PdfPCell cell2 = createCell(createRightParagraph(
                formatter.format(formatter.formatByCurrency(payable, pdfContext.getCurrency()), locale) + " " + pdfContext.getCurrency(), totalPanelFont));
        for (PdfPCell cell : new PdfPCell[]{cell1, cell2}) {
            cell.setBackgroundColor(DARK);
            cell.setPaddingTop(7);
            cell.setPaddingBottom(7);
            cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            cell.setUseAscender(true);
            cell.setUseDescender(true);
        }
        cell1.setPaddingLeft(10);
        cell2.setPaddingRight(10);
        addTableCell(table, cell1, cell2);
        document.add(table);

        if (!HUF.toString().equalsIgnoreCase(pdfContext.getCurrency())) {
            final String convertedCurrency = formatter.format(currencyService.convertCurrencyToHuf(payable, pdfContext.getCurrencyExchangeRate()), locale);
            final String exchangeRateCalc = getMessage("exchangeRate", locale) + ": 1 " + pdfContext.getCurrency() + " = "
                    + formatter.format(pdfContext.getCurrencyExchangeRate(), locale) + " " + HUF;
            Paragraph conversionPar = new Paragraph();
            conversionPar.setAlignment(Element.ALIGN_RIGHT);
            conversionPar.add(new Chunk(convertedCurrency + " " + HUF + "   " + exchangeRateCalc, metaFont));
            conversionPar.setSpacingAfter(10);
            document.add(conversionPar);
        }
    }

    private void createOptionalTextSection(Document document, InvoicePdfContext pdfContext) throws DocumentException {
        if (!StringUtils.hasText(pdfContext.getOptionalText())) {
            return;
        }
        Paragraph p = new Paragraph(pdfContext.getOptionalText(), metaFont);
        p.setSpacingAfter(4);
        document.add(p);
    }
}
