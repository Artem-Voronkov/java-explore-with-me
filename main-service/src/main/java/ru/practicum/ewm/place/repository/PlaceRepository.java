package ru.practicum.ewm.place.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.practicum.ewm.place.model.Place;

public interface PlaceRepository extends JpaRepository<Place, Long> {

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, Long id);
}