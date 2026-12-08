package hu.congressline.pcs.service;

import org.openpdf.text.Chunk;
import org.openpdf.text.Document;
import org.openpdf.text.DocumentException;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Rectangle;
import org.openpdf.text.SplitCharacter;
import org.openpdf.text.pdf.DefaultSplitCharacter;
import org.openpdf.text.pdf.PdfCopy;
import org.openpdf.text.pdf.PdfCopyFields;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfReader;
import org.openpdf.text.pdf.PdfStamper;
import org.openpdf.text.pdf.PdfWriter;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

import hu.congressline.pcs.config.ApplicationProperties;
import hu.congressline.pcs.domain.AccPeopleOnline;
import hu.congressline.pcs.domain.OnlineRegistration;
import hu.congressline.pcs.domain.OnlineRegistrationOptionalService;
import hu.congressline.pcs.domain.OnlineRegistrationRegistrationType;
import hu.congressline.pcs.domain.PcsFile;
import hu.congressline.pcs.domain.enumeration.Currency;
import hu.congressline.pcs.domain.enumeration.RegistrationTypeType;
import hu.congressline.pcs.repository.AccPeopleOnlineRepository;
import hu.congressline.pcs.repository.InvoiceChargeRepository;
import hu.congressline.pcs.repository.InvoiceItemRepository;
import hu.congressline.pcs.repository.OnlineRegistrationOptionalServiceRepository;
import hu.congressline.pcs.repository.OnlineRegistrationRegistrationTypeRepository;
import hu.congressline.pcs.service.dto.kh.PaymentStatus;
import hu.congressline.pcs.service.pdf.OnlineRegHeaderFooterRedesigned;
import hu.congressline.pcs.service.pdf.OnlineRegPdfContext;
import hu.congressline.pcs.service.pdf.PcsPdfFont;
import hu.congressline.pcs.service.pdf.PdfContext;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class OnlineRegPdfServiceRedesigned extends AbstractPdfService implements OnlineRegPdfRenderer {
    private static final String MESSAGE_SOURCE_PREFIX = "online.reg.pdf.";
    private static final String EMPTY_VALUE_PLACEHOLDER = "—";
    private static final String PAYMENT_TRANSACTION_STATUS = "paymentTransactionStatus";
    private static final String PAYMENT_TRANSACTION_TIME = "paymentTransactionTime";
    private static final String SUCCESSFUL = "Successful";
    private static final String UNSUCCESSFUL = "Unsuccessful";
    private static final String LABEL_VALUE_SEPARATOR = ": ";
    private static final String PAYMENT_METHOD_CARD = "CARD";
    private static final String PAYMENT_METHOD_STRIPE = "STRIPE";

    private static final Color ORANGE = new Color(0xF2, 0x7A, 0x1E);
    private static final Color DARK = new Color(0x1A, 0x1A, 0x1A);
    private static final Color TEXT_GRAY = new Color(0x6B, 0x72, 0x80);
    private static final Color VALUE_GRAY = new Color(0x27, 0x27, 0x2A);
    private static final Color PANEL_BG = new Color(0xF6, 0xF6, 0xF7);
    private static final Color DIVIDER_COLOR = new Color(0xE5, 0xE7, 0xEB);
    private static final Color TOTAL_BG = new Color(0x1F, 0x1F, 0x23);

    /**
     * Beyond the library's default split characters (whitespace, hyphen, CJK) this also allows a line
     * to wrap after any punctuation/symbol character (e.g. {@code @ . / : _ ,}). Long unbroken tokens such as
     * transaction IDs, e-mail addresses or tax numbers would otherwise overflow the cell sideways instead of
     * wrapping onto a new line, since none of those characters count as "splittable" by default.
     */
    private static final SplitCharacter FIELD_VALUE_SPLIT_CHARACTER = (start, current, end, cc, ck) -> {
        if (DefaultSplitCharacter.DEFAULT.isSplitCharacter(start, current, end, cc, ck)) {
            return true;
        }
        if (ck != null || current < 0 || current >= cc.length) {
            return false;
        }
        return !Character.isLetterOrDigit(cc[current]);
    };

    private final Font brandCongressFont;
    private final Font brandLineFont;
    private final Font websiteFont;
    private final Font titleFont;
    private final Font metaFont;
    private final Font sectionTitleFont;
    private final Font fieldLabelFont;
    private final Font fieldValueFont;
    private final Font totalLabelFont;
    private final Font totalValueFont;

    private final OnlineRegistrationOptionalServiceRepository orosRepository;
    private final OnlineRegistrationRegistrationTypeRepository orrtRepository;
    private final AccPeopleOnlineRepository accPeopleOnlineRepository;
    private final OnlineRegService onlineRegService;
    private final PcsFileService pcsFileService;
    private final ApplicationProperties properties;

    @SuppressWarnings("ParameterNumber")
    public OnlineRegPdfServiceRedesigned(InvoiceItemRepository invoiceItemRepository, InvoiceChargeRepository invoiceChargeRepository, DiscountService discountService,
                               OnlineRegistrationOptionalServiceRepository orosRepository, OnlineRegistrationRegistrationTypeRepository orrtRepository,
                               AccPeopleOnlineRepository accPeopleOnlineRepository, OnlineRegService onlineRegService, PcsFileService pcsFileService,
                               ApplicationProperties properties, MessageSource messageSource) {
        super(invoiceItemRepository, invoiceChargeRepository, discountService, messageSource);
        this.orosRepository = orosRepository;
        this.orrtRepository = orrtRepository;
        this.accPeopleOnlineRepository = accPeopleOnlineRepository;
        this.onlineRegService = onlineRegService;
        this.pcsFileService = pcsFileService;
        this.properties = properties;

        final var baseFont = PcsPdfFont.getBaseFont();
        brandCongressFont = new Font(baseFont, 16, Font.BOLD, DARK);
        brandLineFont = new Font(baseFont, 16, Font.BOLD, ORANGE);
        websiteFont = new Font(baseFont, 8, Font.NORMAL, TEXT_GRAY);
        titleFont = new Font(baseFont, 24, Font.BOLD, DARK);
        metaFont = new Font(baseFont, 9, Font.NORMAL, TEXT_GRAY);
        sectionTitleFont = new Font(baseFont, 10.5f, Font.BOLD, DARK);
        fieldLabelFont = new Font(baseFont, 8.5f, Font.NORMAL, TEXT_GRAY);
        fieldValueFont = new Font(baseFont, 8.5f, Font.NORMAL, VALUE_GRAY);
        totalLabelFont = new Font(baseFont, 10, Font.BOLD, Color.WHITE);
        totalValueFont = new Font(baseFont, 14, Font.BOLD, Color.WHITE);
    }

    @Override
    @SuppressWarnings("MissingJavadocMethod")
    public byte[] getPdf(OnlineRegistration onlineReg) {
        final List<OnlineRegistrationRegistrationType> orrtList = orrtRepository.findAllByRegistration(onlineReg);
        final List<OnlineRegistrationOptionalService> orosList = orosRepository.findAllByRegistration(onlineReg);

        byte[] pdf = generatePdf(new OnlineRegPdfContext(onlineReg, orrtList, orosList));
        return attachFiles(pdf, onlineReg);
    }

    @SuppressWarnings("IllegalCatch")
    private byte[] attachFiles(byte[] pdf, OnlineRegistration onlineReg) {
        if (pdf == null) {
            return null;
        }
        final List<PcsFile> attachments = pcsFileService.findAllByOnlineRegistrationId(onlineReg.getId());
        if (attachments.isEmpty()) {
            return pdf;
        }
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            PdfReader reader = new PdfReader(pdf);
            PdfStamper stamper = new PdfStamper(reader, baos);
            for (PcsFile attachment : attachments) {
                stamper.addFileAttachment(attachment.getName(), attachment.getFile(), null, attachment.getName());
            }
            stamper.close();
            reader.close();
            return baos.toByteArray();
        } catch (Exception e) {
            log.error("Error while attaching online reg files to generated pdf", e);
            return pdf;
        }
    }

    @Override
    @SuppressWarnings({"MissingJavadocMethod", "IllegalCatch"})
    public byte[] getAllPdf(List<OnlineRegistration> orList) {
        final String errorCreatingAllOnlinePdf = "Error while creating all online reg pdf";

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {

            PdfCopyFields copy = new PdfCopyFields(baos);
            copy.open();
            for (OnlineRegistration or : orList) {
                try {
                    // assuming getPdf(or) returns byte[] for a single registration PDF
                    byte[] pdfBytes = getPdf(or);
                    PdfReader reader = new PdfReader(pdfBytes);

                    copy.addDocument(reader);   // <- this exists on PdfCopyFields
                    reader.close();
                } catch (DocumentException | IOException e) {
                    log.error(errorCreatingAllOnlinePdf, e);
                }
            }

            copy.close(); // writes final merged PDF into baos
            return baos.toByteArray();
        } catch (Exception e) {
            log.error(errorCreatingAllOnlinePdf, e);
            return null;
        }
    }

    @Override
    public byte[] generatePdf(PdfContext context) {
        OnlineRegPdfContext pdfContext = (OnlineRegPdfContext) context;

        byte[] pdf = renderPdf(pdfContext, null);
        if (pdf == null) {
            return null;
        }
        // OpenPDF's PdfPTable can, in rare cases, leave one or more genuinely empty trailing pages after a
        // table that ends close to the bottom margin, even though every real content element (including the
        // final consents block) was already laid out correctly on the page(s) before it. The fix isn't to
        // re-flow the content differently - that risks displacing content that already fit correctly - it's
        // to drop the spurious page(s) the writer tacked on afterwards, then re-render once with the now-known
        // correct total page count so every page's "x / y" footer reflects the trimmed document.
        int spuriousTrailingPages = countTrailingSpuriousPages(pdf);
        if (spuriousTrailingPages > 0) {
            int correctedTotalPages = numberOfPages(pdf) - spuriousTrailingPages;
            byte[] rerendered = renderPdf(pdfContext, correctedTotalPages);
            byte[] trimmed = rerendered != null ? dropTrailingPages(rerendered, spuriousTrailingPages) : null;
            if (trimmed != null) {
                return trimmed;
            }
        }
        return pdf;
    }

    @SuppressWarnings("IllegalCatch")
    private byte[] renderPdf(OnlineRegPdfContext pdfContext, Integer totalPagesOverride) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 20, 20, 40, 100);
            PdfWriter writer = PdfWriter.getInstance(document, baos);

            OnlineRegHeaderFooterRedesigned event = new OnlineRegHeaderFooterRedesigned(messageSource, pdfContext.getLocale(), totalPagesOverride);
            writer.setPageEvent(event);
            writer.setBoxSize("art", new Rectangle(36, 54, 559, 788)); //this box contains the footer's page of pages section

            document.open();
            addMetaData(document, pdfContext);
            createHeaderBar(document);
            createTitleSection(document, pdfContext);
            createSectionsGrid(document, pdfContext);
            createConsentsSection(document, pdfContext);
            document.close();
            writer.flush();

            return baos.toByteArray();
        } catch (Exception e) {
            log.error("Error while creating online reg pdf", e);
        }
        return null;
    }

    @SuppressWarnings("IllegalCatch")
    private int numberOfPages(byte[] pdf) {
        try {
            PdfReader reader = new PdfReader(pdf);
            int pages = reader.getNumberOfPages();
            reader.close();
            return pages;
        } catch (Exception e) {
            log.error("Error while reading generated online reg pdf", e);
            return 0;
        }
    }

    @SuppressWarnings("IllegalCatch")
    private int countTrailingSpuriousPages(byte[] pdf) {
        // A page carrying nothing but the recurring header/footer chrome (top bar, divider, brand text, page
        // number) has a content stream of a few hundred bytes; any page with real document content (even just
        // the small consents block) is comfortably larger than this.
        final int spuriousPageContentThreshold = 550;
        try {
            PdfReader reader = new PdfReader(pdf);
            int pages = reader.getNumberOfPages();
            int spuriousCount = 0;
            for (int page = pages; page >= 2; page--) {
                byte[] content = reader.getPageContent(page);
                if (content == null || content.length >= spuriousPageContentThreshold) {
                    break;
                }
                spuriousCount++;
            }
            reader.close();
            return spuriousCount;
        } catch (Exception e) {
            log.error("Error while checking generated online reg pdf for spurious trailing pages", e);
            return 0;
        }
    }

    @SuppressWarnings("IllegalCatch")
    private byte[] dropTrailingPages(byte[] pdf, int pagesToDrop) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            PdfReader reader = new PdfReader(pdf);
            int pagesToKeep = reader.getNumberOfPages() - pagesToDrop;
            Document document = new Document();
            PdfCopy copy = new PdfCopy(document, baos);
            document.open();
            for (int page = 1; page <= pagesToKeep; page++) {
                copy.addPage(copy.getImportedPage(reader, page));
            }
            document.close();
            reader.close();
            return baos.toByteArray();
        } catch (Exception e) {
            log.error("Error while dropping spurious trailing pages from generated online reg pdf", e);
            return null;
        }
    }

    private void addMetaData(Document document, OnlineRegPdfContext pdfContext) {
        final String onlineReg = "onlineReg";
        document.addTitle(getStaticMessage(onlineReg, pdfContext.getLocale()));
        document.addSubject(getStaticMessage(onlineReg, pdfContext.getLocale()));
        document.addKeywords("");
        final String pcsSystem = "PCS System";
        document.addAuthor(pcsSystem);
        document.addCreator(pcsSystem);
    }

    private String getStaticMessage(String messageKey, Locale locale) {
        return messageSource.getMessage(MESSAGE_SOURCE_PREFIX + messageKey, new Object[]{}, locale);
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

    private void createTitleSection(Document document, OnlineRegPdfContext pdfContext) throws DocumentException {
        final OnlineRegistration onlineReg = pdfContext.getOnlineReg();
        final Locale locale = pdfContext.getLocale();

        Paragraph title = new Paragraph(getStaticMessage("onlineRegCapital", locale), titleFont);
        title.setSpacingAfter(2);
        document.add(title);

        Paragraph meta = new Paragraph();
        meta.setSpacingAfter(8);
        meta.add(new Chunk(onlineReg.getCongress().getMeetingCode(), metaFont));
        meta.add(new Chunk("   /   ", metaFont));
        meta.add(new Chunk(getStaticMessage("applicationDate", locale) + LABEL_VALUE_SEPARATOR + getDate(onlineReg.getDateOfApp().toLocalDate(), pdfContext), metaFont));
        document.add(meta);
    }

    private void createSectionsGrid(Document document, OnlineRegPdfContext pdfContext) throws DocumentException {
        PdfPTable grid = createTable(2, 100, new float[]{1, 1});
        grid.setSplitRows(true);
        grid.setSplitLate(false);

        // Each column is a single flat table (section headers are rows within it, not separate nested
        // tables) - OpenPDF's own height bookkeeping for a table-within-a-table-within-a-table compounds
        // small estimation errors at every extra nesting level, which can make it misjudge how much room
        // is left on the page. Keeping each column to one level of nesting (grid -> column cell -> one
        // table) keeps that calculation accurate.
        PdfPTable leftTable = createColumnTable();
        addParticipantDetailsSection(leftTable, pdfContext);
        addContactInformationSection(leftTable, pdfContext);
        addRegistrationAccommodationSection(leftTable, pdfContext);

        PdfPTable rightTable = createColumnTable();
        addBillingInformationSection(rightTable, pdfContext);
        addPaymentTransactionSection(rightTable, pdfContext);
        addFinancialSummarySection(rightTable, pdfContext);

        PdfPCell leftColumn = new PdfPCell();
        leftColumn.setBorder(Rectangle.NO_BORDER);
        leftColumn.setPadding(0);
        leftColumn.setPaddingRight(16);
        leftColumn.addElement(leftTable);

        PdfPCell rightColumn = new PdfPCell();
        rightColumn.setBorder(Rectangle.NO_BORDER);
        rightColumn.setPadding(0);
        rightColumn.setPaddingLeft(16);
        rightColumn.addElement(rightTable);

        grid.addCell(leftColumn);
        grid.addCell(rightColumn);

        document.add(grid);
    }

    private void addParticipantDetailsSection(PdfPTable table, OnlineRegPdfContext pdfContext) {
        final OnlineRegistration onlineReg = pdfContext.getOnlineReg();
        final Locale locale = pdfContext.getLocale();

        addSectionHeader(table, "01", "section.participantDetails", locale);
        addFieldRow(table, "title", onlineReg.getTitle(), locale);
        addFieldRow(table, "lastName", onlineReg.getLastName(), locale);
        addFieldRow(table, "firstName", onlineReg.getFirstName(), locale);
        addFieldRow(table, "workplace", onlineReg.getWorkplace(), locale);
        addFieldRow(table, "position", onlineReg.getPosition(), locale);
        addFieldRow(table, "department", onlineReg.getDepartment(), locale);
        addFieldRow(table, "otherData", onlineReg.getOtherData(), locale);
        addFieldRow(table, "custom1Data", onlineReg.getCustom1Data(), locale);
        addFieldRow(table, "custom2Data", onlineReg.getCustom2Data(), locale);
    }

    private void addContactInformationSection(PdfPTable table, OnlineRegPdfContext pdfContext) {
        final OnlineRegistration onlineReg = pdfContext.getOnlineReg();
        final Locale locale = pdfContext.getLocale();

        addSectionHeader(table, "02", "section.contactInformation", locale);
        addFieldRow(table, "zipCode", onlineReg.getZipCode(), locale);
        addFieldRow(table, "city", onlineReg.getCity(), locale);
        addFieldRow(table, "street", onlineReg.getStreet(), locale);
        addFieldRow(table, "country", onlineReg.getCountry() != null ? onlineReg.getCountry().getName() : null, locale);
        addFieldRow(table, "phone", onlineReg.getPhone(), locale);
        addFieldRow(table, "email", onlineReg.getEmail(), locale);
    }

    @SuppressWarnings("MethodLength")
    private void addRegistrationAccommodationSection(PdfPTable table, OnlineRegPdfContext pdfContext) {
        final OnlineRegistration onlineReg = pdfContext.getOnlineReg();
        final Locale locale = pdfContext.getLocale();

        addSectionHeader(table, "03", "section.registrationAccommodation", locale);
        addFieldRow(table, "registration", onlineReg.getRegistrationType() != null ? onlineReg.getRegistrationType().getName() : null, locale);

        final List<OnlineRegistrationRegistrationType> orrtAccompaningList = pdfContext.getOrrts().stream()
                .filter(orrt -> orrt.getRegistrationType().getRegistrationType().equals(RegistrationTypeType.ACCOMPANYING_FEE)).toList();
        IntStream.range(0, orrtAccompaningList.size()).forEach(idxOrrt -> {
            final OnlineRegistrationRegistrationType orrt = orrtAccompaningList.get(idxOrrt);
            StringBuilder sb = new StringBuilder();
            final List<AccPeopleOnline> accPeopleOnlineList = accPeopleOnlineRepository.findAllByOnlineRegistrationRegistrationType(orrt);
            IntStream.range(0, accPeopleOnlineList.size()).forEach(idxAcc -> {
                final AccPeopleOnline accPeopleOnline = accPeopleOnlineList.get(idxAcc);
                sb.append(idxAcc > 0 ? ", " : "").append(accPeopleOnline.getLastName()).append(" ").append(accPeopleOnline.getFirstName());
            });

            if (!sb.isEmpty()) {
                sb.insert(0, " (");
                sb.append(")");
            }
            addFieldRow(table, idxOrrt > 0 ? null : "accompanyingRegistration", orrt.getRegistrationType().getName() + sb, locale);
        });

        final List<OnlineRegistrationRegistrationType> orrtExtraRegList = pdfContext.getOrrts().stream()
                .filter(orrt -> orrt.getRegistrationType().getRegistrationType().equals(RegistrationTypeType.REGISTRATION_FEE)).toList();
        IntStream.range(0, orrtExtraRegList.size()).forEach(idxOrrt ->
                addFieldRow(table, idxOrrt > 0 ? null : "extraRegistration", orrtExtraRegList.get(idxOrrt).getRegistrationType().getName(), locale));

        addFieldRow(table, "room", onlineReg.getRoom() != null
                ? onlineReg.getRoom().getRoomType() + "(" + onlineReg.getRoom().getCongressHotel().getHotel().getName() + ")" : null, locale);
        addFieldRow(table, "arrivalDate", getDate(onlineReg.getArrivalDate(), pdfContext), locale);
        addFieldRow(table, "departureDate", getDate(onlineReg.getDepartureDate(), pdfContext), locale);
        addFieldRow(table, "roommate", onlineReg.getRoommate(), locale);
        addFieldRow(table, "roomRemark", onlineReg.getRoomRemark(), locale);

        IntStream.range(0, pdfContext.getOros().size()).forEach(idx -> {
            final OnlineRegistrationOptionalService oros = pdfContext.getOros().get(idx);
            addFieldRow(table, idx > 0 ? null : "optionalServices", oros.getOptionalService().getName() + " " + oros.getParticipant() + "pax", locale);
        });
    }

    private void addBillingInformationSection(PdfPTable table, OnlineRegPdfContext pdfContext) {
        final OnlineRegistration onlineReg = pdfContext.getOnlineReg();
        final Locale locale = pdfContext.getLocale();

        addSectionHeader(table, "04", "section.billingInformation", locale);
        addFieldRow(table, "invoiceName", onlineReg.getInvoiceName(), locale);
        addFieldRow(table, "invoiceAddress", onlineReg.getInvoiceAddress(), locale);
        addFieldRow(table, "invoiceReferenceNumberShort", onlineReg.getInvoiceReferenceNumber(), locale);
        addFieldRow(table, "invoiceTaxNumberShort", onlineReg.getInvoiceTaxNumber(), locale);
    }

    @SuppressWarnings("MethodLength")
    private void addPaymentTransactionSection(PdfPTable table, OnlineRegPdfContext pdfContext) {
        final OnlineRegistration onlineReg = pdfContext.getOnlineReg();
        final Locale locale = pdfContext.getLocale();
        final String currency = onlineReg.getCurrency();

        addSectionHeader(table, "05", "section.paymentTransaction", locale);
        addFieldRow(table, "paymentMethod", onlineReg.getPaymentMethod(), locale);
        if (onlineReg.getPaymentMethod() != null) {
            switch (onlineReg.getPaymentMethod()) {
                case PAYMENT_METHOD_CARD -> {
                    addFieldRow(table, "cardType", onlineReg.getCardType(), locale);
                    if ("AMEX".equals(onlineReg.getCardType())) {
                        addFieldRow(table, "cardNumber", onlineReg.getCardNumber(), locale);
                        addFieldRow(table, "cardHolderName", onlineReg.getCardHolderName(), locale);
                        addFieldRow(table, "cardHolderAddress", onlineReg.getCardHolderAddress(), locale);
                        addFieldRow(table, "cardExpiryMonth", onlineReg.getCardExpiryMonth(), locale);
                        addFieldRow(table, "cardExpiryYear", onlineReg.getCardExpiryYear(), locale);
                    }
                    addFieldRow(table, "paymentTransactionAmount", onlineRegService.getTotalAmountOfOnlineReg(onlineReg).toString(), locale);
                    addFieldRow(table, "paymentTransactionOrderNo", onlineReg.getPaymentOrderNumber(), locale);
                    addFieldRow(table, "paymentTransactionID", onlineReg.getPaymentTrxId(), locale);
                    addFieldRow(table, "paymentTransactionMethod", onlineReg.getPaymentMethod(), locale);
                    addFieldRow(table, "paymentMerchantID", Currency.HUF.toString().equalsIgnoreCase(currency)
                            ? properties.getPayment().getGateway().getMerchantIdForHUF() : properties.getPayment().getGateway().getMerchantIdForEUR(), locale);
                    addFieldRow(table, PAYMENT_TRANSACTION_STATUS, (onlineReg.getPaymentTrxStatus() != null ? onlineReg.getPaymentTrxStatus() : "")
                            + " " + (PaymentStatus.PAYMENT_WAITING_FOR_SETTLEMENT.toString().equals(onlineReg.getPaymentTrxStatus())
                            || PaymentStatus.PAYMENT_SETTLED.toString().equals(onlineReg.getPaymentTrxStatus()) ? SUCCESSFUL : UNSUCCESSFUL), locale);
                    addFieldRow(table, "paymentTransactionResponse", "PU Payment", locale);
                    addFieldRow(table, "paymentTransactionAuthCode", onlineReg.getPaymentTrxAuthCode(), locale);
                    addFieldRow(table, PAYMENT_TRANSACTION_TIME, onlineReg.getPaymentTrxDate() != null
                            ? onlineReg.getPaymentTrxDate().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME) : "", locale);
                }
                case "TRANSFER" -> {
                    // bank transfer has no extra transaction data to display
                }
                case "CHECK" -> {
                    addFieldRow(table, "checkName", onlineReg.getCheckName(), locale);
                    addFieldRow(table, "checkAddress", onlineReg.getCheckAddress(), locale);
                }
                case PAYMENT_METHOD_STRIPE -> {
                    addFieldRow(table, PAYMENT_TRANSACTION_STATUS, onlineReg.getPaymentTrxDate() != null ? SUCCESSFUL : UNSUCCESSFUL, locale);
                    addFieldRow(table, PAYMENT_TRANSACTION_TIME, onlineReg.getPaymentTrxDate() != null
                            ? onlineReg.getPaymentTrxDate().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME) : "", locale);
                }
                default -> throw new IllegalStateException("Unexpected payment method value: " + onlineReg.getPaymentMethod());
            }
        }
    }

    private void addFinancialSummarySection(PdfPTable table, OnlineRegPdfContext pdfContext) {
        final OnlineRegistration onlineReg = pdfContext.getOnlineReg();
        final Locale locale = pdfContext.getLocale();
        final String currency = onlineReg.getCurrency();

        BigDecimal regSubTotal = onlineRegService.getRegistrationTypeSubTotalAmountOfOnlineReg(onlineReg);
        BigDecimal roomSubTotal = onlineRegService.getHotelAmountOfOnlineReg(onlineReg);
        BigDecimal osSubTotal = onlineRegService.getOptionalServiceTotalAmountOfOnlineReg(onlineReg);

        addSectionHeader(table, "06", "section.financialSummary", locale);
        if (regSubTotal.compareTo(BigDecimal.ZERO) != 0) {
            addFieldRow(table, "regSubTotal", regSubTotal.toString() + currency, locale);
        }
        if (roomSubTotal.compareTo(BigDecimal.ZERO) != 0) {
            addFieldRow(table, "roomSubTotal", roomSubTotal.toString() + currency, locale);
        }
        if (osSubTotal.compareTo(BigDecimal.ZERO) != 0) {
            addFieldRow(table, "osSubTotal", osSubTotal.toString() + currency, locale);
        }
        if (onlineReg.getDiscountCode() != null) {
            addFieldRow(table, "discountCode", onlineReg.getDiscountCode(), locale);
        }
        BigDecimal total = onlineRegService.getTotalAmountOfOnlineReg(onlineReg);
        addTotalRow(table, total, currency, locale);
    }

    private void createConsentsSection(Document document, OnlineRegPdfContext pdfContext) throws DocumentException {
        final OnlineRegistration onlineReg = pdfContext.getOnlineReg();
        final Locale locale = pdfContext.getLocale();

        // Kept together as one atomic unit, so the title is never orphaned from its body.
        PdfPTable consents = new PdfPTable(1);
        consents.setWidthPercentage(100);
        consents.setKeepTogether(true);

        // Immediate (non-deferred) spacer: a real, measured line of content rather than setSpacingBefore/After,
        // which OpenPDF defers until the next element starts rendering. If that deferred amount is flushed right
        // at a page boundary it can spuriously insert an extra blank page.
        Paragraph spacer = new Paragraph(" ", fieldLabelFont);
        spacer.setLeading(10);
        consents.addCell(createCell(spacer));

        Paragraph title = new Paragraph("07   " + getStaticMessage("section.consents", locale), sectionTitleFont);
        PdfPCell titleCell = createCell(title);
        titleCell.setBackgroundColor(PANEL_BG);
        titleCell.setPadding(9);
        titleCell.setPaddingBottom(4);
        consents.addCell(titleCell);

        Paragraph body = new Paragraph();
        final String yes = "Yes";
        final String no = "No";
        final String separator = "   |   ";
        body.add(createWrappableChunk(getStaticMessage("termsAndConditions", locale) + LABEL_VALUE_SEPARATOR + yes, fieldValueFont));
        body.add(new Chunk(separator, fieldLabelFont));
        body.add(createWrappableChunk(getStaticMessage("gdpr", locale) + LABEL_VALUE_SEPARATOR + yes, fieldValueFont));
        body.add(new Chunk(separator, fieldLabelFont));
        String marketingEmailValue = getStaticMessage("marketingEmail", locale) + LABEL_VALUE_SEPARATOR + (Boolean.TRUE.equals(onlineReg.getNewsletter()) ? yes : no);
        body.add(createWrappableChunk(marketingEmailValue, fieldValueFont));
        PdfPCell bodyCell = createCell(body);
        bodyCell.setBackgroundColor(PANEL_BG);
        bodyCell.setPadding(9);
        bodyCell.setPaddingTop(2);
        consents.addCell(bodyCell);

        document.add(consents);
    }

    private PdfPTable createColumnTable() throws DocumentException {
        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{42, 58});
        table.setSpacingBefore(0);
        table.setSpacingAfter(0);
        table.setSplitRows(true);
        table.setSplitLate(false);
        return table;
    }

    private void addSectionHeader(PdfPTable table, String number, String titleKey, Locale locale) {
        Paragraph titleParagraph = new Paragraph(number + "   " + getStaticMessage(titleKey, locale), sectionTitleFont);
        PdfPCell titleCell = createCell(titleParagraph);
        titleCell.setColspan(2);
        titleCell.setPaddingTop(7);
        titleCell.setPaddingBottom(8);
        titleCell.setBorder(Rectangle.BOTTOM);
        titleCell.setBorderColor(ORANGE);
        titleCell.setBorderWidth(1.5f);
        table.addCell(titleCell);
    }

    private void addFieldRow(PdfPTable fieldsTable, String labelKey, String value, Locale locale) {
        String labelText = labelKey != null ? getStaticMessage(labelKey, locale) : "";
        String displayValue = StringUtils.hasText(value) ? value : EMPTY_VALUE_PLACEHOLDER;

        PdfPCell labelCell = createCell(new Paragraph(labelText, fieldLabelFont));
        PdfPCell valueCell = createCell(new Paragraph(createWrappableChunk(displayValue, fieldValueFont)));
        valueCell.setNoWrap(false);

        for (PdfPCell cell : new PdfPCell[]{labelCell, valueCell}) {
            cell.setPaddingTop(3.2f);
            cell.setPaddingBottom(3.2f);
            cell.setBorder(Rectangle.BOTTOM);
            cell.setBorderColor(DIVIDER_COLOR);
            cell.setBorderWidth(0.5f);
        }

        fieldsTable.addCell(labelCell);
        fieldsTable.addCell(valueCell);
    }

    private void addTotalRow(PdfPTable fieldsTable, BigDecimal total, String currency, Locale locale) {
        // Unlike a section header's own top padding, padding on the TOTAL cells themselves would just be eaten
        // by their black background (padding is drawn over the fill, not as a margin outside it). A separate,
        // unfilled spacer row - sized from real, immediately-measured content rather than deferred spacing - gives
        // the same breathing room above the box that every other section gets above its own header.
        Paragraph spacer = new Paragraph(" ", fieldLabelFont);
        spacer.setLeading(10);
        PdfPCell spacerCell = createCell(spacer);
        spacerCell.setColspan(2);
        fieldsTable.addCell(spacerCell);

        PdfPCell labelCell = createCell(new Paragraph(getStaticMessage("total", locale).toUpperCase(locale), totalLabelFont));
        PdfPCell valueCell = createCell(createRightParagraph(formatTotalAmount(total, currency, locale), totalValueFont));
        valueCell.setHorizontalAlignment(Element.ALIGN_RIGHT);

        for (PdfPCell cell : new PdfPCell[]{labelCell, valueCell}) {
            cell.setBackgroundColor(TOTAL_BG);
            cell.setPaddingTop(10);
            cell.setPaddingBottom(10);
            cell.setPaddingLeft(10);
            cell.setPaddingRight(10);
            cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        }

        fieldsTable.addCell(labelCell);
        fieldsTable.addCell(valueCell);
    }

    private String formatTotalAmount(BigDecimal total, String currency, Locale locale) {
        BigDecimal rounded = total.setScale(0, RoundingMode.HALF_UP);
        return formatter.format(rounded, locale) + " " + currency;
    }

    private Chunk createWrappableChunk(String text, Font font) {
        Chunk chunk = new Chunk(text, font);
        chunk.setSplitCharacter(FIELD_VALUE_SPLIT_CHARACTER);
        return chunk;
    }

    private String getDate(LocalDate date, PdfContext pdfContext) {
        String congressDate = "";
        if (date != null) {
            congressDate = date.format(pdfContext.getFormatter());
        }
        return congressDate;
    }

}
