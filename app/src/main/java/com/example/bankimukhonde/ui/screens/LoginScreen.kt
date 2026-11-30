package com.example.bankimukhonde.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.bankimukhonde.data.AppViewModel
import com.example.bankimukhonde.model.Member
import com.example.bankimukhonde.ui.components.AppButton
import com.example.bankimukhonde.ui.components.AppPasswordField
import com.example.bankimukhonde.ui.components.AppTextField
import com.example.bankimukhonde.ui.components.AvatarListItem

@Composable
fun LoginScreen(viewModel: AppViewModel, onLoginSuccess: () -> Unit) {
    var isAdminLogin by remember { mutableStateOf(true) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var memberInput by remember { mutableStateOf("") }
    var selectedMember by remember { mutableStateOf<Member?>(null) }
    var errorMessage by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.Groups,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp)
            )
        }

        Text(
            text = "BANKIMUKHONDE",
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 12.dp)
        )
        Text(
            text = "Select your account type to log in:",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            FilterChip(
                selected = isAdminLogin,
                onClick = {
                    isAdminLogin = true
                    errorMessage = ""
                },
                label = { Text("Administrator") }
            )
            FilterChip(
                selected = !isAdminLogin,
                onClick = {
                    isAdminLogin = false
                    errorMessage = ""
                },
                label = { Text("Ordinary Member") }
            )
        }

        if (isAdminLogin) {
            AppTextField(
                value = username,
                onValueChange = { username = it },
                label = "Username or Email",
                leadingIcon = Icons.Default.Person
            )
            AppPasswordField(value = password, onValueChange = { password = it }, label = "Password")

            if (errorMessage.isNotEmpty()) {
                Text(text = errorMessage, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
            }

            AppButton(text = "Log In as Administrator") {
                if (username.isBlank() || password.isBlank()) {
                    errorMessage = "Please enter your username and password"
                } else if (viewModel.checkLogin(username, password)) {
                    errorMessage = ""
                    onLoginSuccess()
                } else {
                    errorMessage = "Checking cloud account..."
                    viewModel.restoreCloudAccount(username, password) { success, _ ->
                        if (success) {
                            errorMessage = ""
                            onLoginSuccess()
                        } else {
                            errorMessage = "Incorrect administrator username or password"
                        }
                    }
                }
            }
        } else {
            Text(
                text = "Log in to view your personal savings and loan records:",
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            AppTextField(
                value = memberInput,
                onValueChange = {
                    memberInput = it
                    selectedMember = null
                },
                label = "Full Name or Phone Number",
                leadingIcon = Icons.Default.Phone
            )

            if (viewModel.members.isNotEmpty() && selectedMember == null) {
                Text(
                    text = "Or tap your name below:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
                viewModel.members.take(4).forEach { member ->
                    AvatarListItem(
                        title = member.name,
                        subtitle = member.phone,
                        onClick = {
                            selectedMember = member
                            memberInput = member.name
                        }
                    )
                }
            }

            if (errorMessage.isNotEmpty()) {
                Text(text = errorMessage, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
            }

            AppButton(text = "Log In as Member") {
                val input = memberInput.trim()
                val target = selectedMember ?: viewModel.members.find {
                    it.name.equals(input, ignoreCase = true) ||
                            it.phone.replace(" ", "").replace("-", "").equals(input.replace(" ", "").replace("-", ""), ignoreCase = true)
                }

                if (target != null) {
                    viewModel.loginAsMember(target.id)
                    errorMessage = ""
                    onLoginSuccess()
                } else {
                    errorMessage = "Member not found. Please enter your registered name or phone number."
                }
            }
        }
    }
}
