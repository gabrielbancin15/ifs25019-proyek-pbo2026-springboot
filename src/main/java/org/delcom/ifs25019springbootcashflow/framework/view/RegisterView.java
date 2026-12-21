package org.delcom.ifs25019springbootcashflow.framework.view;

import static org.delcom.ifs25019springbootcashflow.framework.view.UiConst.*;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import org.delcom.ifs25019springbootcashflow.domain.entity.User;
import org.delcom.ifs25019springbootcashflow.domain.exception.ValidationException;
import org.delcom.ifs25019springbootcashflow.domain.repository.IUserRepository;
import org.delcom.ifs25019springbootcashflow.framework.auth.AuthSession;
import org.delcom.ifs25019springbootcashflow.usecase.AuthUseCase;

@Route("register")
@PageTitle("Registrasi")
public class RegisterView extends VerticalLayout implements BeforeEnterObserver {

    private final IUserRepository userRepository;

    public RegisterView(AuthUseCase authUseCase, IUserRepository userRepository) {
        this.userRepository = userRepository;

        getElement().setAttribute("role", "main");
        setSizeFull();
        setJustifyContentMode(JustifyContentMode.CENTER);
        setAlignItems(Alignment.CENTER);
        getStyle().set(BACKGROUND, "#F3F4F6");

        TextField fullName = new TextField("Nama Lengkap");
        TextField username = new TextField("Username");
        PasswordField password = new PasswordField("Password");
        fullName.setWidthFull();
        username.setWidthFull();
        password.setWidthFull();
        // Agar nilai sudah sampai server sebelum Enter memicu submit.
        fullName.setValueChangeMode(ValueChangeMode.EAGER);
        username.setValueChangeMode(ValueChangeMode.EAGER);
        password.setValueChangeMode(ValueChangeMode.EAGER);

        ProgressBar loadingBar = new ProgressBar();
        loadingBar.setIndeterminate(true);
        loadingBar.setVisible(false);
        loadingBar.setWidthFull();

        Button registerButton = new Button("Daftar");

        Runnable submit = () -> {
            loadingBar.setVisible(true);
            registerButton.setEnabled(false);
            try {
                User user = authUseCase.register(username.getValue(), password.getValue(), fullName.getValue());
                AuthSession.login(user);
                UI.getCurrent().navigate(SidakDelView.class);
            } catch (ValidationException ex) {
                loadingBar.setVisible(false);
                registerButton.setEnabled(true);
                Notification n = Notification.show(ex.getMessage(), 4000, Notification.Position.BOTTOM_START);
                n.addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
        };

        registerButton.addClickListener(event -> submit.run());
        registerButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        registerButton.setWidthFull();
        registerButton.getStyle().set("margin-top", "0.85rem");
        registerButton.getStyle().set(CURSOR, POINTER);
        fullName.addKeyUpListener(Key.ENTER, event -> submit.run());
        username.addKeyUpListener(Key.ENTER, event -> submit.run());
        password.addKeyUpListener(Key.ENTER, event -> submit.run());

        Image logo = new Image("icons/sidakdel.svg", "Logo SidakDel");
        logo.setWidth("56px"); logo.setHeight("56px");
        H1 title = new H1("Buat Akun Mahasiswa");
        title.getStyle().set(MARGIN, "0").set(COLOR, COLOR_NAVY).set(FONT_SIZE, "1.45rem");

        Paragraph subtitle = new Paragraph("Daftarkan akun untuk mengakses layanan SidakDel.");
        subtitle.getStyle().set(MARGIN, "0 0 0.15rem 0").set(COLOR, COLOR_GRAY_600);

        RouterLink loginLink = new RouterLink("Sudah punya akun? Masuk", LoginView.class);
        loginLink.getStyle()
                .set("align-self", "flex-end")
                .set("text-align", "right")
                .set(CURSOR, POINTER);

        VerticalLayout form = new VerticalLayout(
                logo,
                title,
                subtitle,
                fullName,
                username,
                password,
                loadingBar,
                registerButton,
                loginLink);
        form.setPadding(false);
        form.setSpacing(false);
        form.setWidthFull();
        form.getStyle().set("gap", "0.45rem");
        fullName.getStyle().set(MARGIN, "0");
        username.getStyle().set(MARGIN, "0");
        password.getStyle().set(MARGIN, "0");

        Div card = new Div(form);
        card.getStyle()
                .set(WIDTH, "100%")
                .set("max-width", "420px")
                .set(BACKGROUND, COLOR_WHITE)
                .set(BORDER, BORDER_LIGHT)
                .set(BORDER_RADIUS, "12px")
                .set(PADDING, "1.35rem 1.35rem")
                .set("box-shadow", "0 8px 24px rgba(15, 23, 42, 0.08)")
                .set(BOX_SIZING, BORDER_BOX);

        add(card);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (AuthSession.currentUser(userRepository).isPresent()) {
            event.forwardTo(SidakDelView.class);
        }
    }
}
