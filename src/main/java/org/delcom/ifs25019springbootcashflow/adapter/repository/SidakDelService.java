package org.delcom.ifs25019springbootcashflow.adapter.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

/** Layanan penyimpanan SidakDel. Demerit individu dan kamar disimpan terpisah. */
@Service
public class SidakDelService {
    private final JdbcTemplate jdbc;

    public SidakDelService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        initialize();
    }

    private void initialize() {
        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS sidak_violations (
              id BIGSERIAL PRIMARY KEY, target_type VARCHAR(20) NOT NULL,
              target_name VARCHAR(120) NOT NULL, student_username VARCHAR(80),
              category VARCHAR(100) NOT NULL, description TEXT NOT NULL,
              status VARCHAR(40) NOT NULL, created_by VARCHAR(80) NOT NULL,
              created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP)
            """);
        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS sidak_status_history (
              id BIGSERIAL PRIMARY KEY, violation_id BIGINT NOT NULL REFERENCES sidak_violations(id),
              old_status VARCHAR(40), new_status VARCHAR(40) NOT NULL, reason TEXT NOT NULL,
              changed_by VARCHAR(80) NOT NULL, changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP)
            """);
        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS sidak_inspections (
              id BIGSERIAL PRIMARY KEY, room_name VARCHAR(100) NOT NULL,
              cleanliness VARCHAR(30) NOT NULL, notes TEXT, inspector VARCHAR(80) NOT NULL,
              inspected_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP)
            """);
        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS sidak_canteen_reports (
              id BIGSERIAL PRIMARY KEY, category VARCHAR(100) NOT NULL, description TEXT NOT NULL,
              location VARCHAR(100), follow_up VARCHAR(30) NOT NULL DEFAULT 'BARU',
              reporter VARCHAR(80) NOT NULL, reported_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP)
            """);
        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS sidak_appeals (
              id BIGSERIAL PRIMARY KEY, student_username VARCHAR(80) NOT NULL,
              violation_id BIGINT, message TEXT NOT NULL, status VARCHAR(30) NOT NULL DEFAULT 'MENUNGGU',
              response TEXT, created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP)
            """);
    }

    public record Violation(long id, String targetType, String targetName, String category,
                            String description, String status, String createdBy, LocalDateTime createdAt) {}
    public record Inspection(long id, String roomName, String cleanliness, String notes,
                             String inspector, LocalDateTime inspectedAt) {}
    public record Appeal(long id, String studentUsername, Long violationId, String message,
                         String status, String response, LocalDateTime createdAt) {}
    public record History(long id, long violationId, String oldStatus, String newStatus,
                          String reason, String changedBy, LocalDateTime changedAt) {}
    public record CanteenReport(long id, String category, String description, String location,
                                String followUp, String reporter, LocalDateTime reportedAt) {}

    public int countViolations() { return jdbc.queryForObject("SELECT COUNT(*) FROM sidak_violations", Integer.class); }
    public int countYellowRed() { return jdbc.queryForObject("SELECT COUNT(*) FROM sidak_violations WHERE status IN ('DEMERIT KUNING','DEMERIT MERAH')", Integer.class); }
    public int countInspections() { return jdbc.queryForObject("SELECT COUNT(*) FROM sidak_inspections", Integer.class); }
    public int countAppeals() { return jdbc.queryForObject("SELECT COUNT(*) FROM sidak_appeals WHERE status='MENUNGGU'", Integer.class); }

    public List<Violation> violations(boolean supervisor, String username) {
        String sql = "SELECT id,target_type,target_name,category,description,status,created_by,created_at FROM sidak_violations " +
                (supervisor ? "" : "WHERE student_username=? ") + "ORDER BY created_at DESC LIMIT 300";
        return supervisor ? jdbc.query(sql, (r,n) -> violation(r.getLong(1),r.getString(2),r.getString(3),r.getString(4),r.getString(5),r.getString(6),r.getString(7),r.getTimestamp(8)))
                : jdbc.query(sql, (r,n) -> violation(r.getLong(1),r.getString(2),r.getString(3),r.getString(4),r.getString(5),r.getString(6),r.getString(7),r.getTimestamp(8)), username);
    }

    private Violation violation(long id,String type,String target,String category,String desc,String status,String by,Timestamp at) {
        return new Violation(id,type,target,category,desc,status,by,at.toLocalDateTime());
    }

    public String addViolation(String type, String target, String studentUsername, String category, String description, String actor) {
        int previous = "INDIVIDU".equals(type)
                ? jdbc.queryForObject("SELECT COUNT(*) FROM sidak_violations WHERE target_type='INDIVIDU' AND student_username=? AND category=?", Integer.class, studentUsername, category)
                : jdbc.queryForObject("SELECT COUNT(*) FROM sidak_violations WHERE target_type='KAMAR' AND target_name=? AND category=?", Integer.class, target, category);
        String status = switch (previous) { case 0 -> "PERINGATAN 1"; case 1 -> "PERINGATAN 2"; case 2 -> "DEMERIT KUNING"; default -> "DEMERIT MERAH"; };
        jdbc.update("INSERT INTO sidak_violations(target_type,target_name,student_username,category,description,status,created_by) VALUES(?,?,?,?,?,?,?)",
                type,target, "INDIVIDU".equals(type) ? studentUsername : null, category,description,status,actor);
        return status;
    }

    public void addInspection(String room, String cleanliness, String notes, String inspector) {
        jdbc.update("INSERT INTO sidak_inspections(room_name,cleanliness,notes,inspector) VALUES(?,?,?,?)",room,cleanliness,notes,inspector);
    }

    public List<Inspection> inspections() {
        return jdbc.query("SELECT id,room_name,cleanliness,notes,inspector,inspected_at FROM sidak_inspections ORDER BY inspected_at DESC LIMIT 200",
                (r,n) -> new Inspection(r.getLong(1),r.getString(2),r.getString(3),r.getString(4),r.getString(5),r.getTimestamp(6).toLocalDateTime()));
    }

    public void addCanteenReport(String category, String description, String location, String reporter) {
        jdbc.update("INSERT INTO sidak_canteen_reports(category,description,location,reporter) VALUES(?,?,?,?)",category,description,location,reporter);
    }
    public List<CanteenReport> canteenReports() {
        return jdbc.query("SELECT id,category,description,location,follow_up,reporter,reported_at FROM sidak_canteen_reports ORDER BY reported_at DESC LIMIT 200",
                (r,n)->new CanteenReport(r.getLong(1),r.getString(2),r.getString(3),r.getString(4),r.getString(5),r.getString(6),r.getTimestamp(7).toLocalDateTime()));
    }
    public void updateCanteenReport(long id, String followUp) {
        jdbc.update("UPDATE sidak_canteen_reports SET follow_up=? WHERE id=?",followUp,id);
    }

    public void addAppeal(String username, Long violationId, String message) {
        if (violationId != null) {
            int owned = jdbc.queryForObject("SELECT COUNT(*) FROM sidak_violations WHERE id=? AND target_type='INDIVIDU' AND student_username=?", Integer.class, violationId, username);
            if (owned == 0) throw new IllegalArgumentException("ID pelanggaran tidak ditemukan pada catatan akun Anda.");
        }
        jdbc.update("INSERT INTO sidak_appeals(student_username,violation_id,message) VALUES(?,?,?)",username,violationId,message);
    }
    public List<Appeal> appeals(boolean supervisor, String username) {
        String sql = "SELECT id,student_username,violation_id,message,status,response,created_at FROM sidak_appeals " +
                (supervisor ? "" : "WHERE student_username=? ") + "ORDER BY created_at DESC LIMIT 200";
        return supervisor ? jdbc.query(sql,(r,n)->new Appeal(r.getLong(1),r.getString(2),(Long)r.getObject(3),r.getString(4),r.getString(5),r.getString(6),r.getTimestamp(7).toLocalDateTime()))
                : jdbc.query(sql,(r,n)->new Appeal(r.getLong(1),r.getString(2),(Long)r.getObject(3),r.getString(4),r.getString(5),r.getString(6),r.getTimestamp(7).toLocalDateTime()),username);
    }
    public void reviewAppeal(long id, String status, String response) {
        jdbc.update("UPDATE sidak_appeals SET status=?,response=? WHERE id=?",status,response,id);
    }
    public void changeStatus(long violationId, String newStatus, String reason, String actor) {
        String old = jdbc.queryForObject("SELECT status FROM sidak_violations WHERE id=?",String.class,violationId);
        jdbc.update("UPDATE sidak_violations SET status=? WHERE id=?",newStatus,violationId);
        jdbc.update("INSERT INTO sidak_status_history(violation_id,old_status,new_status,reason,changed_by) VALUES(?,?,?,?,?)",violationId,old,newStatus,reason,actor);
    }
    public List<History> history(long violationId) {
        return jdbc.query("SELECT id,violation_id,old_status,new_status,reason,changed_by,changed_at FROM sidak_status_history WHERE violation_id=? ORDER BY changed_at DESC",
                (r,n)->new History(r.getLong(1),r.getLong(2),r.getString(3),r.getString(4),r.getString(5),r.getString(6),r.getTimestamp(7).toLocalDateTime()),violationId);
    }
    public List<String> analysis() {
        int individual = jdbc.queryForObject("SELECT COUNT(*) FROM sidak_violations WHERE target_type='INDIVIDU'",Integer.class);
        int room = jdbc.queryForObject("SELECT COUNT(*) FROM sidak_violations WHERE target_type='KAMAR'",Integer.class);
        List<String> common = jdbc.query("SELECT category || ' (' || CAST(COUNT(*) AS VARCHAR) || ')' FROM sidak_violations GROUP BY category ORDER BY COUNT(*) DESC LIMIT 5",(r,n)->r.getString(1));
        return List.of("Pelanggaran individu: " + individual,"Pelanggaran kamar: " + room,
                "Kategori yang sering muncul: " + (common.isEmpty() ? "belum ada data" : String.join(", ",common)));
    }
}
