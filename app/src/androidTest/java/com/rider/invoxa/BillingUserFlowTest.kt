package com.rider.invoxa

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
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
        composeRule.onNodeWithText("Add customer").assertIsDisplayed()
        composeRule.onNodeWithText("Name *").assertIsDisplayed().performTextInput("Emulator QA customer")
        composeRule.onNodeWithText("Phone").performTextInput("9000000099")
        composeRule.onNodeWithText("Save customer").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Emulator QA customer").assertExists()
        composeRule.waitUntil(timeoutMillis = 5_000) { composeRule.onAllNodesWithText("Back").fetchSemanticsNodes().isNotEmpty() }
        composeRule.onNodeWithText("Back").performClick()

        composeRule.onNodeWithText("Inventory (0 low stock)").performClick()
        composeRule.onNodeWithText("Add product").performClick()
        composeRule.onNodeWithText("Product name *").performTextInput("Emulator QA product")
        composeRule.onNodeWithText("SKU / code").performTextInput("EMU-QA-01")
        composeRule.onNodeWithText("Current stock").performTextInput("10")
        composeRule.onNodeWithText("Low-stock alert level").performTextInput("2")
        composeRule.onNodeWithText("Barcode").performTextInput("8900000000099")
        composeRule.onNodeWithText("Save product").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Emulator QA product").assertExists()
        composeRule.onNodeWithText("Back").performClick()

        composeRule.onNodeWithText("Create invoice").performClick()
        composeRule.onNodeWithText("Walk-in customer").performClick()
        composeRule.onNodeWithText("Emulator QA customer").performClick()
        composeRule.onNodeWithText("Description").performTextInput("QA service")
        composeRule.onNodeWithText("Quantity").performTextInput("2")
        composeRule.onNodeWithText("Unit price ₹").performTextInput("100")
        composeRule.onNodeWithText("GST / Tax %").performTextInput("18")
        composeRule.onNodeWithText("Discount ₹").performTextInput("0")
        composeRule.onNodeWithText("Save invoice").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Invoice history").assertExists()
        composeRule.onNodeWithText("QA service").assertExists()

        composeRule.onNodeWithText("Payment").performClick()
        composeRule.onNodeWithText("Amount received (₹)").performTextInput("50")
        composeRule.onNodeWithText("Save offline payment").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("PARTIAL").assertExists()
    }
}
