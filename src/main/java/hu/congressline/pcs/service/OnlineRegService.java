package hu.congressline.pcs.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import hu.congressline.pcs.config.ApplicationProperties;
import hu.congressline.pcs.config.Constants;
import hu.congressline.pcs.domain.AccPeople;
import hu.congressline.pcs.domain.AccPeopleOnline;
import hu.congressline.pcs.domain.Congress;
import hu.congressline.pcs.domain.OnlineRegConfig;
import hu.congressline.pcs.domain.OnlineRegistration;
import hu.congressline.pcs.domain.OnlineRegistrationCustomAnswer;
import hu.congressline.pcs.domain.OnlineRegistrationOptionalService;
import hu.congressline.pcs.domain.OnlineRegistrationRegistrationType;
import hu.congressline.pcs.domain.OptionalService;
import hu.congressline.pcs.domain.OrderedOptionalService;
import hu.congressline.pcs.domain.PaymentTransaction;
import hu.congressline.pcs.domain.PcsFile;
import hu.congressline.pcs.domain.Registration;
import hu.congressline.pcs.domain.RegistrationRegistrationType;
import hu.congressline.pcs.domain.RegistrationType;
import hu.congressline.pcs.domain.Room;
import hu.congressline.pcs.domain.RoomReservation;
import hu.congressline.pcs.domain.RoomReservationRegistration;
import hu.congressline.pcs.domain.Workplace;
import hu.congressline.pcs.domain.enumeration.ChargeableItemType;
import hu.congressline.pcs.domain.enumeration.Currency;
import hu.congressline.pcs.domain.enumeration.Language;
import hu.congressline.pcs.domain.enumeration.OnlineVisibility;
import hu.congressline.pcs.domain.enumeration.PaymentSupplier;
import hu.congressline.pcs.repository.AccPeopleOnlineRepository;
import hu.congressline.pcs.repository.AccPeopleRepository;
import hu.congressline.pcs.repository.CongressRepository;
import hu.congressline.pcs.repository.CountryRepository;
import hu.congressline.pcs.repository.OnlineRegCustomQuestionRepository;
import hu.congressline.pcs.repository.OnlineRegDiscountCodeRepository;
import hu.congressline.pcs.repository.OnlineRegistrationCustomAnswerRepository;
import hu.congressline.pcs.repository.OnlineRegistrationOptionalServiceRepository;
import hu.congressline.pcs.repository.OnlineRegistrationRegistrationTypeRepository;
import hu.congressline.pcs.repository.OnlineRegistrationRepository;
import hu.congressline.pcs.repository.OptionalServiceRepository;
import hu.congressline.pcs.repository.OrderedOptionalServiceRepository;
import hu.congressline.pcs.repository.PaymentTransactionRepository;
import hu.congressline.pcs.repository.RegistrationTypeRepository;
import hu.congressline.pcs.repository.RoomReservationRegistrationRepository;
import hu.congressline.pcs.repository.RoomReservationRepository;
import hu.congressline.pcs.service.dto.OnlineRegDiscountCodeDTO;
import hu.congressline.pcs.service.dto.kh.PaymentStatus;
import hu.congressline.pcs.service.dto.online.CongressDTO;
import hu.congressline.pcs.service.dto.online.HotelDTO;
import hu.congressline.pcs.service.dto.online.OnlineRegConfigDTO;
import hu.congressline.pcs.service.dto.online.OnlineRegCustomQuestionDTO;
import hu.congressline.pcs.service.dto.online.OnlineRegistrationDTO;
import hu.congressline.pcs.service.dto.online.OptionalServiceDTO;
import hu.congressline.pcs.service.dto.online.PaymentResultDTO;
import hu.congressline.pcs.service.dto.online.RegistrationTypeDTO;
import hu.congressline.pcs.service.dto.online.RoomDTO;
import hu.congressline.pcs.web.rest.vm.OnlineAccPeopleVM;
import hu.congressline.pcs.web.rest.vm.OnlineRegFilterVM;
import hu.congressline.pcs.web.rest.vm.OnlineRegOptionalServiceVM;
import hu.congressline.pcs.web.rest.vm.OnlineRegRegTypeVM;
import hu.congressline.pcs.web.rest.vm.OnlineRegistrationVM;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import static hu.congressline.pcs.service.OnlinePaymentService.BANK_AUTH_NUMBER;
import static hu.congressline.pcs.service.dto.kh.PaymentStatus.PAYMENT_CANCELLED;
import static hu.congressline.pcs.service.dto.kh.PaymentStatus.PAYMENT_DENIED;
import static hu.congressline.pcs.service.dto.kh.PaymentStatus.PAYMENT_WAITING_FOR_SETTLEMENT;
import static java.lang.Boolean.TRUE;
import static java.time.temporal.ChronoUnit.DAYS;

@Slf4j
@RequiredArgsConstructor
@Service
@Transactional
public class OnlineRegService {
    private static final String ONLINE_REGISTRATION_NOT_FOUND = "OnlineRegistration not found by trx id: ";

    private final ApplicationProperties applicationProperties;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final OnlineRegistrationRepository onlineRegistrationRepository;
    private final CongressRepository congressRepository;
    private final RegistrationService registrationService;
    private final RegistrationTypeRepository rtRepository;
    private final RoomService roomService;
    private final CongressService congressService;
    private final OptionalServiceRepository osRepository;
    private final OnlineRegCustomQuestionRepository onlineRegCustomQuestionRepository;
    private final OrderedOptionalServiceRepository oosRepository;
    private final RegistrationRegistrationTypeService rrtService;
    private final OnlineRegistrationRepository repository;
    private final OnlineRegistrationRegistrationTypeRepository orrtRepository;
    private final OnlineRegistrationOptionalServiceRepository orosRepository;
    private final OnlineRegistrationCustomAnswerRepository orcaRepository;
    private final AccPeopleOnlineRepository accPeopleOnlineRepository;
    private final AccPeopleRepository accPeopleRepository;
    private final RoomReservationRepository rrRepository;
    private final RoomReservationRegistrationRepository rrrRepository;
    private final RoomReservationService rrService;
    private final OptionalServiceService osService;
    private final PcsFileService pcsFileService;
    private final MailService mailService;
    private final CompanyService companyService;

    private final CountryRepository countryRepository;
    private final WorkplaceService workplaceService;
    private final ApplicationProperties properties;
    private final OnlineRegDiscountCodeRepository discountCodeRepository;

    private final RegistrationTypeService registrationTypeService;

    @SuppressWarnings("MissingJavadocMethod")
    @Transactional(readOnly = true)
    public Optional<OnlineRegistration> findById(Long id) {
        log.debug("Request to find online registration by id: {}", id);
        return id != null ? repository.findEagerById(id) : Optional.empty();
    }

    @SuppressWarnings("MissingJavadocMethod")
    @Transactional(readOnly = true)
    public OnlineRegistration getById(Long id) {
        log.debug("Request to get online registrations : {}", id);
        return repository.findEagerById(id).orElseThrow(() -> new IllegalArgumentException("Online registration not found by id: " + id));
    }

    @SuppressWarnings("MissingJavadocMethod")
    @Transactional(readOnly = true)
    public List<OnlineRegistration> findAllByPaymentTrxStatus() {
        log.debug("Request to find all online registration by payment trx status");
        return repository.findByPaymentTrxStatusIn(Stream.of(PAYMENT_WAITING_FOR_SETTLEMENT).map(PaymentStatus::toString).collect(Collectors.toList()));
    }

    @SuppressWarnings("MissingJavadocMethod")
    @Transactional(readOnly = true)
    public List<OnlineRegistration> findAllByIds(List<Long> onlineRegIds) {
        log.debug("Request to find all online registration by ids {}", onlineRegIds);
        return repository.findByIdInOrderByDateOfAppDesc(onlineRegIds);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @Transactional(readOnly = true)
    public List<hu.congressline.pcs.service.dto.OnlineRegistrationDTO> findAllByCongressId(Long congressId) {
        log.debug("Request to find all online registration by congress id {}", congressId);
        final List<OnlineRegistration> onlineRegistrations = repository.findByCongressIdOrderByDateOfAppDesc(congressId);
        final Set<Long> onlineRegIdsWithAttachment = pcsFileService.findAllOnlineRegistrationIdsWithAttachment(onlineRegistrations.stream()
            .map(OnlineRegistration::getId).collect(Collectors.toSet()));
        return onlineRegistrations.stream().map(hu.congressline.pcs.service.dto.OnlineRegistrationDTO::new)
            .peek(dto -> dto.setHasAttachment(onlineRegIdsWithAttachment.contains(dto.getId()))).collect(Collectors.toList());
    }

    @SuppressWarnings("MissingJavadocMethod")
    @Transactional(readOnly = true)
    public Page<hu.congressline.pcs.service.dto.OnlineRegistrationDTO> findPageByCongressId(Long congressId, String keyword, Pageable pageable) {
        log.debug("Request to get a page of online registrations by congress id: {}, keyword: {}", congressId, keyword);
        final Page<OnlineRegistration> page = repository.searchByCongressId(congressId, keyword == null ? "" : keyword, pageable);
        final Set<Long> onlineRegIdsWithAttachment = pcsFileService.findAllOnlineRegistrationIdsWithAttachment(page.getContent().stream()
            .map(OnlineRegistration::getId).collect(Collectors.toSet()));
        return page.map(onlineReg -> {
            final hu.congressline.pcs.service.dto.OnlineRegistrationDTO dto = new hu.congressline.pcs.service.dto.OnlineRegistrationDTO(onlineReg);
            dto.setHasAttachment(onlineRegIdsWithAttachment.contains(dto.getId()));
            return dto;
        });
    }

    @SuppressWarnings("MissingJavadocMethod")
    @Transactional(readOnly = true)
    public List<Long> findIdsByCongressId(Long congressId, String keyword) {
        log.debug("Request to get the ids of online registrations by congress id: {}, keyword: {}", congressId, keyword);
        return repository.searchIdsByCongressId(congressId, keyword == null ? "" : keyword);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @Transactional(readOnly = true)
    public CongressDTO findCongressForOnline(String uuid) {
        Congress congress = congressRepository.findOneByUuid(uuid).orElse(null);
        if (congress == null) {
            return null;
        }
        final OnlineRegConfig onlineRegConfig = congressService.getConfigByCongressId(congress.getId());
        CongressDTO dto = new CongressDTO(congress);
        final OnlineRegConfigDTO onlineRegConfigDTO = new OnlineRegConfigDTO(onlineRegConfig);
        onlineRegConfigDTO.setDiscountAvailable(discountCodeRepository.countAllByCongressId(congress.getId()) > 0);
        dto.setOnlineRegConfig(onlineRegConfigDTO);
        return dto;
    }

    @SuppressWarnings("MissingJavadocMethod")
    public PaymentResultDTO getPaymentResultByTrxId(String trxId) {
        OnlineRegistration onlineReg = onlineRegistrationRepository.findOneByPaymentTrxId(trxId)
                .orElseThrow(() -> new IllegalArgumentException(ONLINE_REGISTRATION_NOT_FOUND + trxId));
        final OnlineRegConfig onlineRegConfig = congressService.getConfigByCongressId(onlineReg.getCongress().getId());
        PaymentResultDTO dto = new PaymentResultDTO();
        dto.setCongressName(onlineReg.getCongress().getName());
        dto.setCongressUuid(onlineReg.getCongress().getUuid());
        dto.setWebsite(onlineReg.getCongress().getWebsite());
        dto.setColorCode(onlineRegConfig.getColorCode());
        dto.setPaymentTrxResultCode(onlineReg.getPaymentTrxResultCode());
        dto.setPaymentTrxResultMessage(onlineReg.getPaymentTrxResultMessage());
        dto.setPaymentTrxStatus(onlineReg.getPaymentTrxStatus());
        dto.setPaymentMethod(onlineReg.getPaymentMethod());
        dto.setAmount(getTotalAmountOfOnlineReg(onlineReg));
        dto.setCurrency(onlineReg.getCurrency());
        return dto;
    }

    @SuppressWarnings("MissingJavadocMethod")
    public void handleKHPaymentProcessResponse(String payId, String resultCode, String resultMessage, Integer paymentStatus, String authCode) {
        OnlineRegistration onlineReg = onlineRegistrationRepository.findOneByPaymentTrxId(payId)
                .orElseThrow(() -> new IllegalArgumentException(ONLINE_REGISTRATION_NOT_FOUND + payId));
        log.debug("Handle KH payment process response online reg found by payId: {}", payId);
        onlineReg.setPaymentTrxResultCode(resultCode);
        onlineReg.setPaymentTrxStatus(paymentStatus != null ? PaymentStatus.getByCode(paymentStatus).toString() : null);
        onlineReg.setPaymentTrxAuthCode(authCode);
        onlineReg.setBankAuthNumber(BANK_AUTH_NUMBER);
        onlineReg.setPaymentTrxResultMessage(resultMessage);
        onlineReg = onlineRegistrationRepository.save(onlineReg);
        log.debug("Handle KH payment process response online reg updated with payment info");
        if (PAYMENT_WAITING_FOR_SETTLEMENT.toString().equals(onlineReg.getPaymentTrxStatus())) {
            createPaymentTransaction(onlineReg);
        }

        manageFinalPaymentStatus(onlineReg);
    }

    @SuppressWarnings("MissingJavadocMethod")
    public void createPaymentTransaction(OnlineRegistration or) {
        BigDecimal regSubTotal = getRegistrationTypeSubTotalAmountOfOnlineReg(or);
        BigDecimal roomSubTotal = getHotelAmountOfOnlineReg(or);
        BigDecimal osSubTotal = getOptionalServiceTotalAmountOfOnlineReg(or);

        PaymentTransaction paymentTransaction = new PaymentTransaction();
        paymentTransaction.setAmount(regSubTotal.add(roomSubTotal).add(osSubTotal));
        paymentTransaction.setCurrency(or.getCurrency());
        paymentTransaction.setPaymentOrderNumber(or.getPaymentOrderNumber());
        paymentTransaction.setTransactionId(or.getPaymentTrxId());
        paymentTransaction.setMerchantId(Currency.HUF.toString().equalsIgnoreCase(or.getCurrency())
            ? properties.getPayment().getGateway().getMerchantIdForHUF() : properties.getPayment().getGateway().getMerchantIdForEUR());
        paymentTransaction.setPaymentTrxStatus(or.getPaymentTrxStatus());
        paymentTransaction.setPaymentTrxResultCode(or.getPaymentTrxResultCode());
        paymentTransaction.setPaymentTrxResultMessage(or.getPaymentTrxResultMessage());
        paymentTransaction.setPaymentTrxAuthCode(or.getPaymentTrxAuthCode());
        paymentTransaction.setPaymentTrxDate(or.getPaymentTrxDate());
        paymentTransaction.setBankAuthNumber(or.getBankAuthNumber());
        paymentTransaction.setTitle(or.getTitle());
        paymentTransaction.setLastName(or.getLastName());
        paymentTransaction.setFirstName(or.getFirstName());
        paymentTransaction.setEmail(or.getEmail());
        paymentTransaction.setCongress(or.getCongress());
        paymentTransactionRepository.save(paymentTransaction);
    }

    private void manageFinalPaymentStatus(OnlineRegistration onlineReg) {
        log.debug("manageFinalPaymentStatus payment status: {}", PaymentStatus.valueOf(onlineReg.getPaymentTrxStatus()));
        //Manage the transactions that are in a final state
        if (List.of(PAYMENT_DENIED, PAYMENT_CANCELLED, PAYMENT_WAITING_FOR_SETTLEMENT)
            .contains(PaymentStatus.valueOf(onlineReg.getPaymentTrxStatus()))) {
            mailService.sendOnlinePaymentNotificationEmail(onlineReg.getEmail(), onlineReg, getTotalAmountOfOnlineReg(onlineReg), onlineReg.getCurrency(),
                companyService.getCompanyProfile(), Locale.forLanguageTag(Currency.HUF.toString().equalsIgnoreCase(onlineReg.getCurrency()) ? Language.HU.toString().toLowerCase()
                : Language.EN.toString().toLowerCase()));
        }
    }

    @SuppressWarnings("MissingJavadocMethod")
    public OnlineRegConfig findConfigForOnline(String uuid) {
        Congress congress = congressRepository.findOneByUuid(uuid)
            .orElseThrow(() -> new IllegalArgumentException("Online reg config not found by uuid: " + uuid));
        if (congress == null) {
            return null;
        }
        return congressService.getConfigByCongressId(congress.getId());
    }

    @SuppressWarnings("MissingJavadocMethod")
    public List<RegistrationTypeDTO> getAllRegistrationTypes(String uuid, String currency) {
        return rtRepository.findByOnlineVisibilityAndCongressUuidAndCurrencyCurrencyOrderByOnlineOrder(OnlineVisibility.VISIBLE, uuid, currency.toUpperCase())
                .stream().map(rt -> {
                    RegistrationTypeDTO dto = new RegistrationTypeDTO(rt);
                    dto.setCurrentRegFee(rrtService.calculateRegFee(rt, LocalDate.now()));
                    return dto;
                }).collect(Collectors.toList());
    }

    @SuppressWarnings("MissingJavadocMethod")
    public List<OptionalServiceDTO> getAllOptionalServices(String uuid, String currency) {
        return osRepository.findByOnlineVisibilityAndCongressUuidAndCurrencyCurrencyOrderByOnlineOrder(OnlineVisibility.VISIBLE, uuid, currency.toUpperCase())
                .stream()
                .map(result -> {
                    var reserved = oosRepository.getOptionalServiceTotalReservationNumber(result.getId());
                    return new OptionalServiceDTO(result, reserved);
                })
                .filter(dto -> dto.getAvailable() > 0).collect(Collectors.toList());
    }

    @SuppressWarnings("MissingJavadocMethod")
    public List<OnlineRegCustomQuestionDTO> getAllCustomQuestions(String uuid, String currency) {
        return onlineRegCustomQuestionRepository.findAllByCongressUuidAndCurrencyCurrencyOrderByQuestionOrder(uuid, currency.toUpperCase())
                .stream().filter(question -> question.getOnlineVisibility().equals(OnlineVisibility.VISIBLE))
                .map(OnlineRegCustomQuestionDTO::new).collect(Collectors.toList());
    }

    @SuppressWarnings("MissingJavadocMethod")
    public List<HotelDTO> getAllHotelRooms(String uuid, String currency) {
        List<Room> roomList = roomService.findAllOnlineRooms(uuid, currency.toUpperCase());
        Map<String, HotelDTO> hotelDTOMap = new HashMap<>();
        for (Room room : roomList) {
            if (room.getBed().equals(1) || room.getBed().equals(2)) {
                HotelDTO hotelDTO = hotelDTOMap.get(room.getCongressHotel().getHotel().getId().toString());
                if (hotelDTO == null) {
                    hotelDTO = new HotelDTO(room.getCongressHotel().getHotel());
                    hotelDTOMap.put(hotelDTO.getId().toString(), hotelDTO);
                }

                RoomDTO roomDTO = new RoomDTO(room);
                roomDTO.setReservations(rrService.getAllReservationCountByRoomId(room.getId()));

                boolean hasVacancy = roomDTO.getReservations().isEmpty()
                    || roomDTO.getReservations().keySet().stream()
                    .filter(date -> date.equals(room.getCongressHotel().getCongress().getStartDate())
                        && roomDTO.getQuantity() <= roomDTO.getReservations().get(date)).findAny().isEmpty();

                if (hasVacancy) {
                    List<RoomDTO> list = room.getBed().equals(1) ? hotelDTO.getSingleList() : hotelDTO.getDoubleList();
                    list.add(roomDTO);
                }
            }
        }
        List<HotelDTO> hotelDTOList = new ArrayList<>(hotelDTOMap.values());
        hotelDTOList.forEach(h -> {
            h.getSingleList().sort(Comparator.comparing(RoomDTO::getPrice));
            h.getDoubleList().sort(Comparator.comparing(RoomDTO::getPrice));
        });
        hotelDTOList.sort(Comparator.comparing(HotelDTO::getName));
        return hotelDTOList;
    }

    @SuppressWarnings("MissingJavadocMethod")
    public OnlineRegistration save(OnlineRegistration onlineRegistration) {
        return onlineRegistrationRepository.save(onlineRegistration);
    }

    @SuppressWarnings({"MissingJavadocMethod", "MethodLength"})
    public OnlineRegistrationDTO save(OnlineRegistrationVM vm) {
        validateAttachment(vm);
        final Congress congress = congressRepository.findOneByUuid(vm.getUuid()).orElseThrow(() -> new IllegalStateException("Unidentified congress uuid:" + vm.getUuid()));
        final OnlineRegConfig onlineRegConfig = congressService.getConfigByCongressId(congress.getId());
        OnlineRegistration or = new OnlineRegistration();
        or.setCurrency(vm.getCurrency().toUpperCase());
        or.setTitle(vm.getTitle());
        or.setLastName(vm.getLastName());
        or.setFirstName(vm.getFirstName());
        or.setPosition(vm.getPosition());
        or.setWorkplace(vm.getWorkplace());
        or.setOtherData(vm.getOtherData());
        or.setCustom1Data(vm.getCustom1Data());
        or.setCustom2Data(vm.getCustom2Data());
        or.setDepartment(vm.getDepartment());
        or.setZipCode(vm.getZipCode());
        or.setCity(vm.getCity());
        or.setStreet(vm.getStreet());
        if (vm.getCountryId() != null) {
            countryRepository.findById(vm.getCountryId()).ifPresent(or::setCountry);
        }
        or.setPhone(vm.getPhone());
        or.setEmail(vm.getEmail());
        registrationTypeService.findById(vm.getRegistrationTypeId()).ifPresent(or::setRegistrationType);
        roomService.findById(vm.getRoomId()).ifPresent(or::setRoom);
        or.setArrivalDate(vm.getArrivalDate());
        or.setDepartureDate(vm.getDepartureDate());
        or.setRoommate(vm.getRoommate());
        or.setRoomRemark(vm.getRoomRemark());
        or.setPaymentMethod(PaymentSupplier.STRIPE.equals(onlineRegConfig.getPaymentSupplier()) ? "STRIPE" : vm.getPaymentMethod());
        or.setCardType(vm.getCardType());
        or.setCheckName(vm.getCheckName());
        or.setCheckAddress(vm.getCheckAddress());
        or.setCardHolderName(vm.getCardHolderName());
        or.setCardHolderAddress(vm.getCardHolderAddress());
        or.setCardNumber(vm.getCardNumber());
        or.setCardExpiryMonth(vm.getCardExpiryMonth());
        or.setCardExpiryYear(vm.getCardExpiryYear());
        or.setInvoiceName(vm.getInvoiceName());
        if (vm.getInvoiceCountryId() != null) {
            countryRepository.findById(vm.getInvoiceCountryId()).ifPresent(or::setInvoiceCountry);
        }
        or.setInvoiceZipCode(vm.getInvoiceZipCode());
        or.setInvoiceCity(vm.getInvoiceCity());
        or.setInvoiceAddress(vm.getInvoiceAddress());
        or.setInvoiceReferenceNumber(vm.getInvoiceReferenceNumber());
        or.setInvoiceTaxNumber(vm.getInvoiceTaxNumber());
        or.setNewsletter(vm.getNewsletter());
        or.setDateOfApp(LocalDateTime.now());
        or.setDiscountCode(vm.getDiscountCode());
        or.setDiscountPercentage(vm.getDiscountPercentage());
        or.setDiscountAmount(vm.getDiscountAmount());
        or.setDiscountType(vm.getDiscountType());
        or.setCongress(congress);

        OnlineRegistration result = repository.save(or);
        vm.getExtraRegTypes().forEach(ert -> {
            OnlineRegistrationRegistrationType orrt = new OnlineRegistrationRegistrationType();
            orrt.setRegistration(result);
            registrationTypeService.findById(ert.getRegistrationTypeId()).ifPresent(orrt::setRegistrationType);
            final OnlineRegistrationRegistrationType orrtResult = orrtRepository.save(orrt);
            ert.getAccompanies().forEach(acc -> {
                AccPeopleOnline apo = new AccPeopleOnline();
                apo.setFirstName(acc.getFirstName());
                apo.setLastName(acc.getLastName());
                apo.setOnlineRegistrationRegistrationType(orrtResult);
                accPeopleOnlineRepository.save(apo);
            });
        });

        vm.getOptionalServices().forEach(os -> {
            final OptionalService optionalService = osService.getById(os.getOptionalServiceId());
            OnlineRegistrationOptionalService oros = new OnlineRegistrationOptionalService();
            oros.setRegistration(result);
            oros.setOptionalService(optionalService);
            oros.setParticipant(os.getParticipants());
            final OnlineRegistrationOptionalService oos = orosRepository.save(oros);
        });

        LocalDate now = LocalDate.now();
        vm.getCustomAnswers().forEach(answer -> {
            OnlineRegistrationCustomAnswer orca = new OnlineRegistrationCustomAnswer();
            orca.setOnlineRegistration(result);
            orca.setQuestion(answer.getQuestion());
            orca.setAnswer(answer.getAnswer());
            orca.setCreatedDate(now);
            orcaRepository.save(orca);
        });

        if (vm.getAttachmentFile() != null && vm.getAttachmentFile().length > 0) {
            PcsFile attachmentFile = new PcsFile();
            attachmentFile.setName(vm.getAttachmentName());
            attachmentFile.setFileContentType(vm.getAttachmentContentType());
            attachmentFile.setFile(vm.getAttachmentFile());
            attachmentFile.setOnlineRegistrationId(result.getId());
            pcsFileService.save(attachmentFile);
        }

        Locale locale = Locale.forLanguageTag(Currency.HUF.toString().equalsIgnoreCase(vm.getCurrency()) ? "hu" : "en");
        if (result.getEmail() != null) {
            mailService.sendOnlineRegNotificationEmail(result.getEmail(), null, congress.getMeetingCode(), locale);
        }

        return new OnlineRegistrationDTO(result);
    }

    private void validateAttachment(OnlineRegistrationVM vm) {
        if (vm.getAttachmentFile() == null || vm.getAttachmentFile().length == 0) {
            return;
        }
        if (vm.getAttachmentFile().length > Constants.ONLINE_REG_ATTACHMENT_MAX_SIZE_BYTES) {
            throw new IllegalArgumentException("Attachment file size exceeds the maximum allowed size of "
                + Constants.ONLINE_REG_ATTACHMENT_MAX_SIZE_BYTES / (1024 * 1024) + "MB");
        }
        String attachmentName = vm.getAttachmentName();
        int dotIndex = attachmentName == null ? -1 : attachmentName.lastIndexOf('.');
        String extension = dotIndex < 0 ? "" : attachmentName.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
        if (!Constants.ONLINE_REG_ATTACHMENT_ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("Attachment file type is not allowed: " + extension);
        }
    }

    @SuppressWarnings({"MissingJavadocMethod", "MethodLength"})
    public Registration accept(OnlineRegistrationVM vm) {
        final OnlineRegistration onlineReg = getById(vm.getId());
        Workplace workplace = null;
        if (onlineReg.getWorkplace() != null) {
            workplace = new Workplace();
            workplace.setName(onlineReg.getWorkplace());
            workplace.setDepartment(onlineReg.getDepartment());
            workplace.setZipCode(onlineReg.getZipCode());
            workplace.setCity(onlineReg.getCity());
            workplace.setStreet(onlineReg.getStreet());
            workplace.setCountry(onlineReg.getCountry());
            workplace.setPhone(onlineReg.getPhone());
            workplace.setEmail(onlineReg.getEmail());
            workplace.setCongress(onlineReg.getCongress());
            workplace = workplaceService.save(workplace);
        }

        Registration reg = new Registration();
        reg.setTitle(onlineReg.getTitle());
        reg.setLastName(onlineReg.getLastName());
        reg.setFirstName(onlineReg.getFirstName());
        reg.setShortName(StringUtils.hasText(onlineReg.getFirstName()) ? onlineReg.getFirstName().substring(0, 1).toUpperCase() + "." : "");
        reg.setPosition(onlineReg.getPosition());
        reg.setOtherData(onlineReg.getOtherData());
        reg.setWorkplace(workplace);
        reg.setDepartment(onlineReg.getDepartment());
        reg.setZipCode(onlineReg.getZipCode());
        reg.setCity(onlineReg.getCity());
        reg.setStreet(onlineReg.getStreet());
        reg.setCountry(onlineReg.getCountry());
        reg.setPhone(onlineReg.getPhone());
        reg.setEmail(onlineReg.getEmail());
        reg.setInvoiceName(onlineReg.getInvoiceName());
        reg.setInvoiceCountry(onlineReg.getInvoiceCountry());
        reg.setInvoiceZipCode(onlineReg.getInvoiceZipCode());
        reg.setInvoiceCity(onlineReg.getInvoiceCity());
        reg.setInvoiceAddress(onlineReg.getInvoiceAddress());
        reg.setInvoiceTaxNumber(onlineReg.getInvoiceTaxNumber());
        reg.setRemark(createRemark(onlineReg));
        reg.setCongress(onlineReg.getCongress());
        Registration result = registrationService.save(reg);

        if (onlineReg.getRegistrationType() != null) {
            RegistrationRegistrationType rrt = new RegistrationRegistrationType();
            rrt.setCreatedDate(LocalDate.now());
            rrt.setRegistrationType(onlineReg.getRegistrationType());
            rrt.setRegistration(result);
            rrt.setAccPeople(1);
            rrtService.calculateRegFee(rrt);
            rrtService.save(rrt);
        }

        List<OnlineRegistrationRegistrationType> orrtList = orrtRepository.findAllByRegistration(onlineReg);
        orrtList.forEach(orrt -> {
            final List<AccPeopleOnline> accPeopleOnlineList = accPeopleOnlineRepository.findAllByOnlineRegistrationRegistrationType(orrt);
            RegistrationRegistrationType rrt = new RegistrationRegistrationType();
            rrt.setCreatedDate(LocalDate.now());
            rrt.setRegistrationType(orrt.getRegistrationType());
            rrt.setRegistration(result);
            rrt.setAccPeople(accPeopleOnlineList.size());
            rrtService.calculateRegFee(rrt);
            final RegistrationRegistrationType rrtResult = rrtService.save(rrt);
            accPeopleOnlineList.forEach(accPeopleOnline -> {
                AccPeople accPeople = new AccPeople();
                accPeople.setLastName(accPeopleOnline.getLastName());
                accPeople.setFirstName(accPeopleOnline.getFirstName());
                accPeople.setRegistrationRegistrationType(rrtResult);
                accPeopleRepository.save(accPeople);
            });
        });

        if (onlineReg.getRoom() != null) {
            RoomReservation rr = new RoomReservation();
            rr.setRoom(onlineReg.getRoom());
            rr.setArrivalDate(onlineReg.getArrivalDate());
            rr.setDepartureDate(onlineReg.getDepartureDate());
            rr.setShared(false);
            final RoomReservation rrResult = rrRepository.save(rr);

            RoomReservationRegistration rrr = new RoomReservationRegistration();
            rrr.setCreatedDate(LocalDate.now());
            rrr.setRegistration(result);
            rrr.setRoomReservation(rrResult);
            rrr.setComment(onlineReg.getRoomRemark());
            rrrRepository.save(rrr);
        }

        List<OnlineRegistrationOptionalService> orosList = orosRepository.findAllByRegistration(onlineReg);
        orosList.forEach(oros -> {
            OrderedOptionalService oos = new OrderedOptionalService();
            oos.setCreatedDate(LocalDate.now());
            oos.setOptionalService(oros.getOptionalService());
            oos.setParticipant(oros.getParticipant());
            oos.setRegistration(result);
            oosRepository.save(oos);
        });

        List<OnlineRegistrationCustomAnswer> orcaList = orcaRepository.findAllByOnlineRegistrationIdOrderByQuestionQuestionOrderAsc(onlineReg.getId());
        orcaList.forEach(orca -> {
            orca.setOnlineRegistration(null);
            orca.setRegistration(result);
            orcaRepository.save(orca);
        });

        delete(onlineReg.getId());
        return result;
    }

    @SuppressWarnings("MissingJavadocMethod")
    public OnlineRegistrationVM createVM(OnlineRegistration onlineReg) {
        OnlineRegistrationVM vm = new OnlineRegistrationVM();
        vm.setId(onlineReg.getId());
        vm.setTitle(onlineReg.getTitle());
        vm.setLastName(onlineReg.getLastName());
        vm.setFirstName(onlineReg.getFirstName());
        vm.setPosition(onlineReg.getPosition());
        vm.setOtherData(onlineReg.getOtherData());
        vm.setCustom1Data(onlineReg.getCustom1Data());
        vm.setCustom2Data(onlineReg.getCustom2Data());
        vm.setWorkplace(onlineReg.getWorkplace());
        vm.setDepartment(onlineReg.getDepartment());
        vm.setZipCode(onlineReg.getZipCode());
        vm.setCity(onlineReg.getCity());
        vm.setStreet(onlineReg.getStreet());
        vm.setCountryId(onlineReg.getCountry() != null ? onlineReg.getCountry().getId() : null);
        vm.setPhone(onlineReg.getPhone());
        vm.setEmail(onlineReg.getEmail());
        vm.setRegistrationTypeId(onlineReg.getRegistrationType() != null ? onlineReg.getRegistrationType().getId() : null);
        vm.setRegistrationTypeName(onlineReg.getRegistrationType() != null ? onlineReg.getRegistrationType().getName() : null);
        vm.setRoomId(onlineReg.getRoom() != null ? onlineReg.getRoom().getId() : null);
        vm.setRoomType(onlineReg.getRoom() != null ? onlineReg.getRoom().getRoomType() : null);
        vm.setHotelName(onlineReg.getRoom() != null ? onlineReg.getRoom().getCongressHotel().getHotel().getName() : null);
        vm.setArrivalDate(onlineReg.getArrivalDate());
        vm.setDepartureDate(onlineReg.getDepartureDate());
        vm.setRoommate(onlineReg.getRoommate());
        vm.setRoomRemark(onlineReg.getRoomRemark());
        vm.setUuid(onlineReg.getCongress().getUuid());
        vm.setPaymentMethod(onlineReg.getPaymentMethod());
        vm.setInvoiceName(onlineReg.getInvoiceName());
        vm.setInvoiceCountryId(onlineReg.getInvoiceCountry() != null ? onlineReg.getInvoiceCountry().getId() : null);
        vm.setInvoiceZipCode(onlineReg.getInvoiceZipCode());
        vm.setInvoiceCity(onlineReg.getInvoiceCity());
        vm.setInvoiceAddress(onlineReg.getInvoiceAddress());
        vm.setInvoiceReferenceNumber(onlineReg.getInvoiceReferenceNumber());
        vm.setInvoiceTaxNumber(onlineReg.getInvoiceTaxNumber());
        vm.setCheckName(onlineReg.getCheckName());
        vm.setCheckAddress(onlineReg.getCheckAddress());
        vm.setCurrency(onlineReg.getCurrency());

        final List<OnlineRegRegTypeVM> orrtVMList = new ArrayList<>();
        List<OnlineRegistrationRegistrationType> orrtList = orrtRepository.findAllByRegistration(onlineReg);
        orrtList.forEach(orrt -> {
            final OnlineRegRegTypeVM orrtVM = new OnlineRegRegTypeVM();
            orrtVM.setRegistrationTypeId(orrt.getRegistrationType().getId());
            orrtVM.setRegistrationTypeName(orrt.getRegistrationType().getName());
            final List<AccPeopleOnline> accPeopleOnlineList = accPeopleOnlineRepository.findAllByOnlineRegistrationRegistrationType(orrt);
            orrtVM.setAccompanies(accPeopleOnlineList.stream().map(accPeopleOnline -> {
                OnlineAccPeopleVM accPeople = new OnlineAccPeopleVM();
                accPeople.setLastName(accPeopleOnline.getLastName());
                accPeople.setFirstName(accPeopleOnline.getFirstName());
                return accPeople;
            }).collect(Collectors.toList()));
            orrtVMList.add(orrtVM);
        });
        vm.setExtraRegTypes(orrtVMList);

        List<OnlineRegistrationOptionalService> orosList = orosRepository.findAllByRegistration(onlineReg);
        vm.setOptionalServices(orosList.stream().map(oros -> {
            OnlineRegOptionalServiceVM orosVM = new OnlineRegOptionalServiceVM();
            orosVM.setOptionalServiceId(oros.getOptionalService().getId());
            orosVM.setOptionalServiceName(oros.getOptionalService().getName());
            orosVM.setParticipants(oros.getParticipant());
            return orosVM;
        }).collect(Collectors.toList()));

        return vm;
    }

    @SuppressWarnings("MissingJavadocMethod")
    public void delete(Long id) {
        final OnlineRegistration or = getById(id);
        final List<OnlineRegistrationRegistrationType> orrtList = orrtRepository.findAllByRegistration(or);
        orrtList.forEach(orrt -> accPeopleOnlineRepository.deleteAll(accPeopleOnlineRepository.findAllByOnlineRegistrationRegistrationType(orrt)));
        orrtRepository.deleteAll(orrtList);
        orosRepository.deleteAll(orosRepository.findAllByRegistration(or));
        pcsFileService.deleteAllByOnlineRegistrationId(or.getId());
        repository.delete(or);
    }

    private String createRemark(OnlineRegistration onlineReg) {
        StringBuilder sb = new StringBuilder();
        final String lineFeed = "\n";
        sb.append(StringUtils.hasText(onlineReg.getRoommate()) ? "Roommate:" + onlineReg.getRoommate() + lineFeed : "");
        sb.append(StringUtils.hasText(onlineReg.getPaymentMethod()) ? "Payment method:" + onlineReg.getPaymentMethod() + lineFeed : "");
        sb.append(StringUtils.hasText(onlineReg.getCheckName()) ? "Check name:" + onlineReg.getCheckName() + lineFeed : "");
        sb.append(StringUtils.hasText(onlineReg.getCheckAddress()) ? "Check address:" + onlineReg.getCheckAddress() + lineFeed : "");
        sb.append(StringUtils.hasText(onlineReg.getCardHolderName()) ? "Card holder name:" + onlineReg.getCardHolderName() + lineFeed : "");
        sb.append(StringUtils.hasText(onlineReg.getCardHolderAddress()) ? "Card holder address:" + onlineReg.getCardHolderAddress() + lineFeed : "");
        sb.append(StringUtils.hasText(onlineReg.getCardNumber()) ? "Card number:" + onlineReg.getCardNumber() + lineFeed : "");
        sb.append(StringUtils.hasText(onlineReg.getCardExpiryMonth()) ? "Card expiry month:" + onlineReg.getCardExpiryMonth() + lineFeed : "");
        sb.append(StringUtils.hasText(onlineReg.getCardExpiryYear()) ? "Card expiry year:" + onlineReg.getCardExpiryYear() + lineFeed : "");
        sb.append(StringUtils.hasText(onlineReg.getInvoiceReferenceNumber()) ? "Invoice reference number:" + onlineReg.getInvoiceReferenceNumber() + lineFeed : "");
        sb.append(StringUtils.hasText(onlineReg.getDiscountCode()) ? "Discount code:" + onlineReg.getDiscountCode() + lineFeed : "");
        sb.append(TRUE.equals(onlineReg.getNewsletter()) ? "Newsletter:" + onlineReg.getNewsletter() + lineFeed : "");

        BigDecimal regSubTotal = getRegistrationTypeSubTotalAmountOfOnlineReg(onlineReg);
        BigDecimal roomSubTotal = getHotelAmountOfOnlineReg(onlineReg);
        BigDecimal osSubTotal = getOptionalServiceTotalAmountOfOnlineReg(onlineReg);
        String currency = onlineReg.getCurrency();
        if ("CARD".equals(onlineReg.getPaymentMethod())) {
            sb.append(StringUtils.hasText(onlineReg.getCardNumber()) ? "Payment trx amount: " + regSubTotal.add(roomSubTotal).add(osSubTotal).toString() + lineFeed : "");
            sb.append(StringUtils.hasText(onlineReg.getPaymentTrxId()) ? "Payment order No: " + onlineReg.getPaymentOrderNumber() + lineFeed : "");
            sb.append(StringUtils.hasText(onlineReg.getPaymentTrxId()) ? "Payment trx ID: " + onlineReg.getPaymentTrxId() + lineFeed : "");
            sb.append(StringUtils.hasText(onlineReg.getPaymentMethod()) ? "Payment trx method: " + onlineReg.getPaymentMethod() + lineFeed : "");
            sb.append("Payment merchant ID: ").append(Currency.HUF.toString().equalsIgnoreCase(currency) ? applicationProperties.getPayment().getGateway().getMerchantIdForHUF()
                    : applicationProperties.getPayment().getGateway().getMerchantIdForEUR()).append(lineFeed);
            sb.append("Payment trx status: ").append(getPaymentTrxStatusMessage(onlineReg)).append(lineFeed);
            sb.append("Payment trx response: " + "PU Payment" + lineFeed);
            sb.append(StringUtils.hasText(onlineReg.getPaymentTrxAuthCode()) ? "Payment trx auth code: " + onlineReg.getPaymentTrxAuthCode() + lineFeed : "");
            sb.append(onlineReg.getPaymentTrxDate() != null ? "Payment trx time: " + onlineReg.getPaymentTrxDate().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME) + lineFeed : "");
        }
        return sb.toString();
    }

    private String getPaymentTrxStatusMessage(OnlineRegistration onlineReg) {
        boolean successful = "PAYMENT_WAITING_FOR_SETTLEMENT".equals(onlineReg.getPaymentTrxStatus())
                || "PAYMENT_SETTLED".equals(onlineReg.getPaymentTrxStatus());
        return successful ? "Successful" : "Unsuccessful";
    }

    @SuppressWarnings("MissingJavadocMethod")
    public BigDecimal getRegistrationTypeSubTotalAmountOfOnlineReg(OnlineRegistration registration) {
        BigDecimal total = BigDecimal.ZERO;
        List<OnlineRegistrationRegistrationType> orrtList = orrtRepository.findAllByRegistration(registration);

        if (registration.getRegistrationType() != null) {
            final RegistrationType rt = rtRepository.findById(registration.getRegistrationType().getId())
                    .orElseThrow(() -> new IllegalArgumentException("Registration type not found by id: " + registration.getRegistrationType().getId()));
            total = total.add(rrtService.calculateRegFee(rt, registration.getDateOfApp().toLocalDate()));
        }

        final BigDecimal orrtSubTotal = orrtList.stream().map(orrt -> {
            final List<AccPeopleOnline> accPeopleOnlineList = accPeopleOnlineRepository.findAllByOnlineRegistrationRegistrationType(orrt);
            return rrtService.calculateRegFee(orrt.getRegistrationType(), registration.getDateOfApp().toLocalDate())
                    .multiply(BigDecimal.valueOf(Math.max(1, accPeopleOnlineList.size())));
        }).reduce(BigDecimal.ZERO, BigDecimal::add);
        total = total.add(orrtSubTotal);

        if (registration.getDiscountType() == null || ChargeableItemType.REGISTRATION.equals(registration.getDiscountType())) {
            total = applyDiscount(total, registration);
        }

        return total;
    }

    @SuppressWarnings("MissingJavadocMethod")
    public BigDecimal getHotelAmountOfOnlineReg(OnlineRegistration registration) {
        BigDecimal total = BigDecimal.ZERO;
        if (registration.getRoom() != null) {
            final Room room = roomService.getById(registration.getRoom().getId());
            BigDecimal subTotal = room.getPrice().multiply(BigDecimal.valueOf(DAYS.between(registration.getArrivalDate(), registration.getDepartureDate())));
            if (registration.getDiscountType() == null || ChargeableItemType.HOTEL.equals(registration.getDiscountType())) {
                subTotal = applyDiscount(subTotal, registration);
            }
            total = total.add(subTotal);
        }

        return total;
    }

    @SuppressWarnings("MissingJavadocMethod")
    public BigDecimal getOptionalServiceTotalAmountOfOnlineReg(OnlineRegistration registration) {
        BigDecimal total = BigDecimal.ZERO;
        List<OnlineRegistrationOptionalService> orosList = orosRepository.findAllByRegistration(registration);
        if (!orosList.isEmpty()) {
            BigDecimal subTotal = orosList.stream().map(oros -> oros.getOptionalService().getPrice().multiply(new BigDecimal(oros.getParticipant())))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (registration.getDiscountType() == null || ChargeableItemType.OPTIONAL_SERVICE.equals(registration.getDiscountType())) {
                subTotal = applyDiscount(subTotal, registration);
            }
            total = total.add(subTotal);
        }
        return total;
    }

    private BigDecimal applyDiscount(BigDecimal amount, OnlineRegistration registration) {
        if (registration.getDiscountPercentage() != null && registration.getDiscountPercentage() > 0) {
            BigDecimal discountMultiplier = BigDecimal.valueOf(registration.getDiscountPercentage().doubleValue() / 100);
            return amount.subtract(amount.multiply(discountMultiplier).setScale(0, RoundingMode.HALF_UP));
        }
        if (registration.getDiscountAmount() != null && registration.getDiscountAmount() > 0) {
            return amount.subtract(BigDecimal.valueOf(registration.getDiscountAmount()).min(amount));
        }
        return amount;
    }

    @SuppressWarnings("MissingJavadocMethod")
    public BigDecimal getTotalAmountOfOnlineReg(OnlineRegistration onlineRegistration) {
        return getRegistrationTypeSubTotalAmountOfOnlineReg(onlineRegistration)
                .add(getHotelAmountOfOnlineReg(onlineRegistration))
                .add(getOptionalServiceTotalAmountOfOnlineReg(onlineRegistration));
    }

    @SuppressWarnings("MissingJavadocMethod")
    public void acceptAll(OnlineRegFilterVM onlineRegFilter) {
        onlineRegFilter.getOnlineRegIdList().forEach(id -> {
            accept(createVM(getById(id)));
        });
    }

    @SuppressWarnings("MissingJavadocMethod")
    public void deleteAll(OnlineRegFilterVM onlineRegFilter) {
        onlineRegFilter.getOnlineRegIdList().forEach(this::delete);
    }

    @SuppressWarnings("MissingJavadocMethod")
    public Optional<OnlineRegDiscountCodeDTO> getOnlineRegDiscountCode(String uuid, String code) {
        // a not (yet) valid code is normal while the registrant is typing it, not an error
        return discountCodeRepository.findOneByCongressUuidAndCode(uuid, code).map(OnlineRegDiscountCodeDTO::new);
    }
}
