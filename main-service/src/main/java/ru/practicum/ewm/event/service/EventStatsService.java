package ru.practicum.ewm.event.service;

import jakarta.servlet.http.HttpServletRequest;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Component;
import ru.practicum.ewm.event.dto.EventFullDto;
import ru.practicum.ewm.event.dto.EventShortDto;
import ru.practicum.ewm.event.mapper.EventMapper;
import ru.practicum.ewm.event.model.Event;
import ru.practicum.ewm.request.dto.ConfirmedRequestsCount;
import ru.practicum.ewm.request.repository.ParticipationRequestRepository;
import ru.practicum.ewm.util.Constants;
import ru.practicum.stats.client.StatsClient;
import ru.practicum.stats.dto.ViewStatsDto;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class EventStatsService {

    private static final String EVENTS_URI_PREFIX = "/events/";

    StatsClient statsClient;

    ParticipationRequestRepository requestRepository;

    public void saveHit(HttpServletRequest request) {
        statsClient.hit(Constants.APP_NAME, request.getRequestURI(), request.getRemoteAddr(), LocalDateTime.now());
    }

    public Map<Long, Long> getConfirmedRequests(Collection<Long> eventIds) {
        if (eventIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return requestRepository.countConfirmedByEventIds(eventIds).stream()
                .collect(Collectors.toMap(ConfirmedRequestsCount::getEventId, ConfirmedRequestsCount::getCount));
    }

    public Map<Long, Long> getViews(Collection<Event> events) {
        LocalDateTime start = events.stream()
                .map(Event::getPublishedOn)
                .filter(Objects::nonNull)
                .min(LocalDateTime::compareTo)
                .orElse(null);
        if (start == null) {
            return Collections.emptyMap();
        }
        List<String> uris = events.stream()
                .map(event -> EVENTS_URI_PREFIX + event.getId())
                .toList();
        List<ViewStatsDto> stats = statsClient.getStats(start, LocalDateTime.now(), uris, true);
        return stats.stream()
                .collect(Collectors.toMap(
                        viewStats -> Long.parseLong(viewStats.getUri().substring(EVENTS_URI_PREFIX.length())),
                        ViewStatsDto::getHits,
                        Long::sum));
    }

    public List<EventShortDto> toEventShortDtos(List<Event> events) {
        Map<Long, Long> confirmed = getConfirmedRequests(events.stream().map(Event::getId).toList());
        Map<Long, Long> views = getViews(events);
        return events.stream()
                .map(event -> EventMapper.toEventShortDto(event,
                        confirmed.getOrDefault(event.getId(), 0L),
                        views.getOrDefault(event.getId(), 0L)))
                .toList();
    }

    public List<EventFullDto> toEventFullDtos(List<Event> events) {
        Map<Long, Long> confirmed = getConfirmedRequests(events.stream().map(Event::getId).toList());
        Map<Long, Long> views = getViews(events);
        return events.stream()
                .map(event -> EventMapper.toEventFullDto(event,
                        confirmed.getOrDefault(event.getId(), 0L),
                        views.getOrDefault(event.getId(), 0L)))
                .toList();
    }

    public EventFullDto toEventFullDto(Event event) {
        return toEventFullDtos(List.of(event)).get(0);
    }
}