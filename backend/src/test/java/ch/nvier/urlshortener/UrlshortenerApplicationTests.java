package ch.nvier.urlshortener;

import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;


@SpringBootTest
class UrlshortenerApplicationTests {

	@Autowired
    private JdbcTemplate jdbcTemplate;

	@Test
	void contextLoads() {
	}

	 @Test
    @Transactional
    void clickWithUnknownLinkIsRejected() {
        Long destinationId = jdbcTemplate.queryForObject(
                "SELECT id FROM destination WHERE name = 'default'",
                Long.class
        );

        assertThrows(DataIntegrityViolationException.class, () ->
                jdbcTemplate.update("""
                        INSERT INTO click (clicked_at, link_id, destination_id, device_class)
                        VALUES (CURRENT_TIMESTAMP, ?, ?, 'other')
                        """,
                        -1L,
                        destinationId
                )
        );
    }

}
