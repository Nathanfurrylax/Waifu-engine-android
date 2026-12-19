package com.example

import android.app.Application
import com.example.data.WaifuDatabase
import com.example.data.WaifuRepository

class WaifuApp : Application() {
    val database: WaifuDatabase by lazy { WaifuDatabase.getInstance(this) }
    val repository: WaifuRepository by lazy { WaifuRepository(database.waifuDao()) }
}
