package com.example.cmu_8230289_8230125_8230178.presentation.social

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cmu_8230289_8230125_8230178.R

import com.example.cmu_8230289_8230125_8230178.data.repository.SocialRepository
import com.example.cmu_8230289_8230125_8230178.presentation.social.feed.FeedScreen
import com.example.cmu_8230289_8230125_8230178.presentation.social.feed.FeedViewModel
import com.example.cmu_8230289_8230125_8230178.presentation.social.friends.FriendsScreen
import com.example.cmu_8230289_8230125_8230178.presentation.social.rankings.RankingsScreen
import com.example.cmu_8230289_8230125_8230178.presentation.social.rankings.RankingsViewModel

@Composable
fun SocialScreen() {
    var selectedTab by remember { mutableIntStateOf(0) }

    val repository = remember { SocialRepository() }
    val feedViewModel: FeedViewModel = viewModel { FeedViewModel(repository) }
    val rankingsViewModel: RankingsViewModel = viewModel { RankingsViewModel(repository) }
    val socialViewModel: SocialViewModel = viewModel { SocialViewModel(repository) }

    SocialContent(
        selectedTab = selectedTab,
        onTabSelected = { selectedTab = it },
        feedViewModel = feedViewModel,
        rankingsViewModel = rankingsViewModel,
        socialViewModel = socialViewModel
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SocialContent(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    feedViewModel: FeedViewModel = viewModel { FeedViewModel(SocialRepository()) },
    rankingsViewModel: RankingsViewModel = viewModel { RankingsViewModel(SocialRepository()) },
    socialViewModel: SocialViewModel = viewModel { SocialViewModel(SocialRepository()) }
) {
    val tabs = listOf(
        stringResource(R.string.social_feed),
        stringResource(R.string.social_rankings),
        stringResource(R.string.social_friends)
    )

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Text(
                text = stringResource(R.string.nav_social),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(16.dp))

            SecondaryTabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { onTabSelected(index) },
                        text = { Text(title, fontWeight = FontWeight.SemiBold) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when (selectedTab) {
                    0 -> FeedScreen(viewModel = feedViewModel)
                    1 -> RankingsScreen(viewModel = rankingsViewModel)
                    2 -> FriendsScreen(viewModel = socialViewModel)
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Social")
@Composable
fun SocialScreenPreview() {
    MaterialTheme {
        SocialContent(
            selectedTab = 0,
            onTabSelected = {}
        )
    }
}