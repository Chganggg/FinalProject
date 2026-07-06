package com.agrimanage.adapter.web;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ApiFallbackControllerTest {

    private final MockMvc mockMvc = MockMvcBuilders
            .standaloneSetup(new ApiFallbackController())
            .build();

    @Test
    @DisplayName("未匹配的 API 路径返回业务化 JSON 404")
    void unmatchedApiReturnsJsonNotStaticResourceError() throws Exception {
        mockMvc.perform(get("/api/unknown/path"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", containsString("接口未实现或前端路径未对齐")))
                .andExpect(jsonPath("$.message", containsString("GET /api/unknown/path")));
    }
}
