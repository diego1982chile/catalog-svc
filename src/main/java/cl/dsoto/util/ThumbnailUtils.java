package cl.dsoto.util;

import cl.dsoto.data.entities.Thumbnail;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

public final class ThumbnailUtils {

    private ThumbnailUtils() {
    }

    public static Optional<Thumbnail> primaryThumbnail(List<Thumbnail> thumbnails) {
        return nullSafe(thumbnails).stream()
                .filter(thumbnail -> thumbnail.getImage() != null && thumbnail.getImage().length > 0)
                .filter(ThumbnailUtils::isPrimary)
                .findFirst()
                .or(() -> nullSafe(thumbnails).stream()
                        .filter(thumbnail -> thumbnail.getImage() != null && thumbnail.getImage().length > 0)
                        .findFirst());
    }

    public static void ensureSinglePrimary(List<Thumbnail> thumbnails) {
        List<Thumbnail> items = nullSafe(thumbnails);
        Optional<Thumbnail> selected = items.stream()
                .filter(ThumbnailUtils::isPrimary)
                .findFirst()
                .or(() -> items.stream().findFirst());

        items.forEach(thumbnail -> thumbnail.setPrimaryImage(false));
        selected.ifPresent(thumbnail -> thumbnail.setPrimaryImage(true));
    }

    public static void markPrimary(List<Thumbnail> thumbnails, Thumbnail primary) {
        nullSafe(thumbnails).forEach(thumbnail -> thumbnail.setPrimaryImage(thumbnail == primary));
    }

    public static boolean isPrimary(Thumbnail thumbnail) {
        return Boolean.TRUE.equals(thumbnail.getPrimaryImage());
    }

    private static <T> List<T> nullSafe(List<T> items) {
        return items != null ? items : Collections.emptyList();
    }
}
