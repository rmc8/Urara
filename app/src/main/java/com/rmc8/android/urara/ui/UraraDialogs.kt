package com.rmc8.android.urara.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.local.UserSession
import com.rmc8.android.urara.ui.components.ReportReasonDialog
import com.rmc8.android.urara.ui.timeline.PostUiModel

@Composable
internal fun UraraGlobalDialogs(
    expiredSession: UserSession?,
    isOnAddAccountRoute: Boolean,
    savedAccounts: List<UserSession>,
    currentUserDid: String?,
    showAccountSwitcher: Boolean,
    showSignOutConfirm: Boolean,
    pendingReportPost: PostUiModel?,
    onNavigateToAddAccount: (prefillHandle: String?, prefillServiceUrl: String?) -> Unit,
    onShowAccountSwitcher: (Boolean) -> Unit,
    onSelectAccount: (String) -> Unit,
    onRemoveAccount: (String) -> Unit,
    onLogout: () -> Unit,
    onDismissSignOutConfirm: () -> Unit,
    onDismissReport: () -> Unit,
    onSubmitReport: (PostUiModel, String, String) -> Unit,
) {
    if (expiredSession != null && !isOnAddAccountRoute) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.account_reauth_title)) },
            text = {
                Text(
                    text = "@${expiredSession.handle}\n${stringResource(R.string.account_session_expired)}",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onNavigateToAddAccount(expiredSession.handle, expiredSession.serviceUrl)
                    },
                ) {
                    Text(stringResource(R.string.account_reauth_title))
                }
            },
            dismissButton = {
                Row {
                    if (savedAccounts.any { !it.isSessionExpired && it.did != expiredSession.did }) {
                        TextButton(onClick = { onShowAccountSwitcher(true) }) {
                            Text(stringResource(R.string.drawer_switch_account))
                        }
                    }
                    TextButton(onClick = onLogout) {
                        Text(stringResource(R.string.cd_sign_out))
                    }
                }
            },
        )
    }
    if (showAccountSwitcher) {
        AccountSwitcherBottomSheet(
            accounts = savedAccounts,
            activeDid = currentUserDid,
            onSelectAccount = { did ->
                onShowAccountSwitcher(false)
                onSelectAccount(did)
            },
            onReauthAccount = { account ->
                onShowAccountSwitcher(false)
                onNavigateToAddAccount(account.handle, account.serviceUrl)
            },
            onRemoveAccount = onRemoveAccount,
            onAddAccount = {
                onShowAccountSwitcher(false)
                onNavigateToAddAccount(null, null)
            },
            onDismiss = { onShowAccountSwitcher(false) },
        )
    }
    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = onDismissSignOutConfirm,
            title = { Text(stringResource(R.string.sign_out_confirm_title)) },
            text = { Text(stringResource(R.string.sign_out_confirm_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDismissSignOutConfirm()
                        onLogout()
                    },
                ) {
                    Text(
                        text = stringResource(R.string.cd_sign_out),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissSignOutConfirm) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
    if (pendingReportPost != null) {
        ReportReasonDialog(
            title = stringResource(R.string.post_menu_report),
            onDismiss = onDismissReport,
            onSubmit = { reasonType, note ->
                onSubmitReport(pendingReportPost, reasonType, note)
            },
        )
    }
}
