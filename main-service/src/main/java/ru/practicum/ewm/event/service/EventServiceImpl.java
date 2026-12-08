package ru.practicum.ewm.event.service;

import jakarta.servlet.http.HttpServletRequest;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.ewm.category.model.Category;
import ru.practicum.ewm.category.repository.CategoryRepository;
import ru.practicum.ewm.event.dto.EventFullDto;
import ru.practicum.ewm.event.dto.EventShortDto;
import ru.practicum.ewm.event.dto.EventSort;
import ru.practicum.ewm.event.dto.NewEventDto;
import ru.practicum.ewm.event.dto.UpdateEventAdminRequest;
import ru.practicum.ewm.event.dto.UpdateEventRequest;
import ru.practicum.ewm.event.dto.UpdateEventUserRequest;
import ru.practicum.ewm.event.mapper.EventMapper;
import ru.practicum.ewm.event.model.Event;
import ru.practicum.ewm.event.model.EventState;
import ru.practicum.ewm.event.repository.EventRepository;
import ru.practicum.ewm.exception.ConflictException;
import ru.practicum.ewm.exception.NotFoundException;
import ru.practicum.ewm.exception.ValidationException;
import ru.practicum.ewm.user.model.User;
import ru.practicum.ewm.user.repository.UserRepository;
import ru.practicum.ewm.util.PageRequestUtil;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

import static ru.practicum.ewm.event.repository.EventSpecifications.categoryIn;
import static ru.practicum.ewm.event.repository.EventSpecifications.eventDateFrom;
import static ru.practicum.ewm.event.repository.EventSpecifications.eventDateTo;
import static ru.practicum.ewm.event.repository.EventSpecifications.hasState;
import static ru.practicum.ewm.event.repository.EventSpecifications.initiatorIn;
import static ru.practicum.ewm.event.repository.EventSpecifications.onlyAvailable;
import static ru.practicum.ewm.event.repository.EventSpecifications.paidIs;
import static ru.practicum.ewm.event.repository.EventSpecifications.stateIn;
import static ru.practicum.ewm.event.repository.EventSpecifications.textInAnnotationOrDescription;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class EventServiceImpl implements EventService {

    private static final int USER_MIN_HOURS_BEFORE_EVENT = 2;

    private static final int ADMIN_MIN_HOURS_BEFORE_PUBLISH = 1;

    EventRepository eventRepository;

    UserRepository userRepository;

    CategoryRepository categoryRepository;

    EventStatsService eventStatsService;

    @Override
    public List<EventShortDto> getUserEvents(Long userId, int from, int size) {
        checkUserExists(userId);
        List<Event> events = eventRepository.findAllByInitiatorId(userId,
                PageRequestUtil.of(from, size, Sort.by("id")));
        return eventStatsService.toEventShortDtos(events);
    }

    @Override
    @Transactional
    public EventFullDto createEvent(Long userId, NewEventDto newEventDto) {
        User initiator = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException(String.format("Пользователь с id=%d не найден", userId)));
        Category category = getCategoryOrThrow(newEventDto.getCategory());
        checkEventDate(newEventDto.getEventDate(), USER_MIN_HOURS_BEFORE_EVENT);

        Event saved = eventRepository.save(EventMapper.toEvent(newEventDto, category, initiator));
        log.info("Пользователь id={} создал событие: {}", userId, saved);
        return EventMapper.toEventFullDto(saved, 0L, 0L);
    }

    @Override
    public EventFullDto getUserEvent(Long userId, Long eventId) {
        return eventStatsService.toEventFullDto(getUserEventOrThrow(userId, eventId));
    }

    @Override
    @Transactional
    public EventFullDto updateUserEvent(Long userId, Long eventId, UpdateEventUserRequest request) {
        Event event = getUserEventOrThrow(userId, eventId);
        if (event.getState() == EventState.PUBLISHED) {
            throw new ConflictException("Изменить можно только отменённое событие или событие, ожидающее модерации");
        }
        if (request.getEventDate() != null) {
            checkEventDate(request.getEventDate(), USER_MIN_HOURS_BEFORE_EVENT);
        }
        applyUpdate(event, request);

        if (request.getStateAction() != null) {
            switch (request.getStateAction()) {
                case SEND_TO_REVIEW -> event.setState(EventState.PENDING);
                case CANCEL_REVIEW -> event.setState(EventState.CANCELED);
                default -> throw new ValidationException(
                        String.format("Неизвестное действие: %s", request.getStateAction()));
            }
        }
        log.info("Пользователь id={} обновил событие: {}", userId, event);
        return eventStatsService.toEventFullDto(event);
    }

    @Override
    public List<EventFullDto> searchEventsByAdmin(List<Long> users, List<EventState> states, List<Long> categories,
                                                  LocalDateTime rangeStart, LocalDateTime rangeEnd,
                                                  int from, int size) {
        checkRange(rangeStart, rangeEnd);
        Specification<Event> specification = Specification.where(initiatorIn(users))
                .and(stateIn(states))
                .and(categoryIn(categories))
                .and(eventDateFrom(rangeStart))
                .and(eventDateTo(rangeEnd));
        List<Event> events = eventRepository.findAll(specification, PageRequestUtil.of(from, size, Sort.by("id")))
                .getContent();
        return eventStatsService.toEventFullDtos(events);
    }

    @Override
    @Transactional
    public EventFullDto updateEventByAdmin(Long eventId, UpdateEventAdminRequest request) {
        Event event = eventRepository.findWithDetailsById(eventId)
                .orElseThrow(() -> new NotFoundException(String.format("Событие с id=%d не найдено", eventId)));
        if (request.getEventDate() != null && request.getEventDate().isBefore(LocalDateTime.now())) {
            throw new ValidationException(
                    String.format("Дата события не может быть в прошлом: %s", request.getEventDate()));
        }
        applyUpdate(event, request);

        if (request.getStateAction() != null) {
            switch (request.getStateAction()) {
                case PUBLISH_EVENT -> publish(event);
                case REJECT_EVENT -> reject(event);
                default -> throw new ValidationException(
                        String.format("Неизвестное действие: %s", request.getStateAction()));
            }
        }
        log.info("Администратор обновил событие: {}", event);
        return eventStatsService.toEventFullDto(event);
    }

    @Override
    public List<EventShortDto> getPublicEvents(String text, List<Long> categories, Boolean paid,
                                               LocalDateTime rangeStart, LocalDateTime rangeEnd,
                                               boolean onlyAvailable, EventSort sort, int from, int size,
                                               HttpServletRequest httpRequest) {
        checkRange(rangeStart, rangeEnd);
        LocalDateTime start = (rangeStart == null && rangeEnd == null) ? LocalDateTime.now() : rangeStart;

        Specification<Event> specification = Specification.where(hasState(EventState.PUBLISHED))
                .and(textInAnnotationOrDescription(text))
                .and(categoryIn(categories))
                .and(paidIs(paid))
                .and(eventDateFrom(start))
                .and(eventDateTo(rangeEnd))
                .and(onlyAvailable(onlyAvailable));
        Sort order = sort == EventSort.EVENT_DATE ? Sort.by("eventDate") : Sort.by("id");
        List<Event> events = eventRepository.findAll(specification, PageRequestUtil.of(from, size, order)).getContent();

        eventStatsService.saveHit(httpRequest);
        List<EventShortDto> result = eventStatsService.toEventShortDtos(events);
        if (sort == EventSort.VIEWS) {
            return result.stream()
                    .sorted(Comparator.comparing(EventShortDto::getViews).reversed())
                    .toList();
        }
        return result;
    }

    @Override
    public EventFullDto getPublicEvent(Long eventId, HttpServletRequest httpRequest) {
        Event event = eventRepository.findByIdAndState(eventId, EventState.PUBLISHED)
                .orElseThrow(() -> new NotFoundException(
                        String.format("Опубликованное событие с id=%d не найдено", eventId)));
        eventStatsService.saveHit(httpRequest);
        return eventStatsService.toEventFullDto(event);
    }

    private void publish(Event event) {
        if (event.getState() != EventState.PENDING) {
            throw new ConflictException(String.format(
                    "Опубликовать можно только событие в состоянии ожидания публикации, текущее состояние: %s",
                    event.getState()));
        }
        LocalDateTime now = LocalDateTime.now();
        if (event.getEventDate().isBefore(now.plusHours(ADMIN_MIN_HOURS_BEFORE_PUBLISH))) {
            throw new ConflictException(String.format(
                    "Дата начала события должна быть не ранее чем через %d ч. от даты публикации",
                    ADMIN_MIN_HOURS_BEFORE_PUBLISH));
        }
        event.setState(EventState.PUBLISHED);
        event.setPublishedOn(now);
    }

    private void reject(Event event) {
        if (event.getState() == EventState.PUBLISHED) {
            throw new ConflictException("Нельзя отклонить уже опубликованное событие");
        }
        event.setState(EventState.CANCELED);
    }

    private void checkRange(LocalDateTime rangeStart, LocalDateTime rangeEnd) {
        if (rangeStart != null && rangeEnd != null && rangeStart.isAfter(rangeEnd)) {
            throw new ValidationException("Дата начала диапазона не может быть позже даты окончания");
        }
    }

    private void applyUpdate(Event event, UpdateEventRequest request) {
        if (request.getAnnotation() != null) {
            event.setAnnotation(request.getAnnotation());
        }
        if (request.getCategory() != null) {
            event.setCategory(getCategoryOrThrow(request.getCategory()));
        }
        if (request.getDescription() != null) {
            event.setDescription(request.getDescription());
        }
        if (request.getEventDate() != null) {
            event.setEventDate(request.getEventDate());
        }
        if (request.getLocation() != null) {
            event.setLocation(EventMapper.toLocation(request.getLocation()));
        }
        if (request.getPaid() != null) {
            event.setPaid(request.getPaid());
        }
        if (request.getParticipantLimit() != null) {
            event.setParticipantLimit(request.getParticipantLimit());
        }
        if (request.getRequestModeration() != null) {
            event.setRequestModeration(request.getRequestModeration());
        }
        if (request.getTitle() != null) {
            event.setTitle(request.getTitle());
        }
    }

    private void checkEventDate(LocalDateTime eventDate, int minHoursBefore) {
        if (eventDate.isBefore(LocalDateTime.now().plusHours(minHoursBefore))) {
            throw new ValidationException(String.format(
                    "Дата события должна быть не раньше чем через %d ч. от текущего момента: %s",
                    minHoursBefore, eventDate));
        }
    }

    private void checkUserExists(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new NotFoundException(String.format("Пользователь с id=%d не найден", userId));
        }
    }

    private Category getCategoryOrThrow(Long catId) {
        return categoryRepository.findById(catId)
                .orElseThrow(() -> new NotFoundException(String.format("Категория с id=%d не найдена", catId)));
    }

    private Event getUserEventOrThrow(Long userId, Long eventId) {
        return eventRepository.findByIdAndInitiatorId(eventId, userId)
                .orElseThrow(() -> new NotFoundException(
                        String.format("Событие с id=%d пользователя с id=%d не найдено", eventId, userId)));
    }
}