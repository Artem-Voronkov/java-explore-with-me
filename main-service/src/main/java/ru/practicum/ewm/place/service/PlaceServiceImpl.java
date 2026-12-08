package ru.practicum.ewm.place.service;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.ewm.event.dto.EventShortDto;
import ru.practicum.ewm.event.model.Event;
import ru.practicum.ewm.event.model.EventState;
import ru.practicum.ewm.event.repository.EventRepository;
import ru.practicum.ewm.event.service.EventStatsService;
import ru.practicum.ewm.exception.ConflictException;
import ru.practicum.ewm.exception.NotFoundException;
import ru.practicum.ewm.place.dto.NewPlaceDto;
import ru.practicum.ewm.place.dto.PlaceDto;
import ru.practicum.ewm.place.dto.UpdatePlaceRequest;
import ru.practicum.ewm.place.mapper.PlaceMapper;
import ru.practicum.ewm.place.model.Place;
import ru.practicum.ewm.place.repository.PlaceRepository;
import ru.practicum.ewm.util.PageRequestUtil;

import java.time.LocalDateTime;
import java.util.List;

import static ru.practicum.ewm.event.repository.EventSpecifications.eventDateFrom;
import static ru.practicum.ewm.event.repository.EventSpecifications.hasState;
import static ru.practicum.ewm.event.repository.EventSpecifications.withinRadius;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PlaceServiceImpl implements PlaceService {

    PlaceRepository placeRepository;

    EventRepository eventRepository;

    EventStatsService eventStatsService;

    @Override
    @Transactional
    public PlaceDto createPlace(NewPlaceDto newPlaceDto) {
        if (placeRepository.existsByName(newPlaceDto.getName())) {
            throw new ConflictException(String.format("Место с названием %s уже существует", newPlaceDto.getName()));
        }
        Place saved = placeRepository.save(PlaceMapper.toPlace(newPlaceDto));
        log.info("Создано место: {}", saved);
        return PlaceMapper.toPlaceDto(saved);
    }

    @Override
    @Transactional
    public PlaceDto updatePlace(Long placeId, UpdatePlaceRequest request) {
        Place place = getPlaceOrThrow(placeId);
        if (request.getName() != null) {
            if (placeRepository.existsByNameAndIdNot(request.getName(), placeId)) {
                throw new ConflictException(
                        String.format("Место с названием %s уже существует", request.getName()));
            }
            place.setName(request.getName());
        }
        if (request.getLat() != null) {
            place.setLat(request.getLat());
        }
        if (request.getLon() != null) {
            place.setLon(request.getLon());
        }
        if (request.getRadius() != null) {
            place.setRadius(request.getRadius());
        }
        log.info("Обновлено место: {}", place);
        return PlaceMapper.toPlaceDto(place);
    }

    @Override
    @Transactional
    public void deletePlace(Long placeId) {
        if (!placeRepository.existsById(placeId)) {
            throw new NotFoundException(String.format("Место с id=%d не найдено", placeId));
        }
        placeRepository.deleteById(placeId);
        log.info("Удалено место с id={}", placeId);
    }

    @Override
    public List<PlaceDto> getPlaces(int from, int size) {
        return placeRepository.findAll(PageRequestUtil.of(from, size, Sort.by("id"))).stream()
                .map(PlaceMapper::toPlaceDto)
                .toList();
    }

    @Override
    public PlaceDto getPlace(Long placeId) {
        return PlaceMapper.toPlaceDto(getPlaceOrThrow(placeId));
    }

    @Override
    public List<EventShortDto> getPlaceEvents(Long placeId, int from, int size) {
        Place place = getPlaceOrThrow(placeId);
        Specification<Event> specification = Specification.where(hasState(EventState.PUBLISHED))
                .and(eventDateFrom(LocalDateTime.now()))
                .and(withinRadius(place.getLat(), place.getLon(), place.getRadius()));
        List<Event> events = eventRepository
                .findAll(specification, PageRequestUtil.of(from, size, Sort.by("eventDate")))
                .getContent();
        return eventStatsService.toEventShortDtos(events);
    }

    private Place getPlaceOrThrow(Long placeId) {
        return placeRepository.findById(placeId)
                .orElseThrow(() -> new NotFoundException(String.format("Место с id=%d не найдено", placeId)));
    }
}