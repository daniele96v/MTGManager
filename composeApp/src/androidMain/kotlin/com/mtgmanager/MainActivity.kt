package com.mtgmanager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.mtgmanager.state.AppStateHolder
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {
    private val stateHolder: AppStateHolder by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            MtgManagerApp(stateHolder = stateHolder)
        }
    }
}
