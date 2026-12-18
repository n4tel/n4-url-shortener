package ch.nvier.urlshortener.redirect;

import java.net.URI;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import jakarta.servlet.http.HttpServletRequest;

@RestController
public class RedirectController {

    private final RedirectService redirectService;

    public RedirectController(RedirectService redirectService) {
        this.redirectService = redirectService;
    }

    @GetMapping({ "/", "/{code:[A-Za-z0-9-]+}" })
    public ResponseEntity<Void> redirect(@PathVariable(required = false) String code, HttpServletRequest request) {
        if (code == null) {
            code = "_direct";
        }

        boolean countClick = "GET".equals(request.getMethod());

        String targetUrl = redirectService.findTargetUrl(code, countClick)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(targetUrl))
                .cacheControl(CacheControl.noStore()).build();
    }
}
