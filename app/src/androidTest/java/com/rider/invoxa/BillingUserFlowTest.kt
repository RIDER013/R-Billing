package com.rider.invoxa

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BillingUserFlowTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun customerInventoryInvoiceAndOfflinePaymentFlowWorks() {
        composeRule.onNodeWithText("Customers").performClick()
        composeRule.onNodeWithText("Add").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Add customer").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Add customer").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Name *").performScrollTo().assertIsDisplayed().performTextInput("Emulator QA customer")
        composeRule.onNodeWithText("Phone").performScrollTo().performTextInput("9000000099")
        Espresso.closeSoftKeyboard()
        composeRule.onNodeWithText("Save customer").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Emulator QA customer").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Emulator QA customer").assertExists()
        composeRule.waitUntil(timeoutMillis = 5_000) { composeRule.onAllNodesWithText("Back").fetchSemanticsNodes().isNotEmpty() }
        composeRule.onNodeWithText("Back").performClick()

        composeRule.onNodeWithText("Inventory (0 low stock)").performClick()
        composeRule.onNodeWithText("Add product").performClick()
        composeRule.onNodeWithText("Product name *").performScrollTo().performTextInput("Emulator QA product")
        composeRule.onNodeWithText("SKU / code").performScrollTo().performTextInput("EMU-QA-01")
        composeRule.onNodeWithText("Current stock").performScrollTo().performTextInput("10")
        composeRule.onNodeWithText("Low-stock alert level").performScrollTo().performTextInput("2")
        composeRule.onNodeWithText("Barcode").performScrollTo().performTextInput("8900000000099")
        Espresso.closeSoftKeyboard()
        composeRule.onNodeWithText("Save product").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Emulator QA product").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Emulator QA product").assertExists()
        composeRule.onNodeWithText("Back").performClick()

        composeRule.onNodeWithText("Create invoice").performClick()
        composeRule.onNodeWithText("Walk-in customer").performClick()
        composeRule.onNodeWithText("Emulator QA customer").performClick()
        composeRule.onNodeWithText("Description").performScrollTo().performTextInput("QA service")
        composeRule.onNodeWithText("Quantity").performScrollTo().performTextInput("2")
        composeRule.onNodeWithText("Unit price ₹").performScrollTo().performTextInput("100")
        composeRule.onNodeWithText("GST / Tax %").performScrollTo().performTextInput("18")
        composeRule.onNodeWithText("Discount ₹").performScrollTo().performTextInput("0")
        Espresso.closeSoftKeyboard()
        composeRule.onNodeWithText("Save invoice").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Invoice history").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Invoice history").assertExists()
        composeRule.onNodeWithText("QA service").assertExists()

        composeRule.onNodeWithText("Payment").performClick()
        composeRule.onNodeWithText("Amount received (₹)").performScrollTo().performTextInput("50")
        Espresso.closeSoftKeyboard()
        composeRule.onNodeWithText("Save offline payment").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("PARTIAL").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("PARTIAL").assertExists()
    }
}
