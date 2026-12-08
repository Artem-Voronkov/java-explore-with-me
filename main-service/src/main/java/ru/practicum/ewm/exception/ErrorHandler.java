package ru.practicum.ewm.exception;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class ErrorHandler {

    private static final String BAD_REQUEST_REASON = "Запрос составлен некорректно.";

    @ExceptionHandler
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError handleValidation(ValidationException exception) {
        return badRequest(exception.getMessage());
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError handleNotValid(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> String.format("Поле: %s. Ошибка: %s. Значение: %s",
                        error.getField(), error.getDefaultMessage(), error.getRejectedValue()))
                .collect(Collectors.joining("; "));
        return badRequest(message);
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError handleConstraintViolation(ConstraintViolationException exception) {
        String message = exception.getConstraintViolations().stream()
                .map(this::formatViolation)
                .collect(Collectors.joining("; "));
        return badRequest(message);
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError handleMethodValidation(HandlerMethodValidationException exception) {
        String message = exception.getAllErrors().stream()
                .map(MessageSourceResolvable::getDefaultMessage)
                .collect(Collectors.joining("; "));
        return badRequest(String.format("Некорректные параметры запроса: %s", message));
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError handleMissingParameter(MissingServletRequestParameterException exception) {
        return badRequest(String.format("Не передан обязательный параметр: %s", exception.getParameterName()));
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError handleTypeMismatch(MethodArgumentTypeMismatchException exception) {
        return badRequest(String.format("Некорректное значение параметра %s: %s",
                exception.getName(), exception.getValue()));
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError handleNotReadable(HttpMessageNotReadableException exception) {
        log.warn("400 BAD_REQUEST: {}", exception.getMessage());
        return buildError(HttpStatus.BAD_REQUEST, BAD_REQUEST_REASON,
                "Тело запроса отсутствует или содержит некорректный JSON");
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ApiError handleNotFound(NotFoundException exception) {
        log.warn("404 NOT_FOUND: {}", exception.getMessage());
        return buildError(HttpStatus.NOT_FOUND, "Искомый объект не найден.", exception.getMessage());
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.CONFLICT)
    public ApiError handleConflict(ConflictException exception) {
        log.warn("409 CONFLICT: {}", exception.getMessage());
        return buildError(HttpStatus.CONFLICT, "Условия выполнения операции не соблюдены.", exception.getMessage());
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.CONFLICT)
    public ApiError handleDataIntegrity(DataIntegrityViolationException exception) {
        log.warn("409 CONFLICT: {}", exception.getMostSpecificCause().getMessage());
        return buildError(HttpStatus.CONFLICT, "Нарушение целостности данных.",
                "Операция нарушает ограничения базы данных (например, значение уже существует)");
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ApiError handleOther(Throwable exception) {
        log.error("500 INTERNAL_SERVER_ERROR", exception);
        return buildError(HttpStatus.INTERNAL_SERVER_ERROR, "Внутренняя ошибка сервера.", exception.getMessage());
    }

    private String formatViolation(ConstraintViolation<?> violation) {
        String path = violation.getPropertyPath().toString();
        String parameter = path.substring(path.lastIndexOf('.') + 1);
        return String.format("Параметр: %s. Ошибка: %s. Значение: %s",
                parameter, violation.getMessage(), violation.getInvalidValue());
    }

    private ApiError badRequest(String message) {
        log.warn("400 BAD_REQUEST: {}", message);
        return buildError(HttpStatus.BAD_REQUEST, BAD_REQUEST_REASON, message);
    }

    private ApiError buildError(HttpStatus status, String reason, String message) {
        return new ApiError(status.toString(), reason, message, LocalDateTime.now());
    }
}