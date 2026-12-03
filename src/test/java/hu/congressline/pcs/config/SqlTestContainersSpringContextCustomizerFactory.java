package hu.congressline.pcs.config;

import org.springframework.boot.test.util.TestPropertyValues;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.context.ContextConfigurationAttributes;
import org.springframework.test.context.ContextCustomizer;
import org.springframework.test.context.ContextCustomizerFactory;
import org.springframework.test.context.MergedContextConfiguration;
import org.testcontainers.containers.MariaDBContainer;
import org.testcontainers.utility.DockerImageName;

import java.util.List;

/**
 * Starts a single, JVM-wide reused MariaDB Testcontainer and wires its connection details into
 * every Spring test context. Discovered automatically for all {@code @SpringBootTest}s via
 * {@code src/test/resources/META-INF/spring.factories} - no per-test {@code @Import} needed.
 */
public class SqlTestContainersSpringContextCustomizerFactory implements ContextCustomizerFactory {

    private static final String MARIADB_IMAGE = "mariadb:11.7.2";

    @Override
    public ContextCustomizer createContextCustomizer(Class<?> testClass, List<ContextConfigurationAttributes> configAttributes) {
        return new SqlTestContainersContextCustomizer();
    }

    private static final class SqlTestContainersContextCustomizer implements ContextCustomizer {

        @Override
        public void customizeContext(ConfigurableApplicationContext context, MergedContextConfiguration mergedConfig) {
            TestContainersMariaDb container = TestContainersMariaDb.getInstance();
            if (!container.isRunning()) {
                container.start();
            }

            TestPropertyValues.of(
                "spring.datasource.url=" + container.getJdbcUrl() + "?useUnicode=true&characterEncoding=utf8&useSSL=false",
                "spring.datasource.username=" + container.getUsername(),
                "spring.datasource.password=" + container.getPassword()
            ).applyTo(context);
        }

        @Override
        public boolean equals(Object obj) {
            return obj != null && getClass() == obj.getClass();
        }

        @Override
        public int hashCode() {
            return getClass().hashCode();
        }
    }

    private static final class TestContainersMariaDb extends MariaDBContainer<TestContainersMariaDb> {

        private static TestContainersMariaDb container;

        private TestContainersMariaDb() {
            super(DockerImageName.parse(MARIADB_IMAGE));
            withDatabaseName("pcs");
            withReuse(true);
        }

        static TestContainersMariaDb getInstance() {
            if (container == null) {
                container = new TestContainersMariaDb();
            }
            return container;
        }

        @Override
        public void stop() {
            // Intentionally left as a no-op: the container is reused for the whole JVM/test run
            // and is torn down by Testcontainers' Ryuk reaper when the JVM exits.
        }
    }
}
