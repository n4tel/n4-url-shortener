package ch.nvier.urlshortener;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.transaction.annotation.Transactional;

import ch.nvier.urlshortener.click.Click;
import ch.nvier.urlshortener.click.ClickRepository;

@SpringBootTest
@AutoConfigureMockMvc
class UrlshortenerApplicationTests {

        @Autowired
        private JdbcTemplate jdbcTemplate;
        @Autowired
        private MockMvc mockMvc;
        @MockitoSpyBean
        private ClickRepository clickRepository;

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

        @Test
        @Transactional
        void clickInsertFailureStillRedirects() throws Exception {
                String code = "failure-test";
                String destinationUrl = "https://tickets.ch";
                createDestinationAndLink(destinationUrl, code);

                doThrow(new DataAccessResourceFailureException("simulated failure"))
                                .when(clickRepository)
                                .saveAndFlush(any(Click.class));

                mockMvc.perform(get("/" + code))
                                .andExpect(status().isFound())
                                .andExpect(header().string(HttpHeaders.LOCATION, destinationUrl));
        }

        @Test
        @Transactional
        void storesDeviceClassInsteadOfRawUserAgent() throws Exception {
                String code = "mobile-test";
                String destinationUrl = "https://tickets.ch";
                String userAgent = "Mozilla/5.0 (iPhone; CPU iPhone OS 17_0 like Mac OS X) Mobile";
                createDestinationAndLink(destinationUrl, code);

                mockMvc.perform(get("/" + code)
                                .header(HttpHeaders.USER_AGENT, userAgent))
                                .andExpect(status().isFound());

                String storedDeviceClass = jdbcTemplate.queryForObject("""
                                SELECT c.device_class
                                FROM click c
                                JOIN link l ON l.id = c.link_id
                                WHERE l.code = ?
                                ORDER BY c.id DESC
                                LIMIT 1
                                """, String.class, code);

                assertEquals("mobile", storedDeviceClass);
                assertNotEquals(userAgent, storedDeviceClass);
        }

        @Test
        @Transactional
        void headRequestIsNotCounted() throws Exception {
                String code = "head-count-test";
                String destinationUrl = "https://tickets.ch";
                createDestinationAndLink(destinationUrl, code);

                mockMvc.perform(head("/" + code))
                                .andExpect(status().isFound())
                                .andExpect(header().string(HttpHeaders.LOCATION, destinationUrl));

                Long clickCount = jdbcTemplate.queryForObject("""
                                SELECT COUNT(*)
                                FROM click c
                                JOIN link l ON l.id = c.link_id
                                WHERE l.code = ?
                                """, Long.class, code);

                assertEquals(0L, clickCount);
        }

        @Test
        @Transactional
        void getRequestIsCounted() throws Exception {
                String code = "get-count-test";
                String destinationUrl = "https://tickets.ch";
                createDestinationAndLink(destinationUrl, code);

                mockMvc.perform(get("/" + code));

                Long clickCount = jdbcTemplate.queryForObject("""
                                SELECT COUNT(*)
                                FROM click c
                                JOIN link l ON l.id = c.link_id
                                WHERE l.code = ?
                                """, Long.class, code);

                assertEquals(1L, clickCount);
        }

        @Test
        @Transactional
        void botGetRedirectsWithoutBeingCounted() throws Exception {
                String code = "bot-test";
                String destinationUrl = "https://tickets.ch";
                createDestinationAndLink(destinationUrl, code);

                mockMvc.perform(get("/" + code)
                                .header(HttpHeaders.USER_AGENT, "facebookexternalhit/1.1"))
                                .andExpect(status().isFound())
                                .andExpect(header().string(HttpHeaders.LOCATION, destinationUrl));

                Long clickCount = jdbcTemplate.queryForObject("""
                                SELECT COUNT(*)
                                FROM click c
                                JOIN link l ON l.id = c.link_id
                                WHERE l.code = ?
                                """, Long.class, code);

                assertEquals(0L, clickCount);
        }

        @Test
        @Transactional
        void clickKeepsOriginalDestinationAfterLinkMoves() throws Exception {
                String code = "snapshot-test";
                Long originalId = createDestinationAndLink("https://tickets2026.ch", code);
                Long newId = createDestination("snapshot-new", "https://tickets2027.ch");

                mockMvc.perform(get("/" + code));

                jdbcTemplate.update(
                                "UPDATE link SET destination_id = ? WHERE code = ?",
                                newId, code);

                Long clickDestinationId = jdbcTemplate.queryForObject("""
                                SELECT c.destination_id
                                FROM click c
                                JOIN link l ON l.id = c.link_id
                                WHERE l.code = ?
                                """, Long.class, code);

                assertEquals(originalId, clickDestinationId);
        }

        @Test
        void healthEndpointReportsAppAndDatabaseUp() throws Exception {
                mockMvc.perform(get("/actuator/health"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.status").value("UP"))
                                .andExpect(jsonPath("$.components.db.status").value("UP"));
        }

        private Long createDestinationAndLink(String destinationUrl, String code) {
                String destinationName = "Tickets 2026";

                Long destinationId = createDestination(destinationName, destinationUrl);

                jdbcTemplate.update("INSERT INTO link (code, label, destination_id) VALUES (?,?,?)", code,
                                "Instagram bio",
                                destinationId);
                return destinationId;
        }

        private Long createDestination(String destinationName, String destinationUrl) {
                jdbcTemplate.update("INSERT INTO destination (name, url) VALUES (?,?)", destinationName,
                                destinationUrl);
                return jdbcTemplate.queryForObject("SELECT id FROM destination WHERE name = ?", Long.class,
                                destinationName);
        }

}
