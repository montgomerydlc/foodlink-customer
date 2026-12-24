package com.example.foodlink_mobile.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.foodlink_mobile.ui.theme.WarningAmber

/** Lima bintang yang hanya bisa dibaca. */
@Composable
fun BintangRating(rating: Int, modifier: Modifier = Modifier, ukuran: Dp = 16.dp) {
    Row(modifier = modifier.clearAndSetSemantics { contentDescription = "$rating dari 5 bintang" }) {
        repeat(5) { indeks ->
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                tint = if (indeks < rating) WarningAmber else MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.size(ukuran)
            )
        }
    }
}
