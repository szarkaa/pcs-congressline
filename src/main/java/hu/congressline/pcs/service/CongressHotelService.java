package hu.congressline.pcs.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

import hu.congressline.pcs.domain.Congress;
import hu.congressline.pcs.domain.CongressHotel;
import hu.congressline.pcs.domain.Room;
import hu.congressline.pcs.repository.CongressHotelRepository;
import hu.congressline.pcs.repository.CongressRepository;
import hu.congressline.pcs.repository.HotelRepository;
import hu.congressline.pcs.repository.RoomRepository;
import hu.congressline.pcs.web.rest.vm.CongressHotelVM;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
@Service
@Transactional
public class CongressHotelService {
    private static final String CONGRESS_NOT_FOUND = "Congress not found by id: ";

    private final CongressHotelRepository repository;
    private final HotelRepository hotelRepository;
    private final RoomRepository roomRepository;
    private final CongressRepository congressRepository;

    @SuppressWarnings("MissingJavadocMethod")
    public CongressHotel save(CongressHotel congressHotel) {
        log.debug("Request to save congress hotel : {}", congressHotel);
        return repository.save(congressHotel);
    }

    @SuppressWarnings("MissingJavadocMethod")
    public CongressHotel save(@NonNull CongressHotelVM viewModel) {
        CongressHotel congressHotel = viewModel.getId() != null ? getById(viewModel.getId()) : new CongressHotel();
        congressHotel.setHotel(viewModel.getHotelId() != null ? hotelRepository.findById(viewModel.getHotelId()).orElse(null) : null);
        if (congressHotel.getCongress() == null) {
            final Long congressId = viewModel.getCongressId();
            congressHotel.setCongress(congressRepository.findById(congressId).orElseThrow(() -> new IllegalArgumentException(CONGRESS_NOT_FOUND + congressId)));
        }
        return repository.save(congressHotel);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @Transactional(readOnly = true)
    public Optional<CongressHotel> findById(Long id) {
        log.debug("Request to find congress hotel : {}", id);
        return id != null ? repository.findById(id) : Optional.empty();
    }

    @SuppressWarnings("MissingJavadocMethod")
    @Transactional(readOnly = true)
    public CongressHotel getById(Long id) {
        log.debug("Request to get congress hotel : {}", id);
        return repository.findById(id).orElseThrow(() -> new IllegalArgumentException("Congress hotel not found by id: " + id));
    }

    @SuppressWarnings("MissingJavadocMethod")
    public void delete(Long id) {
        log.debug("Request to delete congress hotel : {}", id);
        repository.deleteById(id);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @Transactional(readOnly = true)
    public List<CongressHotel> findByCongressId(Long id) {
        log.debug("Request to get all congress hotels by congress id: {}", id);
        return repository.findByCongressId(id);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @Transactional(readOnly = true)
    public Page<CongressHotel> findPageByCongressId(Long congressId, String keyword, Pageable pageable) {
        log.debug("Request to get a page of congress hotels by congress id: {}, keyword: {}", congressId, keyword);
        return repository.searchByCongressId(congressId, keyword == null ? "" : keyword, pageable);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @Transactional(readOnly = true)
    public void deleteByCongressId(Long id) {
        log.debug("Request to delete all congress hotels by congress id: {}", id);
        roomRepository.deleteAllByCongressHotelCongressId(id);
        repository.deleteAllByCongressId(id);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @Transactional
    public void migrate(Long fromCongressId, Long toCongressId, boolean migrateRoom) {
        Congress toCongress = congressRepository.findById(toCongressId).orElseThrow(() -> new IllegalArgumentException(CONGRESS_NOT_FOUND + toCongressId));
        final List<CongressHotel> congressHotels = repository.findByCongressId(fromCongressId);
        congressHotels.forEach(congressHotel -> {
            CongressHotel copyCongressHotel = new CongressHotel();
            copyCongressHotel.setCongress(toCongress);
            copyCongressHotel.setHotel(congressHotel.getHotel());
            final CongressHotel resultCongressHotel = repository.save(copyCongressHotel);
            if (migrateRoom) {
                roomRepository.findAllByCongressHotelId(congressHotel.getId()).stream().filter(room -> toCongress.getCurrencies().contains(room.getCurrency()))
                    .forEach(room -> {
                        Room copyRoom = Room.copy(room);
                        copyRoom.setCongressHotel(resultCongressHotel);
                        roomRepository.save(copyRoom);
                    });
            }
        });
    }
}
