package vn.eduone.logging;

import org.slf4j.MDC;

public final class RequestIdContext {

    public static final String MDC_KEY = "requestId";
    public static final String HEADER_NAME = "X-Request-Id";
    public static final String ATTRIBUTE_NAME = "requestId";

    private static final InheritableThreadLocal<String> REQUEST_ID_HOLDER = new InheritableThreadLocal<>();

    private RequestIdContext() {
    }

    public static void set(String requestId) {
        if (requestId == null || requestId.isBlank()) {
            clear();
            return;
        }
        REQUEST_ID_HOLDER.set(requestId);
        MDC.put(MDC_KEY, requestId);
    }

    public static String get() {
        String requestId = REQUEST_ID_HOLDER.get();
        if (requestId == null || requestId.isBlank()) {
            requestId = MDC.get(MDC_KEY);
        }
        return requestId;
    }

    public static void clear() {
        REQUEST_ID_HOLDER.remove();
        MDC.remove(MDC_KEY);
    }

    public static Runnable wrap(String requestId, Runnable delegate) {
        return () -> {
            String previous = get();
            try {
                set(requestId);
                delegate.run();
            } finally {
                if (previous == null || previous.isBlank()) {
                    clear();
                } else {
                    set(previous);
                }
            }
        };
    }
}
