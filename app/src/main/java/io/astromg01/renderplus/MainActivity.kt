package io.astromg01.renderplus

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import io.astromg01.renderplus.ui.EditorScreen
import io.astromg01.renderplus.ui.theme.RenderplusTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = AndroidColor.rgb(11, 13, 18)
        window.navigationBarColor = AndroidColor.rgb(11, 13, 18)

        setContent {
            RenderplusTheme {
                EditorScreen()
            }
        }
    }
}
