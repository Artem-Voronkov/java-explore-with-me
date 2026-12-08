package ru.practicum.ewm.place.mapper;

import ru.practicum.ewm.place.dto.NewPlaceDto;
import ru.practicum.ewm.place.dto.PlaceDto;
import ru.practicum.ewm.place.model.Place;

public final class PlaceMapper {

    private PlaceMapper() {
    }

    public static Place toPlace(NewPlaceDto newPlaceDto) {
        return Place.builder()
                .name(newPlaceDto.getName())
                .lat(newPlaceDto.getLat())
                .lon(newPlaceDto.getLon())
                .radius(newPlaceDto.getRadius())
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