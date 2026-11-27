package ma.reservation.client;

import java.io.ObjectInputFilter;

public final class SerializationFilters {
    private SerializationFilters() {
    }

    public static ObjectInputFilter create() {
        return ObjectInputFilter.Config.createFilter(
                "maxdepth=20;maxrefs=10000;maxbytes=5000000;"
                        + "ma.reservation.**;java.base/*;java.util.**;!*");
    }
}
