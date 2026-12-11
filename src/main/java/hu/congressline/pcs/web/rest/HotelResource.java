package hu.congressline.pcs.web.rest;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Optional;

import hu.congressline.pcs.domain.Hotel;
import hu.congressline.pcs.repository.HotelRepository;
import hu.congressline.pcs.service.dto.HotelDTO;
import hu.congressline.pcs.web.rest.util.HeaderUtil;
import hu.congressline.pcs.web.rest.util.PaginationUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/api")
public class HotelResource {
    private static final String ENTITY_NAME = "hotel";
    private static final String HOTEL_CODE_EXISTS = "hotelcodeexists";
    private static final String HOTEL_ALREADY_EXISTS = "Hotel code already exists";
    private static final String CONGRESS = "congress";

    private final HotelRepository hotelRepository;

    @SuppressWarnings("MissingJavadocMethod")
    @PostMapping("/hotels")
    public ResponseEntity<HotelDTO> create(@Valid @RequestBody Hotel hotel) throws URISyntaxException {
        log.debug("REST request to save hotel : {}", hotel);
        if (hotel.getId() != null) {
            return ResponseEntity.badRequest()
                .headers(HeaderUtil.createFailureAlert(ENTITY_NAME, "idexists", "A new hotel cannot already have an ID"))
                .body(null);
        } else if (hotelRepository.findOneByCode(hotel.getCode()).isPresent()) {
            return ResponseEntity.badRequest()
                .headers(HeaderUtil.createFailureAlert(CONGRESS, HOTEL_CODE_EXISTS, HOTEL_ALREADY_EXISTS))
                .body(null);
        }

        Hotel result = hotelRepository.save(hotel);
        return ResponseEntity.created(new URI("/api/hotels/" + result.getId()))
            .headers(HeaderUtil.createEntityCreationAlert(ENTITY_NAME, result.getId().toString()))
            .body(new HotelDTO(result));
    }

    @SuppressWarnings("MissingJavadocMethod")
    @PutMapping("/hotels")
    public ResponseEntity<HotelDTO> update(@Valid @RequestBody Hotel hotel) throws URISyntaxException {
        log.debug("REST request to update hotel : {}", hotel);
        if (hotel.getId() == null) {
            return create(hotel);
        }

        final Optional<Hotel> existingHotel = hotelRepository.findOneByCode(hotel.getCode());
        if (existingHotel.isPresent() && !existingHotel.get().getId().equals(hotel.getId())) {
            return ResponseEntity.badRequest()
                .headers(HeaderUtil.createFailureAlert(CONGRESS, HOTEL_CODE_EXISTS, HOTEL_ALREADY_EXISTS))
                .body(null);
        }

        Hotel result = hotelRepository.save(hotel);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityUpdateAlert(ENTITY_NAME, hotel.getId().toString()))
            .body(new HotelDTO(result));
    }

    @SuppressWarnings("MissingJavadocMethod")
    @GetMapping("/hotels")
    public List<HotelDTO> getAll() {
        log.debug("REST request to get all hotels");
        return hotelRepository.findAll().stream().map(HotelDTO::new).toList();
    }

    @SuppressWarnings("MissingJavadocMethod")
    @GetMapping("/hotels/page")
    public ResponseEntity<List<HotelDTO>> getPage(@RequestParam(required = false) String keyword,
            @PageableDefault(size = 15, sort = "name") Pageable pageable) throws URISyntaxException {
        log.debug("REST request to get a page of hotels, keyword: {}", keyword);
        String effectiveKeyword = keyword == null ? "" : keyword;
        Page<Hotel> page = hotelRepository.search(effectiveKeyword, pageable);
        List<HotelDTO> dtos = page.getContent().stream().map(HotelDTO::new).toList();
        HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(page, "/api/hotels/page");
        return new ResponseEntity<>(dtos, headers, HttpStatus.OK);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @GetMapping("/hotels/{id}")
    public ResponseEntity<Hotel> getById(@PathVariable Long id) {
        log.debug("REST request to get hotel : {}", id);
        return hotelRepository.findById(id)
            .map(result -> new ResponseEntity<>(result, HttpStatus.OK))
            .orElse(new ResponseEntity<>(HttpStatus.NOT_FOUND));
    }

    @SuppressWarnings("MissingJavadocMethod")
    @DeleteMapping("/hotels/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        log.debug("REST request to delete hotel : {}", id);
        try {
            hotelRepository.deleteById(id);
            return ResponseEntity.ok().headers(HeaderUtil.createEntityDeletionAlert(ENTITY_NAME, id.toString())).build();
        } catch (DataIntegrityViolationException e) {
            log.debug("Constraint violation exception during delete operation.", e);
            return ResponseEntity.badRequest().headers(HeaderUtil.createDeleteConstraintViolationAlert(ENTITY_NAME, e)).body(null);
        }
    }

}
