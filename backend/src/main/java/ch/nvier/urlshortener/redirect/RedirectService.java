package ch.nvier.urlshortener.redirect;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Service;

import ch.nvier.urlshortener.link.LinkRepository;

@Service
public class RedirectService {

    private final LinkRepository linkRepository;

    public RedirectService(LinkRepository linkRepository) {
        this.linkRepository = linkRepository;
    }

    private static final Set<String> RESERVED_CODES = Set.of("admin", "api", "actuator", "health", "login", "logout",
            "assets", "static");

    public Optional<String> findTargetUrl(String code) {
        String normalizedCode = code.toLowerCase(Locale.ROOT);

        if (RESERVED_CODES.contains(normalizedCode)) {
            return Optional.empty();
        }
        return linkRepository.findByCodeIgnoreCaseAndDeletedAtIsNull(code)
                .or(() -> linkRepository.findByCodeIgnoreCaseAndDeletedAtIsNull("_direct"))
                .map(link -> link.getDestination().getUrl());
    }

}
