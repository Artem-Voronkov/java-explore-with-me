package ru.practicum.ewm.request.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.practicum.ewm.request.dto.ConfirmedRequestsCount;
import ru.practicum.ewm.request.model.ParticipationRequest;
import ru.practicum.ewm.request.model.RequestStatus;

import java.util.Collection;
import java.util.List;

public interface ParticipationRequestRepository extends JpaRepository<ParticipationRequest, Long> {

    long countByEventIdAndStatus(Long eventId, RequestStatus status);

    @Query("""
            SELECT new ru.practicum.ewm.request.dto.ConfirmedRequestsCount(r.event.id, COUNT(r))
            FROM ParticipationRequest r
            WHERE r.event.id IN :eventIds
              AND r.status = ru.practicum.ewm.request.model.RequestStatus.CONFIRMED
            GROUP BY r.event.id
            """)
    List<ConfirmedRequestsCount> countConfirmedByEventIds(@Param("eventIds") Collection<Long> eventIds);
}