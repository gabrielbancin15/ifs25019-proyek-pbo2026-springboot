package org.delcom.ifs25019springbootcashflow.framework.view;

/**
 * Konstanta bersama untuk layer view: nama properti CSS, nilai gaya yang sering dipakai,
 * serta teks label yang berulang.
 */
final class UiConst {

    static final String BACKGROUND = "background";
    static final String PADDING = "padding";
    static final String BOX_SIZING = "box-sizing";
    static final String MARGIN = "margin";
    static final String FONT_SIZE = "font-size";
    static final String LINE_HEIGHT = "line-height";
    static final String COLOR = "color";
    static final String DISPLAY = "display";
    static final String FONT_WEIGHT = "font-weight";
    static final String BORDER_RADIUS = "border-radius";
    static final String CURSOR = "cursor";
    static final String WIDTH = "width";
    static final String JUSTIFY_CONTENT = "justify-content";
    static final String ALIGN_ITEMS = "align-items";
    static final String OVERFLOW = "overflow";
    static final String FLEX_SHRINK = "flex-shrink";
    static final String BORDER = "border";
    static final String MIN_HEIGHT = "min-height";
    static final String DATA_ACTIVE = "data-active";
    static final String BORDER_BOX = "border-box";
    static final String POINTER = "pointer";
    static final String BLOCK = "block";
    static final String CENTER = "center";
    static final String COLOR_WHITE = "#FFFFFF";
    static final String BORDER_LIGHT = "1px solid #E5E7EB";
    static final String COLOR_BLUE_700 = "#1D4ED8";
    static final String COLOR_GRAY_600 = "#4B5563";
    static final String COLOR_GRAY_800 = "#1F2937";
    static final String COLOR_NAVY = "#163A5F";
    static final String SIZE_095REM = "0.95rem";
    static final String SIZE_115REM = "1.15rem";
    static final String SIZE_120PX = "120px";
    static final String LABEL_CANCEL = "Batal";
    static final String LABEL_DESCRIPTION = "Keterangan";
    static final String ZERO_RUPIAH = "Rp 0.00";
    static final String TITLE_APPEALS = "Pengaduan & Banding";
    static final String TARGET_INDIVIDUAL = "INDIVIDU";

    /** Skrip untuk menghapus padding bawaan overlay dialog Vaadin. */
    static final String REMOVE_OVERLAY_PADDING_JS = """
            const overlay = this.$.overlay;
            if (!overlay || !overlay.shadowRoot) {
              return;
            }
            const content = overlay.shadowRoot.querySelector('[part="content"]');
            if (content) {
              content.style.padding = '0';
              content.style.overflow = 'visible';
              content.style.maxHeight = 'none';
            }
            const overlayPart = overlay.shadowRoot.querySelector('[part="overlay"]');
            if (overlayPart) {
              overlayPart.style.padding = '0';
              overlayPart.style.overflow = 'hidden';
            }
            """;

    private UiConst() {
    }
}
