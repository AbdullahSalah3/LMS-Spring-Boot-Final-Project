package org.example.lmsservice.catalog.controller;

import org.example.lmsservice.auth.security.JsonSecurityErrorHandler;
import org.example.lmsservice.auth.security.JwtAuthenticationFilter;
import org.example.lmsservice.auth.service.JwtService;
import org.example.lmsservice.auth.service.LmsUserDetailsService;
import org.example.lmsservice.catalog.service.CourseService;
import org.example.lmsservice.common.config.LmsProperties;
import org.example.lmsservice.common.config.SecurityConfig;
import org.example.lmsservice.common.error.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CourseController.class)
@AutoConfigureMockMvc
@EnableConfigurationProperties(LmsProperties.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JsonSecurityErrorHandler.class,
        GlobalExceptionHandler.class, CourseControllerWebMvcTest.CacheTestConfig.class})
class CourseControllerWebMvcTest {
    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private CourseService courseService;
    @MockitoBean
    private JwtService jwtService;
    @MockitoBean
    private LmsUserDetailsService userDetailsService;

    @TestConfiguration
    static class CacheTestConfig {
        @Bean
        CacheManager cacheManager() {
            return new ConcurrentMapCacheManager("courses");
        }
    }

    @Test
    void unauthenticatedCourseRequestReturnsStandard401() throws Exception {
        mockMvc.perform(get("/api/v1/courses"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.fieldErrors").isMap());
    }

    @Test
    @WithMockUser(roles = "INSTRUCTOR")
    void invalidCourseBodyReturnsFieldErrors() throws Exception {
        mockMvc.perform(post("/api/v1/courses").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.title").exists());
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void studentCannotCreateCourse() throws Exception {
        mockMvc.perform(post("/api/v1/courses").contentType(MediaType.APPLICATION_JSON).content("""
                        {"title":"A Valid Course","description":"Description","level":"BEGINNER","tags":[]}
                        """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }
}