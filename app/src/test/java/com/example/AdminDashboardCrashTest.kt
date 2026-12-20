package com.example

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.data.repository.ParlourRepository
import com.example.ui.screens.admin.AdminDashboardScreen
import com.example.ui.screens.salon.SalonOwnerPortalScreen
import com.example.ui.theme.KhushiBeautyTheme
import com.example.ui.viewmodel.ParlourViewModel
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdminDashboardCrashTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun clickTabInHorizontalRow(tag: String) {
        val horizontalListMatcher = SemanticsMatcher.keyIsDefined(
            SemanticsProperties.HorizontalScrollAxisRange
        )
        composeTestRule.onAllNodes(horizontalListMatcher)
            .onFirst()
            .performScrollToNode(hasTestTag(tag))
        composeTestRule.onNodeWithTag(tag).performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun adminPortal_opensAndSwitchesAllTabsWithoutCrash() {
        val repo = ParlourRepository.getInstance()
        val vm = ParlourViewModel(repo)
        composeTestRule.setContent {
            KhushiBeautyTheme {
                SalonOwnerPortalScreen(
                    viewModel = vm,
                    onLogout = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        listOf(
            "admin_tab_customers",
            "admin_tab_gallery",
            "admin_tab_services",
            "admin_tab_staff",
            "admin_tab_settings",
            "admin_tab_daily"
        ).forEach { tag ->
            clickTabInHorizontalRow(tag)
        }
    }

    @Test
    fun superAdminDashboard_opensAndSwitchesAllTabsWithoutCrash() {
        val repo = ParlourRepository.getInstance()
        val vm = ParlourViewModel(repo)
        composeTestRule.setContent {
            KhushiBeautyTheme {
                AdminDashboardScreen(
                    viewModel = vm,
                    onLogout = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        listOf(
            "super_admin_tab_customers",
            "super_admin_tab_gallery",
            "super_admin_tab_services",
            "super_admin_tab_staff",
            "super_admin_tab_offers",
            "super_admin_tab_reports",
            "super_admin_tab_settings",
            "super_admin_tab_daily"
        ).forEach { tag ->
            clickTabInHorizontalRow(tag)
        }
    }
}
