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
import java.util.List;
import java.util.Locale;
import java.util.Map;

import hu.congressline.pcs.domain.InvoiceItem;
import hu.congressline.pcs.domain.enumeration.ChargeableItemType;
import hu.congressline.pcs.domain.enumeration.InvoiceType;
import hu.congressline.pcs.domain.enumeration.VatRateType;
import hu.congressline.pcs.repository.InvoiceChargeRepository;
import hu.congressline.pcs.repository.InvoiceItemRepository;
import hu.congressline.pcs.service.pdf.InvoiceHeaderFooterRedesigned;
import hu.congressline.pcs.service.pdf.InvoicePdfHeaderFooterTextContext;
import hu.congressline.pcs.service.pdf.MiscInvoicePdfContext;
import hu.congressline.pcs.service.pdf.PcsPdfFont;
import hu.congressline.pcs.service.pdf.PdfContext;
import hu.congressline.pcs.service.util.ServiceUtil;
import lombok.extern.slf4j.Slf4j;

import static hu.congressline.pcs.domain.enumeration.Currency.HUF;

@Slf4j
@Service
public class MiscInvoicePdfServiceRedesigned extends AbstractPdfService implements MiscInvoicePdfRenderer {

    private static final String MESSAGE_KEY_PREFIX = "invoice.pdf.";
    private static final String MESSAGE_KEY_EVENT = "miscInvoice.pdf.event";
    private static final String MESSAGE_KEY_MISC_ITEM_FEES = "miscInvoice.pdf.miscItemFees";
    private static final float CHROME_INSET = 32f;
    private static final float ORDER_TABLE_EDGE_PADDING = 5f;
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

    public MiscInvoicePdfServiceRedesigned(InvoiceItemRepository invoiceItemRepository, InvoiceChargeRepository invoiceChargeRepository, DiscountService discountService,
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
        MiscInvoicePdfContext pdfContext = (MiscInvoicePdfContext) context;

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, CHROME_INSET, CHROME_INSET, 28, 130);
            PdfWriter writer = PdfWriter.getInstance(document, baos);

            final InvoicePdfHeaderFooterTextContext textContext = new InvoicePdfHeaderFooterTextContext(messageSource, pdfContext);
            writer.setPageEvent(new InvoiceHeaderFooterRedesigned(textContext));
            writer.setBoxSize("art", new Rectangle(36, 54, 559, 788));

            document.open();
            addMetaData(document, textContext);
            createTitleRow(document, pdfContext, textContext);
            createPartiesPanel(document, textContext);
            createEventSection(document, pdfContext);
            createDatesPanel(document, pdfContext);
            createOrdersSection(document, pdfContext);
            createVatSummarySection(document, pdfContext);
            createTotalPanel(document, pdfContext);
            createOptionalTextSection(document, pdfContext);
            createAdditionalBillingTextSection(document, pdfContext);
            document.close();
            writer.flush();

            return baos.toByteArray();
        } catch (Exception e) {
            log.error("Error while creating misc invoice pdf", e);
        }
        return null;
    }

    private void addMetaData(Document document, InvoicePdfHeaderFooterTextContext textContext) {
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

    private void createTitleRow(Document document, MiscInvoicePdfContext pdfContext, InvoicePdfHeaderFooterTextContext textContext) throws DocumentException {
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

    private void createEventSection(Document document, MiscInvoicePdfContext pdfContext) throws DocumentException {
        final Locale locale = pdfContext.getLocale();

        PdfPTable nameRow = createTable(2, 100, new float[]{3, 1});
        nameRow.setSpacingBefore(2);
        PdfPCell nameCell = createCell(createParagraph(pdfContext.getCongress().getName(), congressNameFont));
        PdfPCell progNumberCell = createCell(createRightParagraph(
                getMessage("workNo", locale) + COLON_SEPARATOR + pdfContext.getCongress().getProgramNumber(), metaFont));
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

        final String paymentMethod = getMessage("payment", locale) + COLON_SEPARATOR + getMessage("payment." + pdfContext.getBillingMethod(), locale);
        Paragraph paymentPar = new Paragraph(paymentMethod, metaFont);
        paymentPar.setSpacingAfter(Boolean.TRUE.equals(pdfContext.getStorno()) ? 2 : 10);
        document.add(paymentPar);

        if (Boolean.TRUE.equals(pdfContext.getStorno())) {
            final String stornoLine = getMessage(MESSAGE_KEY_STORNO_NUMBER, locale) + COLON_SEPARATOR + pdfContext.getStornoInvoiceNumber();
            Paragraph stornoPar = new Paragraph(stornoLine, metaFont);
            stornoPar.setSpacingAfter(10);
            document.add(stornoPar);
        }
    }

    private void createDatesPanel(Document document, MiscInvoicePdfContext pdfContext) throws DocumentException {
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

    private void createOrdersSection(Document document, MiscInvoicePdfContext pdfContext) throws DocumentException {
        final Locale locale = pdfContext.getLocale();
        addSectionHeader(document, getMessage("section.billedServices", locale));

        PdfPTable table = createTable(7, 100, new float[]{5, 1, 1, 1, 0.7f, 1, 1});
        table.setSplitRows(true);
        table.setSpacingAfter(10);

        addOrderHeaderRow(table, locale);
        addMiscItemGroup(table, pdfContext);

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

    private void addMiscItemGroup(PdfPTable table, MiscInvoicePdfContext pdfContext) {
        final Locale locale = pdfContext.getLocale();
        final String miscItemFeesLabel = messageSource.getMessage(MESSAGE_KEY_MISC_ITEM_FEES, new Object[]{}, locale);
        Map<String, List<InvoiceItem>> itemsByKey = getSortedChargeableItemRows(ChargeableItemType.MISCELLANEOUS, pdfContext.getInvoiceItemList());
        itemsByKey.keySet().forEach(key -> {
            String label = miscItemFeesLabel + (StringUtils.hasText(key) ? OPEN_PARENTHESIS + key + ")" : "");
            addCategoryLabelRow(table, label);
            itemsByKey.get(key).forEach(item -> addOrderRow(table, item, pdfContext));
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

    private void addOrderRow(PdfPTable table, InvoiceItem item, MiscInvoicePdfContext pdfContext) {
        final Locale locale = pdfContext.getLocale();
        final String currency = pdfContext.getCurrency();
        final String title = item.getItemName() + (StringUtils.hasText(item.getItemDesc()) ? OPEN_PARENTHESIS + item.getItemDesc() + ")" : "");
        final String unit = item.getUnit() != null ? item.getUnit() + (item.getUnitOfMeasure() != null ? " " + item.getUnitOfMeasure() : "") : "";
        final String unitPrice = formatter.format(formatter.formatByCurrency(item.getUnitPrice(), currency), locale);
        final String vatBase = formatter.format(formatter.formatByCurrency(item.getVatBase(), currency), locale);
        final String vat = VatRateType.REGULAR.equals(item.getVatRateType()) ? item.getVat() + "%" : item.getVatRateType().toString();
        final String vatValue = formatter.format(formatter.formatByCurrency(item.getVatValue(), currency), locale);
        final String total = formatter.format(formatter.formatByCurrency(item.getTotal(), currency), locale) + " " + item.getCurrency();

        Paragraph serviceParagraph = new Paragraph();
        serviceParagraph.setLeading(valueCellFont.getSize() + ORDER_ROW_PADDING);
        serviceParagraph.add(new Chunk(title, valueCellFont));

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

    @SuppressWarnings("MethodLength")
    private void createVatSummarySection(Document document, MiscInvoicePdfContext pdfContext) throws DocumentException {
        if (InvoiceType.PRO_FORMA.equals(pdfContext.getInvoiceType())) {
            return;
        }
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

    private void createTotalPanel(Document document, MiscInvoicePdfContext pdfContext) throws DocumentException {
        final Locale locale = pdfContext.getLocale();
        BigDecimal payable = getInvoiceItemsSumAmount(pdfContext.getInvoiceItemList());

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

    private void createOptionalTextSection(Document document, MiscInvoicePdfContext pdfContext) throws DocumentException {
        if (!StringUtils.hasText(pdfContext.getOptionalText())) {
            return;
        }
        Paragraph p = new Paragraph(pdfContext.getOptionalText(), metaFont);
        p.setSpacingAfter(4);
        document.add(p);
    }

    private void createAdditionalBillingTextSection(Document document, MiscInvoicePdfContext pdfContext) throws DocumentException {
        String additionalBillingText = pdfContext.getLocale().equals(Locale.forLanguageTag("hu")) ? pdfContext.getCongress().getAdditionalBillingTextHu()
                : pdfContext.getCongress().getAdditionalBillingTextEn();
        if (!StringUtils.hasText(additionalBillingText)) {
            return;
        }
        Paragraph p = new Paragraph();
        p.setLeading(20);
        p.setSpacingAfter(-6);
        p.add(new Chunk(additionalBillingText, PcsPdfFont.P_MINIATURE_NORMAL));
        p.setAlignment(Element.ALIGN_CENTER);
        document.add(p);
    }
}
