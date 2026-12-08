package ru.practicum.ewm.place.controller;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.practicum.ewm.event.dto.EventShortDto;
import ru.practicum.ewm.place.dto.PlaceDto;
import ru.practicum.ewm.place.service.PlaceService;

import java.util.List;

@Slf4j
@Validated
@RestController
@RequestMapping("/places")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PublicPlaceController {

    private static final String PLACE_ID_PATH = "/{placeId}";

    private static final String PLACE_EVENTS_PATH = PLACE_ID_PATH + "/events";

    PlaceService placeService;

    @GetMapping
    public List<PlaceDto> getPlaces(@RequestParam(defaultValue = "0")
                                    @PositiveOrZero(message = "Параметр from не может быть отрицательным") int from,
                                    @RequestParam(defaultValue = "10")
                                    @Positive(message = "Параметр size должен быть больше 0") int size) {
        log.info("GET /places: from={}, size={}", from, size);
        return placeService.getPlaces(from, size);
    }

    @GetMapping(PLACE_ID_PATH)
    public PlaceDto getPlace(@PathVariable Long placeId) {
        log.info("GET /places/{}", placeId);
        return placeService.getPlace(placeId);
    }

    @GetMapping(PLACE_EVENTS_PATH)
    public List<EventShortDto> getPlaceEvents(@PathVariable Long placeId,
                                              @RequestParam(defaultValue = "0")
                                              @PositiveOrZero(message = "Параметр from не может быть отрицательным")
                                              int from,
                                              @RequestParam(defaultValue = "10")
                                              @Positive(message = "Параметр size должен быть больше 0") int size) {
        log.info("GET /places/{}/events: from={}, size={}", placeId, from, size);
        return placeService.getPlaceEvents(placeId, from, size);
    }
}