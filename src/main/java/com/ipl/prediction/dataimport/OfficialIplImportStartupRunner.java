package com.ipl.prediction.dataimport;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("!test")
@ConditionalOnProperty(name = "ipl.import.run-on-startup", havingValue = "true")
public class OfficialIplImportStartupRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(OfficialIplImportStartupRunner.class);

    private final OfficialIplImportService officialIplImportService;

    public OfficialIplImportStartupRunner(OfficialIplImportService officialIplImportService) {
        this.officialIplImportService = officialIplImportService;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            var summary = officialIplImportService.importFull();
            log.info("Official IPL import completed on startup: tournament inserted={}, updated={}; teams inserted={}, updated={}; venues inserted={}, updated={}; players inserted={}, updated={}; matches inserted={}, updated={}; squads inserted={}, updated={}",
                    summary.tournament().inserted(),
                    summary.tournament().updated(),
                    summary.teams().inserted(),
                    summary.teams().updated(),
                    summary.venues().inserted(),
                    summary.venues().updated(),
                    summary.players().inserted(),
                    summary.players().updated(),
                    summary.matches().inserted(),
                    summary.matches().updated(),
                    summary.matchSquads().inserted(),
                    summary.matchSquads().updated());
        } catch (Exception exception) {
            log.error("Official IPL import failed during startup", exception);
        }
    }
}
