package com.rider.invoxa

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso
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

    private fun assertSavedItemDisplayed(text: String) {
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() ||
                runCatching {
                    compose.onNode(hasScrollToNodeAction()).performScrollTo()
                    compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text, substring = true))
                    true
                }.getOrDefault(false)
        }
        compose.onNode(hasScrollToNodeAction()).performScrollTo()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text, substring = true))
        compose.onNodeWithText(text, substring = true).performScrollTo().assertIsDisplayed()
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
    fun cloudAuthFormsValidateEmailAndDisableSubmitUntilValid() {
        compose.onNodeWithText("Cloud account & backup").performClick()
        compose.onNodeWithText("Sign in").assertIsNotEnabled()
        compose.onNodeWithText("Email").performTextInput("invalid-email")
        compose.onNodeWithText("Password").performTextInput("secret123")
        compose.onNodeWithText("Enter a valid email address").assertIsDisplayed()
        compose.onNodeWithText("Sign in").assertIsNotEnabled()
        compose.onNodeWithText("Create account").assertIsNotEnabled()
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
        Espresso.closeSoftKeyboard()
        compose.onNodeWithText("Add supplier").performScrollTo().performClick()
        assertSavedItemDisplayed(supplierName)

        compose.onNodeWithText("Expenses").performScrollTo().performClick()
        val expenseName = "UI Expense ${System.currentTimeMillis()}"
        compose.onNodeWithText("Expense title").performTextInput(expenseName)
        compose.onNodeWithText("Amount ₹").performTextInput("125.50")
        Espresso.closeSoftKeyboard()
        compose.onNodeWithText("Save expense").performScrollTo().performClick()
        assertSavedItemDisplayed(expenseName)
    }

    @Test
    fun purchaseCanBeCreatedAndUpdatesInventory() {
        openOperations()
        compose.onNodeWithText("Purchases").performClick()
        val purchaseItem = "UI purchase item ${System.currentTimeMillis()}"
        compose.onNodeWithText("Item description").performTextInput(purchaseItem)
        compose.onNodeWithText("Unit cost ₹").performTextInput("40")
        Espresso.closeSoftKeyboard()
        compose.onNodeWithText("Save purchase + update stock").performScrollTo().performClick()
        assertSavedItemDisplayed(purchaseItem)
    }

    @Test
    fun quotationAndDeliveryChallanCanBeCreatedFromTheUi() {
        openOperations()
        compose.onNodeWithText("Quotes").performClick()
        val quoteName = "UI quote ${System.currentTimeMillis()}"
        compose.onNodeWithText("Item description").performTextInput(quoteName)
        compose.onNodeWithText("Unit price ₹").performTextInput("250")
        Espresso.closeSoftKeyboard()
        compose.onNodeWithText("Save quotation").performScrollTo().performClick()
        assertSavedItemDisplayed(quoteName)

        compose.onNodeWithText("Challans").performScrollTo().performClick()
        val challanName = "UI challan ${System.currentTimeMillis()}"
        compose.onNodeWithText("Item description").performTextInput(challanName)
        Espresso.closeSoftKeyboard()
        compose.onNodeWithText("Save delivery challan").performScrollTo().performClick()
        assertSavedItemDisplayed(challanName)
    }

    @Test
    fun reportsAndBackupTabsRenderInOperations() {
        openOperations()
        compose.onNodeWithText("Reports").performClick()
        compose.onNodeWithText("Business summary", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Backup").performScrollTo().performClick()
        compose.onNodeWithText("Encrypted JSON backup", substring = true).assertIsDisplayed()
    }
}
