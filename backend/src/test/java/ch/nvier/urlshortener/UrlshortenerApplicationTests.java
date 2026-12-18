package ch.nvier.urlshortener;

import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
class UrlshortenerApplicationTests {

        @Autowired
        private JdbcTemplate jdbcTemplate;
        @Autowired
        private MockMvc mockMvc;

        @Test
        void contextLoads() {
        }

        // test real foreign keys
        @Test
        @Transactional
        void clickWithUnknownLinkIsRejected() {
                Long destinationId = jdbcTemplate.queryForObject(
                                "SELECT id FROM destination WHERE name = 'default'",
                                Long.class);

                assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update("""
                                INSERT INTO click (clicked_at, link_id, destination_id, device_class)
                                VALUES (CURRENT_TIMESTAMP, ?, ?, 'other')
                                """,
                                -1L,
                                destinationId));
        }

        // test known code redirect 302 & no store
        @Test
        @Transactional
        void knownCodeRedirectsWith302AndNoStore() throws Exception {
                String destinationUrl = "https://tickets.ch";
                String code = "Ig";

                createDestinationAndLink(destinationUrl, code);

                mockMvc.perform(get("/" + code))
                                .andExpect(status().isFound())
                                .andExpect(header().string(HttpHeaders.LOCATION, destinationUrl))
                                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"));

        }

        @Test
        @Transactional
        void caseInsensitive() throws Exception {
                String destinationUrl = "https://tickets.ch";

                createDestinationAndLink(destinationUrl, "ig");

                mockMvc.perform(get("/" + "IG"))
                                .andExpect(status().isFound())
                                .andExpect(header().string(HttpHeaders.LOCATION, destinationUrl))
                                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"));

        }

        @Test
        @Transactional
        void fallbackDirectBareDomain() throws Exception {
                String directUrl = "ft.nvier.ch";

                jdbcTemplate.update("UPDATE destination SET url = ? WHERE name = 'default'", directUrl);

                mockMvc.perform(get("/"))
                                .andExpect(status().isFound())
                                .andExpect(header().string(HttpHeaders.LOCATION, directUrl));

        }

        @Test
        @Transactional
        void fallbackDirectUnknownCode() throws Exception {
                String directUrl = "ft.nvier.ch";

                jdbcTemplate.update("UPDATE destination SET url = ? WHERE name = 'default'", directUrl);

                mockMvc.perform(get("/unknownCode"))
                                .andExpect(status().isFound())
                                .andExpect(header().string(HttpHeaders.LOCATION, directUrl));

        }

        @Test
        @Transactional
        void fallbackDirectSoftDeleted() throws Exception {
                String destinationUrl = "https://tickets.ch";
                String code = "ig";
                String directUrl = "https://ft.nvier.ch";

                jdbcTemplate.update("UPDATE destination SET url = ? WHERE name = 'default'", directUrl);

                createDestinationAndLink(destinationUrl, code);
                jdbcTemplate.update("UPDATE link SET deleted_at = CURRENT_TIMESTAMP WHERE code = ?", code);

                mockMvc.perform(get("/" + code))
                                .andExpect(status().isFound())
                                .andExpect(header().string(HttpHeaders.LOCATION, directUrl));

        }

        @Test
        @Transactional
        void queryStringsAreIgnored() throws Exception {
                String destinationUrl = "https://tickets.ch";
                String code = "Ig";

                createDestinationAndLink(destinationUrl, code);

                mockMvc.perform(get("/" + code).queryParam("fbclid", "tracking-value"))
                                .andExpect(status().isFound())
                                .andExpect(header().string(HttpHeaders.LOCATION, destinationUrl));

        }

        @Test
        void reservedPathAdminNotRedirected() throws Exception {
                mockMvc.perform(get("/admin"))
                                .andExpect(status().isNotFound());

        }

        @Test
        void reservedPathApiNotRedirected() throws Exception {
                mockMvc.perform(get("/api"))
                                .andExpect(status().isNotFound());

        }

        @Test
        void assetNotRedirected() throws Exception {
                mockMvc.perform(get("/favicon.ico"))
                                .andExpect(status().isNotFound());

        }

        private void createDestinationAndLink(String destinationUrl, String code) {
                String destinationName = "Tickets 2026";

                jdbcTemplate.update("INSERT INTO destination (name, url) VALUES (?,?)", destinationName,
                                destinationUrl);

                Long destinationId = jdbcTemplate.queryForObject(
                                "SELECT id FROM destination WHERE name = ?",
                                Long.class,
                                destinationName);
                jdbcTemplate.update("INSERT INTO link (code, label, destination_id) VALUES (?,?,?)", code,
                                "Instagram bio",
                                destinationId);
        }

}
