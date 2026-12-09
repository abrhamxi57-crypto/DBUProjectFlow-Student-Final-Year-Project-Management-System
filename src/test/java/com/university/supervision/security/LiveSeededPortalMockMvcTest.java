package com.university.supervision.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Verifies all 5 role portals against seeded demo data WITHOUT an outer @Transactional wrapper,
 * ensuring spring.jpa.open-in-view=false never causes LazyInitializationException during Thymeleaf rendering.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "app.seed.demo=true",
        "spring.jpa.open-in-view=false"
})
class LiveSeededPortalMockMvcTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private CustomUserDetailsService userDetailsService;

    @Test
    void allSeededRolePagesRenderWithoutLazyInitializationErrors() throws Exception {
        CustomUserDetails admin = (CustomUserDetails) userDetailsService.loadUserByUsername("admin@dbu.edu.et");
        CustomUserDetails head = (CustomUserDetails) userDetailsService.loadUserByUsername("head.cs@dbu.edu.et");
        CustomUserDetails student = (CustomUserDetails) userDetailsService.loadUserByUsername("abebe.t@dbu.edu.et");
        CustomUserDetails advisor = (CustomUserDetails) userDetailsService.loadUserByUsername("dr.dawit@dbu.edu.et");
        CustomUserDetails examiner = (CustomUserDetails) userDetailsService.loadUserByUsername("dr.selam@dbu.edu.et");

        mockMvc.perform(get("/")).andExpect(status().isOk());

        for (String url : new String[]{"/admin/dashboard", "/admin/users", "/admin/departments", "/admin/academic-years", "/admin/settings", "/admin/audit-logs", "/notifications", "/account/profile"}) {
            mockMvc.perform(get(url).with(user(admin))).andExpect(status().isOk());
        }
        for (String url : new String[]{"/department/dashboard", "/department/teams", "/department/proposals", "/department/advisors", "/department/plagiarism", "/department/examiners", "/department/defenses", "/department/evaluations", "/department/reports"}) {
            mockMvc.perform(get(url).with(user(head))).andExpect(status().isOk());
        }
        mockMvc.perform(get("/department/reports/export.csv").with(user(head)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"));
        mockMvc.perform(get("/department/reports/export.pdf").with(user(head)))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"));

        for (String url : new String[]{"/student/dashboard", "/student/team", "/student/proposals", "/student/milestones", "/student/meetings", "/student/documents", "/student/defense"}) {
            mockMvc.perform(get(url).with(user(student))).andExpect(status().isOk());
        }
        mockMvc.perform(get("/student/defense").with(user(student)))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Selamawit"))))
                .andExpect(content().string(not(containsString("Getachew"))));

        for (String url : new String[]{"/advisor/dashboard", "/advisor/teams", "/advisor/proposals", "/advisor/meetings", "/advisor/milestones", "/advisor/qualifications", "/advisor/evaluations"}) {
            mockMvc.perform(get(url).with(user(advisor))).andExpect(status().isOk());
        }
        for (String url : new String[]{"/examiner/dashboard", "/examiner/projects", "/examiner/defenses", "/examiner/evaluations"}) {
            mockMvc.perform(get(url).with(user(examiner))).andExpect(status().isOk());
        }
    }
}
