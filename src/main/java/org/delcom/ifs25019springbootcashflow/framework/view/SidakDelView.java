package org.delcom.ifs25019springbootcashflow.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25019springbootcashflow.adapter.repository.SidakDelService;
import org.delcom.ifs25019springbootcashflow.adapter.ai.SidakDelAiService;
import org.delcom.ifs25019springbootcashflow.domain.entity.User;
import org.delcom.ifs25019springbootcashflow.domain.repository.IUserRepository;
import org.delcom.ifs25019springbootcashflow.framework.auth.AuthSession;

import java.time.format.DateTimeFormatter;
import java.util.List;

@Route(value = "", layout = MainLayout.class)
@PageTitle("SidakDel | Dashboard")
public class SidakDelView extends VerticalLayout {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");
    private final SidakDelService service;
    private final SidakDelAiService aiService;
    private final User user;
    private final boolean supervisor;
    private final VerticalLayout content = new VerticalLayout();

    public SidakDelView(SidakDelService service, SidakDelAiService aiService, IUserRepository users) {
        this.service = service;
        this.aiService = aiService;
        this.user = AuthSession.currentUser(users).orElseThrow();
        this.supervisor = user.isAdmin();
        setSizeFull(); setPadding(false); setSpacing(false);
        getStyle().set("background", "#F4F8FC").set("padding", "1.25rem").set("box-sizing", "border-box");

        H1 title = new H1("Dashboard SidakDel");
        title.getStyle().set("font-size", "1.65rem").set("color", "#102A43").set("margin", "0");
        Paragraph subtitle = new Paragraph(supervisor
                ? "Pusat pemantauan kedisiplinan, kebersihan asrama, dan ketertiban kantin."
                : "Pantau catatan pelanggaran dan perkembangan kedisiplinanmu.");
        subtitle.getStyle().set("color", "#627D98").set("margin", "0 0 1rem 0");

        Tab overview = new Tab("Ringkasan");
        Tab violations = new Tab(supervisor ? "Demerit & Pelanggaran" : "Demerit Saya");
        Tab inspections = new Tab("Inspeksi Kamar");
        Tab canteen = new Tab("Pengawasan Kantin");
        Tab appeals = new Tab("Pengaduan & Banding");
        Tab ai = new Tab("SidakDel AI");
        Tabs tabs = new Tabs(overview, violations, inspections, canteen, appeals, ai);
        tabs.setWidthFull();
        inspections.setVisible(supervisor);
        canteen.setVisible(supervisor);
        tabs.addSelectedChangeListener(e -> showTab(tabs.getSelectedTab()));

        content.setPadding(false); content.setSpacing(false); content.setWidthFull();
        content.getStyle().set("padding-top", "1rem");
        add(title, subtitle, tabs, content);
        expand(content);
        showTab(overview);
    }

    private void showTab(Tab tab) {
        content.removeAll();
        if (tab.getLabel().equals("Ringkasan")) content.add(buildOverview());
        else if (tab.getLabel().startsWith("Demerit")) content.add(buildViolations());
        else if (tab.getLabel().equals("Inspeksi Kamar")) content.add(buildInspections());
        else if (tab.getLabel().equals("Pengawasan Kantin")) content.add(buildCanteen());
        else if (tab.getLabel().equals("Pengaduan & Banding")) content.add(buildAppeals());
        else content.add(buildAiCenter());
    }


    private VerticalLayout buildOverview() {
        VerticalLayout root = new VerticalLayout(); root.setPadding(false); root.setSpacing(true);
        if (supervisor) {
            HorizontalLayout cards = new HorizontalLayout(
                    metric("Total Pelanggaran", String.valueOf(service.countViolations()), "#E8F1FF"),
                    metric("Demerit Kuning/Merah", String.valueOf(service.countYellowRed()), "#FFF4E5"),
                    metric("Inspeksi Tercatat", String.valueOf(service.countInspections()), "#E8F8F1"),
                    metric("Banding Menunggu", String.valueOf(service.countAppeals()), "#F2ECFF"));
            cards.setWidthFull(); cards.getStyle().set("flex-wrap", "wrap");
            root.add(cards);
            H2 welcome = new H2("Selamat datang, " + displayName());
            welcome.getStyle().set("color", "#163A5F").set("font-size", "1.2rem");
            root.add(welcome, infoPanel("Alur demerit", "Pelanggaran pertama: Peringatan 1 · Kedua: Peringatan 2 · Ketiga: Demerit Kuning · Berikutnya: Demerit Merah. Penghitungan dilakukan untuk target dan kategori pelanggaran yang sama."),
                    infoPanel("Catatan penting", "Demerit individu dan demerit kamar dicatat terpisah. Perubahan status hanya dilakukan Pembina Asrama melalui evaluasi dan seluruh riwayat tetap disimpan."));
        } else {
            root.add(metric("Catatan pelanggaran saya", String.valueOf(service.violations(false,user.getUsername()).size()), "#E8F1FF"),
                    infoPanel("Selamat datang, " + displayName(), "Gunakan menu Demerit Saya untuk melihat catatan yang terkait dengan akunmu. Jika terdapat hal yang perlu diklarifikasi, ajukan banding melalui menu Pengaduan & Banding."));
        }
        return root;
    }

    private Div metric(String label, String value, String color) {
        H2 number = new H2(value); number.getStyle().set("font-size", "1.8rem").set("margin", "0.4rem 0 0").set("color", "#123B5D");
        Span caption = new Span(label); caption.getStyle().set("font-size", ".85rem").set("color", "#52677B");
        Div card = new Div(caption, number); card.getStyle().set("background", color).set("border", "1px solid #D8E5F2")
                .set("border-radius", "14px").set("padding", "1rem 1.1rem").set("min-width", "180px").set("flex", "1");
        return card;
    }

    private Div infoPanel(String heading, String text) {
        H3 h = new H3(heading); h.getStyle().set("margin", "0 0 .35rem").set("font-size", "1rem").set("color", "#163A5F");
        Paragraph p = new Paragraph(text); p.getStyle().set("margin", "0").set("color", "#52677B").set("line-height", "1.6");
        Div panel = new Div(h,p); panel.getStyle().set("background", "white").set("border", "1px solid #DFE8F1")
                .set("border-radius", "14px").set("padding", "1rem 1.15rem");
        return panel;
    }

    private VerticalLayout buildViolations() {
        VerticalLayout root = new VerticalLayout(); root.setPadding(false); root.setSpacing(true);
        H2 heading = new H2(supervisor ? "Daftar Demerit Individu dan Kamar" : "Riwayat Demerit Saya");
        heading.getStyle().set("font-size", "1.15rem").set("color", "#163A5F").set("margin", "0");
        if (supervisor) {
            Button add = primaryButton("+ Catat Pelanggaran"); add.addClickListener(e -> openViolationDialog());
            root.add(new HorizontalLayout(heading, add));
        } else root.add(heading);
        Grid<SidakDelService.Violation> grid = new Grid<>(); grid.setWidthFull(); grid.setAllRowsVisible(true);
        grid.addColumn(SidakDelService.Violation::id).setHeader("ID").setAutoWidth(true);
        grid.addColumn(v -> "INDIVIDU".equals(v.targetType()) ? "Individu" : "Kamar").setHeader("Jenis").setAutoWidth(true);
        grid.addColumn(SidakDelService.Violation::targetName).setHeader("Mahasiswa / Kamar").setAutoWidth(true);
        grid.addColumn(SidakDelService.Violation::category).setHeader("Kategori").setAutoWidth(true);
        grid.addColumn(SidakDelService.Violation::description).setHeader("Keterangan").setFlexGrow(1);
        grid.addColumn(SidakDelService.Violation::status).setHeader("Status").setAutoWidth(true);
        grid.addColumn(v -> v.createdAt().format(DATE)).setHeader("Tanggal").setAutoWidth(true);
        if (supervisor) grid.addComponentColumn(v -> {
            Button evaluate = new Button("Evaluasi", e -> openEvaluation(v)); evaluate.addThemeVariants(ButtonVariant.LUMO_SMALL);
            Button history = new Button("Riwayat", e -> openHistory(v)); history.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_TERTIARY);
            return new HorizontalLayout(evaluate, history);
        }).setHeader("Tindakan").setAutoWidth(true);
        grid.setItems(service.violations(supervisor,user.getUsername()));
        root.add(grid);
        root.add(infoPanel("Pemisahan data", "Catatan kamar tidak otomatis dibebankan kepada setiap penghuni. Catatan individu hanya dibuat apabila tanggung jawab individu telah dinilai oleh Pembina Asrama."));
        return root;
    }

    private void openViolationDialog() {
        Dialog dialog = new Dialog(); dialog.setHeaderTitle("Catat Pelanggaran Baru"); dialog.setWidth("min(560px, 95vw)");
        Select<String> type = new Select<>(); type.setLabel("Jenis demerit"); type.setItems("INDIVIDU","KAMAR"); type.setValue("INDIVIDU"); type.setWidthFull();
        TextField target = new TextField("Nama mahasiswa atau kode kamar"); target.setWidthFull();
        TextField username = new TextField("Username mahasiswa (untuk demerit individu)"); username.setWidthFull();
        TextField category = new TextField("Kategori pelanggaran"); category.setPlaceholder("Contoh: Kebersihan kamar"); category.setWidthFull();
        TextArea desc = new TextArea("Keterangan / bukti pendukung"); desc.setWidthFull(); desc.setMinHeight("100px");
        type.addValueChangeListener(e -> { username.setVisible("INDIVIDU".equals(e.getValue())); target.setLabel("INDIVIDU".equals(e.getValue()) ? "Nama mahasiswa" : "Kode kamar"); });
        Button save = primaryButton("Simpan pelanggaran"); save.addClickListener(e -> {
            if (target.isEmpty() || category.isEmpty() || desc.isEmpty() || ("INDIVIDU".equals(type.getValue()) && username.isEmpty())) { notify("Lengkapi semua data wajib.", true); return; }
            try { String status = service.addViolation(type.getValue(),target.getValue().trim(),username.getValue().trim(),category.getValue().trim(),desc.getValue().trim(),user.getUsername());
                dialog.close(); notify("Pelanggaran tersimpan: " + status,false); refreshCurrent();
            } catch (Exception ex) { notify("Gagal menyimpan: " + ex.getMessage(),true); }
        });
        Button cancel = new Button("Batal", e -> dialog.close()); dialog.add(type,target,username,category,desc); dialog.getFooter().add(cancel,save); dialog.open();
    }

    private void openEvaluation(SidakDelService.Violation violation) {
        Dialog dialog = new Dialog(); dialog.setHeaderTitle("Evaluasi Status #" + violation.id());
        Select<String> status = new Select<>(); status.setLabel("Status baru"); status.setItems("NORMAL","PERINGATAN 1","PERINGATAN 2","DEMERIT KUNING","DEMERIT MERAH"); status.setValue("NORMAL"); status.setWidthFull();
        TextArea reason = new TextArea("Alasan evaluasi"); reason.setWidthFull(); reason.setMinHeight("100px");
        Button save = primaryButton("Simpan evaluasi"); save.addClickListener(e -> {
            if (reason.isEmpty()) { notify("Alasan evaluasi wajib diisi.",true); return; }
            try { service.changeStatus(violation.id(),status.getValue(),reason.getValue().trim(),user.getUsername()); dialog.close(); notify("Status diperbarui. Riwayat lama tetap tersimpan.",false); refreshCurrent(); }
            catch (Exception ex) { notify("Gagal memperbarui status: " + ex.getMessage(),true); }
        });
        dialog.add(new Paragraph("Status saat ini: " + violation.status()),status,reason); dialog.getFooter().add(new Button("Batal",e->dialog.close()),save); dialog.open();
    }

    private void openHistory(SidakDelService.Violation violation) {
        Dialog dialog = new Dialog(); dialog.setHeaderTitle("Riwayat status pelanggaran #" + violation.id()); dialog.setWidth("min(680px, 95vw)");
        Grid<SidakDelService.History> historyGrid = new Grid<>(); historyGrid.setWidthFull(); historyGrid.setAllRowsVisible(true);
        historyGrid.addColumn(h -> h.oldStatus()==null ? "-" : h.oldStatus()).setHeader("Status lama");
        historyGrid.addColumn(SidakDelService.History::newStatus).setHeader("Status baru");
        historyGrid.addColumn(SidakDelService.History::reason).setHeader("Alasan evaluasi");
        historyGrid.addColumn(SidakDelService.History::changedBy).setHeader("Diubah oleh");
        historyGrid.addColumn(h -> h.changedAt().format(DATE)).setHeader("Waktu");
        historyGrid.setItems(service.history(violation.id()));
        dialog.add(new Paragraph("Status saat ini: " + violation.status()), historyGrid);
        dialog.getFooter().add(new Button("Tutup", e -> dialog.close())); dialog.open();
    }

    private VerticalLayout buildInspections() {
        VerticalLayout root = new VerticalLayout(); root.setPadding(false); root.setSpacing(true);
        H2 heading = new H2("Inspeksi Kebersihan Kamar"); heading.getStyle().set("font-size","1.15rem").set("margin","0");
        TextField room = new TextField("Kode kamar"); Select<String> condition = new Select<>(); condition.setLabel("Hasil inspeksi"); condition.setItems("Bersih","Cukup","Perlu Perbaikan"); condition.setValue("Bersih");
        TextArea notes = new TextArea("Catatan inspeksi"); notes.setWidth("100%"); notes.setMinHeight("80px");
        Button save = primaryButton("Simpan inspeksi"); save.addClickListener(e -> { if(room.isEmpty()) {notify("Kode kamar wajib diisi.",true);return;} service.addInspection(room.getValue().trim(),condition.getValue(),notes.getValue(),user.getUsername()); room.clear(); notes.clear(); notify("Hasil inspeksi tersimpan.",false); refreshCurrent(); });
        HorizontalLayout form = new HorizontalLayout(room,condition); form.setWidthFull(); form.setFlexGrow(1,room);
        Grid<SidakDelService.Inspection> grid = new Grid<>(); grid.setWidthFull(); grid.setAllRowsVisible(true);
        grid.addColumn(SidakDelService.Inspection::roomName).setHeader("Kamar"); grid.addColumn(SidakDelService.Inspection::cleanliness).setHeader("Kondisi");
        grid.addColumn(SidakDelService.Inspection::notes).setHeader("Catatan"); grid.addColumn(SidakDelService.Inspection::inspector).setHeader("Pemeriksa"); grid.addColumn(i->i.inspectedAt().format(DATE)).setHeader("Waktu");
        grid.setItems(service.inspections()); root.add(heading,form,notes,save,new H3("Riwayat inspeksi"),grid); return root;
    }

    private VerticalLayout buildCanteen() {
        VerticalLayout root = new VerticalLayout(); root.setPadding(false); root.setSpacing(true);
        H2 heading = new H2("Pengawasan Ketertiban Kantin"); heading.getStyle().set("font-size","1.15rem").set("margin","0");
        Select<String> category = new Select<>(); category.setLabel("Kategori laporan"); category.setItems("Kebersihan","Ketertiban antrean","Fasilitas","Sampah","Lainnya"); category.setValue("Kebersihan");
        TextField location = new TextField("Lokasi / area kantin"); location.setWidthFull();
        TextArea description = new TextArea("Temuan dan keterangan"); description.setWidthFull(); description.setMinHeight("85px");
        Button save = primaryButton("Simpan temuan"); save.addClickListener(e->{if(location.isEmpty()||description.isEmpty()){notify("Lokasi dan keterangan wajib diisi.",true);return;}service.addCanteenReport(category.getValue(),description.getValue(),location.getValue(),user.getUsername());location.clear();description.clear();notify("Temuan kantin tersimpan.",false);refreshCurrent();});
        Grid<SidakDelService.CanteenReport> grid = new Grid<>(); grid.setWidthFull(); grid.setAllRowsVisible(true);
        grid.addColumn(SidakDelService.CanteenReport::id).setHeader("ID"); grid.addColumn(SidakDelService.CanteenReport::category).setHeader("Kategori");
        grid.addColumn(SidakDelService.CanteenReport::location).setHeader("Lokasi"); grid.addColumn(SidakDelService.CanteenReport::description).setHeader("Temuan");
        grid.addColumn(SidakDelService.CanteenReport::followUp).setHeader("Tindak lanjut"); grid.addColumn(SidakDelService.CanteenReport::reporter).setHeader("Pelapor");
        grid.addComponentColumn(report->{ Select<String> state=new Select<>();state.setItems("BARU","DIPROSES","SELESAI");state.setValue(report.followUp());state.setWidth("125px");state.addValueChangeListener(e->{if(e.getValue()!=null&&!e.getValue().equals(report.followUp())){service.updateCanteenReport(report.id(),e.getValue());notify("Status tindak lanjut diperbarui.",false);}});return state;}).setHeader("Perbarui status");
        grid.setItems(service.canteenReports()); root.add(heading,category,location,description,save,new H3("Riwayat pengawasan"),grid); return root;
    }

    private VerticalLayout buildAppeals() {
        VerticalLayout root = new VerticalLayout(); root.setPadding(false); root.setSpacing(true);
        H2 heading = new H2("Pengaduan & Banding"); heading.getStyle().set("font-size","1.15rem").set("margin","0");
        if (!supervisor) {
            TextField id = new TextField("ID pelanggaran (opsional)"); id.setWidthFull();
            TextArea message = new TextArea("Alasan pengaduan / banding"); message.setWidthFull(); message.setMinHeight("110px");
            Button submit = primaryButton("Kirim banding"); submit.addClickListener(e -> { if(message.isEmpty()){notify("Tuliskan alasan banding terlebih dahulu.",true);return;} Long violationId=null; try {if(!id.isEmpty()) violationId=Long.parseLong(id.getValue());}catch(NumberFormatException ex){notify("ID pelanggaran harus berupa angka.",true);return;} try { service.addAppeal(user.getUsername(),violationId,message.getValue().trim()); message.clear();id.clear();notify("Banding berhasil dikirim.",false);refreshCurrent(); } catch (Exception ex) { notify(ex.getMessage(),true); } });
            root.add(heading,infoPanel("Hak mahasiswa", "Banding akan ditinjau Pembina Asrama. Sampaikan alasan secara jelas dan sertakan ID pelanggaran jika tersedia."),id,message,submit);
        } else root.add(heading);
        Grid<SidakDelService.Appeal> grid = new Grid<>(); grid.setWidthFull(); grid.setAllRowsVisible(true);
        grid.addColumn(SidakDelService.Appeal::id).setHeader("ID"); grid.addColumn(SidakDelService.Appeal::studentUsername).setHeader("Mahasiswa");
        grid.addColumn(a -> a.violationId()==null ? "-" : a.violationId().toString()).setHeader("ID Pelanggaran"); grid.addColumn(SidakDelService.Appeal::message).setHeader("Isi banding");
        grid.addColumn(SidakDelService.Appeal::status).setHeader("Status"); grid.addColumn(a->a.response()==null?"-":a.response()).setHeader("Tanggapan");
        if(supervisor) grid.addComponentColumn(a -> { Button review = new Button("Tinjau",e->reviewAppeal(a)); review.addThemeVariants(ButtonVariant.LUMO_SMALL); return review; }).setHeader("Tindakan");
        grid.setItems(service.appeals(supervisor,user.getUsername())); root.add(grid); return root;
    }

    private void reviewAppeal(SidakDelService.Appeal appeal) {
        Dialog d = new Dialog(); d.setHeaderTitle("Tinjau banding #"+appeal.id());
        Select<String> status = new Select<>(); status.setLabel("Keputusan"); status.setItems("DITERIMA","DITOLAK","PERLU KLARIFIKASI"); status.setValue("DITERIMA");
        TextArea response = new TextArea("Tanggapan Pembina Asrama"); response.setWidthFull();
        Button save = primaryButton("Simpan keputusan"); save.addClickListener(e->{if(response.isEmpty()){notify("Tanggapan wajib diisi.",true);return;}service.reviewAppeal(appeal.id(),status.getValue(),response.getValue());d.close();notify("Keputusan banding disimpan.",false);refreshCurrent();});
        d.add(new Paragraph(appeal.message()),status,response); d.getFooter().add(new Button("Batal",e->d.close()),save);d.open();
    }

    private VerticalLayout buildAiCenter() {
        VerticalLayout root = new VerticalLayout(); root.setPadding(false); root.setSpacing(true);
        H2 title = new H2("SidakDel AI"); title.getStyle().set("font-size","1.15rem").set("margin","0");
        root.add(infoPanel("Asisten aturan SidakDel", "Tanyakan aturan umum asrama, kebersihan kamar, tata tertib kantin, tahapan peringatan, atau proses banding. Jangan masukkan data pribadi atau informasi rahasia. Jawaban AI dibatasi pada panduan yang tersedia; keputusan demerit tetap menjadi kewenangan Pembina Asrama."));
        TextArea question = new TextArea("Tulis pertanyaanmu"); question.setWidthFull(); question.setMinHeight("75px");
        Div answer = new Div(new Span("Jawaban akan tampil di sini.")); answer.getStyle().set("background","white").set("border","1px solid #DFE8F1").set("border-radius","12px").set("padding","1rem").set("white-space","pre-wrap");
        Button ask = primaryButton("Tanyakan ke SidakDel AI"); ask.addClickListener(e->{ if(question.isEmpty()){notify("Masukkan pertanyaan terlebih dahulu.",true);return;} answer.removeAll(); answer.add(new Paragraph(aiService.answer(question.getValue()))); });
        root.add(title,question,ask,answer);
        if(supervisor){ H3 analysis = new H3("Analisis data pelanggaran"); analysis.getStyle().set("font-size","1rem"); VerticalLayout insights = new VerticalLayout(); insights.setPadding(false); for(String line:service.analysis()) insights.add(infoPanel("Data",line)); insights.add(infoPanel("Insight AI",aiService.analyze(service.analysis()))); root.add(analysis,insights,infoPanel("Batasan AI", "Analisis menggunakan ringkasan agregat, bukan identitas mahasiswa. Sistem tidak menerbitkan, menaikkan, atau menurunkan demerit secara otomatis. Periksa data dan lakukan evaluasi sebelum mengambil keputusan.")); }
        return root;
    }

    private String chatAnswer(String raw) {
        String q=raw.toLowerCase();
        if(q.contains("banding")||q.contains("pengaduan")) return "Untuk mengajukan banding, buka menu Pengaduan & Banding, tuliskan alasan dengan jelas, dan sertakan ID pelanggaran jika ada. Pembina Asrama akan meninjau dan memberikan tanggapan.";
        if(q.contains("kuning")||q.contains("merah")||q.contains("peringatan")||q.contains("demerit")) return "Tahapan yang digunakan SidakDel: pelanggaran pertama = Peringatan 1, kedua = Peringatan 2, ketiga = Demerit Kuning, dan pelanggaran berikutnya = Demerit Merah. Penghitungan mengikuti target dan kategori pelanggaran yang sama. Status dapat dievaluasi oleh Pembina Asrama dengan alasan yang tercatat.";
        if(q.contains("kamar")||q.contains("individu")) return "Demerit kamar dan demerit individu merupakan dua catatan terpisah. Pelanggaran kamar tidak otomatis dibebankan kepada semua penghuni. Catatan individu dibuat terpisah apabila tanggung jawab mahasiswa telah dinilai.";
        if(q.contains("kantin")) return "Untuk ketertiban kantin, ikuti tata tertib yang ditetapkan pengelola dan Pembina Asrama. Jika menemukan masalah, sampaikan melalui pengaduan agar dapat ditindaklanjuti. Rincian aturan kantin resmi perlu dimasukkan ke basis pengetahuan SidakDel.";
        if(q.contains("inspeksi")||q.contains("bersih")) return "Inspeksi kamar dicatat oleh Pembina Asrama melalui menu Inspeksi Kamar. Hasil pemeriksaan dan catatan disimpan sebagai riwayat agar evaluasi dapat dilakukan secara konsisten.";
        return "Saya dapat membantu menjelaskan tahapan demerit, perbedaan demerit individu dan kamar, inspeksi, serta proses banding. Untuk jawaban yang lebih spesifik, tanyakan salah satu topik tersebut. Pastikan keputusan resmi tetap mengacu pada peraturan asrama IT Del.";
    }

    private void refreshCurrent() { UI.getCurrent().getPage().reload(); }
    private String displayName(){return user.getFullName()==null||user.getFullName().isBlank()?user.getUsername():user.getFullName();}
    private Button primaryButton(String text){Button b=new Button(text);b.addThemeVariants(ButtonVariant.LUMO_PRIMARY);b.getStyle().set("background","#1769AA").set("border-radius","9px");return b;}
    private void notify(String message, boolean error){Notification n=Notification.show(message,4000,Notification.Position.BOTTOM_START);n.addThemeVariants(error?NotificationVariant.LUMO_ERROR:NotificationVariant.LUMO_SUCCESS);}
}
