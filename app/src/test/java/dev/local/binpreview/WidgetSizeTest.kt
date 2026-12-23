package dev.local.binpreview

import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetSizeTest {
    @Test fun classifiesOneByOneAsTile() {
        assertEquals(WidgetSize.TILE, widgetSize(57, 102))
    }

    @Test fun classifiesTwoByOneAsStrip() {
        assertEquals(WidgetSize.COMPACT, widgetSize(130, 102))
        assertEquals(WidgetSize.STRIP, widgetSize(269, 51))
    }

    @Test fun sizeThresholdsAreInclusive() {
        assertEquals(WidgetSize.STRIP, widgetSize(110, 75))
        assertEquals(WidgetSize.COMPACT, widgetSize(110, 76))
        assertEquals(WidgetSize.COMPACT, widgetSize(184, 104))
        assertEquals(WidgetSize.FULL, widgetSize(185, 105))
    }

    @Test fun narrowWidgetsStayTileEvenWhenTall() {
        assertEquals(WidgetSize.TILE, widgetSize(109, 500))
    }

    @Test fun wideWidgetsStayStripWhenTooShortForCompact() {
        assertEquals(WidgetSize.STRIP, widgetSize(300, 75))
    }

    @Test fun wideLowWidgetIsNotFull() {
        assertEquals(WidgetSize.COMPACT, widgetSize(185, 104))
    }

    @Test fun boundsUseMinimumWidthAndMaximumHeightInPortrait() {
        assertEquals(120 to 180, widgetBounds(120, 50, 300, 180, landscape = false))
    }

    @Test fun boundsUseMaximumWidthAndMinimumHeightInLandscape() {
        assertEquals(300 to 50, widgetBounds(120, 50, 300, 180, landscape = true))
    }

    @Test fun boundsFallBackToOtherPositiveDimension() {
        assertEquals(300 to 50, widgetBounds(0, 0, 300, 50, landscape = false))
        assertEquals(120 to 180, widgetBounds(120, 180, 0, 0, landscape = true))
    }

    @Test fun boundsDefaultWhenBothDimensionCandidatesAreMissing() {
        assertEquals(120 to 50, widgetBounds(0, -1, 0, -1, landscape = false))
        assertEquals(120 to 50, widgetBounds(0, -1, 0, -1, landscape = true))
    }
}
