package dev.local.binpreview

import org.junit.Assert.assertEquals
import org.junit.Test

class BinIllustrationTest {
    @Test fun eachBinTypeUsesItsMatchingIllustration() {
        assertEquals(R.drawable.bin_food, BinType.FOOD.illustrationRes)
        assertEquals(R.drawable.bin_recycling, BinType.RECYCLING.illustrationRes)
        assertEquals(R.drawable.bin_paper, BinType.PAPER.illustrationRes)
        assertEquals(R.drawable.bin_refuse, BinType.REFUSE.illustrationRes)
        assertEquals(R.drawable.bin_garden, BinType.GARDEN.illustrationRes)
        assertEquals(R.drawable.bin_other, BinType.OTHER.illustrationRes)
    }
}
