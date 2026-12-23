package com.retem.app

import android.app.Application
import com.retem.app.data.RetemDatabase
import com.retem.app.data.RetemRepository

class RetemApp : Application() {
    val database: RetemDatabase by lazy { RetemDatabase.getInstance(this) }
    val repository: RetemRepository by lazy { RetemRepository(database.retemDao()) }
}
