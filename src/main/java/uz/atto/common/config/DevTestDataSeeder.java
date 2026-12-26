package uz.atto.common.config;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.transaction.annotation.Transactional;
import uz.atto.tariff.Tariff;
import uz.atto.tariff.TariffRepository;
import uz.atto.tariff.TariffStatus;
import uz.atto.terminal.Terminal;
import uz.atto.terminal.TerminalRepository;
import uz.atto.terminal.TerminalStatus;
import uz.atto.terminal.TerminalMode;
import uz.atto.terminal.TransportType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Configuration
@Profile({"dev", "test"})
public class DevTestDataSeeder {
    @Bean
    ApplicationRunner seedTestTransportData(TerminalRepository terminalRepository, TariffRepository tariffRepository) {
        return args -> seed(terminalRepository, tariffRepository);
    }

    @Transactional
    void seed(TerminalRepository terminalRepository, TariffRepository tariffRepository) {
        List.of(
                new TerminalSeed("ATTO-TEST-BUS-001", "Test avtobus terminali", TransportType.BUS),
                new TerminalSeed("ATTO-TEST-METRO-001", "Test metro terminali", TransportType.METRO)
        ).forEach(seed -> {
            if (!terminalRepository.existsByTerminalCode(seed.code())) {
                terminalRepository.save(new Terminal(seed.code(), seed.name(), seed.type(), TerminalStatus.ACTIVE, TerminalMode.TEST));
            }
            if (!tariffRepository.existsByNameAndTransportType("ATTO TEST tarif", seed.type())) {
                tariffRepository.save(new Tariff(
                        "ATTO TEST tarif",
                        seed.type(),
                        new BigDecimal("2500"),
                        Instant.parse("2020-01-01T00:00:00Z"),
                        TariffStatus.ACTIVE
                ));
            }
        });
    }

    private record TerminalSeed(String code, String name, TransportType type) {
    }
}