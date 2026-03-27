package com.ipl.prediction.match;

import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Service
public class MatchStatusResolver {

    private final Clock clock;

    public MatchStatusResolver(Clock clock) {
        this.clock = clock;
    }

    public MatchStatus resolve(Match match) {
        MatchStatus persistedStatus = match.getStatus();
        if (persistedStatus == MatchStatus.COMPLETED || persistedStatus == MatchStatus.ABANDONED) {
            return persistedStatus;
        }

        if (hasStarted(match)) {
            return MatchStatus.LIVE;
        }

        return MatchStatus.UPCOMING;
    }

    public boolean hasStarted(Match match) {
        ZoneId matchZone = ZoneId.of(match.getTimezone());
        LocalDateTime nowInMatchZone = LocalDateTime.ofInstant(clock.instant(), matchZone);
        return !match.getMatchStartTime().isAfter(nowInMatchZone);
    }
}
