package app.learnnihongo

import android.app.Application
import app.learnnihongo.data.AppContainer

class LearnNihongoApp : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
