package com.elder.health.common.result;

import java.util.List;

public record RecordPage<T>(List<T> records, long total) {
    public static <T> RecordPage<T> from(List<T> rows, int page, int pageSize) {
        int size = Math.max(1, Math.min(pageSize, 100));
        long offset = (long) (Math.max(page, 1) - 1) * size;
        int from = (int) Math.min(offset, rows.size());
        int to = Math.min(from + size, rows.size());
        return new RecordPage<>(List.copyOf(rows.subList(from, to)), rows.size());
    }
}
