package com.inventra.android

import com.inventra.android.core.CurrencyFormatter
import com.inventra.android.data.local.entity.ProductEntity
import com.inventra.android.ui.pos.PosCartLine
import org.junit.Assert.assertEquals
import org.junit.Test

class InventraPosUnitTest {

    @Test
    fun formatZmwFormatsWithTwoDecimalsAndThousandsSeparator() {
        assertEquals("ZMW 37.00", CurrencyFormatter.formatZmw(37.0))
        assertEquals("ZMW 1,250.50", CurrencyFormatter.formatZmw(1250.5))
    }

    @Test
    fun formatCompactZmwOmitsDecimalsForWholeNumbers() {
        assertEquals("ZMW 0", CurrencyFormatter.formatCompactZmw(0.0))
        assertEquals("ZMW 250", CurrencyFormatter.formatCompactZmw(250.0))
        assertEquals("ZMW 17.50", CurrencyFormatter.formatCompactZmw(17.5))
    }

    @Test
    fun initialsBuildsMonogramCorrectly() {
        assertEquals("BD", CurrencyFormatter.initials("Boom detergent Paste"))
        assertEquals("PS", CurrencyFormatter.initials("Peaceful Sleep"))
        assertEquals("BR", CurrencyFormatter.initials("Bread"))
    }

    @Test
    fun posCartLineComputesSubtotalWithDiscountAndClampsZero() {
        val product = ProductEntity(
            organizationId = "org-1",
            name = "Bread",
            sellingPrice = 17.0
        )
        val line = PosCartLine(
            product = product,
            availableStock = 10.0,
            priceText = "17",
            qtyText = "2",
            discountText = "4"
        )
        assertEquals(30.0, line.subtotal, 0.001)

        val overDiscounted = line.copy(discountText = "100")
        assertEquals(0.0, overDiscounted.subtotal, 0.001)
    }
}
