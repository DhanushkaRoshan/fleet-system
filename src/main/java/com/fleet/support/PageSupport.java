package com.fleet.support;

import java.util.List;
import org.springframework.data.domain.Page;

public final class PageSupport {

    private PageSupport() {
    }

    public static List<Integer> windowFor(Page<?> page, int window) {
        int total = page.getTotalPages();
        if (total <= 1) {
            return List.of();
        }
        int current = page.getNumber();
        int half = window / 2;
        int start = Math.max(0, Math.min(current - half, total - window));
        int end = Math.min(total, start + window);
        return java.util.stream.IntStream.range(start, end).boxed().toList();
    }
}
