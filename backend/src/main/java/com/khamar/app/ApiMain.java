package com.khamar.app;

import com.khamar.api.ApiServer;
import com.khamar.auth.AuthService;
import com.khamar.auth.InMemoryAuthService;
import com.khamar.auth.PasswordHasher;
import com.khamar.config.AppConfig;

import java.io.IOException;
import java.time.Clock;
import java.util.Map;

/**
 * HTTP API server entry point. Wires the same services as {@link Main} via {@link AppWiring},
 * adds {@link InMemoryAuthService}, and starts {@link ApiServer} on {@code PORT} or {@code server.port}.
 */
public final class ApiMain {

    private ApiMain() {
    }

    public static void main(String[] args) throws IOException {
        Map<String, String> env = System.getenv();
        Clock clock = Clock.systemDefaultZone();
        AppConfig config = AppConfig.loadWithEnvironment(AppConfig.MAIN_CONFIG);
        AppWiring wiring = AppWiring.create(config, clock, env);
        AuthService authService = new InMemoryAuthService(wiring.userRepository(), new PasswordHasher(), clock);

        ApiServer server = new ApiServer(wiring, authService, config, env);
        Runtime.getRuntime().addShutdownHook(new Thread(server::stop, "api-shutdown"));
        server.start();
        System.out.println("Khamar API server started on port " + server.getPort());
    }
}
