package ru.practicum.ewm.event.repository;

import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;
import ru.practicum.ewm.event.model.Event;
import ru.practicum.ewm.event.model.EventState;
import ru.practicum.ewm.request.model.ParticipationRequest;
import ru.practicum.ewm.request.model.RequestStatus;

import java.time.LocalDateTime;
import java.util.Collection;

public final class EventSpecifications {

    private EventSpecifications() {
    }

    public static Specification<Event> initiatorIn(Collection<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return null;
        }
        return (root, query, cb) -> root.get("initiator").get("id").in(userIds);
    }

    public static Specification<Event> stateIn(Collection<EventState> states) {
        if (states == null || states.isEmpty()) {
            return null;
        }
        return (root, query, cb) -> root.get("state").in(states);
    }

    public static Specification<Event> hasState(EventState state) {
        return (root, query, cb) -> cb.equal(root.get("state"), state);
    }

    public static Specification<Event> categoryIn(Collection<Long> categoryIds) {
        if (categoryIds == null || categoryIds.isEmpty()) {
            return null;
        }
        return (root, query, cb) -> root.get("category").get("id").in(categoryIds);
    }

    public static Specification<Event> eventDateFrom(LocalDateTime start) {
        if (start == null) {
            return null;
        }
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.<LocalDateTime>get("eventDate"), start);
    }

    public static Specification<Event> eventDateTo(LocalDateTime end) {
        if (end == null) {
            return null;
        }
        return (root, query, cb) -> cb.lessThanOrEqualTo(root.<LocalDateTime>get("eventDate"), end);
    }

    public static Specification<Event> paidIs(Boolean paid) {
        if (paid == null) {
            return null;
        }
        return (root, query, cb) -> cb.equal(root.get("paid"), paid);
    }

    public static Specification<Event> textInAnnotationOrDescription(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String pattern = String.format("%%%s%%", text.toLowerCase());
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.<String>get("annotation")), pattern),
                cb.like(cb.lower(root.<String>get("description")), pattern));
    }

    public static Specification<Event> onlyAvailable(boolean onlyAvailable) {
        if (!onlyAvailable) {
            return null;
        }
        return (root, query, cb) -> {
            Subquery<Long> confirmed = query.subquery(Long.class);
            Root<ParticipationRequest> request = confirmed.from(ParticipationRequest.class);
            confirmed.select(cb.count(request))
                    .where(cb.equal(request.get("event"), root),
                            cb.equal(request.get("status"), RequestStatus.CONFIRMED));
            return cb.or(
                    cb.equal(root.get("participantLimit"), 0),
                    cb.greaterThan(root.<Integer>get("participantLimit").as(Long.class), confirmed));
        };
    }

    public static Specification<Event> withinRadius(Float lat, Float lon, Float radius) {
        return (root, query, cb) -> cb.lessThanOrEqualTo(
                cb.function("distance", Double.class,
                        root.get("location").get("lat"),
                        root.get("location").get("lon"),
                        cb.literal(lat),
                        cb.literal(lon)),
                radius.doubleValue());
    }
}