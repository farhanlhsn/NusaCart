package com.TryCatch.NusaCart.admin;

import static com.TryCatch.NusaCart.support.Fixtures.as;
import static com.TryCatch.NusaCart.support.Fixtures.json;
import static com.TryCatch.NusaCart.support.Fixtures.read;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.ApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.TryCatch.NusaCart.entity.ReportChatEntity;
import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.enums.UserRole;
import com.TryCatch.NusaCart.repository.ReportChatRepository;
import com.TryCatch.NusaCart.repository.UserRepository;
import com.TryCatch.NusaCart.service.notification.WhatsAppClient;
import com.TryCatch.NusaCart.support.Fixtures;
import com.fasterxml.jackson.databind.JsonNode;

/** Halaman admin laporan chat: hanya ADMIN, daftar per status, tandai selesai dan buka kembali. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ChatReportAdminTest {

    private static final String BASE = "/api/admin/chat-reports";

    @Autowired private MockMvc mockMvc;
    @Autowired private ApplicationContext context;
    @Autowired private UserRepository userRepository;
    @Autowired private ReportChatRepository reportRepository;
    @MockBean private WhatsAppClient whatsAppClient;

    private Fixtures fx;
    private UserEntity admin;

    @BeforeEach
    void setUp() {
        fx = new Fixtures(context);
        admin = fx.buyer();
        admin.addRole(UserRole.ADMIN);
        admin = userRepository.save(admin);
    }

    @Test
    void onlyAdminCanReadOrHandleReports() throws Exception {
        UserEntity buyer = fx.buyer();
        long id = report(buyer, fx.buyer(), "Penipuan");

        mockMvc.perform(get(BASE)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(BASE).with(as(buyer))).andExpect(status().isForbidden());
        mockMvc.perform(put(BASE + "/" + id + "/resolve").with(as(buyer))).andExpect(status().isForbidden());
        mockMvc.perform(get(BASE).with(as(admin))).andExpect(status().isOk());
    }

    @Test
    void listShowsPartiesAndRepeatCount() throws Exception {
        UserEntity reporter = fx.buyer();
        UserEntity reported = fx.buyer();
        report(fx.buyer(), reported, "Pesan mengganggu (Spam)");
        long id = report(reporter, reported, "Penipuan");

        JsonNode row = find(list("OPEN"), id);
        assertThat(row.path("reason").asText()).isEqualTo("Penipuan");
        assertThat(row.path("description").asText()).isEqualTo("Meminta transfer di luar aplikasi");
        assertThat(row.path("status").asText()).isEqualTo("OPEN");
        assertThat(row.path("createdAt").asText()).isNotBlank();
        assertThat(row.path("reporter").path("userId").asInt()).isEqualTo(reporter.getUserId());
        assertThat(row.path("reporter").path("email").asText()).isEqualTo(reporter.getEmail());
        assertThat(row.path("reportedUser").path("name").asText()).isEqualTo(reported.getName());
        assertThat(row.path("reportedUserReportCount").asInt()).as("laporan terhadap pengguna yang sama").isEqualTo(2);
        assertThat(row.path("reporter").has("password")).isFalse();
        assertThat(row.path("reporter").has("phoneNumber")).isFalse();
    }

    @Test
    void resolveAndReopenMoveReportBetweenStatuses() throws Exception {
        long id = report(fx.buyer(), fx.buyer(), "Penipuan");

        mockMvc.perform(put(BASE + "/" + id + "/resolve").with(as(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"))
                .andExpect(jsonPath("$.handledAt").isNotEmpty())
                .andExpect(jsonPath("$.handledBy.userId").value(admin.getUserId()));
        assertThat(find(list("OPEN"), id)).isNull();
        assertThat(find(list("RESOLVED"), id)).isNotNull();
        assertThat(find(list(null), id)).as("tanpa filter: semua status").isNotNull();

        mockMvc.perform(put(BASE + "/" + id + "/reopen").with(as(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.handledAt").doesNotExist());
        assertThat(find(list("OPEN"), id)).isNotNull();
    }

    @Test
    void unknownReportIs404AndBadParamsAre400() throws Exception {
        mockMvc.perform(put(BASE + "/987654321/resolve").with(as(admin))).andExpect(status().isNotFound());
        mockMvc.perform(get(BASE).param("status", "NGAWUR").with(as(admin))).andExpect(status().isBadRequest());
        mockMvc.perform(get(BASE).param("size", "1000").with(as(admin))).andExpect(status().isBadRequest());
    }

    @Test
    void deletedAccountsDoNotBreakTheList() throws Exception {
        long id = reportRepository.save(ReportChatEntity.builder().reporterId(987_654_321)
                .reportedUserId(987_654_322).reason("Lainnya").timestamp("10:15").build()).getReportId();

        JsonNode row = find(list("OPEN"), id);
        assertThat(row.path("reporter").path("userId").asInt()).isEqualTo(987_654_321);
        assertThat(row.path("reporter").path("name").isNull()).as("akun sudah tidak ada").isTrue();
        assertThat(row.path("createdAt").isNull()).as("baris lama tanpa waktu lengkap").isTrue();
        assertThat(row.path("legacyTime").asText()).isEqualTo("10:15");
    }

    private long report(UserEntity reporter, UserEntity reported, String reason) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("reportedUserId", reported.getUserId());
        body.put("reason", reason);
        body.put("description", "Meminta transfer di luar aplikasi");
        mockMvc.perform(post("/api/chat/report").with(as(reporter))
                .contentType(MediaType.APPLICATION_JSON).content(json(body))).andExpect(status().isOk());
        return fx.jdbc().queryForObject("SELECT MAX(report_id) FROM report_chat WHERE reporter_id = ?", Long.class,
                reporter.getUserId());
    }

    /** Laporan terbaru dulu; ukuran halaman maksimum agar baris uji lain tidak menggeser baris yang dicari. */
    private JsonNode list(String status) throws Exception {
        var request = get(BASE).param("size", "100").with(as(admin));
        if (status != null) {
            request.param("status", status);
        }
        return read(mockMvc.perform(request).andExpect(status().isOk())).path("content");
    }

    private static JsonNode find(JsonNode content, long id) {
        for (JsonNode row : content) {
            if (row.path("reportId").asLong() == id) {
                return row;
            }
        }
        return null;
    }
}
