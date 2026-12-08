package ru.practicum.ewm.util;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

public final class PageRequestUtil {

    private PageRequestUtil() {
    }

    public static PageRequest of(int from, int size) {
        return PageRequest.of(from / size, size);
    }

    public static PageRequest of(int from, int size, Sort sort) {
        return PageRequest.of(from / size, size, sort);
    }
}