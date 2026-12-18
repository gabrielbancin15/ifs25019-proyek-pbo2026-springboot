package org.delcom.ifs25019springbootcashflow.adapter.ai;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Field;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SidakDelAiServiceTest {

    private static final String OK = "{\"choices\":[{\"message\":{\"content\":\" jawaban AI \"}}]}";

    @Test
    void constructorHandlesNullsBlanksAndPlaceholderKey() {
        assertTrue(new SidakDelAiService(null, null, null)
                .answer("kamar").contains("Demerit kamar dan individu"));
        assertTrue(new SidakDelAiService("http://localhost:9999/v1", " ", " ")
                .answer("kamar").contains("Demerit kamar dan individu"));
        assertTrue(new SidakDelAiService("http://localhost:9999/v1", "KEY", "model")
                .answer("kamar").contains("Demerit kamar dan individu"));
    }

    @Test
    void remoteAnswerAndAnalysisAreUsed() throws Exception {
        HttpClient client = mock(HttpClient.class);
        doReturn(response(200, OK)).when(client).send(any(HttpRequest.class), any());
        SidakDelAiService ai = inject(new SidakDelAiService("http://localhost:9999/v1", "k", "m"), client);

        assertEquals("jawaban AI", ai.answer("apa saja"));
        assertEquals("jawaban AI", ai.analyze(List.of("fakta")));
    }

    @Test
    void endpointVariantsAreNormalized() throws Exception {
        HttpClient client = mock(HttpClient.class);
        doReturn(response(200, OK), response(200, OK))
                .when(client).send(any(HttpRequest.class), any());

        SidakDelAiService withSlash = inject(
                new SidakDelAiService("http://localhost:9999/v1/", "k", "m"), client);
        assertEquals("jawaban AI", withSlash.answer("x"));

        SidakDelAiService alreadyComplete = inject(
                new SidakDelAiService("http://localhost:9999/v1/chat/completions", "k", "m"), client);
        assertEquals("jawaban AI", alreadyComplete.answer("x"));
    }

    @Test
    void failedRequestFallsBackToLocalAnswerAndAnalysis() throws Exception {
        HttpClient client = mock(HttpClient.class);
        doThrow(new IOException("offline")).when(client).send(any(HttpRequest.class), any());
        SidakDelAiService ai = inject(new SidakDelAiService("http://localhost:9999/v1", "k", "m"), client);

        assertTrue(ai.answer("kamar").contains("Demerit kamar dan individu"));
        assertTrue(ai.analyze(List.of("fakta1", "fakta2")).contains("fakta1"));
        assertTrue(ai.analyze(List.of("fakta1", "fakta2")).contains("fakta2"));
    }

    @Test
    void interruptedRequestRestoresInterruptFlagAndFallsBack() throws Exception {
        HttpClient client = mock(HttpClient.class);
        doThrow(new InterruptedException("dihentikan")).when(client).send(any(HttpRequest.class), any());
        SidakDelAiService ai = inject(new SidakDelAiService("http://localhost:9999/v1", "k", "m"), client);

        try {
            assertTrue(ai.answer("kamar").contains("Demerit kamar dan individu"));
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted(); // bersihkan flag interrupt agar tidak mengganggu test lain
        }

        try {
            assertTrue(ai.analyze(List.of("fakta1")).contains("fakta1"));
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted();
        }
    }

    @Test
    void invalidRemoteResponsesFallBack() throws Exception {
        HttpClient client = mock(HttpClient.class);
        doReturn(
                response(199, OK),
                response(300, OK),
                response(200, "{}"),
                response(200, "{\"choices\":[{\"message\":{\"content\":null}}]}"),
                response(200, "{\"choices\":[{\"message\":{\"content\":\"   \"}}]}"),
                response(200, "bukan json")
        ).when(client).send(any(HttpRequest.class), any());
        SidakDelAiService ai = inject(new SidakDelAiService("http://localhost:9999/v1", "k", "m"), client);

        for (int i = 0; i < 6; i++) {
            assertTrue(ai.answer("kamar").contains("Demerit kamar dan individu"));
        }
    }

    @Test
    void localAnswerCoversEveryTopic() {
        SidakDelAiService off = new SidakDelAiService("", "", "m");

        assertTrue(off.answer(null).contains("Saya dapat menjelaskan"));
        assertTrue(off.answer("BANDING").contains("Pengaduan & Banding"));
        assertTrue(off.answer("pengaduan").contains("Pembina Asrama"));

        assertTrue(off.answer("KUNING").contains("Peringatan 1"));
        assertTrue(off.answer("MERAH").contains("Demerit Merah"));
        assertTrue(off.answer("peringatan").contains("Peringatan 1"));
        assertTrue(off.answer("demerit").contains("Tahapan SidakDel"));

        assertTrue(off.answer("KAMAR").contains("Demerit kamar dan individu"));
        assertTrue(off.answer("individu").contains("Pelanggaran kamar"));

        assertTrue(off.answer("INSPEKSI").contains("Inspeksi Kamar"));
        assertTrue(off.answer("bersih").contains("Catatan pemeriksaan"));

        assertTrue(off.answer("topik lain").contains("Saya dapat menjelaskan"));
    }

    private SidakDelAiService inject(SidakDelAiService service, HttpClient client) throws Exception {
        Field field = SidakDelAiService.class.getDeclaredField("client");
        field.setAccessible(true);
        field.set(service, client);
        return service;
    }

    private HttpResponse<String> response(int status, String body) {
        @SuppressWarnings("unchecked")
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(status);
        when(response.body()).thenReturn(body);
        return response;
    }
}
