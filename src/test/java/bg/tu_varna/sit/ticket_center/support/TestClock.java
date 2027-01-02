package bg.tu_varna.sit.ticket_center.support;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** Часовник, който тестът мести напред - например за да мине денят на събитието. */
public class TestClock extends Clock {

    public static final ZoneId ZONE = ZoneId.of("Europe/Sofia");
    public static final LocalDateTime START = LocalDateTime.of(2027, 3, 1, 12, 0);

    private volatile Instant now;

    public TestClock() {
        reset();
    }

    public void reset() {
        now = START.atZone(ZONE).toInstant();
    }

    public void advance(Duration duration) {
        now = now.plus(duration);
    }

    @Override
    public Instant instant() {
        return now;
    }

    @Override
    public ZoneId getZone() {
        return ZONE;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        throw new UnsupportedOperationException();
    }
}
