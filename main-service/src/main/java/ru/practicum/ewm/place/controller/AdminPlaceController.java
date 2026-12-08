package ru.practicum.ewm.place.controller;

import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.practicum.ewm.place.dto.NewPlaceDto;
import ru.practicum.ewm.place.dto.PlaceDto;
import ru.practicum.ewm.place.dto.UpdatePlaceRequest;
import ru.practicum.ewm.place.service.PlaceService;

@Slf4j
@RestController
@RequestMapping("/admin/places")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AdminPlaceController {

    private static final String PLACE_ID_PATH = "/{placeId}";

    PlaceService placeService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PlaceDto createPlace(@Valid @RequestBody NewPlaceDto newPlaceDto) {
        log.info("POST /admin/places: {}", newPlaceDto);
        return placeService.createPlace(newPlaceDto);
    }

    @PatchMapping(PLACE_ID_PATH)
    public PlaceDto updatePlace(@PathVariable Long placeId, @Valid @RequestBody UpdatePlaceRequest request) {
        log.info("PATCH /admin/places/{}: {}", placeId, request);
        return placeService.updatePlace(placeId, request);
    }

    @DeleteMapping(PLACE_ID_PATH)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePlace(@PathVariable Long placeId) {
        log.info("DELETE /admin/places/{}", placeId);
        placeService.deletePlace(placeId);
    }
}