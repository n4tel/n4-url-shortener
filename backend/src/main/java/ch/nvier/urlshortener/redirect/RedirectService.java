package ch.nvier.urlshortener.redirect;

import java.util.Optional;

import org.springframework.stereotype.Service;

import ch.nvier.urlshortener.link.LinkRepository;

@Service
public class RedirectService {

    private final LinkRepository linkRepository;

    public RedirectService(LinkRepository linkRepository) {
        this.linkRepository = linkRepository;
    }

    public Optional<String> findTargetUrl(String code) {
        return linkRepository.findByCodeIgnoreCaseAndDeletedAtIsNull(code)
                .or(() -> linkRepository.findByCodeIgnoreCaseAndDeletedAtIsNull("_direct"))
                .map(link -> link.getDestination().getUrl());
    }

}
