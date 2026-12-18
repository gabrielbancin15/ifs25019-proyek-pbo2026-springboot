package org.delcom.ifs25019springbootcashflow.adapter.repository;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SidakDelServiceTest {

    private SidakDelService service;

    @BeforeEach
    void setUp() {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:sidakdel_" + System.nanoTime()
                + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE");
        dataSource.setUser("sa");
        dataSource.setPassword("");
        service = new SidakDelService(new JdbcTemplate(dataSource));
    }

    @Test
    void emptyStateAndFallbackAnalysis() {
        assertEquals(0, service.countViolations());
        assertEquals(0, service.countYellowRed());
        assertEquals(0, service.countInspections());
        assertEquals(0, service.countAppeals());
        assertTrue(service.violations(true, null).isEmpty());
        assertTrue(service.violations(false, "budi").isEmpty());
        assertTrue(service.inspections().isEmpty());
        assertTrue(service.canteenReports().isEmpty());
        assertTrue(service.appeals(true, null).isEmpty());
        assertTrue(service.appeals(false, "budi").isEmpty());
        assertTrue(service.history(999).isEmpty());

        List<String> analysis = service.analysis();
        assertEquals(3, analysis.size());
        assertEquals("Pelanggaran individu: 0", analysis.get(0));
        assertEquals("Pelanggaran kamar: 0", analysis.get(1));
        assertTrue(analysis.get(2).contains("belum ada data"));
    }

    @Test
    void violationEscalationAndFilters() {
        assertEquals("PERINGATAN 1", service.addViolation("INDIVIDU", "Budi", "budi", "Terlambat", "d", "admin"));
        assertEquals("PERINGATAN 2", service.addViolation("INDIVIDU", "Budi", "budi", "Terlambat", "d", "admin"));
        assertEquals("DEMERIT KUNING", service.addViolation("INDIVIDU", "Budi", "budi", "Terlambat", "d", "admin"));
        assertEquals("DEMERIT MERAH", service.addViolation("INDIVIDU", "Budi", "budi", "Terlambat", "d", "admin"));
        assertEquals("PERINGATAN 1", service.addViolation("KAMAR", "A101", null, "Kotor", "d", "admin"));

        assertEquals(5, service.countViolations());
        assertEquals(2, service.countYellowRed());
        assertEquals(4, service.violations(false, "budi").size());
        assertTrue(service.violations(false, "lain").isEmpty());
        assertEquals(5, service.violations(true, null).size());
        assertTrue(service.violations(false, "budi").stream()
                .anyMatch(v -> "DEMERIT MERAH".equals(v.status())));

        List<String> analysis = service.analysis();
        assertEquals("Pelanggaran individu: 4", analysis.get(0));
        assertEquals("Pelanggaran kamar: 1", analysis.get(1));
        assertTrue(analysis.get(2).contains("Terlambat (4)"));
    }

    @Test
    void inspectionsAndCanteenReports() {
        service.addInspection("A101", "BAIK", "bersih", "pembina");
        assertEquals(1, service.countInspections());
        var inspections = service.inspections();
        assertEquals(1, inspections.size());
        assertEquals("A101", inspections.get(0).roomName());
        assertEquals("BAIK", inspections.get(0).cleanliness());
        assertEquals("bersih", inspections.get(0).notes());
        assertEquals("pembina", inspections.get(0).inspector());
        assertNotNull(inspections.get(0).inspectedAt());

        service.addCanteenReport("Kebersihan", "meja kotor", "Kantin", "budi");
        var reports = service.canteenReports();
        assertEquals(1, reports.size());
        assertEquals("BARU", reports.get(0).followUp());
        long reportId = reports.get(0).id();
        service.updateCanteenReport(reportId, "SELESAI");
        assertEquals("SELESAI", service.canteenReports().get(0).followUp());
    }

    @Test
    void appealsAndStatusHistory() {
        service.addViolation("INDIVIDU", "Budi", "budi", "Terlambat", "d", "admin");
        long violationId = service.violations(true, null).get(0).id();

        service.addAppeal("budi", null, "tanpa ID pelanggaran");
        service.addAppeal("budi", violationId, "minta ditinjau");
        assertEquals(2, service.countAppeals());
        assertEquals(2, service.appeals(true, null).size());
        assertEquals(2, service.appeals(false, "budi").size());
        assertTrue(service.appeals(false, "lain").isEmpty());

        var appeal = service.appeals(false, "budi").stream()
                .filter(a -> a.violationId() != null).findFirst().orElseThrow();
        assertEquals(violationId, appeal.violationId().longValue());
        assertNull(service.appeals(false, "budi").stream()
                .filter(a -> a.violationId() == null).findFirst().orElseThrow().violationId());

        service.reviewAppeal(appeal.id(), "DISETUJUI", "ditinjau");
        assertEquals("DISETUJUI", service.appeals(false, "budi").stream()
                .filter(a -> a.id() == appeal.id()).findFirst().orElseThrow().status());

        assertThrows(IllegalArgumentException.class,
                () -> service.addAppeal("lain", violationId, "salah akun"));

        service.changeStatus(violationId, "DEMERIT KUNING", "evaluasi pembina", "pembina");
        assertEquals("DEMERIT KUNING", service.violations(true, null).get(0).status());
        assertEquals(1, service.countYellowRed());

        var history = service.history(violationId);
        assertEquals(1, history.size());
        assertEquals("PERINGATAN 1", history.get(0).oldStatus());
        assertEquals("DEMERIT KUNING", history.get(0).newStatus());
        assertEquals("evaluasi pembina", history.get(0).reason());
        assertEquals("pembina", history.get(0).changedBy());
        assertNotNull(history.get(0).changedAt());
    }
}
