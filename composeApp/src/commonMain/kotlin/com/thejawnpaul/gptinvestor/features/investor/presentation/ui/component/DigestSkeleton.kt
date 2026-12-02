package com.thejawnpaul.gptinvestor.features.investor.presentation.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.components.GiCard
import com.thejawnpaul.gptinvestor.theme.components.GiSkeleton

@Composable
internal fun DigestSkeleton(modifier: Modifier = Modifier) {
    GiCard(modifier = modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(GiSpace.x3), verticalAlignment = Alignment.CenterVertically) {
            GiSkeleton(modifier = Modifier.size(40.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(GiSpace.x2)) {
                GiSkeleton(modifier = Modifier.fillMaxWidth(0.5f).height(14.dp))
                GiSkeleton(modifier = Modifier.fillMaxWidth(0.3f).height(12.dp))
            }
        }
        GiSkeleton(modifier = Modifier.fillMaxWidth().height(14.dp))
        GiSkeleton(modifier = Modifier.fillMaxWidth(0.7f).height(14.dp))
        GiSkeleton(modifier = Modifier.fillMaxWidth().height(56.dp))
    }
}
