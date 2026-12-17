package com.openmonetis.feature.home.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.openmonetis.core.data.repository.AppSessionSnapshot
import com.openmonetis.core.designsystem.components.LucideIcons
import com.openmonetis.core.designsystem.components.OpenMonetisPersonAvatar
import com.openmonetis.core.designsystem.components.OpenMonetisSurfaceCard
import com.openmonetis.core.designsystem.theme.OpenMonetisRadii
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.designsystem.theme.asTabularMono
import com.openmonetis.feature.home.MainTab
import com.openmonetis.feature.home.WalletSection

@Composable
fun MenuTab(
    snapshot: AppSessionSnapshot,
    inboxPendingCount: Int,
    contentPadding: PaddingValues,
    onNavigateToTab: (MainTab) -> Unit,
    onOpenWalletSection: (WalletSection) -> Unit,
    onOpenBudgets: () -> Unit = {},
    onOpenGoals: () -> Unit = {},
    onOpenDebts: () -> Unit = {},
    onOpenInstallmentsReport: () -> Unit = {},
    onOpenRecurringReport: () -> Unit = {},
    onOpenCommitmentsReport: () -> Unit = {},
    onOpenCategoryTrendsReport: () -> Unit = {},
    onOpenPeople: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenTags: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenAttachments: () -> Unit,
    onOpenCompanion: () -> Unit,
    onOpenSettings: () -> Unit,
    /** API value of the dock's configurable shortcut: that destination is already one tap away. */
    dockShortcut: String = "inbox",
) {
    val colors = OpenMonetisTheme.colors
    fun inDock(destination: String) = dockShortcut == destination
    val user = snapshot.session?.user
    val instance = snapshot.instanceConfig

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // User profile header card -> quick entry to Settings
        item(key = "menu_profile") {
            OpenMonetisSurfaceCard(
                modifier = Modifier.clickable(onClick = onOpenSettings),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    OpenMonetisPersonAvatar(
                        name = user?.name ?: "OpenMonetis",
                        avatarUrl = user?.image,
                        size = 48.dp,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = user?.name ?: "Conta conectada",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.foreground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = instance?.displayHost ?: user?.email.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedForeground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = LucideIcons.ChevronRight,
                        contentDescription = "Abrir ajustes",
                        tint = colors.mutedForeground,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        // Lançamentos and Carteira (accounts + cards) always live in the dock, so the menu only
        // keeps the Inbox here, when it is not the dock shortcut.
        if (!inDock("inbox")) {
            item(key = "menu_finance") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MenuSectionHeader("Finanças")
                    OpenMonetisSurfaceCard(contentPadding = PaddingValues(0.dp)) {
                        MenuLinkRow(
                            icon = LucideIcons.Inbox,
                            title = "Caixa de entrada",
                            subtitle = "Revise as capturas do Companion",
                            badgeText = if (inboxPendingCount > 0) "$inboxPendingCount" else null,
                            onClick = { onNavigateToTab(MainTab.INBOX) },
                        )
                    }
                }
            }
        }

        // Planejamento financeiro (the dock shortcut, if any of these, is left out)
        menuSection(
            key = "menu_planning",
            header = "Planejamento",
            entries = listOfNotNull(
                MenuEntry(LucideIcons.Target, "Orçamentos", "Limites mensais por categoria", onOpenBudgets)
                    .takeUnless { inDock("budgets") },
                MenuEntry(LucideIcons.Goal, "Metas", "Objetivos, prazos e aportes", onOpenGoals)
                    .takeUnless { inDock("goals") },
                MenuEntry(LucideIcons.ReceiptText, "Dívidas", "Dívidas, acordos e pagamentos", onOpenDebts),
            ),
        )

        // Relatórios (read-only analyses computed by the API, as in the web's "Relatórios" menu)
        menuSection(
            key = "menu_reports",
            header = "Relatórios",
            entries = listOf(
                MenuEntry(LucideIcons.FileChartColumn, "Evolução por categoria", "Gastos e receitas mês a mês", onOpenCategoryTrendsReport),
                MenuEntry(LucideIcons.Gauge, "Compromissos futuros", "Quanto da renda já está comprometido", onOpenCommitmentsReport),
                MenuEntry(LucideIcons.CalendarClock, "Despesas parceladas", "Acompanhe compras parceladas", onOpenInstallmentsReport),
                MenuEntry(LucideIcons.RefreshCw, "Despesas recorrentes", "Receitas e despesas que se repetem", onOpenRecurringReport),
            ),
        )

        // Organização (matching OpenMonetis Web/PWA navigation)
        menuSection(
            key = "menu_organization",
            header = "Organização",
            entries = listOfNotNull(
                MenuEntry(LucideIcons.Users, "Pessoas", "Quem participa dos lançamentos", onOpenPeople)
                    .takeUnless { inDock("people") },
                MenuEntry(LucideIcons.Tags, "Categorias", "Classificação de receitas e despesas", onOpenCategories)
                    .takeUnless { inDock("categories") },
                MenuEntry(LucideIcons.Tag, "Etiquetas", "Assuntos e projetos dos lançamentos", onOpenTags),
                MenuEntry(LucideIcons.NotebookText, "Anotações", "Notas de texto e listas de tarefas", onOpenNotes)
                    .takeUnless { inDock("notes") },
                MenuEntry(LucideIcons.Paperclip, "Anexos", "Comprovantes e documentos", onOpenAttachments)
                    .takeUnless { inDock("attachments") },
            ),
        )

        // Aplicativo
        item(key = "menu_app") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MenuSectionHeader("Aplicativo")
                OpenMonetisSurfaceCard(contentPadding = PaddingValues(0.dp)) {
                    MenuLinkRow(
                        icon = LucideIcons.Smartphone,
                        title = "Companion",
                        subtitle = "Captura automática de notificações",
                        onClick = onOpenCompanion,
                    )
                    MenuDivider()
                    MenuLinkRow(
                        icon = LucideIcons.Settings,
                        title = "Ajustes",
                        subtitle = "Perfil, preferências, segurança e aparelho",
                        onClick = onOpenSettings,
                    )
                }
            }
        }
    }
}

private data class MenuEntry(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val onClick: () -> Unit,
)

private fun LazyListScope.menuSection(key: String, header: String, entries: List<MenuEntry>) {
    if (entries.isEmpty()) return
    item(key = key) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MenuSectionHeader(header)
            OpenMonetisSurfaceCard(contentPadding = PaddingValues(0.dp)) {
                entries.forEachIndexed { index, entry ->
                    if (index > 0) MenuDivider()
                    MenuLinkRow(
                        icon = entry.icon,
                        title = entry.title,
                        subtitle = entry.subtitle,
                        onClick = entry.onClick,
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuSectionHeader(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
        ),
        color = OpenMonetisTheme.colors.mutedForeground,
        modifier = Modifier.padding(start = 8.dp),
    )
}

@Composable
private fun MenuDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 52.dp, end = 16.dp),
        color = OpenMonetisTheme.colors.border,
    )
}

@Composable
private fun MenuLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badgeText: String? = null,
    onClick: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.mutedForeground,
            modifier = Modifier.size(22.dp),
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                color = colors.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedForeground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (!badgeText.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                    .background(colors.brand)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.asTabularMono().copy(fontWeight = FontWeight.Bold),
                    color = colors.primaryForeground,
                )
            }
        }

        Icon(
            imageVector = LucideIcons.ChevronRight,
            contentDescription = null,
            tint = colors.mutedForeground.copy(alpha = 0.7f),
            modifier = Modifier.size(18.dp),
        )
    }
}
