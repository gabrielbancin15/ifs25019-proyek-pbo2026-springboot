package org.delcom.ifs25019springbootcashflow.framework.view;

import com.vaadin.flow.component.page.LoadingIndicatorConfiguration;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;
import org.springframework.stereotype.Component;

/**
 * Konfigurasi indikator loading global untuk tindakan yang memerlukan waktu tunggu.
 */
@Component
public class LoadingIndicatorInitListener implements VaadinServiceInitListener {

    @Override
    public void serviceInit(ServiceInitEvent event) {
        event.getSource().addUIInitListener(uiEvent -> {
            LoadingIndicatorConfiguration conf = uiEvent.getUI().getLoadingIndicatorConfiguration();
            conf.setApplyDefaultTheme(true);
            conf.setFirstDelay(150);
            conf.setSecondDelay(600);
            conf.setThirdDelay(1500);

            // Aksesibilitas: bahasa dokumen dan landmark untuk indikator koneksi.
            uiEvent.getUI().getPage().executeJs(
                    "document.documentElement.lang = 'id';"
                    + "const i = document.querySelector('vaadin-connection-indicator');"
                    + "if (i) { i.setAttribute('role', 'region');"
                    + "i.setAttribute('aria-label', 'Status koneksi'); }");
        });
    }
}

