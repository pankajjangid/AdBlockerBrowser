package com.adfree.browser.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
fun UrlBar(
    url: String,
    editable: Boolean,
    onSubmit: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!editable) {
        Text(text = url, modifier = modifier.padding(12.dp))
        return
    }
    var text by remember(url) { mutableStateOf(url) }
    OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        singleLine = true,
        modifier = modifier.fillMaxWidth().padding(8.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
        keyboardActions = KeyboardActions(onGo = { onSubmit(text) }),
    )
}
