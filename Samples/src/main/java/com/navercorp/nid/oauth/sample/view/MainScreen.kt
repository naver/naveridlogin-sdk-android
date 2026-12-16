package com.navercorp.nid.oauth.sample.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.navercorp.nid.oauth.sample.domain.type.SampleAction
import com.navercorp.nid.oauth.sample.viewModel.MainUiState
import com.navercorp.nid.oauth.view.NidLoginButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    state: MainUiState,
    onAction: (SampleAction) -> Unit,
    onBindLoginButton: (NidLoginButton) -> Unit,
    onOpenSettings: () -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("네아로 SDK Sample") },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = "설정")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    actionIconContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = innerPadding.calculateTopPadding(),
                bottom = innerPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                AccountCard(
                    isLoggedIn = state.isLoggedIn,
                    expiresAt = state.expiresAt,
                    loginRun = state.outcomeOf(SampleAction.LOGIN),
                    onBindLoginButton = onBindLoginButton,
                )
            }

            item {
                StoredValueSection(
                    accessToken = state.accessToken,
                    expiresAt = state.expiresAt,
                    tokenType = state.tokenType,
                    loginState = state.loginState,
                    idToken = state.idToken,
                )
            }

            SampleAction.Section.entries.forEach { section ->
                item { SectionTitle(section.title) }

                items(SampleAction.actions(section)) { action ->
                    ActionRow(
                        action = action,
                        run = state.outcomeOf(action),
                        showsApiPath = state.settings.showsApiPath,
                        isRunning = state.runningAction == action,
                        isEnabled = state.runningAction == null,
                        onClick = { onAction(action) },
                    )
                }
            }
        }
    }
}
