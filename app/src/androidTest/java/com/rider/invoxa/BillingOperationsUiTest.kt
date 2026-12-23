package com.rider.invoxa

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BillingOperationsUiTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun openOperations() {
        compose.onNodeWithText("Business Operations").performClick()
        compose.onNodeWithText("Supplier name").assertIsDisplayed()
    }

    @Test
    fun cloudAccountScreenShowsAuthenticationAndSyncEntryPoints() {
        compose.onNodeWithText("Cloud account & backup").performClick()
        compose.onNodeWithText("Cloud account & sync").assertIsDisplayed()
        compose.onNodeWithText("Password").assertIsDisplayed()
        compose.onNodeWithText("Sign in").assertIsDisplayed()
        compose.onNodeWithText("Create account").assertIsDisplayed()
        compose.onNodeWithText("Back").performClick()
        compose.onNodeWithText("Create invoice").assertIsDisplayed()
    }

    @Test
    fun everyBusinessOperationsTabShowsItsPrimaryForm() {
        openOperations()
        compose.onNodeWithText("Expenses").performClick()
        compose.onNodeWithText("Expense title").assertIsDisplayed()
        compose.onNodeWithText("Amount ₹").assertIsDisplayed()
        compose.onNodeWithText("Purchases").performClick()
        compose.onNodeWithText("Purchase number").assertIsDisplayed()
        compose.onNodeWithText("Quantity received").assertIsDisplayed()
        compose.onNodeWithText("Quotes").performClick()
        compose.onNodeWithText("Quotation number").assertIsDisplayed()
        compose.onNodeWithText("Quotation item 1").assertIsDisplayed()
        compose.onNodeWithText("Challans").performScrollTo().performClick()
        compose.onNodeWithText("Delivery challan number").assertIsDisplayed()
        compose.onNodeWithText("Challan item 1").assertIsDisplayed()
        compose.onNodeWithText("Reports").performClick()
        compose.onNodeWithText("Business summary", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Sales total").assertIsDisplayed()
        compose.onNodeWithText("Expenses total").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun supplierAndExpenseCanBeCreatedFromTheUi() {
        openOperations()
        val supplierName = "UI Supplier ${System.currentTimeMillis()}"
        compose.onNodeWithText("Supplier name").performTextInput(supplierName)
        compose.onNodeWithText("Phone").performTextInput("9000000081")
        compose.onNodeWithText("Add supplier").performClick()
        compose.waitForIdle()
        compose.onNodeWithText(supplierName).performScrollTo().assertIsDisplayed()

        compose.onNodeWithText("Expenses").performClick()
        val expenseName = "UI Expense ${System.currentTimeMillis()}"
        compose.onNodeWithText("Expense title").performTextInput(expenseName)
        compose.onNodeWithText("Amount ₹").performTextInput("125.50")
        compose.onNodeWithText("Save expense").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText(expenseName).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun purchaseCanBeCreatedAndUpdatesInventory() {
        openOperations()
        compose.onNodeWithText("Purchases").performClick()
        val purchaseItem = "UI purchase item ${System.currentTimeMillis()}"
        compose.onNodeWithText("Item description").performTextInput(purchaseItem)
        compose.onNodeWithText("Unit cost ₹").performTextInput("40")
        compose.onNodeWithText("Save purchase + update stock").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText(purchaseItem).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun quotationAndDeliveryChallanCanBeCreatedFromTheUi() {
        openOperations()
        compose.onNodeWithText("Quotes").performClick()
        val quoteName = "UI quote ${System.currentTimeMillis()}"
        compose.onNodeWithText("Item description").performTextInput(quoteName)
        compose.onNodeWithText("Unit price ₹").performTextInput("250")
        compose.onNodeWithText("Save quotation").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText(quoteName).performScrollTo().assertIsDisplayed()

        compose.onNodeWithText("Challans").performScrollTo().performClick()
        val challanName = "UI challan ${System.currentTimeMillis()}"
        compose.onNodeWithText("Item description").performTextInput(challanName)
        compose.onNodeWithText("Save delivery challan").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText(challanName).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun incompleteQuotationAndChallanRowsCannotBeSaved() {
        openOperations()
        compose.onNodeWithText("Quotes").performClick()
        compose.onNodeWithText("Save quotation").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText("Challans").performScrollTo().performClick()
        compose.onNodeWithText("Save delivery challan").performScrollTo().assertIsNotEnabled()
    }
}
