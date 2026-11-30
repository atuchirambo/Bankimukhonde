package com.example.bankimukhonde.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.bankimukhonde.data.AppViewModel
import com.example.bankimukhonde.model.Member
import com.example.bankimukhonde.ui.components.AppButton
import com.example.bankimukhonde.ui.components.AppScaffold
import com.example.bankimukhonde.ui.components.AppTextField
import com.example.bankimukhonde.ui.components.AvatarListItem
import com.example.bankimukhonde.ui.components.ConfirmDeleteDialog
import com.example.bankimukhonde.ui.components.EditDialog
import com.example.bankimukhonde.ui.components.StatCard
import com.example.bankimukhonde.data.money
import com.example.bankimukhonde.data.plain
import com.example.bankimukhonde.data.isValidDate
import com.example.bankimukhonde.data.phoneError
import com.example.bankimukhonde.data.todayString
import com.example.bankimukhonde.ui.components.AppDateField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.example.bankimukhonde.ui.components.EmptyState
import com.example.bankimukhonde.ui.components.InitialsAvatar
import com.example.bankimukhonde.ui.components.ListRow
import com.example.bankimukhonde.ui.components.SectionHeader
import androidx.compose.material.icons.filled.Groups

@Composable
fun MemberListScreen(
    viewModel: AppViewModel,
    onBack: () -> Unit,
    onAddMember: () -> Unit,
    onSelectMember: (Member) -> Unit
) {
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }

    val q = query.trim()
    val shown = if (q.isEmpty()) viewModel.members
    else viewModel.members.filter { it.name.contains(q, ignoreCase = true) || it.phone.contains(q) }

    AppScaffold(
        title = "Members",
        showBack = true,
        onBack = onBack,
        actions = {
            IconButton(onClick = {
                searching = !searching
                if (!searching) query = ""
            }) {
                Icon(
                    if (searching) Icons.Default.Close else Icons.Default.Search,
                    contentDescription = if (searching) "Close search" else "Search"
                )
            }
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddMember) { Icon(Icons.Default.Add, contentDescription = "Add member") }
        }
    ) { innerPadding: PaddingValues ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp)) {
            if (searching) {
                AppTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = "Search by name or phone",
                    leadingIcon = Icons.Default.Search
                )
            }
            if (viewModel.members.isEmpty()) {
                EmptyState(
                    icon = Icons.Default.Groups,
                    message = "No members yet. Tap + to register one."
                )
            } else if (shown.isEmpty()) {
                EmptyState(icon = Icons.Default.Search, message = "No members match your search.")
            } else {
                SectionHeader(
                    if (q.isEmpty()) "${shown.size} member" + (if (shown.size == 1) "" else "s")
                    else "${shown.size} found"
                )
            }
            LazyColumn(contentPadding = PaddingValues(bottom = 88.dp)) {
                items(shown) { member ->
                    ListRow(
                        leading = { InitialsAvatar(member.name) },
                        title = member.name,
                        subtitle = member.phone.ifBlank { "No phone number" },
                        onClick = {
                            viewModel.selectedMember = member
                            onSelectMember(member)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun AddMemberScreen(viewModel: AppViewModel, onBack: () -> Unit, onDone: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var dateJoined by remember { mutableStateOf(todayString()) }
    var errorMessage by remember { mutableStateOf("") }

    AppScaffold(title = "Register Member", showBack = true, onBack = onBack) { innerPadding: PaddingValues ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AppTextField(value = name, onValueChange = { name = it }, label = "Full Name", leadingIcon = Icons.Default.Person)
            AppTextField(value = phone, onValueChange = { phone = it }, label = "Phone Number (e.g. 0999123456)", leadingIcon = Icons.Default.Phone)
            AppDateField(value = dateJoined, onValueChange = { dateJoined = it }, label = "Date Joined")

            if (errorMessage.isNotEmpty()) {
                Text(text = errorMessage, color = MaterialTheme.colorScheme.error)
            }

            AppButton(text = "Save") {
                when {
                    name.isBlank() -> errorMessage = "Please enter the member's name"
                    phoneError(phone) != null -> errorMessage = phoneError(phone) ?: ""
                    !isValidDate(dateJoined) -> errorMessage = "Pick a valid date (cannot be in the future)"
                    else -> {
                        errorMessage = ""
                        viewModel.addMember(name.trim(), phone.trim(), dateJoined)
                        onDone()
                    }
                }
            }
        }
    }
}

@Composable
fun MemberDetailScreen(viewModel: AppViewModel, onBack: () -> Unit) {
    val member = viewModel.selectedMember ?: return
    var tab by remember { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    val tabs = listOf("Savings", "Loans", "Repayments")

    if (editing) {
        EditDialog(
            title = "Edit Member",
            labels = listOf("Full Name", "Phone Number", "Date Joined"),
            initialValues = listOf(member.name, member.phone, member.dateJoined),
            validate = { v ->
                when {
                    v[0].isBlank() -> "Name cannot be empty"
                    phoneError(v[1]) != null -> phoneError(v[1])
                    v[2].isNotBlank() && !isValidDate(v[2].trim()) -> "Date must be YYYY-MM-DD (e.g. 2026-10-24), or leave it empty"
                    else -> null
                }
            },
            onSave = { v ->
                viewModel.updateMember(member, v[0].trim(), v[1].trim(), v[2].trim())
                editing = false
            },
            onDismiss = { editing = false }
        )
    }

    if (deleting) {
        val savingsCount = viewModel.savingsFor(member.id).size
        val loansCount = viewModel.loansFor(member.id).size
        val repaymentsCount = viewModel.repaymentsForMember(member.id).size
        ConfirmDeleteDialog(
            title = "Delete ${member.name}?",
            message = "This permanently deletes the member together with $savingsCount savings record(s), " +
                    "$loansCount loan(s) and $repaymentsCount repayment(s). This cannot be undone.",
            onConfirm = {
                deleting = false
                viewModel.deleteMember(member)
                onBack()
            },
            onDismiss = { deleting = false }
        )
    }

    AppScaffold(
        title = "Member Details",
        showBack = true,
        onBack = onBack,
        actions = {
            IconButton(onClick = { editing = true }) { Icon(Icons.Default.Edit, contentDescription = "Edit member") }
            IconButton(onClick = { deleting = true }) { Icon(Icons.Default.Delete, contentDescription = "Delete member") }
        }
    ) { innerPadding: PaddingValues ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp)) {
            AvatarListItem(title = member.name, subtitle = member.phone, onClick = { })

            TabRow(selectedTabIndex = tab) {
                tabs.forEachIndexed { index, title ->
                    Tab(selected = tab == index, onClick = { tab = index }, text = { Text(title) })
                }
            }

            when (tab) {
                0 -> {
                    val entries = viewModel.savingsFor(member.id)
                    StatCard(icon = Icons.Default.Person, label = "Total Savings", value = money(entries.sumOf { it.amount }))
                    LazyColumn { items(entries) { e -> AvatarListItem(title = money(e.amount), subtitle = e.date, onClick = {}) } }
                }
                1 -> {
                    val loans = viewModel.loansFor(member.id)
                    LazyColumn { items(loans) { l -> AvatarListItem(title = "${money(l.amount)} (${plain(l.interestRatePercent)}%)", subtitle = "Balance: ${money(viewModel.outstandingBalance(l))}", onClick = {}) } }
                }
                2 -> {
                    val repayments = viewModel.repaymentsForMember(member.id)
                    LazyColumn { items(repayments) { r -> AvatarListItem(title = money(r.amount), subtitle = r.date, onClick = {}) } }
                }
            }
        }
    }
}