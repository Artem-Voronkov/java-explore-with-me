package ru.practicum.ewm.place.service;

import ru.practicum.ewm.event.dto.EventShortDto;
import ru.practicum.ewm.place.dto.NewPlaceDto;
import ru.practicum.ewm.place.dto.PlaceDto;
import ru.practicum.ewm.place.dto.UpdatePlaceRequest;

import java.util.List;

public interface PlaceService {

    PlaceDto createPlace(NewPlaceDto newPlaceDto);

    PlaceDto updatePlace(Long placeId, UpdatePlaceRequest request);

    void deletePlace(Long placeId);

    List<PlaceDto> getPlaces(int from, int size);

    PlaceDto getPlace(Long placeId);

    List<EventShortDto> getPlaceEvents(Long placeId, int from, int size);
}