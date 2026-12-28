package com.example.englishlearning

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun PrimaryNavigationBar(selectedTab: PrimaryTab?, onSelect: (PrimaryTab) -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(68.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceAround
    ) {
        PrimaryNavigationItem("首页", PrimaryTab.HOME, selectedTab, onSelect)
        IconButton(onClick = { onSelect(PrimaryTab.VOICE) }) {
            Icon(
                Icons.Outlined.Mic,
                contentDescription = "实时对话翻译",
                tint = if (selectedTab == PrimaryTab.VOICE) Accent else Muted,
                modifier = Modifier.size(27.dp)
            )
        }
        PrimaryNavigationItem("我的", PrimaryTab.PROFILE, selectedTab, onSelect)
    }
}

@Composable
private fun PrimaryNavigationItem(
    label: String,
    tab: PrimaryTab,
    selectedTab: PrimaryTab?,
    onSelect: (PrimaryTab) -> Unit
) {
    IconButton(onClick = { onSelect(tab) }) {
        Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
            val tint = if (selectedTab == tab) Accent else Muted
            Icon(
                imageVector = if (tab == PrimaryTab.HOME) Icons.Outlined.Home else Icons.Outlined.Person,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(23.dp)
            )
            Text(label, fontSize = 10.sp, color = tint)
        }
    }
}
