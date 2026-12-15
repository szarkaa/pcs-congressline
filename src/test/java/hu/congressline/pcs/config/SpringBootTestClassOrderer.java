package hu.congressline.pcs.config;

import org.junit.jupiter.api.ClassDescriptor;
import org.junit.jupiter.api.ClassOrderer;
import org.junit.jupiter.api.ClassOrdererContext;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Comparator;

import hu.congressline.pcs.IntegrationTest;

/**
 * Registered through {@code junit.jupiter.testclass.order.default} in {@code junit-platform.properties}.
 * Runs the cheap plain unit tests first and the Spring Boot tests (which boot an application context) last,
 * so failures in fast tests are reported before the expensive context startup.
 */
public class SpringBootTestClassOrderer implements ClassOrderer {

    private static final int UNIT_TEST = 1;
    private static final int SPRING_BOOT_TEST = 2;

    @Override
    public void orderClasses(ClassOrdererContext context) {
        context.getClassDescriptors().sort(Comparator.comparingInt(SpringBootTestClassOrderer::getOrder));
    }

    private static int getOrder(ClassDescriptor descriptor) {
        if (descriptor.isAnnotated(IntegrationTest.class) || descriptor.isAnnotated(SpringBootTest.class)) {
            return SPRING_BOOT_TEST;
        }
        return UNIT_TEST;
    }
}
