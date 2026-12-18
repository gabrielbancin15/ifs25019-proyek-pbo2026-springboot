package org.delcom.ifs25019springbootcashflow.adapter.ai;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/** Asisten SidakDel dengan fallback lokal jika endpoint AI belum dikonfigurasi. */
public class SidakDelAiService {
    private static final String CONTENT = "content";
    private final String endpoint;
    private final String apiKey;
    private final String model;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final ObjectMapper mapper = new ObjectMapper();

    public SidakDelAiService(String endpoint, String apiKey, String model) {
        this.endpoint = endpoint == null ? "" : endpoint.trim();
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = model == null || model.isBlank() ? "gpt-4o-mini" : model.trim();
    }

    public String answer(String question) {
        String system = "Anda adalah asisten informasi SidakDel. Gunakan hanya kebijakan berikut: pelanggaran pertama pada target dan kategori yang sama mendapat Peringatan 1; kedua Peringatan 2; ketiga Demerit Kuning; berikutnya Demerit Merah. Demerit individu dan kamar terpisah. Pelanggaran kamar tidak otomatis dibebankan kepada seluruh penghuni. Pembina Asrama berwenang mengevaluasi dan mengubah status dengan alasan tercatat. Mahasiswa dapat mengajukan banding untuk catatan individunya. Jangan mengarang peraturan rinci yang tidak diberikan. Jika pertanyaan memerlukan aturan resmi yang belum tersedia, arahkan pengguna memeriksa buku peraturan atau bertanya kepada Pembina Asrama. Jangan mengambil keputusan atau menetapkan demerit. Jawab singkat dalam bahasa Indonesia.";
        String response = call(system, question);
        return response == null ? localAnswer(question) : response;
    }

    public String analyze(List<String> aggregateFacts) {
        String facts = String.join("\n", aggregateFacts);
        String system = "Anda adalah analis data SidakDel. Analisis hanya angka dan kategori agregat yang diberikan. Jangan menebak identitas mahasiswa, penyebab, atau fakta yang tidak ada di data. Berikan ringkasan singkat, pola yang terlihat, keterbatasan data, dan saran pencegahan umum. AI hanya memberi rekomendasi; keputusan tetap pada Pembina Asrama. Gunakan bahasa Indonesia.";
        String response = call(system, "Analisis ringkasan agregat berikut:\n" + facts);
        return response == null ? "Analisis AI eksternal belum aktif. Ringkasan data saat ini:\n" + facts : response;
    }

    private String call(String system, String userMessage) {
        if (endpoint.isBlank() || apiKey.isBlank() || "key".equalsIgnoreCase(apiKey)) return null;
        try {
            String url = endpoint.endsWith("/") ? endpoint.substring(0, endpoint.length() - 1) : endpoint;
            if (!url.endsWith("/chat/completions")) url += "/chat/completions";
            String body = mapper.writeValueAsString(Map.of("model", model, "messages", List.of(
                    Map.of("role", "system", CONTENT, system), Map.of("role", "user", CONTENT, userMessage)), "temperature", 0.2));
            HttpRequest request = HttpRequest.newBuilder().uri(URI.create(url)).timeout(Duration.ofSeconds(35))
                    .header("Content-Type", "application/json").header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(body)).build();
            HttpResponse<String> result = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (result.statusCode() < 200 || result.statusCode() >= 300) return null;
            JsonNode content = mapper.readTree(result.body()).path("choices").path(0).path("message").path(CONTENT);
            return content.isMissingNode() || content.isNull() || content.asText().isBlank() ? null : content.asText().trim();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        } catch (Exception ignored) {
            return null;
        }
    }

    private String localAnswer(String raw) {
        String q = raw == null ? "" : raw.toLowerCase();
        if (q.contains("banding") || q.contains("pengaduan")) return "Buka menu Pengaduan & Banding, tuliskan alasan dengan jelas, dan sertakan ID pelanggaran individu jika tersedia. Pembina Asrama akan meninjau pengajuan tersebut.";
        if (q.contains("kuning") || q.contains("merah") || q.contains("peringatan") || q.contains("demerit")) return "Tahapan SidakDel: pelanggaran pertama = Peringatan 1, kedua = Peringatan 2, ketiga = Demerit Kuning, dan berikutnya = Demerit Merah. Hitungan mengikuti target dan kategori yang sama.";
        if (q.contains("kamar") || q.contains("individu")) return "Demerit kamar dan individu adalah catatan terpisah. Pelanggaran kamar tidak otomatis dibebankan kepada seluruh penghuni.";
        if (q.contains("inspeksi") || q.contains("bersih")) return "Hasil inspeksi kamar dicatat Pembina Asrama melalui menu Inspeksi Kamar. Catatan pemeriksaan disimpan untuk evaluasi.";
        return "Saya dapat menjelaskan tahapan demerit, perbedaan demerit individu dan kamar, inspeksi, serta proses banding. Untuk aturan rinci yang belum tercantum di sistem, silakan periksa peraturan resmi atau tanyakan kepada Pembina Asrama.";
    }
}
