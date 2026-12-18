package org.delcom.ifs25019springbootcashflow.framework.view;

import static org.delcom.ifs25019springbootcashflow.framework.view.UiConst.*;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.streams.UploadHandler;
import org.delcom.ifs25019springbootcashflow.adapter.presenter.FinancePresenter;
import org.delcom.ifs25019springbootcashflow.adapter.storage.FileStorage;
import org.delcom.ifs25019springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25019springbootcashflow.domain.entity.FinanceSummary;
import org.delcom.ifs25019springbootcashflow.domain.entity.SortOption;
import org.delcom.ifs25019springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25019springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25019springbootcashflow.domain.entity.TransactionTypeFilter;
import org.delcom.ifs25019springbootcashflow.domain.entity.User;
import org.delcom.ifs25019springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25019springbootcashflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25019springbootcashflow.domain.exception.ValidationException;
import org.delcom.ifs25019springbootcashflow.framework.auth.AuthSession;
import org.delcom.ifs25019springbootcashflow.usecase.FinanceAiUseCase;
import org.delcom.ifs25019springbootcashflow.usecase.FinanceUseCase;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Tampilan web Vaadin catatan keuangan milik pengguna yang sedang login.
 */
@Route(value = "cashflow", layout = MainLayout.class)
@PageTitle("Cashflow")
public class FinanceView extends VerticalLayout {

    private static final String EMPTY_TEXT = "- Data transaksi belum tersedia!";

    private final FinanceUseCase financeUseCase;
    private final FinancePresenter presenter;
    private final FileStorage fileStorage;
    private final FinanceAiUseCase financeAiUseCase;

    private final Grid<Transaction> grid = new Grid<>(Transaction.class, false);
    private final TextField searchField = new TextField();
    private final Select<TransactionTypeFilter> typeFilter = new Select<>();
    private final Select<SortOption> sortSelect = new Select<>();
    private final Paragraph statusLabel = new Paragraph();
    private final Span emptyState = new Span(EMPTY_TEXT);
    private final Span totalCount = new Span("0");
    private final Span incomeTotal = new Span(ZERO_RUPIAH);
    private final Span expenseTotal = new Span(ZERO_RUPIAH);
    private final Span balanceTotal = new Span(ZERO_RUPIAH);

    public FinanceView(
            FinanceUseCase financeUseCase,
            FinancePresenter presenter,
            FileStorage fileStorage,
            FinanceAiUseCase financeAiUseCase
    ) {
        this.financeUseCase = financeUseCase;
        this.presenter = presenter;
        this.fileStorage = fileStorage;
        this.financeAiUseCase = financeAiUseCase;

        setSizeFull();
        setPadding(false);
        setSpacing(false);
        getStyle()
                .set(BACKGROUND, "#F3F4F6")
                .set(PADDING, "0.75rem")
                .set(MIN_HEIGHT, "0")
                .set(BOX_SIZING, BORDER_BOX);

        H1 title = new H1("Cashflow Saya");
        title.getStyle()
                .set(MARGIN, "0")
                .set(FONT_SIZE, "1.45rem")
                .set(LINE_HEIGHT, "1.2");

        statusLabel.getStyle()
                .set(MARGIN, "0")
                .set(FONT_SIZE, "0.875rem")
                .set(COLOR, COLOR_GRAY_600);

        configureGrid();
        configureToolbar();

        Div card = PageCard.wrap(title, buildSummaryCards(), buildToolbar(), statusLabel, grid);
        add(card);
        expand(card);
        card.getStyle().set(MIN_HEIGHT, "0");
        refreshAll();
    }

    private User requireUser() {
        return AuthSession.currentUser().orElseThrow();
    }

    private HorizontalLayout buildSummaryCards() {
        HorizontalLayout summary = new HorizontalLayout(
                createSummaryCard("Jumlah Transaksi", totalCount, "#DBEAFE", COLOR_BLUE_700, "#1E40AF"),
                createSummaryCard("Total Pemasukan", incomeTotal, "#DCFCE7", "#16A34A", "#166534"),
                createSummaryCard("Total Pengeluaran", expenseTotal, "#FEE2E2", "#DC2626", "#991B1B"),
                createSummaryCard("Saldo", balanceTotal, "#FEF3C7", "#D97706", "#92400E")
        );
        summary.setWidthFull();
        summary.setSpacing(true);
        summary.getStyle().set(ALIGN_ITEMS, "stretch");
        return summary;
    }

    private Div createSummaryCard(
            String label,
            Span value,
            String background,
            String accent,
            String valueColor
    ) {
        Span caption = new Span(label);
        caption.getStyle()
                .set(DISPLAY, BLOCK)
                .set(FONT_SIZE, "0.8rem")
                .set(FONT_WEIGHT, "500")
                .set(COLOR, accent);

        value.getStyle()
                .set(DISPLAY, BLOCK)
                .set("margin-top", "0.15rem")
                .set(FONT_SIZE, "1.35rem")
                .set(FONT_WEIGHT, "700")
                .set(LINE_HEIGHT, "1.1")
                .set(COLOR, valueColor);

        Div card = new Div(caption, value);
        card.getStyle()
                .set("flex", "1")
                .set("min-width", "0")
                .set(BACKGROUND, background)
                .set(BORDER, "1px solid " + accent)
                .set("border-left", "4px solid " + accent)
                .set(BORDER_RADIUS, "10px")
                .set(PADDING, "0.55rem 0.85rem")
                .set(BOX_SIZING, BORDER_BOX);
        return card;
    }

    private void updateSummary(FinanceSummary summary) {
        totalCount.setText(String.valueOf(summary.count()));
        incomeTotal.setText(presenter.formatMoney(summary.totalIncome()));
        expenseTotal.setText(presenter.formatMoney(summary.totalExpense()));
        balanceTotal.setText(presenter.formatMoney(summary.balance()));
    }

    private void configureGrid() {
        grid.addComponentColumn(this::createProofPreview)
                .setHeader("Bukti")
                .setKey("proof")
                .setAutoWidth(true)
                .setFlexGrow(0)
                .setSortable(false);

        grid.addColumn(Transaction::getId)
                .setHeader("ID")
                .setKey("id")
                .setAutoWidth(true)
                .setFlexGrow(0)
                .setSortable(true)
                .setComparator(Transaction::getId);

        grid.addColumn(Transaction::getDescription)
                .setHeader(LABEL_DESCRIPTION)
                .setKey("description")
                .setFlexGrow(1)
                .setSortable(true)
                .setComparator(Comparator.comparing(Transaction::getDescription, String.CASE_INSENSITIVE_ORDER));

        grid.addColumn(transaction -> presenter.formatMoney(transaction.getAmount()))
                .setHeader("Jumlah")
                .setKey("amount")
                .setAutoWidth(true)
                .setSortable(true)
                .setComparator(Comparator.comparingLong(Transaction::getAmount));

        grid.addComponentColumn(this::createTypeBadge)
                .setHeader("Tipe")
                .setKey("type")
                .setAutoWidth(true)
                .setSortable(true)
                .setComparator(Comparator.comparing(Transaction::getType));

        grid.addColumn(presenter::formatCreatedAt)
                .setHeader("Waktu")
                .setKey("createdAt")
                .setAutoWidth(true)
                .setSortable(true)
                .setComparator(Comparator.comparing(Transaction::getCreatedAt));

        grid.addComponentColumn(this::createActionButtons)
                .setHeader("Tindakan")
                .setKey("tindakan")
                .setAutoWidth(true)
                .setFlexGrow(0)
                .setSortable(false);

        grid.setEmptyStateComponent(emptyState);
        grid.addItemDoubleClickListener(event -> openEditDialog(event.getItem()));
        grid.setSizeFull();
        GridStyles.apply(grid);
    }

    private Component createProofPreview(Transaction transaction) {
        if (transaction.getProofPath() == null || transaction.getProofPath().isBlank()) {
            return new Span("-");
        }
        return ImagePreviewDialog.clickableThumbnail("/uploads/" + transaction.getProofPath(), "Bukti", "48px");
    }

    private Span createTypeBadge(Transaction transaction) {
        Span badge = new Span(presenter.formatType(transaction));
        boolean income = transaction.isIncome();
        badge.getStyle()
                .set(PADDING, "0.15rem 0.6rem")
                .set(BORDER_RADIUS, "999px")
                .set(FONT_SIZE, "0.8rem")
                .set(FONT_WEIGHT, "600")
                .set(BACKGROUND, income ? "#DCFCE7" : "#FEE2E2")
                .set(COLOR, income ? "#166534" : "#991B1B");
        return badge;
    }

    private HorizontalLayout createActionButtons(Transaction transaction) {
        Button deleteButton = new Button("Hapus", VaadinIcon.TRASH.create(), event -> openDeleteDialog(transaction));
        deleteButton.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY_INLINE);
        deleteButton.getStyle().set(CURSOR, POINTER);
        return new HorizontalLayout(deleteButton);
    }

    private void configureToolbar() {
        searchField.setPlaceholder("Cari keterangan...");
        searchField.setPrefixComponent(VaadinIcon.SEARCH.create());
        searchField.setClearButtonVisible(true);
        searchField.setWidthFull();
        searchField.addKeyPressListener(Key.ENTER, event -> applyFilters());
        searchField.addValueChangeListener(event -> {
            if (event.isFromClient() && (event.getValue() == null || event.getValue().isBlank())) {
                applyFilters();
            }
        });

        typeFilter.setItems(TransactionTypeFilter.values());
        typeFilter.setItemLabelGenerator(TransactionTypeFilter::label);
        typeFilter.setValue(TransactionTypeFilter.ALL);
        typeFilter.setWidth("11rem");
        typeFilter.setAriaLabel("Filter tipe");
        typeFilter.addValueChangeListener(event -> {
            if (event.isFromClient()) {
                applyFilters();
            }
        });

        sortSelect.setItems(SortOption.values());
        sortSelect.setItemLabelGenerator(SortOption::label);
        sortSelect.setValue(SortOption.NEWEST_FIRST);
        sortSelect.setWidth("12rem");
        sortSelect.setAriaLabel("Urutan");
        sortSelect.addValueChangeListener(event -> {
            if (event.isFromClient()) {
                applyFilters();
            }
        });
    }

    private HorizontalLayout buildToolbar() {
        Button incomeButton = new Button("Pemasukan", VaadinIcon.ARROW_CIRCLE_DOWN_O.create(),
                event -> openAddDialog(TransactionType.INCOME));
        incomeButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SUCCESS);
        incomeButton.getStyle().set(CURSOR, POINTER);

        Button expenseButton = new Button("Pengeluaran", VaadinIcon.ARROW_CIRCLE_UP_O.create(),
                event -> openAddDialog(TransactionType.EXPENSE));
        expenseButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        expenseButton.getStyle().set(CURSOR, POINTER);

        Button searchButton = new Button("Cari", VaadinIcon.SEARCH.create(), event -> applyFilters());
        searchButton.getStyle().set(CURSOR, POINTER);

        Button refreshButton = new Button("Muat Ulang", VaadinIcon.REFRESH.create(), event -> refreshAll());
        refreshButton.getStyle().set(CURSOR, POINTER);

        Button aiButton = new Button("Generate AI", VaadinIcon.MAGIC.create(), event -> openAiDialog());
        aiButton.addThemeVariants(ButtonVariant.LUMO_SUCCESS);
        aiButton.getStyle().set(CURSOR, POINTER);

        HorizontalLayout toolbar = new HorizontalLayout(
                searchField, typeFilter, sortSelect, searchButton, refreshButton, aiButton, incomeButton, expenseButton
        );
        toolbar.setWidthFull();
        toolbar.setAlignItems(Alignment.END);
        toolbar.setFlexGrow(1, searchField);
        return toolbar;
    }

    private void openAiDialog() {
        Dialog dialog = new Dialog();
        ProgressBar loadingBar = new ProgressBar();
        loadingBar.setVisible(false);

        Span hint = new Span("Tuliskan catatan keuangan Anda; AI akan mengubahnya menjadi daftar transaksi:");
        hint.getStyle().set(FONT_SIZE, "0.875rem").set(COLOR, COLOR_GRAY_600);

        TextArea promptArea = new TextArea("Catatan Keuangan");
        promptArea.setPlaceholder("Contoh: Gaji masuk 5 juta, bayar kos 1,2 juta, makan siang 35 ribu...");
        promptArea.setWidthFull();
        promptArea.setMinHeight("100px");

        Grid<AiGeneratedTransaction> previewGrid = new Grid<>(AiGeneratedTransaction.class, false);
        previewGrid.addColumn(AiGeneratedTransaction::description).setHeader(LABEL_DESCRIPTION).setFlexGrow(2);
        previewGrid.addColumn(item -> presenter.formatMoney(item.amount())).setHeader("Jumlah").setFlexGrow(1);
        previewGrid.addColumn(item -> item.type().label()).setHeader("Tipe").setFlexGrow(1);
        previewGrid.setWidthFull();
        previewGrid.setHeight("200px");
        previewGrid.setVisible(false);
        GridStyles.apply(previewGrid);

        List<AiGeneratedTransaction> generatedItems = new ArrayList<>();

        Button applyButton = new Button("Tambahkan ke Catatan", VaadinIcon.PLUS_CIRCLE.create());
        applyButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        applyButton.setEnabled(false);

        Button cancelButton = new Button(LABEL_CANCEL, VaadinIcon.CLOSE.create(), event -> dialog.close());

        Button generateButton = new Button("Proses AI", VaadinIcon.MAGIC.create());
        generateButton.addThemeVariants(ButtonVariant.LUMO_SUCCESS);
        generateButton.getStyle().set(CURSOR, POINTER);

        generateButton.addClickListener(event -> generateAiTransactions(
                promptArea, previewGrid, generatedItems, loadingBar, generateButton, applyButton, cancelButton));

        applyButton.addClickListener(event -> applyAiTransactions(
                dialog, generatedItems, loadingBar, generateButton, applyButton, cancelButton));

        HorizontalLayout promptActionRow = new HorizontalLayout(generateButton);
        promptActionRow.setWidthFull();
        promptActionRow.setJustifyContentMode(JustifyContentMode.END);

        VerticalLayout body = new VerticalLayout(hint, promptArea, promptActionRow, previewGrid);
        body.setPadding(false);
        body.setSpacing(true);

        buildDialog(dialog, "Generate Transaksi dengan AI", loadingBar, body, cancelButton, applyButton);
        dialog.setWidth("640px");
        dialog.open();
    }

    private void openAddDialog(TransactionType type) {
        TextField descriptionField = new TextField(LABEL_DESCRIPTION);
        descriptionField.setWidthFull();
        TextField amountField = new TextField("Jumlah (Rp)");
        amountField.setPlaceholder("Contoh: 1000000");
        amountField.setWidthFull();

        AtomicReference<String> pendingProofName = new AtomicReference<>();
        AtomicReference<byte[]> pendingProofData = new AtomicReference<>();
        Upload upload = imageUpload(pendingProofName, pendingProofData);
        Span uploadHint = new Span("Bukti transaksi (opsional)");

        Dialog dialog = new Dialog();
        ProgressBar loadingBar = new ProgressBar();
        loadingBar.setVisible(false);

        Button saveButton = new Button("Simpan", VaadinIcon.CHECK.create());
        saveButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        saveButton.addClickListener(event -> {
            loadingBar.setVisible(true);
            saveButton.setEnabled(false);
            try {
                User user = requireUser();
                long amount = financeUseCase.parseAmount(amountField.getValue());
                Transaction created = financeUseCase.addTransaction(user.getId(), descriptionField.getValue(), amount, type);
                String filename = pendingProofName.get();
                byte[] data = pendingProofData.get();
                if (filename != null && !filename.isBlank() && data != null) {
                    String path = fileStorage.store("proofs", filename, new ByteArrayInputStream(data));
                    financeUseCase.updateTransactionForUser(user.getId(), created.getId(), null, null, null, path, false);
                }
                showSuccess(presenter.showAddSuccess(created));
                dialog.close();
                refreshAll();
            } catch (ValidationException | EntityNotFoundException | IOException ex) {
                loadingBar.setVisible(false);
                saveButton.setEnabled(true);
                showError(presenter.showValidationError(ex.getMessage()));
            }
        });

        Button cancelButton = new Button(LABEL_CANCEL, VaadinIcon.CLOSE.create(), event -> dialog.close());
        VerticalLayout body = new VerticalLayout(descriptionField, amountField, uploadHint, upload);
        body.setPadding(false);
        body.setSpacing(true);
        buildDialog(dialog, "Menambah " + type.label(), loadingBar, body, cancelButton, saveButton);
        dialog.open();
    }

    private void openEditDialog(Transaction transaction) {
        TextField descriptionField = new TextField(LABEL_DESCRIPTION);
        descriptionField.setValue(transaction.getDescription());
        descriptionField.setWidthFull();
        TextField amountField = new TextField("Jumlah (Rp)");
        amountField.setValue(String.valueOf(transaction.getAmount()));
        amountField.setWidthFull();
        Select<TransactionType> typeSelect = new Select<>();
        typeSelect.setLabel("Tipe");
        typeSelect.setItems(TransactionType.values());
        typeSelect.setItemLabelGenerator(TransactionType::label);
        typeSelect.setValue(transaction.getType());
        typeSelect.setWidthFull();

        AtomicReference<String> pendingProofName = new AtomicReference<>();
        AtomicReference<byte[]> pendingProofData = new AtomicReference<>();
        Upload upload = imageUpload(pendingProofName, pendingProofData);
        Span uploadHint = new Span("Ganti bukti (opsional)");

        Dialog dialog = new Dialog();
        ProgressBar loadingBar = new ProgressBar();
        loadingBar.setVisible(false);

        Button saveButton = new Button("Simpan", VaadinIcon.CHECK.create());
        saveButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        saveButton.addClickListener(event -> {
            loadingBar.setVisible(true);
            saveButton.setEnabled(false);
            try {
                User user = requireUser();
                long amount = financeUseCase.parseAmount(amountField.getValue());
                String proofPath = null;
                String filename = pendingProofName.get();
                byte[] data = pendingProofData.get();
                if (filename != null && !filename.isBlank() && data != null) {
                    proofPath = fileStorage.store("proofs", filename, new ByteArrayInputStream(data));
                }
                financeUseCase.updateTransactionForUser(
                        user.getId(),
                        transaction.getId(),
                        descriptionField.getValue(),
                        amount,
                        typeSelect.getValue(),
                        proofPath,
                        false
                );
                showSuccess(presenter.showUpdateSuccess());
                dialog.close();
                refreshAll();
            } catch (EntityNotFoundException ex) {
                loadingBar.setVisible(false);
                saveButton.setEnabled(true);
                showError(presenter.showUpdateFailed(ex.getId()));
            } catch (ValidationException | IOException ex) {
                loadingBar.setVisible(false);
                saveButton.setEnabled(true);
                showError(presenter.showValidationError(ex.getMessage()));
            }
        });

        Button cancelButton = new Button(LABEL_CANCEL, VaadinIcon.CLOSE.create(), event -> dialog.close());
        VerticalLayout body = new VerticalLayout(descriptionField, amountField, typeSelect, uploadHint, upload);
        body.setPadding(false);
        body.setSpacing(true);
        buildDialog(dialog, "Mengubah Transaksi #" + transaction.getId(), loadingBar, body, cancelButton, saveButton);
        dialog.open();
    }

    private void openDeleteDialog(Transaction transaction) {
        Paragraph message = new Paragraph(
                "Yakin ingin menghapus transaksi \"" + transaction.getDescription() + "\" (ID " + transaction.getId() + ")?"
        );
        message.getStyle().set(MARGIN, "0");

        Dialog dialog = new Dialog();
        ProgressBar loadingBar = new ProgressBar();
        loadingBar.setVisible(false);

        Button confirmButton = new Button("Hapus", VaadinIcon.TRASH.create());
        confirmButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        confirmButton.addClickListener(event -> {
            loadingBar.setVisible(true);
            confirmButton.setEnabled(false);
            deleteTransaction(transaction);
            dialog.close();
        });

        Button cancelButton = new Button(LABEL_CANCEL, VaadinIcon.CLOSE.create(), event -> dialog.close());
        buildDialog(dialog, "Menghapus Transaksi", loadingBar, message, cancelButton, confirmButton);
        dialog.open();
    }

    private void generateAiTransactions(
            TextArea promptArea,
            Grid<AiGeneratedTransaction> previewGrid,
            List<AiGeneratedTransaction> generatedItems,
            ProgressBar loadingBar,
            Button generateButton,
            Button applyButton,
            Button cancelButton
    ) {
        String promptText = promptArea.getValue();
        if (promptText == null || promptText.trim().isEmpty()) {
            showError("Prompt catatan keuangan tidak boleh kosong");
            return;
        }
        if (financeAiUseCase == null) {
            showError("Layanan AI belum tersedia");
            return;
        }

        UI ui = UI.getCurrent();
        setAiBusy(true, loadingBar, generateButton, applyButton, cancelButton, promptArea);
        ui.setPollInterval(400);

        String prompt = promptText.trim();
        CompletableFuture.supplyAsync(() -> requestAiTransactions(prompt))
                .whenComplete((result, error) -> ui.access(() -> {
                    try {
                        showAiResult(result, error, previewGrid, generatedItems);
                    } finally {
                        setAiBusy(false, loadingBar, generateButton, applyButton, cancelButton, promptArea);
                        applyButton.setEnabled(!generatedItems.isEmpty());
                        ui.setPollInterval(-1);
                    }
                }));
    }

    private List<AiGeneratedTransaction> requestAiTransactions(String prompt) {
        try {
            return financeAiUseCase.generateTransactions(prompt);
        } catch (DomainException ex) {
            throw new IllegalStateException(ex.getMessage(), ex);
        }
    }

    private void showAiResult(
            List<AiGeneratedTransaction> result,
            Throwable error,
            Grid<AiGeneratedTransaction> previewGrid,
            List<AiGeneratedTransaction> generatedItems
    ) {
        generatedItems.clear();
        if (error != null) {
            Throwable cause = error.getCause() != null ? error.getCause() : error;
            previewGrid.setItems(generatedItems);
            previewGrid.setVisible(false);
            showError("Gagal menghasilkan konten AI: " + cause.getMessage());
            return;
        }
        generatedItems.addAll(result);
        previewGrid.setItems(generatedItems);
        previewGrid.setVisible(true);
        showSuccess("AI berhasil menghasilkan " + generatedItems.size() + " transaksi");
    }

    private void applyAiTransactions(
            Dialog dialog,
            List<AiGeneratedTransaction> generatedItems,
            ProgressBar loadingBar,
            Button generateButton,
            Button applyButton,
            Button cancelButton
    ) {
        if (generatedItems.isEmpty()) {
            showError("Tidak ada transaksi yang dapat ditambahkan");
            return;
        }
        loadingBar.setVisible(true);
        applyButton.setEnabled(false);
        generateButton.setEnabled(false);
        cancelButton.setEnabled(false);
        try {
            User user = requireUser();
            saveGeneratedItems(user, generatedItems);
            showSuccess("Berhasil menambahkan " + generatedItems.size() + " transaksi dari AI");
            dialog.close();
            refreshAll();
        } catch (ValidationException ex) {
            showError("Validasi gagal: " + ex.getMessage());
            loadingBar.setVisible(false);
            applyButton.setEnabled(true);
            generateButton.setEnabled(true);
            cancelButton.setEnabled(true);
        }
    }

    private void saveGeneratedItems(User user, List<AiGeneratedTransaction> generatedItems) {
        if (financeAiUseCase != null) {
            financeAiUseCase.saveGeneratedTransactions(user.getId(), generatedItems);
            return;
        }
        for (AiGeneratedTransaction item : generatedItems) {
            financeUseCase.addTransaction(user.getId(), item.description(), item.amount(), item.type());
        }
    }

    private void buildDialog(
            Dialog dialog,
            String title,
            ProgressBar loadingBar,
            Component bodyContent,
            Button... footerButtons
    ) {
        dialog.setWidth("500px");
        dialog.setMaxWidth("95vw");
        dialog.setResizable(false);
        dialog.addClassName("finance-form-dialog");

        // Semua dialog memakai warna header primer yang sama (checklist modul).
        String headerBackground = "#2563EB";

        Span headerTitle = new Span(title);
        headerTitle.getStyle()
                .set(MARGIN, "0")
                .set(COLOR, COLOR_WHITE)
                .set(FONT_SIZE, "1.125rem")
                .set(FONT_WEIGHT, "600")
                .set(LINE_HEIGHT, "1.4");

        Div header = new Div(headerTitle);
        header.getStyle()
                .set(BACKGROUND, headerBackground)
                .set(PADDING, "1rem 1.5rem")
                .set(BOX_SIZING, BORDER_BOX)
                .set(WIDTH, "100%");

        loadingBar.setIndeterminate(true);
        loadingBar.getStyle().set(MARGIN, "0").set("height", "4px");

        Div body = new Div(bodyContent);
        body.getStyle()
                .set(BACKGROUND, COLOR_WHITE)
                .set(PADDING, "1.25rem 1.5rem")
                .set(OVERFLOW, "hidden")
                .set(BOX_SIZING, BORDER_BOX)
                .set(WIDTH, "100%");

        Div footer = new Div();
        footer.getStyle()
                .set(DISPLAY, "flex")
                .set(JUSTIFY_CONTENT, "flex-end")
                .set(ALIGN_ITEMS, CENTER)
                .set("gap", "0.75rem")
                .set(BACKGROUND, "#F3F4F6")
                .set("border-top", BORDER_LIGHT)
                .set(PADDING, "0.85rem 1.5rem 1.1rem")
                .set(BOX_SIZING, BORDER_BOX)
                .set(WIDTH, "100%");
        for (Button btn : footerButtons) {
            btn.getStyle().set(CURSOR, POINTER);
        }
        footer.add(footerButtons);

        Div shell = new Div(header, loadingBar, body, footer);
        shell.getStyle()
                .set(DISPLAY, "flex")
                .set("flex-direction", "column")
                .set(WIDTH, "100%")
                .set(OVERFLOW, "hidden")
                .set(BORDER_RADIUS, "12px")
                .set(BACKGROUND, COLOR_WHITE);

        dialog.removeAll();
        dialog.add(shell);
        removeOverlayPadding(dialog);
    }

    private void removeOverlayPadding(Dialog dialog) {
        dialog.addOpenedChangeListener(event -> {
            if (event.isOpened()) {
                dialog.getElement().executeJs(REMOVE_OVERLAY_PADDING_JS);
            }
        });
    }

    private void deleteTransaction(Transaction transaction) {
        try {
            financeUseCase.removeTransactionForUser(requireUser().getId(), transaction.getId());
            showSuccess(presenter.showRemoveSuccess());
            refreshAll();
        } catch (EntityNotFoundException ex) {
            showError(presenter.showRemoveFailed(ex.getId()));
        } catch (ValidationException ex) {
            showError(presenter.showValidationError(ex.getMessage()));
        }
    }

    private void applyFilters() {
        String keyword = searchField.getValue() == null ? "" : searchField.getValue().trim();
        TransactionTypeFilter type = typeFilter.getValue() == null ? TransactionTypeFilter.ALL : typeFilter.getValue();
        SortOption sort = sortSelect.getValue() == null ? SortOption.NEWEST_FIRST : sortSelect.getValue();

        List<Transaction> results = financeUseCase.listTransactions(requireUser().getId(), keyword, type, sort);

        String title = "Daftar Transaksi";
        if (!keyword.isBlank()) {
            title = "Hasil: \"" + keyword + "\"";
        }
        if (type != TransactionTypeFilter.ALL) {
            title = title + " · " + type.label();
        }
        title = title + " · " + sort.label();

        if (results.isEmpty()) {
            emptyState.setText(keyword.isBlank() && type == TransactionTypeFilter.ALL
                    ? EMPTY_TEXT
                    : "- Transaksi tidak ditemukan!");
        } else {
            emptyState.setText(EMPTY_TEXT);
        }
        refreshGrid(results, title);
    }

    private void refreshAll() {
        searchField.clear();
        typeFilter.setValue(TransactionTypeFilter.ALL);
        sortSelect.setValue(SortOption.NEWEST_FIRST);
        emptyState.setText(EMPTY_TEXT);
        applyFilters();
    }

    private void refreshGrid(List<Transaction> transactions, String title) {
        grid.setItems(transactions);
        updateSummary(financeUseCase.getSummary(requireUser().getId()));
        if (transactions.isEmpty()) {
            statusLabel.setText(title + " — " + emptyState.getText().replaceFirst("^- ", ""));
        } else {
            statusLabel.setText(title);
        }
    }

    private Upload imageUpload(AtomicReference<String> pendingName, AtomicReference<byte[]> pendingData) {
        Upload upload = new Upload(UploadHandler.inMemory((metadata, data) -> {
            pendingName.set(metadata.fileName());
            pendingData.set(data);
        }));
        upload.setAcceptedMimeTypes("image/png", "image/jpeg", "image/webp");
        upload.setAcceptedFileExtensions(".png", ".jpg", ".jpeg", ".webp");
        upload.setMaxFiles(1);
        return upload;
    }

    private void setAiBusy(
            boolean busy,
            ProgressBar loadingBar,
            Button generateButton,
            Button applyButton,
            Button cancelButton,
            TextArea promptArea
    ) {
        loadingBar.setVisible(busy);
        generateButton.setEnabled(!busy);
        generateButton.setText(busy ? "Memproses..." : "Proses AI");
        applyButton.setEnabled(false);
        cancelButton.setEnabled(!busy);
        promptArea.setReadOnly(busy);
    }

    private void showSuccess(String message) {
        Notification notification = Notification.show(message, 3000, Notification.Position.BOTTOM_START);
        notification.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }

    private void showError(String message) {
        Notification notification = Notification.show(message, 4000, Notification.Position.BOTTOM_START);
        notification.addThemeVariants(NotificationVariant.LUMO_ERROR);
    }
}
