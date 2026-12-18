package org.delcom.ifs25019springbootcashflow.framework.view;

import static org.delcom.ifs25019springbootcashflow.framework.view.UiConst.*;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25019springbootcashflow.adapter.presenter.FinancePresenter;
import org.delcom.ifs25019springbootcashflow.domain.entity.FinanceSummary;
import org.delcom.ifs25019springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25019springbootcashflow.domain.entity.User;
import org.delcom.ifs25019springbootcashflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25019springbootcashflow.framework.auth.AuthSession;
import org.delcom.ifs25019springbootcashflow.usecase.FinanceUseCase;
import org.delcom.ifs25019springbootcashflow.usecase.UserUseCase;

import java.util.List;

/**
 * (ADMIN) Peninjauan transaksi milik pengguna lain — read-only.
 */
@Route(value = "user-transactions", layout = MainLayout.class)
@PageTitle("Transaksi Pengguna")
public class UserTransactionsView extends VerticalLayout implements BeforeEnterObserver {

    private final UserUseCase userUseCase;
    private final FinanceUseCase financeUseCase;
    private final FinancePresenter presenter;
    private final Grid<Transaction> grid = new Grid<>(Transaction.class, false);
    private final H1 title = new H1("Transaksi Pengguna");
    private final Paragraph summaryLabel = new Paragraph();
    private final Paragraph empty = new Paragraph("Belum ada transaksi.");

    public UserTransactionsView(UserUseCase userUseCase, FinanceUseCase financeUseCase, FinancePresenter presenter) {
        this.userUseCase = userUseCase;
        this.financeUseCase = financeUseCase;
        this.presenter = presenter;

        setSizeFull();
        setPadding(true);
        setSpacing(false);
        getStyle().set(BACKGROUND, "#F3F4F6");

        title.getStyle().set(MARGIN, "0");
        summaryLabel.getStyle().set(MARGIN, "0.25rem 0").set(COLOR, "#374151").set(FONT_WEIGHT, "600");
        empty.getStyle().set(MARGIN, "0").set(COLOR, COLOR_GRAY_600);

        grid.addComponentColumn(transaction -> {
            if (transaction.getProofPath() == null || transaction.getProofPath().isBlank()) {
                return new Span("-");
            }
            return ImagePreviewDialog.clickableThumbnail("/uploads/" + transaction.getProofPath(), "Bukti", "48px");
        }).setHeader("Bukti").setAutoWidth(true);
        grid.addColumn(Transaction::getId).setHeader("ID").setAutoWidth(true);
        grid.addColumn(Transaction::getDescription).setHeader(LABEL_DESCRIPTION).setFlexGrow(1);
        grid.addColumn(transaction -> presenter.formatMoney(transaction.getAmount())).setHeader("Jumlah").setAutoWidth(true);
        grid.addColumn(presenter::formatType).setHeader("Tipe").setAutoWidth(true);
        grid.addColumn(presenter::formatCreatedAt).setHeader("Waktu").setAutoWidth(true);
        grid.setSizeFull();
        GridStyles.apply(grid);

        Div card = PageCard.wrap(title, summaryLabel, empty, grid);
        add(card);
        expand(card);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        User current = AuthSession.currentUser().orElse(null);
        if (current == null || !current.isAdmin()) {
            event.forwardTo(SidakDelView.class);
            return;
        }

        List<String> values = event.getLocation().getQueryParameters()
                .getParameters()
                .getOrDefault("userId", List.of());
        if (values.isEmpty()) {
            event.forwardTo(UsersView.class);
            return;
        }

        try {
            int userId = Integer.parseInt(values.get(0));
            User owner = userUseCase.getUser(userId);
            title.setText("Transaksi milik " + owner.getFullName() + " (@" + owner.getUsername() + ")");
            var transactions = financeUseCase.getTransactionsByUser(userId);
            FinanceSummary summary = financeUseCase.getSummary(userId);
            summaryLabel.setText(presenter.formatSummary(summary));
            grid.setItems(transactions);
            empty.setVisible(transactions.isEmpty());
            grid.setVisible(!transactions.isEmpty());
        } catch (NumberFormatException | EntityNotFoundException ex) {
            event.forwardTo(UsersView.class);
        }
    }
}
