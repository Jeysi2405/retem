package com.retem.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.retem.app.ui.components.RetemCardSurface
import com.retem.app.ui.components.RetemScreenHeader
import com.retem.app.ui.theme.RetemBlue
import com.retem.app.ui.theme.RetemBlueLight
import com.retem.app.ui.theme.RetemBlueSubtle
import com.retem.app.ui.theme.RetemCardBorder
import com.retem.app.ui.theme.RetemScreenPadding
import com.retem.app.ui.theme.RetemTextSecondary
import com.retem.app.ui.theme.RetemWhite

private data class ReleaseLog(
    val version: String,
    val tag: String? = null,
    val items: List<String>
)

private val RetemReleases = listOf(
    ReleaseLog(
        version = "v1.2.0",
        tag = "Latest",
        items = listOf(
            "Cleaned up spacing, typography, card borders, and touch targets across all screens",
            "Reordered bottom navigation tabs with History before Settings and smoother active states",
            "Added Projected and Used labels, aligned weekly bars, and animated bill breakdowns on Home",
            "Added camera contrast scrims, dimmed focus frame cutout, and cleaner permission layout on Scan",
            "Aligned History rows, added reading usage deltas, photo preview dialog, and delete confirmation",
            "Organized Settings into clear sections, aligned Start Date and Days inputs, and added New Cycle confirmation"
        )
    ),
    ReleaseLog(
        version = "v1.1.2",
        items = listOf(
            "Brought back the floating rounded nav bar with active screen indicator",
            "Compact icon and label sizes in the nav bar",
            "Added dedicated App Updates screen with auto-check toggle",
            "Added dedicated Changelog screen"
        )
    ),
    ReleaseLog(
        version = "v1.1.1",
        items = listOf(
            "Added clear labels under each nav icon",
            "Made icons brighter white across all screens"
        )
    ),
    ReleaseLog(
        version = "v1.1.0",
        items = listOf(
            "Minimal dark dot-vignette background with Google Sans and Phosphor icons",
            "Rounded buttons and removed hints and icon backgrounds",
            "Owner-set billing start date and duration",
            "Learn rates directly from water and electric billing receipts"
        )
    ),
    ReleaseLog(
        version = "v1.0.0",
        items = listOf(
            "Weekly water and electric meter photo scanner",
            "Official Meralco, Maynilad, and Manila Water bill estimator",
            "Built-in GitHub in-app updater"
        )
    )
)

@Composable
fun ChangelogScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = RetemScreenPadding, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        RetemScreenHeader(title = "Changelog", onBack = onBack)

        RetemReleases.forEach { release ->
            RetemCardSurface(
                borderColor = if (release.tag != null) RetemBlue.copy(alpha = 0.55f) else RetemCardBorder
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = release.version,
                            style = MaterialTheme.typography.titleLarge,
                            color = RetemWhite
                        )
                        release.tag?.let { badge ->
                            Surface(
                                shape = CircleShape,
                                color = RetemBlueSubtle
                            ) {
                                Text(
                                    text = badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RetemBlueLight,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        release.items.forEach { bullet ->
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "•",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = RetemBlueLight,
                                    modifier = Modifier.width(14.dp)
                                )
                                Text(
                                    text = bullet,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = RetemTextSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(
            modifier = Modifier
                .navigationBarsPadding()
                .height(24.dp)
        )
    }
}
