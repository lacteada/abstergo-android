package cl.lacteada.abstergo

import android.app.Application
import cl.lacteada.abstergo.data.Api

class App : Application() {

    override fun onCreate() {
        super.onCreate()
        Api.init(this)
    }
}
