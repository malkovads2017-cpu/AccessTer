package ru.college.propusk

import android.app.Application
import ru.college.propusk.di.AppContainer

class PropuskApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
