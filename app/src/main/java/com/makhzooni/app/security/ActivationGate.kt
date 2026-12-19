package com.makhzooni.app.security

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.makhzooni.app.screens.ActivationScreen

@Composable
fun ActivationGate(
    content: @Composable () -> Unit
) {
    val context = LocalContext.current

    var activated by remember {
        mutableStateOf(
            ActivationManager.isActivated(context)
        )
    }

    var errorMessage by remember {
        mutableStateOf<String?>(null)
    }

    if (activated) {

        content()

    } else {

        ActivationScreen(
            onActivate = { licenseCode ->

                val result = ActivationManager.activate(
                    context,
                    licenseCode
                )

                if (result) {
                    activated = true
                    errorMessage = null
                } else {
                    errorMessage = "رمز التفعيل غير صحيح أو غير صالح لهذا الجهاز."
                }
            },
            errorMessage = errorMessage
        )
    }
}
