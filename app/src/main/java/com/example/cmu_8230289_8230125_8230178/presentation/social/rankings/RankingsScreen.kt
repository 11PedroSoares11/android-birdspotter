package com.example.cmu_8230289_8230125_8230178.presentation.social.rankings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cmu_8230289_8230125_8230178.R
import com.example.cmu_8230289_8230125_8230178.domain.model.User

@Composable
fun RankingsScreen(
    viewModel: RankingsViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val users = uiState.rankingUsers
    val isLoading = uiState.isLoading
    val category = uiState.selectedCategory

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth()
        ) {
            SegmentedButton(
                selected = category == RankingCategory.SPECIES,
                onClick = { viewModel.onEvent(RankingsEvent.SetCategory(RankingCategory.SPECIES)) },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
            ) {
                Text(stringResource(R.string.rankings_total_species), fontSize = 14.sp)
            }
            SegmentedButton(
                selected = category == RankingCategory.TOTAL_BIRDS,
                onClick = { viewModel.onEvent(RankingsEvent.SetCategory(RankingCategory.TOTAL_BIRDS)) },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
            ) {
                Text(stringResource(R.string.rankings_total_birds), fontSize = 14.sp)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (users.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.rankings_empty))
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(users) { index, user ->
                    RankingItemCard(
                        position = index + 1,
                        user = user,
                        category = category
                    )
                }
            }
        }
    }
}

@Composable
fun RankingItemCard(
    position: Int,
    user: User,
    category: RankingCategory
) {
    val cardColor = when (position) {
        1 -> Color(0xFFFFD700).copy(alpha = 0.25f)
        2 -> Color(0xFFC0C0C0).copy(alpha = 0.25f)
        3 -> Color(0xFFCD7F32).copy(alpha = 0.25f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = cardColor),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "#$position",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                modifier = Modifier.width(36.dp)
            )

            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = user.name.take(1).uppercase(),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = user.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                if (user.bio.isNotEmpty()) {
                    Text(
                        text = user.bio,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }

            val speciesText = stringResource(R.string.species_suffix)
            val birdsText = stringResource(R.string.birds_suffix)
            val scoreText = when (category) {
                RankingCategory.SPECIES -> "${user.totalDiscovered} $speciesText"
                RankingCategory.TOTAL_BIRDS -> "${user.totalObservations} $birdsText"
            }

            Text(
                text = scoreText,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                fontSize = 14.sp
            )
        }
    }
}