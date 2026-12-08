package ru.practicum.ewm.place.mapper;

import ru.practicum.ewm.place.dto.NewPlaceDto;
import ru.practicum.ewm.place.dto.PlaceDto;
import ru.practicum.ewm.place.model.Place;

public final class PlaceMapper {

    private PlaceMapper() {
    }

    public static Place toPlace(NewPlaceDto dto) {
        return Place.builder()
                .name(dto.getName())
                .lat(dto.getLat())
                .lon(dto.getLon())
                .radius(dto.getRadius())
                .build();
    }

    public static PlaceDto toPlaceDto(Place place) {
        return PlaceDto.builder()
                .id(place.getId())
                .name(place.getName())
                .lat(place.getLat())
                .lon(place.getLon())
                .radius(place.getRadius())
                .build();
    }
}