package com.kelomart.app

import android.app.Application
import com.kelomart.app.data.ApiClient
import com.kelomart.app.data.Repository
import com.kelomart.app.data.SessionStore

/** Application: menyimpan satu instance session dan repository untuk seluruh app. */
class KeloApp : Application() {
    lateinit var session: SessionStore
        private set
    lateinit var repo: Repository
        private set

    override fun onCreate() {
        super.onCreate()
        session = SessionStore(this)
        repo = Repository(ApiClient.create(BuildConfig.BASE_URL, session), session)
    }
}
