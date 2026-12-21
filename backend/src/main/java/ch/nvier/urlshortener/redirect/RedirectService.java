package ch.nvier.urlshortener.redirect;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

import ch.nvier.urlshortener.click.Click;
import ch.nvier.urlshortener.click.ClickRepository;
import ch.nvier.urlshortener.link.Link;
import ch.nvier.urlshortener.link.LinkRepository;

@Service
public class RedirectService {

    private static final Logger log = LoggerFactory.getLogger(RedirectService.class);

    private static final Set<String> RESERVED_CODES = Set.of("admin", "api", "actuator", "health", "login", "logout",
            "assets", "static");

    private final LinkRepository linkRepository;
    private final ClickRepository clickRepository;

    public RedirectService(LinkRepository linkRepository, ClickRepository clickRepository) {
        this.linkRepository = linkRepository;
        this.clickRepository = clickRepository;
    }

    public Optional<String> findTargetUrl(String code, boolean countclick, String userAgent) {
        String normalizedCode = code.toLowerCase(Locale.ROOT);

        if (RESERVED_CODES.contains(normalizedCode)) {
            return Optional.empty();
        }

        Optional<Link> foundLink = linkRepository.findByCodeIgnoreCaseAndDeletedAtIsNull(code)
                .or(() -> linkRepository.findByCodeIgnoreCaseAndDeletedAtIsNull("_direct"));

        if (foundLink.isEmpty()) {
            return Optional.empty();
        }

        Link link = foundLink.get();

        if (countclick && !isBot(userAgent)) {
            Click click = new Click(OffsetDateTime.now(ZoneOffset.UTC), link, link.getDestination(),
                    classifyDevice(userAgent));

            try {
                clickRepository.saveAndFlush(click);
            } catch (DataAccessException exception) {
                log.error("Could not record click for link {}", link.getId(), exception);

            }
        }

        return Optional.of(link.getDestination().getUrl());
    }

    private String classifyDevice(String userAgent) {
        if (userAgent == null || userAgent.isBlank()) {
            return "other";
        }

        String value = userAgent.toLowerCase(Locale.ROOT);

        if (value.contains("ipad") || value.contains("tablet")
                || value.contains("kindle") || value.contains("silk")) {
            return "tablet";
        }

        if (value.contains("mobile") || value.contains("iphone")
                || value.contains("ipod")) {
            return "mobile";
        }

        if (value.contains("mozilla") || value.contains("chrome")
                || value.contains("safari") || value.contains("firefox")) {
            return "desktop";
        }

        return "other";
    }

    private boolean isBot(String userAgent) {
        if (userAgent == null || userAgent.isBlank()) {
            return false;
        }

        String value = userAgent.toLowerCase(Locale.ROOT);

        return Set.of(
                "facebookexternalhit", "facebot", "meta-externalagent",
                "whatsapp", "telegrambot", "slackbot", "discordbot",
                "twitterbot", "linkedinbot", "googlebot", "bingbot",
                "applebot", "bot", "crawler", "spider").stream().anyMatch(value::contains);
    }

}
