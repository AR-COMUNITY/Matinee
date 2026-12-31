package my.id.arifzyn.matinee.core.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import my.id.arifzyn.matinee.core.theme.Dimens
import my.id.arifzyn.matinee.core.theme.MatineeTheme

@Preview(widthDp = 390)
@Preview(widthDp = 390, fontScale = 2f)
@Composable
internal fun ControlsPreview() {
    MatineeTheme {
        Column(
            modifier = Modifier.background(MatineeTheme.colors.background).padding(vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            MatineeTabRow(tabs = listOf("Terbaru", "Folder", "Favorit"), selectedIndex = 0, onSelect = {})
            MatineeTextField(
                state = rememberTextFieldState("https://example.com/live/index.m3u8"),
                label = "Link video",
                modifier = Modifier.padding(horizontal = Dimens.ScreenPadding),
                errorText = "Link harus diawali http atau https",
                trailing = {
                    Text(
                        text = "HLS",
                        style = MatineeTheme.typography.navLabel,
                        color = MatineeTheme.colors.accent,
                    )
                },
            )
            Row(
                modifier = Modifier.padding(horizontal = Dimens.ScreenPadding),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PrimaryButton(text = "Putar", onClick = {}, modifier = Modifier.weight(1f))
                SecondaryButton(text = "Simpan", onClick = {})
            }
        }
    }
}

@Preview(widthDp = 390, heightDp = 400, showBackground = true, backgroundColor = 0xFF0A0A0A)
@Composable
internal fun ErrorStatePreview() {
    MatineeTheme {
        ErrorState(
            title = "Tidak ada koneksi",
            message = "Periksa internet kamu, lalu coba lagi.",
            onRetry = {},
        )
    }
}
