package bg.tu_varna.sit.ticket_center.model.dto.response;

import org.springframework.data.domain.Page;

import java.util.List;

/** Страница от списък; номерацията на страниците започва от 0. */
public record PageResponse<T>(List<T> items, int page, int totalPages, long totalItems) {

    public static <T> PageResponse<T> of(Page<T> page) {
        return new PageResponse<>(page.getContent(), page.getNumber(), page.getTotalPages(), page.getTotalElements());
    }

    public boolean hasPrevious() {
        return page > 0;
    }

    public boolean hasNext() {
        return page + 1 < totalPages;
    }
}
