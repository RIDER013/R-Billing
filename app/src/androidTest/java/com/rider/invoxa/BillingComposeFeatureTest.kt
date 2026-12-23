package com.rider.invoxa

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BillingComposeFeatureTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun homeShowsPrimaryBillingFeatures() {
        compose.onNodeWithText("R-Billing").assertIsDisplayed()
        compose.onNodeWithText("Customers").assertIsDisplayed()
        compose.onNodeWithText("Create invoice").assertIsDisplayed()
        compose.onNodeWithText("Business Operations").assertIsDisplayed()
        compose.onNodeWithText("RIDER Smart Assistant").assertIsDisplayed()
    }

    @Test
    fun customerScreenOpensAndReturnsHome() {
        compose.onNodeWithText("Customers").performClick()
        compose.onNodeWithText("Customers", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Back").performClick()
        compose.onNodeWithText("Create invoice").assertIsDisplayed()
    }

    @Test
    fun smartAssistantScreenOpens() {
        compose.onNodeWithText("RIDER Smart Assistant").performClick()
        compose.onNodeWithText("RIDER Smart Assistant", substring = true).assertIsDisplayed()
    }

    @Test
    fun businessOperationsScreenOpens() {
        compose.onNodeWithText("Business Operations").performClick()
        compose.onNodeWithText("Business Operations", substring = true).assertIsDisplayed()
    }
}
