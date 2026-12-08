package hu.congressline.pcs.config;

import java.util.Set;

/**
 * Application constants.
 */
public final class Constants {

    // Regex for acceptable logins
    public static final String LOGIN_REGEX = "^(?>[a-zA-Z0-9!$&*+=?^_`{|}~.-]+@[a-zA-Z0-9-]+(?:\\.[a-zA-Z0-9-]+)*)|(?>[_.@A-Za-z0-9-]+)$";

    public static final String SYSTEM = "system";
    public static final String DEFAULT_LANGUAGE = "en";

    public static final String SPRING_PROFILE_DEVELOPMENT = "dev";
    public static final String SPRING_PROFILE_TEST = "test";
    public static final String SPRING_PROFILE_PRODUCTION = "prod";
    public static final String SPRING_PROFILE_NO_LIQUIBASE = "no-liquibase";

    // Online registration attachment upload restrictions, mirrored on the frontend (online-reg.controller.js)
    public static final long ONLINE_REG_ATTACHMENT_MAX_SIZE_BYTES = 20L * 1024 * 1024;
    public static final Set<String> ONLINE_REG_ATTACHMENT_ALLOWED_EXTENSIONS = Set.of(
        "jpg", "jpeg", "png", "gif",
        "doc", "docx",
        "xls", "xlsx",
        "pdf"
    );

    private Constants() {

    }

}
