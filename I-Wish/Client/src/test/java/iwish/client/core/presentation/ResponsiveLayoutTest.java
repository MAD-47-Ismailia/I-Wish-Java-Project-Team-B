package iwish.client.core.presentation;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ResponsiveLayoutTest {

    @Test
    void breakpointForWidth_compactMediumWideBoundaries_returnsExpected() {
        assertEquals(ResponsiveLayout.Breakpoint.COMPACT, ResponsiveLayout.breakpointForWidth(1024.0));
        assertEquals(ResponsiveLayout.Breakpoint.COMPACT, ResponsiveLayout.breakpointForWidth(1099.9));
        assertEquals(ResponsiveLayout.Breakpoint.MEDIUM, ResponsiveLayout.breakpointForWidth(1100.0));
        assertEquals(ResponsiveLayout.Breakpoint.MEDIUM, ResponsiveLayout.breakpointForWidth(1366.0));
        assertEquals(ResponsiveLayout.Breakpoint.MEDIUM, ResponsiveLayout.breakpointForWidth(1499.9));
        assertEquals(ResponsiveLayout.Breakpoint.WIDE, ResponsiveLayout.breakpointForWidth(1500.0));
        assertEquals(ResponsiveLayout.Breakpoint.WIDE, ResponsiveLayout.breakpointForWidth(2560.0));

        assertTrue(ResponsiveLayout.shouldCollapseSidebar(1024.0));
        assertFalse(ResponsiveLayout.shouldCollapseSidebar(1100.0));
    }

    @Test
    void computeInitialWindowBounds_variousScreens_clampsBetweenMinAndScreenCentered() {
        ResponsiveLayout.WindowBounds fhd = ResponsiveLayout.computeInitialWindowBounds(0, 0, 1920, 1080);
        assertEquals(1440.0, fhd.width(), 0.01);
        assertEquals(810.0, fhd.height(), 0.01);
        assertEquals(240.0, fhd.x(), 0.01);
        assertEquals(135.0, fhd.y(), 0.01);

        ResponsiveLayout.WindowBounds hd = ResponsiveLayout.computeInitialWindowBounds(0, 0, 1280, 720);
        assertEquals(1024.0, hd.width(), 0.01);
        assertEquals(640.0, hd.height(), 0.01);

        ResponsiveLayout.WindowBounds tiny = ResponsiveLayout.computeInitialWindowBounds(10, 20, 800, 600);
        assertEquals(800.0, tiny.width(), 0.01);
        assertEquals(600.0, tiny.height(), 0.01);
        assertEquals(10.0, tiny.x(), 0.01);
        assertEquals(20.0, tiny.y(), 0.01);
    }

    @Test
    void computeGridColumns_variousWidths_scalesAndRespectsMaxContentWidth() {
        assertEquals(1, ResponsiveLayout.computeGridColumns(280.0, 240.0, 14.0));
        assertEquals(2, ResponsiveLayout.computeGridColumns(520.0, 240.0, 14.0));
        int atMax = ResponsiveLayout.computeGridColumns(ResponsiveLayout.MAX_CONTENT_WIDTH, 240.0, 14.0);
        int ultrawide = ResponsiveLayout.computeGridColumns(2560.0, 240.0, 14.0);
        assertEquals(atMax, ultrawide);
        assertTrue(atMax >= 4);
    }
}
