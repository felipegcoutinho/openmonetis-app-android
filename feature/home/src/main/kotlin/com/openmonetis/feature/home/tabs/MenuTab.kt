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
) {
    val colors = OpenMonetisTheme.colors
    val user = snapshot.session?.user
    val instance = snapshot.instanceConfig

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // User profile header card -> quick entry to Settings
        item(key = "menu_profile") {
            OpenMonetisSurfaceCard(
                modifier = Modifier.clickable(onClick = onOpenSettings),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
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

        // Finanças — exact Lucide icons matching Dock and Web
        item(key = "menu_finance") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MenuSectionHeader("Finanças")
                OpenMonetisSurfaceCard(contentPadding = PaddingValues(0.dp)) {
                    MenuLinkRow(
                        icon = LucideIcons.ArrowLeftRight,
                        title = "Lançamentos",
                        subtitle = "Registre e gerencie suas transações",
                        onClick = { onNavigateToTab(MainTab.TRANSACTIONS) },
                    )
                    MenuDivider()
                    MenuLinkRow(
                        icon = LucideIcons.Inbox,
                        title = "Caixa de entrada",
                        subtitle = "Revise as capturas do Companion",
                        badgeText = if (inboxPendingCount > 0) "$inboxPendingCount" else null,
                        onClick = { onNavigateToTab(MainTab.INBOX) },
                    )
                    MenuDivider()
                    MenuLinkRow(
                        icon = LucideIcons.CreditCard,
                        title = "Cartões",
                        subtitle = "Faturas, limites e compras no crédito",
                        onClick = { onOpenWalletSection(WalletSection.CARDS) },
                    )
                    MenuDivider()
                    MenuLinkRow(
                        icon = LucideIcons.Landmark,
                        title = "Contas",
                        subtitle = "Saldos, extratos e contas financeiras",
                        onClick = { onOpenWalletSection(WalletSection.ACCOUNTS) },
                    )
                }
            }
        }

        // Planejamento financeiro
        item(key = "menu_planning") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MenuSectionHeader("Planejamento")
                OpenMonetisSurfaceCard(contentPadding = PaddingValues(0.dp)) {
                    MenuLinkRow(
                        icon = LucideIcons.Target,
                        title = "Orçamentos",
                        subtitle = "Limites mensais por categoria",
                        onClick = onOpenBudgets,
                    )
                    MenuDivider()
                    MenuLinkRow(
                        icon = LucideIcons.Goal,
                        title = "Metas",
                        subtitle = "Objetivos, prazos e aportes",
                        onClick = onOpenGoals,
                    )
                    MenuDivider()
                    MenuLinkRow(
                        icon = LucideIcons.ReceiptText,
                        title = "Dívidas",
                        subtitle = "Dívidas, acordos e pagamentos",
                        onClick = onOpenDebts,
                    )
                }
            }
        }

        // Relatórios (read-only analyses computed by the API, as in the web's "Relatórios" menu)
        item(key = "menu_reports") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MenuSectionHeader("Relatórios")
                OpenMonetisSurfaceCard(contentPadding = PaddingValues(0.dp)) {
                    MenuLinkRow(
                        icon = LucideIcons.FileChartColumn,
                        title = "Evolução por categoria",
                        subtitle = "Gastos e receitas mês a mês",
                        onClick = onOpenCategoryTrendsReport,
                    )
                    MenuDivider()
                    MenuLinkRow(
                        icon = LucideIcons.Gauge,
                        title = "Compromissos futuros",
                        subtitle = "Quanto da renda já está comprometido",
                        onClick = onOpenCommitmentsReport,
                    )
                    MenuDivider()
                    MenuLinkRow(
                        icon = LucideIcons.CalendarClock,
                        title = "Despesas parceladas",
                        subtitle = "Acompanhe compras parceladas",
                        onClick = onOpenInstallmentsReport,
                    )
                    MenuDivider()
                    MenuLinkRow(
                        icon = LucideIcons.RefreshCw,
                        title = "Despesas recorrentes",
                        subtitle = "Receitas e despesas que se repetem",
                        onClick = onOpenRecurringReport,
                    )
                }
            }
        }

        // Organização (matching OpenMonetis Web/PWA navigation)
        item(key = "menu_organization") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MenuSectionHeader("Organização")
                OpenMonetisSurfaceCard(contentPadding = PaddingValues(0.dp)) {
                    MenuLinkRow(
                        icon = LucideIcons.Users,
                        title = "Pessoas",
                        subtitle = "Quem participa dos lançamentos",
                        onClick = onOpenPeople,
                    )
                    MenuDivider()
                    MenuLinkRow(
                        icon = LucideIcons.Tags,
                        title = "Categorias",
                        subtitle = "Classificação de receitas e despesas",
                        onClick = onOpenCategories,
                    )
                    MenuDivider()
                    MenuLinkRow(
                        icon = LucideIcons.Tag,
                        title = "Etiquetas",
                        subtitle = "Assuntos e projetos dos lançamentos",
                        onClick = onOpenTags,
                    )
                    MenuDivider()
                    MenuLinkRow(
                        icon = LucideIcons.NotebookText,
                        title = "Anotações",
                        subtitle = "Notas de texto e listas de tarefas",
                        onClick = onOpenNotes,
                    )
                    MenuDivider()
                    MenuLinkRow(
                        icon = LucideIcons.Paperclip,
                        title = "Anexos",
                        subtitle = "Comprovantes e documentos",
                        onClick = onOpenAttachments,
                    )
                }
            }
        }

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

@Composable
private fun MenuSectionHeader(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
        ),
        color = OpenMonetisTheme.colors.mutedForeground,
        modifier = Modifier.padding(start = 6.dp),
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
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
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
                    .padding(horizontal = 9.dp, vertical = 3.dp),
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
