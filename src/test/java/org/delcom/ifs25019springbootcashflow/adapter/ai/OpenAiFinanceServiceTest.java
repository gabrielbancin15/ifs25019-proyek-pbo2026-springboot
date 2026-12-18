package org.delcom.ifs25019springbootcashflow.adapter.ai;

import com.sun.net.httpserver.HttpServer;
import org.delcom.ifs25019springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25019springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25019springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25019springbootcashflow.domain.exception.ValidationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OpenAiFinanceServiceTest {

    private HttpServer server;
    private String serverUrl;
    private String mockResponseBody;
    private int mockResponseCode;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/chat/completions", exchange -> {
            byte[] bytes = mockResponseBody != null ? mockResponseBody.getBytes(StandardCharsets.UTF_8) : new byte[0];
            exchange.sendResponseHeaders(mockResponseCode, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
        server.start();
        serverUrl = "http://localhost:" + server.getAddress().getPort();
        mockResponseCode = 200;
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    /** Membungkus teks content AI menjadi respon chat-completions yang valid. */
    private static String wrap(String content) {
        String escaped = content.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
        return "{\"choices\":[{\"message\":{\"content\":\"" + escaped + "\"}}]}";
    }

    @Test
    void generatesTransactionsSuccessfully() throws Exception {
        mockResponseBody = wrap("[{\"description\":\"Gaji\",\"amount\":5000000,\"type\":\"INCOME\"},"
                + "{\"description\":\"Makan siang\",\"amount\":35000,\"type\":\"pengeluaran\"}]");

        OpenAiFinanceService service = new OpenAiFinanceService(serverUrl, "valid-key", "test-model");
        List<AiGeneratedTransaction> result = service.generateTransactions("catatan");
        assertEquals(2, result.size());
        assertEquals("Gaji", result.get(0).description());
        assertEquals(5_000_000L, result.get(0).amount());
        assertEquals(TransactionType.INCOME, result.get(0).type());
        assertEquals(TransactionType.EXPENSE, result.get(1).type());
    }

    @Test
    void skipsInvalidItemsAndHandlesCodeFencesAndFallbackModel() throws Exception {
        mockResponseBody = wrap("```json\n[{\"description\":\"OK\",\"amount\":10,\"type\":\"EXPENSE\"},"
                + "{}, {\"description\":\"  \",\"amount\":1,\"type\":\"INCOME\"},"
                + "{\"description\":\"NoAmount\",\"type\":\"INCOME\"},"
                + "{\"description\":\"NoType\",\"amount\":5},"
                + "{\"description\":\"Negatif\",\"amount\":-5,\"type\":\"INCOME\"},"
                + "{\"description\":\"BadType\",\"amount\":5,\"type\":\"lain\"}]\n```");

        OpenAiFinanceService service = new OpenAiFinanceService(serverUrl + "/", "valid-key", "   ");
        List<AiGeneratedTransaction> result = service.generateTransactions("catatan");
        assertEquals(1, result.size());
        assertEquals("OK", result.get(0).description());
    }

    @Test
    void handlesCodeFenceWithoutNewline() throws Exception {
        mockResponseBody = wrap("```[{\"description\":\"A\",\"amount\":1,\"type\":\"INCOME\"}]```");
        OpenAiFinanceService service = new OpenAiFinanceService(serverUrl, "valid-key", "model");
        assertEquals(1, service.generateTransactions("x").size());

        mockResponseBody = wrap("```[{\"description\":\"B\",\"amount\":1,\"type\":\"INCOME\"}]");
        assertEquals(1, service.generateTransactions("x").size());
    }

    @Test
    void handlesEndpointAlreadyEndingWithChatCompletions() throws Exception {
        mockResponseBody = wrap("[{\"description\":\"A\",\"amount\":1,\"type\":\"INCOME\"}]");
        OpenAiFinanceService service = new OpenAiFinanceService(serverUrl + "/chat/completions", "valid-key", null);
        assertEquals(1, service.generateTransactions("x").size());
    }

    @Test
    void rejectsInvalidInputs() {
        OpenAiFinanceService service = new OpenAiFinanceService("http://localhost", "valid-key", "model");
        assertThrows(ValidationException.class, () -> service.generateTransactions(null));
        assertThrows(ValidationException.class, () -> service.generateTransactions("   "));
        assertThrows(ValidationException.class,
                () -> new OpenAiFinanceService(null, "k", "m").generateTransactions("p"));
        assertThrows(ValidationException.class,
                () -> new OpenAiFinanceService("   ", "k", "m").generateTransactions("p"));
        assertThrows(ValidationException.class,
                () -> new OpenAiFinanceService("http://localhost", null, "m").generateTransactions("p"));
        assertThrows(ValidationException.class,
                () -> new OpenAiFinanceService("http://localhost", "   ", "m").generateTransactions("p"));
    }

    @Test
    void throwsOnHttpError() {
        mockResponseCode = 500;
        mockResponseBody = "Internal Server Error";
        OpenAiFinanceService service = new OpenAiFinanceService(serverUrl, "valid-key", "model");
        assertThrows(DomainException.class, () -> service.generateTransactions("x"));
    }

    @Test
    void throwsOnMalformedResponses() {
        OpenAiFinanceService service = new OpenAiFinanceService(serverUrl, "valid-key", "model");

        for (String body : new String[]{
                "{}",
                "{\"choices\": []}",
                "{\"choices\": [{}]}",
                "{\"choices\": [{\"message\": {}}]}",
                wrap("{\"single\": 1}"),
                wrap("[{\"description\":\"\",\"amount\":1,\"type\":\"INCOME\"}]"),
                wrap("invalid json syntax")
        }) {
            mockResponseBody = body;
            assertThrows(DomainException.class, () -> service.generateTransactions("x"), body);
        }
    }

    @Test
    void handlesHttpClientExceptions() throws Exception {
        HttpClient mockClient = mock(HttpClient.class);
        when(mockClient.send(any(HttpRequest.class), any())).thenThrow(new IOException("Connection refused"));
        OpenAiFinanceService service =
                new OpenAiFinanceService("http://localhost:1234", "key", "model", mockClient, new ObjectMapper());
        assertThrows(DomainException.class, () -> service.generateTransactions("x"));

        when(mockClient.send(any(HttpRequest.class), any())).thenThrow(new InterruptedException("Interrupted"));
        assertThrows(DomainException.class, () -> service.generateTransactions("x"));
        Thread.interrupted(); // bersihkan flag interrupt
    }

    @Test
    void handlesSerializationError() {
        ObjectMapper mockMapper = mock(ObjectMapper.class);
        when(mockMapper.writeValueAsString(any())).thenThrow(new RuntimeException("Serialization failure"));
        OpenAiFinanceService service =
                new OpenAiFinanceService("http://localhost:1234", "key", "model", HttpClient.newHttpClient(), mockMapper);
        assertThrows(DomainException.class, () -> service.generateTransactions("x"));
    }
}
