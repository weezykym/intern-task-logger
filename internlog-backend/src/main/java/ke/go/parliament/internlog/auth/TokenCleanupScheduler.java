package ke.go.parliament.internlog.auth;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Scheduled job that purges expired refresh tokens.
 * Runs nightly at 02:00 to keep the refresh_tokens table lean.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TokenCleanupScheduler {

    private final RefreshTokenRepository refreshTokenRepository;

    @Scheduled(cron = "0 0 2 * * *")   // 02:00 every day
    @Transactional
    public void purgeExpiredTokens() {
        refreshTokenRepository.deleteAllExpired();
        log.info("Purged expired refresh tokens.");
    }
}
