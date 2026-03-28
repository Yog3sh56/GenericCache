package com.genericcache.stats;

import com.genericcache.model.EvictionCause;
import org.junit.jupiter.api.Test;

import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link LoggingStatsListener}.
 *
 * <p>A {@link Logger} is injected via the package-private constructor so tests
 * can verify log calls with Mockito without touching any global JUL state.
 *
 * <p>Each test creates its own {@code LoggingStatsListener} instance with a fresh
 * mock logger — no shared state between tests.
 */
class LoggingStatsListenerTest {

    private Logger mockLoggerThatIsAlwaysEnabled() {
        Logger mockLogger = mock(Logger.class);
        when(mockLogger.isLoggable(any(Level.class))).thenReturn(true);
        return mockLogger;
    }

    @Test
    void onHit_invokesFineLevelLogging() {
        Logger logger = mockLoggerThatIsAlwaysEnabled();
        LoggingStatsListener<String> listener = new LoggingStatsListener<>("test-cache", logger);

        listener.onHit("my-key");

        verify(logger).fine(any(Supplier.class));
    }

    @Test
    void onHit_logMessage_containsCacheNameAndKey() {
        Logger logger = mockLoggerThatIsAlwaysEnabled();
        LoggingStatsListener<String> listener = new LoggingStatsListener<>("orders-cache", logger);

        listener.onHit("order-99");

        @SuppressWarnings("unchecked")
        var captor = org.mockito.ArgumentCaptor.forClass(Supplier.class);
        verify(logger).fine(captor.capture());

        String message = (String) captor.getValue().get();
        assertThat(message, containsString("orders-cache"));
        assertThat(message, containsString("order-99"));
    }

    @Test
    void onHit_doesNotCallInfoOrHigherLevelLogging() {
        Logger logger = mockLoggerThatIsAlwaysEnabled();
        LoggingStatsListener<String> listener = new LoggingStatsListener<>("test-cache", logger);

        listener.onHit("key");

        verify(logger, never()).info(any(Supplier.class));
        verify(logger, never()).warning(any(Supplier.class));
    }

    @Test
    void onMiss_invokesFineLevelLogging() {
        Logger logger = mockLoggerThatIsAlwaysEnabled();
        LoggingStatsListener<String> listener = new LoggingStatsListener<>("test-cache", logger);

        listener.onMiss("missing-key");

        verify(logger).fine(any(Supplier.class));
    }

    @Test
    void onMiss_logMessage_containsCacheNameAndKey() {
        Logger logger = mockLoggerThatIsAlwaysEnabled();
        LoggingStatsListener<String> listener = new LoggingStatsListener<>("users-cache", logger);

        listener.onMiss("user-404");

        @SuppressWarnings("unchecked")
        var captor = org.mockito.ArgumentCaptor.forClass(Supplier.class);
        verify(logger).fine(captor.capture());

        String message = (String) captor.getValue().get();
        assertThat(message, containsString("users-cache"));
        assertThat(message, containsString("user-404"));
    }

    @Test
    void onPut_invokesFineLevelLogging() {
        Logger logger = mockLoggerThatIsAlwaysEnabled();
        LoggingStatsListener<String> listener = new LoggingStatsListener<>("test-cache", logger);

        listener.onPut("new-key");

        verify(logger).fine(any(Supplier.class));
    }

    @Test
    void onPut_logMessage_containsCacheNameAndKey() {
        Logger logger = mockLoggerThatIsAlwaysEnabled();
        LoggingStatsListener<String> listener = new LoggingStatsListener<>("products-cache", logger);

        listener.onPut("sku-123");

        @SuppressWarnings("unchecked")
        var captor = org.mockito.ArgumentCaptor.forClass(Supplier.class);
        verify(logger).fine(captor.capture());

        String message = (String) captor.getValue().get();
        assertThat(message, containsString("products-cache"));
        assertThat(message, containsString("sku-123"));
    }

    @Test
    void onEviction_invokesInfoLevelLogging() {
        Logger logger = mockLoggerThatIsAlwaysEnabled();
        LoggingStatsListener<String> listener = new LoggingStatsListener<>("test-cache", logger);

        listener.onEviction("evicted-key", EvictionCause.CAPACITY);

        verify(logger).info(any(Supplier.class));
    }

    @Test
    void onEviction_doesNotCallFineLogging() {
        Logger logger = mockLoggerThatIsAlwaysEnabled();
        LoggingStatsListener<String> listener = new LoggingStatsListener<>("test-cache", logger);

        listener.onEviction("evicted-key", EvictionCause.CAPACITY);

        verify(logger, never()).fine(any(Supplier.class));
    }

    @Test
    void onEviction_logMessage_containsCacheNameKeyAndCause() {
        Logger logger = mockLoggerThatIsAlwaysEnabled();
        LoggingStatsListener<String> listener = new LoggingStatsListener<>("session-cache", logger);

        listener.onEviction("sess-abc", EvictionCause.EXPIRED);

        @SuppressWarnings("unchecked")
        var captor = org.mockito.ArgumentCaptor.forClass(Supplier.class);
        verify(logger).info(captor.capture());

        String message = (String) captor.getValue().get();
        assertThat(message, containsString("session-cache"));
        assertThat(message, containsString("sess-abc"));
        assertThat(message, containsString("EXPIRED"));
    }

    @Test
    void onEviction_logMessage_includesCorrectCause_forEachEvictionCause() {
        for (EvictionCause cause : EvictionCause.values()) {
            Logger logger = mockLoggerThatIsAlwaysEnabled();
            LoggingStatsListener<String> listener = new LoggingStatsListener<>("c", logger);

            listener.onEviction("key", cause);

            @SuppressWarnings("unchecked")
            var captor = org.mockito.ArgumentCaptor.forClass(Supplier.class);
            verify(logger).info(captor.capture());

            String message = (String) captor.getValue().get();
            assertThat("message should contain cause " + cause,
                    message, containsString(cause.name()));
        }
    }
}
