package ru.practicum.ewm.compilation.service;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.ewm.compilation.dto.CompilationDto;
import ru.practicum.ewm.compilation.dto.NewCompilationDto;
import ru.practicum.ewm.compilation.dto.UpdateCompilationRequest;
import ru.practicum.ewm.compilation.mapper.CompilationMapper;
import ru.practicum.ewm.compilation.model.Compilation;
import ru.practicum.ewm.compilation.repository.CompilationRepository;
import ru.practicum.ewm.event.dto.EventShortDto;
import ru.practicum.ewm.event.model.Event;
import ru.practicum.ewm.event.repository.EventRepository;
import ru.practicum.ewm.event.service.EventStatsService;
import ru.practicum.ewm.exception.ConflictException;
import ru.practicum.ewm.exception.NotFoundException;
import ru.practicum.ewm.util.PageRequestUtil;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class CompilationServiceImpl implements CompilationService {

    CompilationRepository compilationRepository;

    EventRepository eventRepository;

    EventStatsService eventStatsService;

    @Override
    @Transactional
    public CompilationDto createCompilation(NewCompilationDto newCompilationDto) {
        if (compilationRepository.existsByTitle(newCompilationDto.getTitle())) {
            throw new ConflictException(
                    String.format("Подборка с заголовком %s уже существует", newCompilationDto.getTitle()));
        }
        Compilation saved = compilationRepository.save(
                CompilationMapper.toCompilation(newCompilationDto, findEvents(newCompilationDto.getEvents())));
        log.info("Создана подборка: {}", saved);
        return toDtos(List.of(saved)).get(0);
    }

    @Override
    @Transactional
    public CompilationDto updateCompilation(Long compId, UpdateCompilationRequest request) {
        Compilation compilation = getCompilationOrThrow(compId);
        if (request.getTitle() != null) {
            if (compilationRepository.existsByTitleAndIdNot(request.getTitle(), compId)) {
                throw new ConflictException(
                        String.format("Подборка с заголовком %s уже существует", request.getTitle()));
            }
            compilation.setTitle(request.getTitle());
        }
        if (request.getPinned() != null) {
            compilation.setPinned(request.getPinned());
        }
        if (request.getEvents() != null) {
            compilation.setEvents(findEvents(request.getEvents()));
        }
        log.info("Обновлена подборка: {}", compilation);
        return toDtos(List.of(compilation)).get(0);
    }

    @Override
    @Transactional
    public void deleteCompilation(Long compId) {
        if (!compilationRepository.existsById(compId)) {
            throw new NotFoundException(String.format("Подборка с id=%d не найдена", compId));
        }
        compilationRepository.deleteById(compId);
        log.info("Удалена подборка с id={}", compId);
    }

    @Override
    public List<CompilationDto> getCompilations(Boolean pinned, int from, int size) {
        PageRequest page = PageRequestUtil.of(from, size, Sort.by("id"));
        List<Compilation> compilations = pinned == null
                ? compilationRepository.findAll(page).getContent()
                : compilationRepository.findAllByPinned(pinned, page).getContent();
        return toDtos(compilations);
    }

    @Override
    public CompilationDto getCompilation(Long compId) {
        return toDtos(List.of(getCompilationOrThrow(compId))).get(0);
    }

    private List<CompilationDto> toDtos(List<Compilation> compilations) {
        List<Event> allEvents = compilations.stream()
                .flatMap(compilation -> compilation.getEvents().stream())
                .distinct()
                .toList();
        Map<Long, EventShortDto> eventDtos = eventStatsService.toEventShortDtos(allEvents).stream()
                .collect(Collectors.toMap(EventShortDto::getId, Function.identity()));
        return compilations.stream()
                .map(compilation -> CompilationMapper.toCompilationDto(compilation,
                        compilation.getEvents().stream()
                                .map(event -> eventDtos.get(event.getId()))
                                .toList()))
                .toList();
    }

    private Set<Event> findEvents(Collection<Long> eventIds) {
        if (eventIds == null || eventIds.isEmpty()) {
            return new HashSet<>();
        }
        List<Event> events = eventRepository.findAllByIdIn(eventIds);
        if (events.size() != eventIds.size()) {
            throw new NotFoundException(String.format("Некоторые события из списка %s не найдены", eventIds));
        }
        return new HashSet<>(events);
    }

    private Compilation getCompilationOrThrow(Long compId) {
        return compilationRepository.findById(compId)
                .orElseThrow(() -> new NotFoundException(String.format("Подборка с id=%d не найдена", compId)));
    }
}