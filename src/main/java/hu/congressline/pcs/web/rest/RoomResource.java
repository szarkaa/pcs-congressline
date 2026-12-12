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
import java.util.stream.Collectors;

import hu.congressline.pcs.domain.CongressHotel;
import hu.congressline.pcs.domain.Room;
import hu.congressline.pcs.service.CongressHotelService;
import hu.congressline.pcs.service.RoomReservationService;
import hu.congressline.pcs.service.RoomService;
import hu.congressline.pcs.service.dto.RoomDTO;
import hu.congressline.pcs.web.rest.util.HeaderUtil;
import hu.congressline.pcs.web.rest.util.PaginationUtil;
import hu.congressline.pcs.web.rest.vm.RoomVM;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/api")
public class RoomResource {
    private static final String ENTITY_NAME = "room";
    private static final String ROOM_TYPE_EXISTS = "roomtypeexists";
    private static final String ROOM_TYPE_EXISTS_MSG = "Room type already exists";

    private final RoomService service;
    private final RoomReservationService rrService;
    private final CongressHotelService congressHotelService;

    @SuppressWarnings("MissingJavadocMethod")
    @PostMapping("/rooms")
    public ResponseEntity<RoomDTO> create(@Valid @RequestBody RoomVM viewModel) throws URISyntaxException {
        log.debug("REST request to save room : {}", viewModel);
        final CongressHotel congressHotel = congressHotelService.getById(viewModel.getCongressHotelId());

        if (viewModel.getId() != null) {
            return ResponseEntity.badRequest().headers(HeaderUtil
                .createFailureAlert(ENTITY_NAME, "idexists", "A new viewModel cannot already have an ID"))
                .body(null);
        } else if (service.findOneByRoomTypeAndCongressHotelId(viewModel.getRoomType(), congressHotel.getId()).isPresent()) {
            return ResponseEntity.badRequest()
                    .headers(HeaderUtil.createFailureAlert(ENTITY_NAME, ROOM_TYPE_EXISTS, ROOM_TYPE_EXISTS_MSG))
                    .body(null);
        }

        Room result = service.save(viewModel);
        return ResponseEntity.created(new URI("/api/rooms/" + result.getId()))
            .headers(HeaderUtil.createEntityCreationAlert(ENTITY_NAME, result.getId().toString()))
            .body(new RoomDTO(result));
    }

    @SuppressWarnings("MissingJavadocMethod")
    @PutMapping("/rooms")
    public ResponseEntity<RoomDTO> update(@Valid @RequestBody RoomVM viewModel) throws URISyntaxException {
        log.debug("REST request to update room : {}", viewModel);
        final CongressHotel congressHotel = congressHotelService.getById(viewModel.getCongressHotelId());

        if (viewModel.getId() == null) {
            return create(viewModel);
        } else if (service.findOneByRoomTypeAndCongressHotelIdAndIdNot(viewModel.getRoomType(), congressHotel.getId(), viewModel.getId()).isPresent()) {
            return ResponseEntity.badRequest()
                    .headers(HeaderUtil.createFailureAlert(ENTITY_NAME, ROOM_TYPE_EXISTS, ROOM_TYPE_EXISTS_MSG))
                    .body(null);
        }

        Room result = service.save(viewModel);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityUpdateAlert(ENTITY_NAME, viewModel.getId().toString()))
            .body(new RoomDTO(result));
    }

    @SuppressWarnings("MissingJavadocMethod")
    @GetMapping("/congress-hotel/{id}/rooms")
    public List<RoomDTO> getAllByCongressHotelId(@PathVariable Long id) {
        log.debug("REST request to get all Rooms by congressHotel id: {}", id);
        final List<Room> roomList = service.findAllByCongressHotelId(id);
        final List<RoomDTO> roomDTOList = roomList.stream().map(RoomDTO::new).collect(Collectors.toList());
        roomDTOList.forEach(roomDTO -> {
            roomDTO.setReservations(rrService.getAllReservationCountByRoomId(roomDTO.getId()));
        });

        return roomDTOList;
    }

    @SuppressWarnings("MissingJavadocMethod")
    @GetMapping("/congress-hotel/{id}/rooms/page")
    public ResponseEntity<List<RoomDTO>> getPageByCongressHotelId(@PathVariable Long id, @RequestParam(required = false) String keyword,
            @PageableDefault(size = 15, sort = "roomType") Pageable pageable) throws URISyntaxException {
        log.debug("REST request to get a page of rooms by congress hotel id: {}, keyword: {}", id, keyword);
        Page<Room> page = service.findPageByCongressHotelId(id, keyword, pageable);
        List<RoomDTO> dtos = page.getContent().stream().map(RoomDTO::new).toList();
        dtos.forEach(roomDTO -> roomDTO.setReservations(rrService.getAllReservationCountByRoomId(roomDTO.getId())));
        HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(page, "/api/congress-hotel/" + id + "/rooms/page");
        return new ResponseEntity<>(dtos, headers, HttpStatus.OK);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @GetMapping("/congress/{id}/rooms")
    public List<RoomDTO> getAllByCongressId(@PathVariable Long id) {
        log.debug("REST request to get all rooms by congress id: {}", id);
        final List<Room> roomList = service.findAllByCongressId(id);
        final List<RoomDTO> roomDTOList = roomList.stream().map(RoomDTO::new).collect(Collectors.toList());
        roomDTOList.forEach(dto -> {
            dto.setReservations(rrService.getAllReservationCountByRoomId(dto.getId()));
        });
        return roomDTOList;

    }

    @SuppressWarnings("MissingJavadocMethod")
    @GetMapping("/rooms/{id}")
    public ResponseEntity<RoomDTO> getById(@PathVariable Long id) {
        log.debug("REST request to get room : {}", id);
        return service.findById(id)
            .map(r -> {
                RoomDTO dto = new RoomDTO(r);
                dto.setReservations(rrService.getAllReservationCountByRoomId(dto.getId()));
                return dto;
            })
            .map(result -> new ResponseEntity<>(result, HttpStatus.OK))
            .orElse(new ResponseEntity<>(HttpStatus.NOT_FOUND));
    }

    @SuppressWarnings("MissingJavadocMethod")
    @DeleteMapping("/rooms/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        log.debug("REST request to delete room : {}", id);
        try {
            service.delete(id);
            return ResponseEntity.ok().headers(HeaderUtil.createEntityDeletionAlert(ENTITY_NAME, id.toString())).build();
        } catch (DataIntegrityViolationException e) {
            log.debug("Constraint violation exception during delete operation.", e);
            return ResponseEntity.badRequest().headers(HeaderUtil.createDeleteConstraintViolationAlert(ENTITY_NAME, e)).body(null);
        }
    }

}
