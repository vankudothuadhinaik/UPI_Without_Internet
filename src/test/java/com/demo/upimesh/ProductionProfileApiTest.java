package com.demo.upimesh;

import com.demo.upimesh.service.DemoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:production-profile-test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "upi.security.operator-key=production-test-only-key-at-least-32-bytes",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "upi.mesh.idempotency.local-fallback-enabled=true"
})
@AutoConfigureMockMvc
@ActiveProfiles("prod")
class ProductionProfileApiTest {
    @Autowired private ApplicationContext context;
    @Autowired private MockMvc mvc;

    @Test
    void productionProfileDoesNotCreateDemoAccountsOrExposeSimulatorRoutes() throws Exception {
        assertFalse(context.containsBean("demoService"));
        mvc.perform(get("/api/server-key")).andExpect(status().isOk());
        mvc.perform(get("/api/accounts").header("X-Demo-Operator-Key", "production-test-only-key-at-least-32-bytes"))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/mesh/state").header("X-Demo-Operator-Key", "production-test-only-key-at-least-32-bytes"))
                .andExpect(status().isNotFound());
        mvc.perform(get("/")).andExpect(status().isNotFound());
    }
}
