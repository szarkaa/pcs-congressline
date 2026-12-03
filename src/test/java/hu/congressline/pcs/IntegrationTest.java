package hu.congressline.pcs;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Base composite annotation for Spring Boot integration tests ({@code *IT} classes). Boots the
 * full application context against the Testcontainers MariaDB instance started by
 * {@link hu.congressline.pcs.config.SqlTestContainersSpringContextCustomizerFactory}.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(classes = PcsApp.class)
@ActiveProfiles("testdev")
public @interface IntegrationTest {
}
