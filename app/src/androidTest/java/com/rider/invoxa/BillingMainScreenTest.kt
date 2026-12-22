package com.rider.invoxa

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BillingMainScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appLaunchesAndPrimaryFeatureScreensOpen() {
        composeRule.onNodeWithText("R-Billing").assertExists()
        composeRule.onNodeWithText("Customers").assertExists()
        composeRule.onNodeWithText("Create invoice").assertExists()
        composeRule.onNodeWithText("Invoice history").assertExists()
        composeRule.onNodeWithText("Inventory (0 low stock)").assertExists()
        composeRule.onNodeWithText("RIDER Smart Assistant").assertExists()
        composeRule.onNodeWithText("Business profile").assertExists()
        composeRule.onNodeWithText("Business Operations").assertExists()

        composeRule.onNodeWithText("Customers").performClick()
        composeRule.onNodeWithText("Search name, phone or email").assertExists()
        composeRule.onNodeWithText("Back").performClick()

        composeRule.onNodeWithText("Invoice history").performClick()
        composeRule.onNodeWithText("Search invoice or customer").assertExists()
        composeRule.onNodeWithText("Back").performClick()

        composeRule.onNodeWithText("Inventory (0 low stock)").performClick()
        composeRule.onNodeWithText("Low-stock products: 0").assertExists()
        composeRule.onNodeWithText("Back").performClick()

        composeRule.onNodeWithText("RIDER Smart Assistant").performClick()
        composeRule.onNodeWithText("Offline insights • No API key or internet required").assertExists()
        composeRule.onNodeWithText("Back").performClick()

        composeRule.onNodeWithText("Business profile").performClick()
        composeRule.onNodeWithText("GSTIN").assertExists()
        composeRule.onNodeWithText("Save profile").performClick()

        composeRule.onNodeWithText("Business Operations").performClick()
        composeRule.onNodeWithText("Supplier name").assertExists()

        composeRule.onNodeWithText("Purchases").performClick()
        composeRule.onNodeWithText("Purchase number").assertExists()
        composeRule.onNodeWithText("Purchase date (yyyy-MM-dd)").assertExists()
        composeRule.onNodeWithText("Purchase notes (optional)").assertExists()

        composeRule.onNodeWithText("Expenses").performClick()
        composeRule.onNodeWithText("Expense title").assertExists()
        composeRule.onNodeWithText("Expense date (yyyy-MM-dd)").assertExists()
        composeRule.onNodeWithText("Payment method").assertExists()

        composeRule.onNodeWithText("Quotes").performClick()
        composeRule.onNodeWithText("Quotation number").assertExists()
        composeRule.onNodeWithText("Valid until (yyyy-MM-dd, optional)").assertExists()
        composeRule.onNodeWithText("Quotation notes").assertExists()

        composeRule.onNodeWithText("Challans").performClick()
        composeRule.onNodeWithText("Delivery challan number").assertExists()
        composeRule.onNodeWithText("Reference / order number").assertExists()
        composeRule.onNodeWithText("Challan notes").assertExists()

        composeRule.onNodeWithText("Reports").performClick()
        composeRule.onNodeWithText("Business summary • All time").assertExists()
        composeRule.onNodeWithText("From date (yyyy-MM-dd)").assertExists()
        composeRule.onNodeWithText("To date (yyyy-MM-dd)").assertExists()
        composeRule.onNodeWithText("Share report").assertExists()
    }
}
