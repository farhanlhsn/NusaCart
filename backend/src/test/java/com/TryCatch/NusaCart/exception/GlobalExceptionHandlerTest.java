package com.TryCatch.NusaCart.exception;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

/** Bentuk error kontrak API untuk setiap pemetaan exception di GlobalExceptionHandler. */
class GlobalExceptionHandlerTest {

    private final MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new ErrorController())
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

    @Test
    void oversizeUploadIs400NotServerError() throws Exception {
        mockMvc.perform(get("/errors/too-large"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("error"))
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").value("Ukuran file maksimal 5MB per gambar (total 30MB)"));
    }

    @Test
    void businessRuleIs422() throws Exception {
        mockMvc.perform(get("/errors/business"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value("error"))
                .andExpect(jsonPath("$.code").value("BUSINESS_RULE"))
                .andExpect(jsonPath("$.message").value("Stok tidak cukup"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void conflictIs409() throws Exception {
        mockMvc.perform(get("/errors/conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"))
                .andExpect(jsonPath("$.message").value("Kode sudah dipakai"));
    }

    @Test
    void notFoundIs404() throws Exception {
        mockMvc.perform(get("/errors/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Produk tidak ditemukan"));
    }

    @Test
    void tooManyRequestsIs429() throws Exception {
        mockMvc.perform(get("/errors/too-many"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"));
    }

    @Test
    void validationIs400WithFieldErrors() throws Exception {
        mockMvc.perform(post("/errors/validate").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("error"))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.name").value("Nama wajib diisi"));
    }

    @Test
    void lockFailureIs409ConflictNotServerError() throws Exception {
        for (String kind : new String[] {"lock-timeout", "deadlock", "pessimistic"}) {
            mockMvc.perform(get("/errors/" + kind))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.status").value("error"))
                    .andExpect(jsonPath("$.code").value("CONFLICT"))
                    .andExpect(jsonPath("$.message").value("Pesanan sedang diproses, silakan coba lagi."))
                    .andExpect(content().string(not(containsString("detail-internal"))));
        }
    }

    @Test
    void unexpectedErrorIs500WithErrorIdAndNoInternalMessage() throws Exception {
        mockMvc.perform(get("/errors/boom"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.errorId").isString())
                .andExpect(jsonPath("$.message").value("Terjadi kesalahan pada server"))
                .andExpect(content().string(not(containsString("detail-internal"))));
    }

    @RestController
    static class ErrorController {

        @GetMapping("/errors/{kind}")
        String fail(@PathVariable String kind) {
            throw switch (kind) {
                case "business" -> new BusinessRuleException("Stok tidak cukup");
                case "conflict" -> new ConflictException("Kode sudah dipakai");
                case "not-found" -> new NotFoundException("Produk tidak ditemukan");
                case "too-large" -> new org.springframework.web.multipart.MaxUploadSizeExceededException(5L * 1024 * 1024);
                case "too-many" -> new TooManyRequestsException("Coba lagi nanti");
                case "lock-timeout" -> new org.springframework.dao.CannotAcquireLockException("detail-internal: 1205");
                case "deadlock" -> new org.springframework.dao.DeadlockLoserDataAccessException(
                        "detail-internal: 1213", null);
                case "pessimistic" -> new org.springframework.dao.PessimisticLockingFailureException(
                        "detail-internal: lock");
                default -> new IllegalStateException("detail-internal: koneksi db ke 10.0.0.5 gagal");
            };
        }

        @PostMapping("/errors/validate")
        String validate(@Valid @RequestBody NamedBody body) {
            return body.name;
        }
    }

    static class NamedBody {
        @NotBlank(message = "Nama wajib diisi")
        public String name;
    }
}
