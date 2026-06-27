package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.MatchProfile

@Composable
fun MainScreen(viewModel: MainViewModel) {
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val notificationEvent by viewModel.realtimeNotification.collectAsStateWithLifecycle()
    val matchProfile by viewModel.recentMatchProfile.collectAsStateWithLifecycle()
    val chatMatches by viewModel.chatMatches.collectAsStateWithLifecycle()
    val allMessages by viewModel.allMessages.collectAsStateWithLifecycle()

    // Calculate dynamic total unread chats count for bottom bar notification badge
    val totalUnread = chatMatches.map { match ->
        val matchId = match.id
        allMessages.count { msg -> msg.matchId == matchId && msg.senderId == "match" && !msg.isRead }
    }.sum()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Scaffold(
            bottomBar = {
                NavigationBar(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("main_bottom_nav"),
                    tonalElevation = 8.dp
                ) {
                    NavigationBarItem(
                        selected = activeTab == Tab.Swipe,
                        onClick = { viewModel.setTab(Tab.Swipe) },
                        icon = { Icon(imageVector = Icons.Default.Favorite, contentDescription = "Dating") },
                        label = { Text(viewModel.t("swipe_tab")) },
                        modifier = Modifier.testTag("tab_swipe_btn")
                    )

                    NavigationBarItem(
                        selected = activeTab == Tab.Chats,
                        onClick = { viewModel.setTab(Tab.Chats) },
                        icon = {
                            BadgedBox(
                                badge = {
                                    if (totalUnread > 0) {
                                        Badge { Text(totalUnread.toString()) }
                                    }
                                }
                            ) {
                                Icon(imageVector = Icons.AutoMirrored.Filled.Chat, contentDescription = "Chats")
                            }
                        },
                        label = { Text(viewModel.t("chats_tab")) },
                        modifier = Modifier.testTag("tab_chats_btn")
                    )

                    NavigationBarItem(
                        selected = activeTab == Tab.Profile,
                        onClick = { viewModel.setTab(Tab.Profile) },
                        icon = { Icon(imageVector = Icons.Default.Person, contentDescription = "Profile") },
                        label = { Text(viewModel.t("profile_tab")) },
                        modifier = Modifier.testTag("tab_profile_btn")
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = {
                        fadeIn(animationSpec = spring()) togetherWith fadeOut(animationSpec = spring())
                    },
                    label = "TabTransition"
                ) { tab ->
                    when (tab) {
                        Tab.Swipe -> SwipeScreen(viewModel)
                        Tab.Chats -> ChatsScreen(viewModel)
                        Tab.Profile -> ProfileScreen(viewModel)
                    }
                }
            }
        }

        // Floating overlay real-time notification banner (drawn on top of Scaffold in Box)
        AnimatedVisibility(
            visible = notificationEvent != null,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(16.dp)
                .fillMaxWidth()
        ) {
            notificationEvent?.let { ev ->
                NotificationBanner(ev) {
                    viewModel.selectChat(null) 
                    viewModel.setTab(Tab.Chats) 
                    viewModel.selectChat(
                        if (ev.avatarRes.startsWith("img_match")) {
                            if (ev.avatarRes.contains("anna")) "match_anna"
                            else if (ev.avatarRes.contains("dmitry")) "match_dmitry"
                            else if (ev.avatarRes.contains("elena")) "match_elena"
                            else ""
                        } else ""
                    )
                    viewModel.sendMessage("") 
                }
            }
        }

        // Pop up dialog celebrating profile Matches matches! (drawn on top of everything in Box)
        AnimatedVisibility(
            visible = matchProfile != null,
            enter = scaleIn() + fadeIn(),
            exit = scaleOut() + fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            matchProfile?.let { match ->
                MatchCelebrateOverlay(match, viewModel)
            }
        }
    }
}

@Composable
fun NotificationBanner(event: NotificationEvent, onClick: () -> Unit) {
    val context = LocalContext.current
    val avatarId = context.resources.getIdentifier(
        event.avatarRes,
        "drawable",
        context.packageName
    ).let { resId -> if (resId != 0) resId else R.drawable.ic_launcher_foreground }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("floating_notif_banner"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = avatarId),
                contentDescription = "Avatar",
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = event.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun MatchCelebrateOverlay(profile: MatchProfile, viewModel: MainViewModel) {
    val context = LocalContext.current
    val avatarId = context.resources.getIdentifier(
        profile.avatarResName,
        "drawable",
        context.packageName
    ).let { resId -> if (resId != 0) resId else R.drawable.ic_launcher_foreground }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f))
            .clickable { viewModel.closeMatchDialog() },
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .padding(24.dp)
                .fillMaxWidth()
                .clickable(enabled = false) {}
                .testTag("match_celebrate_card"),
            shape = RoundedCornerShape(32.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "🎉",
                    fontSize = 60.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = viewModel.t("match_title"),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = viewModel.t("match_text"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))

                Box(
                    modifier = Modifier
                        .size(140.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = avatarId),
                        contentDescription = profile.name,
                        modifier = Modifier
                            .size(130.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "${profile.name}, ${profile.age}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(28.dp))

                Button(
                    onClick = {
                        viewModel.closeMatchDialog()
                        viewModel.setTab(Tab.Chats)
                        viewModel.selectChat(profile.id)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("match_celebrate_chat_btn")
                ) {
                    Text(
                        text = viewModel.t("write_first_btn"),
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                TextButton(
                    onClick = { viewModel.closeMatchDialog() }
                ) {
                    Text(
                        text = viewModel.t("delete_acc_no"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
